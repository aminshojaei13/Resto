package com.braveboy.resto.data.service

import androidx.room.withTransaction
import com.braveboy.resto.data.local.db.AppDatabase
import com.braveboy.resto.data.local.db.dao.LedgerDao
import com.braveboy.resto.data.local.db.dao.ProductDao
import com.braveboy.resto.data.local.db.dao.PurchaseDao
import com.braveboy.resto.data.local.db.dao.PurchaseItemDao
import com.braveboy.resto.data.local.db.dao.StockLayerDao
import com.braveboy.resto.data.local.db.entity.PriceChangeEntity
import com.braveboy.resto.data.local.db.entity.ProductEntity
import com.braveboy.resto.data.local.db.entity.PurchaseItemEntity
import com.braveboy.resto.data.local.db.entity.StockLayerEntity
import com.braveboy.resto.data.local.db.entity.StockMoveEntity
import com.braveboy.resto.data.local.db.entity.toEntity
import com.braveboy.resto.data.model.LedgerCategory
import com.braveboy.resto.data.model.LedgerEntry
import com.braveboy.resto.data.model.LedgerType
import com.braveboy.resto.data.model.Purchase
import com.braveboy.resto.data.model.PurchaseItem
import com.braveboy.resto.domain.invoice.PurchaseCosting
import com.braveboy.resto.domain.invoice.PurchaseLineInput
import com.braveboy.resto.domain.money.Money
import com.braveboy.resto.domain.money.MoneyAdapter
import com.braveboy.resto.domain.quantity.Quantity
import java.util.UUID

/** یک ردیف فاکتور خرید. */
data class PurchaseLineRequest(
    val productId: String,
    val qty: Double,
    val unit: String = "",
    val conversionToBase: Double = 1.0,
    val unitCostToman: Long,
    /** ۰ یعنی از قیمت فروش فعلی کالا استفاده شود. */
    val salePriceToman: Long = 0L,
    val discountAmount: Long = 0L,
    val taxRateBp: Int = 0,
    val updateProductPrice: Boolean = false
) {
    constructor(
        productId: String,
        qty: Int,
        unitCostToman: Long,
        salePriceToman: Long = 0L,
        discountAmount: Long = 0L,
        taxRateBp: Int = 0,
        updateProductPrice: Boolean = false
    ) : this(
        productId = productId,
        qty = qty.toDouble(),
        unit = "",
        conversionToBase = 1.0,
        unitCostToman = unitCostToman,
        salePriceToman = salePriceToman,
        discountAmount = discountAmount,
        taxRateBp = taxRateBp,
        updateProductPrice = updateProductPrice
    )
}

data class PurchaseRequest(
    val orgId: String,
    val storeId: String,
    val warehouseId: String,
    val supplierId: String = "",
    val supplierName: String = "",
    val lines: List<PurchaseLineRequest>,
    val shippingCost: Long = 0L,
    val note: String? = null,
    /** پاسخ پرسش «قیمت فروش موجودی قبلی هم بالا برود؟»؛ null یعنی پرسیده نشد. */
    val raiseExistingSalePrice: Boolean? = null,
    val occurredAt: Long = System.currentTimeMillis()
)

sealed interface PurchaseResult {
    data class Success(
        val purchaseId: String,
        val purchaseNumber: String,
        val total: Long,
        val layerIds: List<String>
    ) : PurchaseResult

    data class Rejected(val message: String) : PurchaseResult
}

/**
 * فاکتور خرید چندردیفی — تنها مسیر ساخت لایه از خرید.
 *
 * مقدار و بهای خرید در واحد خرید به واحد پایهٔ کالا تبدیل و در لایه ذخیره می‌شوند.
 */
