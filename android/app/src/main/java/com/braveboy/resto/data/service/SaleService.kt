package com.braveboy.resto.data.service

import androidx.room.withTransaction
import com.braveboy.resto.data.local.db.AppDatabase
import com.braveboy.resto.data.local.db.dao.LedgerDao
import com.braveboy.resto.data.local.db.dao.ProductDao
import com.braveboy.resto.data.local.db.dao.SalesInvoiceDao
import com.braveboy.resto.data.local.db.dao.StockLayerDao
import com.braveboy.resto.data.local.db.entity.SalesInvoiceEntity
import com.braveboy.resto.data.local.db.entity.SalesLineEntity
import com.braveboy.resto.data.local.db.entity.StockLayerEntity
import com.braveboy.resto.data.local.db.entity.StockMoveEntity
import com.braveboy.resto.data.local.db.entity.toEntity
import com.braveboy.resto.data.model.LedgerCategory
import com.braveboy.resto.data.model.LedgerEntry
import com.braveboy.resto.data.model.LedgerType
import com.braveboy.resto.domain.inventory.Allocation
import com.braveboy.resto.domain.inventory.InsufficientStockException
import com.braveboy.resto.domain.inventory.Layer
import com.braveboy.resto.domain.inventory.LayerAllocator
import com.braveboy.resto.domain.invoice.Discount
import com.braveboy.resto.domain.invoice.InvoiceCalculator
import com.braveboy.resto.domain.invoice.InvoiceTotals
import com.braveboy.resto.domain.invoice.LineAmounts
import com.braveboy.resto.domain.money.Money
import com.braveboy.resto.domain.money.MoneyAdapter
import com.braveboy.resto.domain.quantity.Quantity
import com.braveboy.resto.util.PersianFormatter
import java.util.UUID

/** یک ردیف درخواست فروش؛ همان چیزی که کاربر در سبد دیده است. */
data class SaleLineRequest(
    val productId: String,
    val productName: String,
    val sku: String = "",
    val qty: Double,
    val unit: String = "",
    val conversionToBase: Double = 1.0,
    val unitPriceToman: Long,
    val discountBasisPoints: Int = 0,
    val taxRateBasisPoints: Int = 0
) {
    constructor(
        productId: String,
        productName: String,
        sku: String = "",
        qty: Int,
        unitPriceToman: Long,
        discountBasisPoints: Int = 0,
        taxRateBasisPoints: Int = 0
    ) : this(
        productId = productId,
        productName = productName,
        sku = sku,
        qty = qty.toDouble(),
        unit = "",
        conversionToBase = 1.0,
        unitPriceToman = unitPriceToman,
        discountBasisPoints = discountBasisPoints,
        taxRateBasisPoints = taxRateBasisPoints
    )

    val baseQty: Double
        get() = Quantity.multiply(qty, conversionToBase.takeIf { it > 0.0 } ?: 1.0)
}

data class SaleRequest(
    val orgId: String,
    val storeId: String,
    val warehouseId: String,
    val customerName: String? = null,
    val lines: List<SaleLineRequest>,
    val docDiscount: Discount = Discount.NONE,
    /** LINE | DOCUMENT */
    val taxMode: String = "LINE",
    val docTaxRateBp: Int = 0,
    val shippingCostToman: Long = 0,
    val roundingStep: Long = 1_000,
    val note: String? = null,
    val occurredAt: Long = System.currentTimeMillis(),
    val paidAmountOverride: Long? = null
)

/** یک ردیف فاکتور = یک لایه. چند لایه از یک کالا چند ردیف با groupKey یکسان می‌سازند. */
data class PlannedSaleLine(
    val request: SaleLineRequest,
    val layerId: String,
    val layerReceivedAt: Long,
    val layerRemaining: Double,
    /** مقدار فروخته‌شده در واحد انتخابی فروش. */
    val qty: Double,
    /** مقدار کسرشده از لایه در واحد پایهٔ انبار. */
    val baseQty: Double,
    val unitPrice: Long,
    val unitCost: Long,
    val listSalePrice: Long,
    val amounts: LineAmounts
) {
    val lineTotal: Long get() = amounts.lineTotal
    val cogsAmount: Long get() = Money.roundMulDiv(Quantity.toMicros(baseQty), unitCost, Quantity.SCALE)
    val priceSource: String get() = if (listSalePrice == unitPrice) "LAYER" else "EDITED"
}

/** پیش‌نمایش کامل فاکتور؛ برای سبد، شیت تسویه و رسید از همین یک منبع می‌آید. */
data class SalePreview(
    val planned: List<PlannedSaleLine>,
    val totals: InvoiceTotals,
    val cogsTotal: Long,
    val profit: Long,
    val splits: Map<String, List<Allocation>>,
    val hasEstimatedCost: Boolean,
    val estimatedLinesCount: Int
)

