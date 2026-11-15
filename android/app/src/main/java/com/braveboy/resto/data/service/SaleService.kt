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
import com.braveboy.resto.domain.money.MoneyAdapter
import com.braveboy.resto.domain.invoice.InvoiceCalculator
import com.braveboy.resto.domain.invoice.InvoiceTotals
import com.braveboy.resto.domain.invoice.LineAmounts
import java.util.UUID

/** یک ردیف درخواست فروش؛ همان چیزی که کاربر در سبد دیده است. */
data class SaleLineRequest(
    val productId: String,
    val productName: String,
    val sku: String = "",
    val qty: Int,
    val unitPriceToman: Long,
    val discountBasisPoints: Int = 0,
    val taxRateBasisPoints: Int = 0
)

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
    val occurredAt: Long = System.currentTimeMillis()
)

/** یک ردیف فاکتور = یک لایه. چند لایه از یک کالا چند ردیف با groupKey یکسان می‌سازند. */
data class PlannedSaleLine(
    val request: SaleLineRequest,
    val layerId: String,
    val layerReceivedAt: Long,
    val layerRemaining: Int,
    val qty: Int,
    val unitPrice: Long,
    val unitCost: Long,
    val listSalePrice: Long,
    val amounts: LineAmounts
) {
    val lineTotal: Long get() = amounts.lineTotal
    val cogsAmount: Long get() = qty.toLong() * unitCost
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
 * همه‌چیز در یک تراکنش: تخصیص FIFO، کسر لایه، حرکت OUT، `sales_invoices`/`sales_lines`،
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
        request.lines.firstOrNull { it.qty <= 0 }?.let {
            return SaleResult.Rejected("تعداد «${it.productName}» باید بیشتر از صفر باشد")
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
                        paidAmount = preview.totals.total,
                        status = "ISSUED",
                        note = request.note,
                        createdAt = now
                    )
                )

                val lines = preview.planned.mapIndexed { index, line ->
                    val consumed = layerDao.consume(line.layerId, line.qty)
                    check(consumed == 1) { "موجودی لایه در لحظهٔ ثبت کافی نبود" }

                    layerDao.insertMoves(
                        listOf(
                            StockMoveEntity(
                                id = UUID.randomUUID().toString(),
                                layerId = line.layerId,
                                productId = line.request.productId,
                                type = "OUT",
                                qty = line.qty,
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
                        qty = line.qty,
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

                preview.planned.groupBy { it.request.productId }.forEach { (productId, productLines) ->
                    val product = productDao.getProductByIdDirect(productId) ?: return@forEach
                    val remaining = layerDao.openLayers(productId)
                        .filter { it.warehouseId == request.warehouseId || request.warehouseId.isBlank() }
                        .sumOf { it.qtyRemaining }
                    val stock = product.stockQuantityByWarehouse.toMutableMap()
                    stock[request.warehouseId] = remaining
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
                        description = "فاکتور فروش شمارهٔ ${number}",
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

        for (line in request.lines) {
            val openLayers = layersFor(
                productId = line.productId,
                warehouseId = request.warehouseId,
                materializeLegacy = materializeLegacy
            )

            val allocations = LayerAllocator.allocate(
                layers = openLayers,
                qty = line.qty,
                productId = line.productId
            )
            splits[line.productId] = splits[line.productId].orEmpty() + allocations

            val discount = if (line.discountBasisPoints > 0) {
                Discount.percent(line.discountBasisPoints)
            } else {
                Discount.NONE
            }

            allocations.forEach { allocation ->
                planned += PlannedSaleLine(
                    request = line,
                    layerId = allocation.layerId,
                    layerReceivedAt = openLayers.first { it.id == allocation.layerId }.receivedAt,
                    layerRemaining = allocation.qty,
                    qty = allocation.qty,
                    unitPrice = line.unitPriceToman,
                    unitCost = allocation.unitCost,
                    listSalePrice = allocation.listSalePrice,
                    amounts = InvoiceCalculator.calcLine(
                        qty = allocation.qty,
                        unitPrice = line.unitPriceToman,
                        discount = discount,
                        taxRateBp = line.taxRateBasisPoints,
                        unitCost = allocation.unitCost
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
     * لایه‌های قابل فروش این کالا در این انبار.
     *
     * کالاهایی که با دیالوگ قدیمی ساخته شده‌اند موجودی دارند اما لایه ندارند؛ اختلاف موجودی قدیمی
     * با مجموع لایه‌ها به‌صورت یک لایهٔ LEGACY دیده می‌شود — در پیش‌نمایش مجازی و در فروش واقعاً ساخته می‌شود.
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
                    remaining = it.qtyRemaining,
                    unitCost = it.unitCost,
                    salePrice = it.listSalePrice
                )
            }

        val product = productDao.getProductByIdDirect(productId) ?: return dbLayers
        val legacyQty = product.stockQuantityByWarehouse[warehouseId] ?: 0
        val missing = legacyQty - dbLayers.sumOf { it.remaining }
        if (missing <= 0) return dbLayers

        return dbLayers + Layer(
            id = "legacy:$productId",
            receivedAt = 0L,
            remaining = missing,
            unitCost = MoneyAdapter.toLong(product.costPrice),
            salePrice = MoneyAdapter.toLong(product.price)
        )
    }

    private suspend fun materializeLegacyLayer(productId: String, warehouseId: String) {
        val product = productDao.getProductByIdDirect(productId) ?: return
        val legacyQty = product.stockQuantityByWarehouse[warehouseId] ?: return
        val layerQty = layerDao.openLayers(productId)
            .filter { it.warehouseId == warehouseId || warehouseId.isBlank() }
            .sumOf { it.qtyRemaining }
        val missing = legacyQty - layerQty
        if (missing <= 0) return

        layerDao.insertLayers(
            listOf(
                StockLayerEntity(
                    id = UUID.randomUUID().toString(),
                    productId = productId,
                    warehouseId = warehouseId,
                    receivedAt = 0L,
                    createdAt = System.currentTimeMillis(),
                    qtyIn = missing,
                    qtyRemaining = missing,
                    unitCost = MoneyAdapter.toLong(product.costPrice),
                    listSalePrice = MoneyAdapter.toLong(product.price),
                    sourceType = "LEGACY",
                    note = "موجودی قدیمی کالا"
                )
            )
        )
    }

    private fun insufficientMessage(request: SaleRequest, error: InsufficientStockException): String {
        val product = request.lines.firstOrNull { it.productId == error.productId }
        val name = product?.productName ?: "کالا"
        return if (error.available == 0) {
            "«$name» موجودی لایه‌ای ندارد؛ ابتدا از طریق «ثبت کالا» موجودی ثبت کنید"
        } else {
            "موجودی «$name» کافی نیست: ${error.available} عدد در انبار است"
        }
    }
}