class PurchaseService(
    private val database: AppDatabase,
    private val productDao: ProductDao,
    private val layerDao: StockLayerDao,
    private val purchaseDao: PurchaseDao,
    private val purchaseItemDao: PurchaseItemDao,
    private val ledgerDao: LedgerDao
) {

    suspend fun create(request: PurchaseRequest): PurchaseResult {
        if (request.lines.isEmpty()) return PurchaseResult.Rejected("فاکتور خرید بدون قلم است")
        request.lines.firstOrNull { Quantity.toMicros(it.qty) <= 0L }?.let {
            return PurchaseResult.Rejected("مقدار هر ردیف باید بیشتر از صفر باشد")
        }
        request.lines.firstOrNull { it.unitCostToman <= 0L }?.let {
            return PurchaseResult.Rejected("بهای خرید هر ردیف را ثبت کنید")
        }

        return try {
            database.withTransaction {
                val now = System.currentTimeMillis()
                val purchaseId = UUID.randomUUID().toString()
                val purchaseNumber = "PO-${now.toString().takeLast(8)}"

                val inputs = request.lines.map {
                    PurchaseLineInput(
                        qty = it.qty,
                        unitCost = it.unitCostToman,
                        discountAmount = it.discountAmount,
                        taxRateBp = it.taxRateBp
                    )
                }
                val shippingShares = PurchaseCosting.allocateShipping(inputs, request.shippingCost)

                val landedsInPurchaseUnit = mutableListOf<Long>()
                val landedsInBaseUnit = mutableListOf<Long>()
                val baseQtysMicros = mutableListOf<Long>()
                val resolvedSalePricesInBase = mutableListOf<Long>()
                val products = mutableListOf<ProductEntity>()

                request.lines.forEachIndexed { index, line ->
                    val product = productDao.getProductByIdDirect(line.productId)
                        ?: return@withTransaction PurchaseResult.Rejected(
                            "کالای فاکتور پیدا نشد: ${line.productId}"
                        )
                    val factor = line.conversionToBase.takeIf { it > 0.0 } ?: 1.0
                    val factorMicros = Quantity.toMicros(factor)
                    val baseQty = Quantity.multiply(line.qty, factor)
                    val baseQtyMicros = Quantity.toMicros(baseQty)

                    val landedPurchase = PurchaseCosting.landedUnitCost(inputs[index], shippingShares[index])
                    val landedBase = if (factor == 1.0) landedPurchase
                    else Money.roundMulDiv(landedPurchase, Quantity.SCALE, factorMicros).coerceAtLeast(1L)

                    val salePriceBase = if (line.salePriceToman > 0L) {
                        if (factor == 1.0) line.salePriceToman
                        else Money.roundMulDiv(line.salePriceToman, Quantity.SCALE, factorMicros).coerceAtLeast(1L)
                    } else {
                        MoneyAdapter.toLong(product.price)
                    }
                    if (salePriceBase <= 0L) {
                        return@withTransaction PurchaseResult.Rejected(
                            "قیمت فروش «${product.name}» مشخص نیست؛ آن را در کالا ثبت کنید"
                        )
                    }
                    products += product
                    landedsInPurchaseUnit += landedPurchase
                    landedsInBaseUnit += landedBase
                    baseQtysMicros += baseQtyMicros
                    resolvedSalePricesInBase += salePriceBase
                }

                val itemsDomain = request.lines.mapIndexed { index, line ->
                    val lineQtyMicros = Quantity.toMicros(line.qty)
                    val lineTotal = Money.roundMulDiv(landedsInPurchaseUnit[index], lineQtyMicros, Quantity.SCALE)
                    PurchaseItem(
                        productId = line.productId,
                        productName = products[index].name,
                        quantity = line.qty,
                        unit = line.unit.ifBlank { products[index].unit },
                        conversionToBase = line.conversionToBase.takeIf { it > 0.0 } ?: 1.0,
                        unitCost = landedsInPurchaseUnit[index].toDouble(),
                        totalCost = lineTotal.toDouble()
                    )
                }
                val subtotal = itemsDomain.sumOf { it.totalCost.toLong() }
                val grandTotal = subtotal + request.shippingCost

                purchaseDao.insertPurchase(
                    Purchase(
                        id = purchaseId,
                        purchaseNumber = purchaseNumber,
                        orgId = request.orgId,
                        storeId = request.storeId,
                        warehouseId = request.warehouseId,
                        supplierId = request.supplierId,
                        supplierName = request.supplierName.ifBlank { "فروشنده بی‌نام" },
                        items = itemsDomain,
                        totalAmount = grandTotal.toDouble(),
                        status = "RECEIVED",
                        paymentStatus = "UNPAID",
                        createdAt = request.occurredAt
                    ).toEntity(false)
                )

                val layerIds = mutableListOf<String>()
                request.lines.forEachIndexed { index, line ->
                    val product = products[index]
                    val layerId = UUID.randomUUID().toString()
                    layerIds += layerId
                    val baseQtyMicros = baseQtysMicros[index]
                    val purchaseQtyMicros = Quantity.toMicros(line.qty)

                    layerDao.insertLayers(
                        listOf(
                            StockLayerEntity(
                                id = layerId,
                                productId = line.productId,
                                warehouseId = request.warehouseId,
                                receivedAt = request.occurredAt,
                                createdAt = now,
                                qtyIn = baseQtyMicros,
                                qtyRemaining = baseQtyMicros,
                                unitCost = landedsInBaseUnit[index],
                                listSalePrice = resolvedSalePricesInBase[index],
                                sourceType = "PURCHASE",
                                sourceId = purchaseId,
                                note = "خرید $purchaseNumber"
                            )
                        )
                    )

                    layerDao.insertMoves(
                        listOf(
                            StockMoveEntity(
                                id = UUID.randomUUID().toString(),
                                layerId = layerId,
                                productId = line.productId,
                                type = "IN",
                                qty = baseQtyMicros,
                                unitCost = landedsInBaseUnit[index],
                                unitSalePrice = resolvedSalePricesInBase[index],
                                refType = "PURCHASE",
                                refId = purchaseId,
                                occurredAt = request.occurredAt,
                                createdAt = now,
                                reason = request.note
                            )
                        )
                    )

                    val grossPurchase = Money.roundMulDiv(purchaseQtyMicros, line.unitCostToman, Quantity.SCALE)
                    val lineTotal = Money.roundMulDiv(landedsInPurchaseUnit[index], purchaseQtyMicros, Quantity.SCALE)

                    purchaseItemDao.insertItems(
                        listOf(
                            PurchaseItemEntity(
                                id = UUID.randomUUID().toString(),
                                purchaseId = purchaseId,
                                lineNo = index + 1,
                                productId = line.productId,
                                qty = baseQtyMicros,
                                unit = line.unit.ifBlank { product.unit },
                                purchaseQty = purchaseQtyMicros,
                                unitCost = line.unitCostToman,
                                discountMode = if (line.discountAmount > 0) "AMOUNT" else "NONE",
                                discountValue = line.discountAmount,
                                discountAmount = line.discountAmount,
                                taxRateBp = line.taxRateBp,
                                taxAmount = Money.percentOf(
                                    grossPurchase - line.discountAmount,
                                    line.taxRateBp
                                ),
                                shippingShare = shippingShares[index],
                                landedUnitCost = landedsInBaseUnit[index],
                                suggestedSalePrice = resolvedSalePricesInBase[index],
                                appliedSalePrice = resolvedSalePricesInBase[index],
                                lineTotal = lineTotal,
                                updateProductPrice = line.updateProductPrice,
                                createdLayerId = layerId
                            )
                        )
                    )

                    val remainingMicros = layerDao.openLayers(line.productId)
                        .filter { it.warehouseId == request.warehouseId || request.warehouseId.isBlank() }
                        .sumOf { it.qtyRemaining }
                    val stock = product.stockQuantityByWarehouse.toMutableMap()
                    stock[request.warehouseId] = Quantity.fromMicros(remainingMicros)

                    var updated = product.copy(stockQuantityByWarehouse = stock, isSynced = false)
                    if (line.updateProductPrice) {
                        updated = updated.copy(
                            costPrice = MoneyAdapter.toDouble(landedsInBaseUnit[index]),
                            price = MoneyAdapter.toDouble(resolvedSalePricesInBase[index])
                        )
                        layerDao.insertPriceChanges(
                            listOf(
                                PriceChangeEntity(
                                    id = UUID.randomUUID().toString(),
                                    productId = line.productId,
                                    layerId = layerId,
                                    occurredAt = now,
                                    scope = "PRODUCT",
                                    oldCost = MoneyAdapter.toLong(product.costPrice),
                                    newCost = landedsInBaseUnit[index],
                                    oldSale = MoneyAdapter.toLong(product.price),
                                    newSale = resolvedSalePricesInBase[index],
                                    reason = "فاکتور خرید $purchaseNumber",
                                    refType = "PURCHASE",
                                    refId = purchaseId
                                )
                            )
                        )
                    }
                    productDao.insertProduct(updated)

                    if (request.raiseExistingSalePrice == true) {
                        layerDao.relabelOpenLayers(line.productId, resolvedSalePricesInBase[index])
                    }
                }

                ledgerDao.insertLedgerEntry(
                    LedgerEntry(
                        orgId = request.orgId,
                        storeId = request.storeId,
                        entryNumber = "PUR-${now.toString().takeLast(6)}",
                        type = LedgerType.DEBIT,
                        category = LedgerCategory.PURCHASE,
                        amount = grandTotal.toDouble(),
                        description = "فاکتور خرید کالا $purchaseNumber با ${request.lines.size} قلم",
                        referenceId = purchaseId
                    ).toEntity()
                )

                PurchaseResult.Success(
                    purchaseId = purchaseId,
                    purchaseNumber = purchaseNumber,
                    total = grandTotal,
                    layerIds = layerIds
                )
            }
        } catch (error: Exception) {
            PurchaseResult.Rejected("ثبت فاکتور خرید انجام نشد: ${error.localizedMessage ?: "خطای نامشخص"}")
        }
    }
}