sealed interface SaleResult {
    data class Success(
        val invoiceId: String,
        val number: Long,
        val paidAmount: Long,
        val preview: SalePreview
    ) : SaleResult

    data class Rejected(val message: String) : SaleResult
    data class Failed(val message: String) : SaleResult
}

/**
 * فروش — تنها مسیری که لایه را مصرف می‌کند، فاکتور می‌نویسد و بهای تمام‌شده را قفل می‌کند.
 *
 * همه‌چیز در یک تراکنش: تخصیص FIFO (در واحد پایه)، کسر لایه، حرکت OUT، `sales_invoices`/`sales_lines`،
 * موجودی قدیمی کالا و قلم دفتر کل. اگر یک لایه کم بیاید، هیچ‌کدام از این‌ها نوشته نمی‌شود.
 */
class SaleService(
    private val database: AppDatabase,
    private val productDao: ProductDao,
    private val layerDao: StockLayerDao,
    private val invoiceDao: SalesInvoiceDao,
    private val ledgerDao: LedgerDao
) {

    suspend fun preview(request: SaleRequest): SaleResult = try {
        SaleResult.Success(
            invoiceId = "",
            number = invoiceDao.lastNumber() + 1,
            paidAmount = 0,
            preview = buildPreview(request)
        )
    } catch (error: InsufficientStockException) {
        SaleResult.Rejected(insufficientMessage(request, error))
    } catch (error: IllegalArgumentException) {
        SaleResult.Rejected(error.message ?: "اطلاعات فاکتور کامل نیست")
    } catch (error: Exception) {
        SaleResult.Failed("محاسبهٔ فاکتور ممکن نشد: ${error.localizedMessage ?: "خطای نامشخص"}")
    }

    suspend fun sale(request: SaleRequest): SaleResult {
        if (request.lines.isEmpty()) return SaleResult.Rejected("سبد فروش خالی است")
        request.lines.firstOrNull { Quantity.toMicros(it.qty) <= 0L }?.let {
            return SaleResult.Rejected("مقدار «${it.productName}» باید بیشتر از صفر باشد")
        }

        return try {
            database.withTransaction {
                val preview = buildPreview(request, materializeLegacy = true)
                val invoiceId = UUID.randomUUID().toString()
                val number = invoiceDao.lastNumber() + 1
                val now = System.currentTimeMillis()

                invoiceDao.insertInvoice(
                    SalesInvoiceEntity(
                        id = invoiceId,
                        number = number,
                        occurredAt = request.occurredAt,
                        customerName = request.customerName,
                        subtotal = preview.totals.subtotal,
                        docDiscountAmount = preview.totals.docDiscountAmount,
                        docDiscountMode = request.docDiscount.mode,
                        docDiscountValue = request.docDiscount.value,
                        taxMode = request.taxMode,
                        taxRateBp = request.docTaxRateBp,
                        taxAmount = preview.totals.taxAmount,
                        shippingCost = request.shippingCostToman,
                        roundingAdjustment = preview.totals.roundingAdjustment,
                        total = preview.totals.total,
                        paidAmount = request.paidAmountOverride ?: preview.totals.total,
                        status = "ISSUED",
                        note = request.note,
                        createdAt = now
                    )
                )

                val lines = preview.planned.mapIndexed { index, line ->
                    val baseQtyMicros = Quantity.toMicros(line.baseQty)
                    val saleQtyMicros = Quantity.toMicros(line.qty)
                    val consumed = layerDao.consume(line.layerId, baseQtyMicros)
                    check(consumed == 1) { "موجودی لایه در لحظهٔ ثبت کافی نبود" }

                    layerDao.insertMoves(
                        listOf(
                            StockMoveEntity(
                                id = UUID.randomUUID().toString(),
                                layerId = line.layerId,
                                productId = line.request.productId,
                                type = "OUT",
                                qty = baseQtyMicros,
                                unitCost = line.unitCost,
                                unitSalePrice = line.unitPrice,
                                refType = "SALE",
                                refId = invoiceId,
                                occurredAt = request.occurredAt,
                                createdAt = now,
                                reason = "فروش ${line.request.productName}"
                            )
                        )
                    )

                    val amounts = line.amounts
                    SalesLineEntity(
                        id = UUID.randomUUID().toString(),
                        invoiceId = invoiceId,
                        lineNo = index + 1,
                        groupKey = line.request.productId,
                        productId = line.request.productId,
                        layerId = line.layerId,
                        qty = baseQtyMicros,
                        unit = line.request.unit,
                        saleQty = saleQtyMicros,
                        listUnitPrice = line.listSalePrice,
                        unitPrice = line.unitPrice,
                        discountMode = if (line.request.discountBasisPoints > 0) "PERCENT" else "NONE",
                        discountValue = line.request.discountBasisPoints.toLong(),
                        discountAmount = amounts.discountAmount,
                        taxRateBp = line.request.taxRateBasisPoints,
                        taxAmount = amounts.taxAmount,
                        netAmount = amounts.netAmount,
                        lineTotal = amounts.lineTotal,
                        unitCost = line.unitCost,
                        cogsAmount = line.cogsAmount,
                        marginAmount = amounts.marginAmount,
                        priceSource = line.priceSource,
                        isEstimatedCost = line.unitCost == 0L
                    )
                }

                invoiceDao.insertLines(lines)

                preview.planned.groupBy { it.request.productId }.forEach { (productId, _) ->
                    val product = productDao.getProductByIdDirect(productId) ?: return@forEach
                    val remainingMicros = layerDao.openLayers(productId)
                        .filter { it.warehouseId == request.warehouseId || request.warehouseId.isBlank() }
                        .sumOf { it.qtyRemaining }
                    val stock = product.stockQuantityByWarehouse.toMutableMap()
                    stock[request.warehouseId] = Quantity.fromMicros(remainingMicros)
                    productDao.insertProduct(
                        product.copy(stockQuantityByWarehouse = stock, isSynced = false)
                    )
                }

                ledgerDao.insertLedgerEntry(
                    LedgerEntry(
                        orgId = request.orgId,
                        storeId = request.storeId,
                        entryNumber = "SAL-${now.toString().takeLast(6)}",
                        type = LedgerType.CREDIT,
                        category = LedgerCategory.SALES,
                        amount = preview.totals.total.toDouble(),
                        description = "فاکتور فروش شمارهٔ $number",
                        referenceId = invoiceId
                    ).toEntity()
                )

                SaleResult.Success(
                    invoiceId = invoiceId,
                    number = number,
                    paidAmount = preview.totals.total,
                    preview = preview
                )
            }
        } catch (error: InsufficientStockException) {
            SaleResult.Rejected(insufficientMessage(request, error))
        } catch (error: IllegalArgumentException) {
            SaleResult.Rejected(error.message ?: "اطلاعات فاکتور کامل نیست")
        } catch (error: Exception) {
            SaleResult.Failed("صدور فاکتور انجام نشد: ${error.localizedMessage ?: "خطای نامشخص"}")
        }
    }

    private suspend fun buildPreview(request: SaleRequest, materializeLegacy: Boolean = false): SalePreview {
        val planned = mutableListOf<PlannedSaleLine>()
        val splits = mutableMapOf<String, List<Allocation>>()
        // نگهداری باقیماندهٔ مجازی لایه‌ها در طول ردیف‌های یک فاکتور (وقتی یک کالا با ۲ واحد مختلف در سبد باشد)
        val cachedLayersByProduct = mutableMapOf<String, MutableList<Layer>>()

        for (line in request.lines) {
            val productLayers = cachedLayersByProduct.getOrPut(line.productId) {
                layersFor(
                    productId = line.productId,
                    warehouseId = request.warehouseId,
                    materializeLegacy = materializeLegacy
                ).toMutableList()
            }

            val conversion = line.conversionToBase.takeIf { it > 0.0 } ?: 1.0
            val baseNeed = line.baseQty

            val allocations = LayerAllocator.allocate(
                layers = productLayers,
                qty = baseNeed,
                productId = line.productId
            )

            // کاهش باقیماندهٔ مجازی برای ردیف‌های بعدی همین کالا در همین سبد
            allocations.forEach { alloc ->
                val idx = productLayers.indexOfFirst { it.id == alloc.layerId }
                if (idx >= 0) {
                    val cur = productLayers[idx]
                    productLayers[idx] = cur.copy(remaining = Quantity.subtract(cur.remaining, alloc.qty))
                }
            }

            splits[line.productId] = splits[line.productId].orEmpty() + allocations

            val discount = if (line.discountBasisPoints > 0) {
                Discount.percent(line.discountBasisPoints)
            } else {
                Discount.NONE
            }

            var assignedSaleQty = 0.0
            allocations.forEachIndexed { idx, allocation ->
                val saleQtyForSplit = if (idx == allocations.lastIndex) {
                    Quantity.subtract(line.qty, assignedSaleQty).coerceAtLeast(0.0)
                } else {
                    val q = Quantity.divide(allocation.qty, conversion)
                    assignedSaleQty = Quantity.add(assignedSaleQty, q)
                    q
                }

                planned += PlannedSaleLine(
                    request = line,
                    layerId = allocation.layerId,
                    layerReceivedAt = productLayers.first { it.id == allocation.layerId }.receivedAt,
                    layerRemaining = allocation.qty,
                    qty = saleQtyForSplit,
                    baseQty = allocation.qty,
                    unitPrice = line.unitPriceToman,
                    unitCost = allocation.unitCost,
                    listSalePrice = allocation.listSalePrice,
                    amounts = InvoiceCalculator.calcLine(
                        qty = saleQtyForSplit,
                        unitPrice = line.unitPriceToman,
                        discount = discount,
                        taxRateBp = line.taxRateBasisPoints,
                        unitCost = allocation.unitCost,
                        baseQty = allocation.qty
                    )
                )
            }
        }

        val totals = InvoiceCalculator.calcInvoice(
            lines = planned.map { it.amounts },
            docDiscount = request.docDiscount,
            taxMode = request.taxMode,
            docTaxRateBp = request.docTaxRateBp,
            shipping = request.shippingCostToman,
            roundingStep = request.roundingStep
        )

        val cogsTotal = planned.sumOf { it.cogsAmount }
        val estimated = planned.filter { it.unitCost == 0L }

        return SalePreview(
            planned = planned,
            totals = totals,
            cogsTotal = cogsTotal,
            profit = totals.subtotal - totals.docDiscountAmount - cogsTotal,
            splits = splits,
            hasEstimatedCost = estimated.isNotEmpty(),
            estimatedLinesCount = estimated.size
        )
    }

    /**
     * لایه‌های قابل فروش این کالا در این انبار (همه بر حسب واحد پایهٔ کالا).
     */
    private suspend fun layersFor(
        productId: String,
        warehouseId: String,
        materializeLegacy: Boolean
    ): List<Layer> {
        if (materializeLegacy) materializeLegacyLayer(productId, warehouseId)

        val dbLayers = layerDao.openLayers(productId)
            .filter { it.warehouseId == warehouseId || warehouseId.isBlank() }
            .map {
                Layer(
                    id = it.id,
                    receivedAt = it.receivedAt,
                    remaining = Quantity.fromMicros(it.qtyRemaining),
                    unitCost = it.unitCost,
                    salePrice = it.listSalePrice
                )
            }

        val product = productDao.getProductByIdDirect(productId) ?: return dbLayers
        val legacyQty = product.stockQuantityByWarehouse[warehouseId] ?: 0.0
        val layerSumMicros = dbLayers.sumOf { Quantity.toMicros(it.remaining) }
        val missingMicros = Quantity.toMicros(legacyQty) - layerSumMicros
        if (missingMicros <= 0L) return dbLayers

        return dbLayers + Layer(
            id = "legacy:$productId",
            receivedAt = 0L,
            remaining = Quantity.fromMicros(missingMicros),
            unitCost = MoneyAdapter.toLong(product.costPrice),
            salePrice = MoneyAdapter.toLong(product.price)
        )
    }

    private suspend fun materializeLegacyLayer(productId: String, warehouseId: String) {
        val product = productDao.getProductByIdDirect(productId) ?: return
        val legacyQty = product.stockQuantityByWarehouse[warehouseId] ?: return
        val layerQtyMicros = layerDao.openLayers(productId)
            .filter { it.warehouseId == warehouseId || warehouseId.isBlank() }
            .sumOf { it.qtyRemaining }
        val missingMicros = Quantity.toMicros(legacyQty) - layerQtyMicros
        if (missingMicros <= 0L) return

        layerDao.insertLayers(
            listOf(
                StockLayerEntity(
                    id = UUID.randomUUID().toString(),
                    productId = productId,
                    warehouseId = warehouseId,
                    receivedAt = 0L,
                    createdAt = System.currentTimeMillis(),
                    qtyIn = missingMicros,
                    qtyRemaining = missingMicros,
                    unitCost = MoneyAdapter.toLong(product.costPrice),
                    listSalePrice = MoneyAdapter.toLong(product.price),
                    sourceType = "LEGACY",
                    note = "موجودی قدیمی کالا"
                )
            )
        )
    }

    private fun insufficientMessage(request: SaleRequest, error: InsufficientStockException): String {
        val line = request.lines.firstOrNull { it.productId == error.productId }
        val name = line?.productName ?: "کالا"
        return if (error.available <= 0.0) {
            "«$name» موجودی لایه‌ای ندارد؛ ابتدا موجودی ثبت کنید"
        } else {
            val conv = line?.conversionToBase?.takeIf { it > 0.0 } ?: 1.0
            val availInUnit = Quantity.divide(error.available, conv)
            val unitLabel = line?.unit?.ifBlank { null } ?: "واحد پایه"
            "موجودی «$name» کافی نیست: ${PersianFormatter.formatQuantity(availInUnit)} $unitLabel در انبار است"
        }
    }
}
