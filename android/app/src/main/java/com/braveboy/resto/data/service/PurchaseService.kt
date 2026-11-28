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
import com.braveboy.resto.domain.inventory.LayerAllocator
import com.braveboy.resto.domain.invoice.PurchaseCosting
import com.braveboy.resto.domain.invoice.PurchaseLineInput
import com.braveboy.resto.domain.money.Money
import com.braveboy.resto.domain.money.MoneyAdapter
import java.util.UUID

/** یک ردیف فاکتور خرید. */
data class PurchaseLineRequest(
    val productId: String,
    val qty: Int,
    val unitCostToman: Long,
    /** ۰ یعنی از قیمت فروش فعلی کالا استفاده شود. */
    val salePriceToman: Long = 0L,
    val discountAmount: Long = 0L,
    val taxRateBp: Int = 0,
    val updateProductPrice: Boolean = false
)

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
 * همه‌چیز در یک تراکنش: `purchases` + `purchase_items` + لایهٔ هر ردیف با بهای واقعی
 * (کرایه توزیع‌شده) + حرکت IN + دفتر کل. اگر یک ردیف نامعتبر باشد هیچ چیزی نوشته نمی‌شود.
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
        request.lines.firstOrNull { it.qty <= 0 }?.let {
            return PurchaseResult.Rejected("تعداد هر ردیف باید بیشتر از صفر باشد")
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

                val landeds = mutableListOf<Long>()
                val resolvedSalePrices = mutableListOf<Long>()
                val products = mutableListOf<ProductEntity>()
                request.lines.forEachIndexed { index, line ->
                    val product = productDao.getProductByIdDirect(line.productId)
                        ?: return@withTransaction PurchaseResult.Rejected(
                            "کالای فاکتور پیدا نشد: ${line.productId}"
                        )
                    val salePrice = if (line.salePriceToman > 0L) line.salePriceToman
                    else MoneyAdapter.toLong(product.price)
                    if (salePrice <= 0L) {
                        return@withTransaction PurchaseResult.Rejected(
                            "قیمت فروش «${product.name}» مشخص نیست؛ آن را در کالا ثبت کنید"
                        )
                    }
                    products += product
                    resolvedSalePrices += salePrice
                    landeds += PurchaseCosting.landedUnitCost(inputs[index], shippingShares[index])
                }

                val itemsDomain = request.lines.mapIndexed { index, line ->
                    PurchaseItem(
                        productId = line.productId,
                        productName = products[index].name,
                        quantity = line.qty,
                        unitCost = landeds[index].toDouble(),
                        totalCost = (landeds[index] * line.qty).toDouble()
                    )
                }
                val subtotal = landeds.mapIndexed { i, landed -> landed * request.lines[i].qty }.sum()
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

                    layerDao.insertLayers(
                        listOf(
                            StockLayerEntity(
                                id = layerId,
                                productId = line.productId,
                                warehouseId = request.warehouseId,
                                receivedAt = request.occurredAt,
                                createdAt = now,
                                qtyIn = line.qty,
                                qtyRemaining = line.qty,
                                unitCost = landeds[index],
                                listSalePrice = resolvedSalePrices[index],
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
                                qty = line.qty,
                                unitCost = landeds[index],
                                unitSalePrice = resolvedSalePrices[index],
                                refType = "PURCHASE",
                                refId = purchaseId,
                                occurredAt = request.occurredAt,
                                createdAt = now,
                                reason = request.note
                            )
                        )
                    )

                    purchaseItemDao.insertItems(
                        listOf(
                            PurchaseItemEntity(
                                id = UUID.randomUUID().toString(),
                                purchaseId = purchaseId,
                                lineNo = index + 1,
                                productId = line.productId,
                                qty = line.qty,
                                unitCost = line.unitCostToman,
                                discountMode = if (line.discountAmount > 0) "AMOUNT" else "NONE",
                                discountValue = line.discountAmount,
                                discountAmount = line.discountAmount,
                                taxRateBp = line.taxRateBp,
                                taxAmount = Money.percentOf(
                                    line.qty.toLong() * line.unitCostToman - line.discountAmount,
                                    line.taxRateBp
                                ),
                                shippingShare = shippingShares[index],
                                landedUnitCost = landeds[index],
                                suggestedSalePrice = resolvedSalePrices[index],
                                appliedSalePrice = resolvedSalePrices[index],
                                lineTotal = landeds[index] * line.qty,
                                updateProductPrice = line.updateProductPrice,
                                createdLayerId = layerId
                            )
                        )
                    )

                    // موجودی آینه‌ای از لایه‌ها (نه جمع کورکورانه)
                    val remaining = layerDao.openLayers(line.productId)
                        .filter { it.warehouseId == request.warehouseId || request.warehouseId.isBlank() }
                        .sumOf { it.qtyRemaining }
                    val stock = product.stockQuantityByWarehouse.toMutableMap()
                    stock[request.warehouseId] = remaining

                    var updated = product.copy(stockQuantityByWarehouse = stock, isSynced = false)
                    if (line.updateProductPrice) {
                        updated = updated.copy(
                            costPrice = MoneyAdapter.toDouble(landeds[index]),
                            price = MoneyAdapter.toDouble(resolvedSalePrices[index])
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
                                    newCost = landeds[index],
                                    oldSale = MoneyAdapter.toLong(product.price),
                                    newSale = resolvedSalePrices[index],
                                    reason = "فاکتور خرید $purchaseNumber",
                                    refType = "PURCHASE",
                                    refId = purchaseId
                                )
                            )
                        )
                    }
                    productDao.insertProduct(updated)

                    if (request.raiseExistingSalePrice == true) {
                        layerDao.relabelOpenLayers(line.productId, resolvedSalePrices[index])
                    }
                }

                ledgerDao.insertLedgerEntry(
                    LedgerEntry(
                        orgId = request.orgId,
                        storeId = request.storeId,
                        entryNumber = "PUR-${now.toString().takeLast(6)}",
                        type = LedgerType.DEBIT,
                        category = LedgerCategory.INVENTORY_ADJUSTMENT,
                        amount = grandTotal.toDouble(),
                        description = "فاکتور خرید $purchaseNumber با ${request.lines.size} قلم",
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
