package com.braveboy.resto.data.service

import androidx.room.withTransaction
import com.braveboy.resto.data.local.db.AppDatabase
import com.braveboy.resto.data.local.db.dao.LedgerDao
import com.braveboy.resto.data.local.db.dao.ProductDao
import com.braveboy.resto.data.local.db.dao.StockLayerDao
import com.braveboy.resto.data.local.db.entity.PriceChangeEntity
import com.braveboy.resto.data.local.db.entity.StockLayerEntity
import com.braveboy.resto.data.local.db.entity.StockMoveEntity
import com.braveboy.resto.data.local.db.entity.toEntity
import com.braveboy.resto.data.model.LedgerCategory
import com.braveboy.resto.data.model.LedgerEntry
import com.braveboy.resto.data.model.LedgerType
import com.braveboy.resto.domain.inventory.InsufficientStockException
import com.braveboy.resto.domain.inventory.Layer
import com.braveboy.resto.domain.inventory.LayerAllocator
import com.braveboy.resto.domain.inventory.StockInCommand
import com.braveboy.resto.domain.inventory.StockInValidator
import com.braveboy.resto.domain.money.Money
import com.braveboy.resto.domain.money.MoneyAdapter
import com.braveboy.resto.domain.quantity.Quantity
import com.braveboy.resto.util.PersianFormatter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

data class StockInRequest(
    val orgId: String,
    val storeId: String,
    val productId: String,
    val warehouseId: String,
    val qty: Double,
    val unit: String = "",
    val conversionToBase: Double = 1.0,
    val unitCostToman: Long,
    val salePriceToman: Long,
    /** قیمت فروش کالا هم به این مقدار به‌روز شود؟ */
    val updateProductSalePrice: Boolean = true,
    val purchaseId: String? = null,
    val note: String? = null,
    val receivedAt: Long = System.currentTimeMillis()
) {
    constructor(
        orgId: String,
        storeId: String,
        productId: String,
        warehouseId: String,
        qty: Int,
        unitCostToman: Long,
        salePriceToman: Long,
        updateProductSalePrice: Boolean = true,
        purchaseId: String? = null,
        note: String? = null,
        receivedAt: Long = System.currentTimeMillis()
    ) : this(
        orgId = orgId,
        storeId = storeId,
        productId = productId,
        warehouseId = warehouseId,
        qty = qty.toDouble(),
        unit = "",
        conversionToBase = 1.0,
        unitCostToman = unitCostToman,
        salePriceToman = salePriceToman,
        updateProductSalePrice = updateProductSalePrice,
        purchaseId = purchaseId,
        note = note,
        receivedAt = receivedAt
    )
}

sealed interface StockDownResult {
    data class Success(val qty: Double, val lossValue: Long) : StockDownResult
    data class Rejected(val message: String) : StockDownResult
}

sealed interface StockInResult {
    data class Success(
        val layerId: String,
        /** موجودی همین انبار پیش از این ورود؛ برای پرسش «قیمت موجودی قبلی». */
        val previousQty: Double,
        val qty: Double,
        val salePriceToman: Long
    ) : StockInResult

    data class Rejected(val message: String) : StockInResult
    data class Failed(val message: String) : StockInResult
}

/**
 * ورود کالا به موجودی — تنها مسیری که لایه می‌سازد.
 *
 * اگر ورود در واحدی غیر از واحد پایه باشد (مثلاً خرید به کیلوگرم برای کالای گرمی)،
 * مقدار و قیمت به واحد پایه تبدیل می‌شوند تا یک استخر واحد انبار حفظ شود.
 */
class StockInService(
    private val database: AppDatabase,
    private val productDao: ProductDao,
    private val layerDao: StockLayerDao,
    private val ledgerDao: LedgerDao
) {

    suspend fun stockIn(request: StockInRequest): StockInResult {
        try {
            StockInValidator.validate(
                StockInCommand(
                    productId = request.productId,
                    warehouseId = request.warehouseId,
                    qty = request.qty,
                    unitCostToman = request.unitCostToman,
                    salePriceToman = request.salePriceToman
                )
            )
        } catch (error: IllegalArgumentException) {
            return StockInResult.Rejected(error.message ?: "اطلاعات ورود کالا کامل نیست")
        }

        return try {
            database.withTransaction {
                val product = productDao.getProductByIdDirect(request.productId)
                    ?: return@withTransaction StockInResult.Failed("کالای انتخاب‌شده پیدا نشد")

                val factor = request.conversionToBase.takeIf { it > 0.0 } ?: 1.0
                val baseQty = Quantity.multiply(request.qty, factor)
                val baseQtyMicros = Quantity.toMicros(baseQty)
                val factorMicros = Quantity.toMicros(factor)

                val baseUnitCost = if (factor == 1.0) {
                    request.unitCostToman
                } else {
                    Money.roundMulDiv(request.unitCostToman, Quantity.SCALE, factorMicros).coerceAtLeast(1L)
                }
                val baseSalePrice = if (factor == 1.0) {
                    request.salePriceToman
                } else {
                    Money.roundMulDiv(request.salePriceToman, Quantity.SCALE, factorMicros).coerceAtLeast(1L)
                }

                val previousQty = product.stockQuantityByWarehouse[request.warehouseId] ?: 0.0
                val now = System.currentTimeMillis()
                val layerId = UUID.randomUUID().toString()
                val oldSalePrice = MoneyAdapter.toLong(product.price)

                layerDao.insertLayers(
                    listOf(
                        StockLayerEntity(
                            id = layerId,
                            productId = request.productId,
                            warehouseId = request.warehouseId,
                            receivedAt = request.receivedAt,
                            createdAt = now,
                            qtyIn = baseQtyMicros,
                            qtyRemaining = baseQtyMicros,
                            unitCost = baseUnitCost,
                            listSalePrice = baseSalePrice,
                            sourceType = if (request.purchaseId != null) "PURCHASE" else "ADJUST_UP",
                            sourceId = request.purchaseId,
                            note = request.note
                        )
                    )
                )

                layerDao.insertMoves(
                    listOf(
                        StockMoveEntity(
                            id = UUID.randomUUID().toString(),
                            layerId = layerId,
                            productId = request.productId,
                            type = "IN",
                            qty = baseQtyMicros,
                            unitCost = baseUnitCost,
                            unitSalePrice = baseSalePrice,
                            refType = if (request.purchaseId != null) "PURCHASE" else "ADJUST",
                            refId = request.purchaseId,
                            occurredAt = request.receivedAt,
                            createdAt = now,
                            reason = request.note
                        )
                    )
                )

                val stock = product.stockQuantityByWarehouse.toMutableMap()
                stock[request.warehouseId] = Quantity.add(previousQty, baseQty)

                var updated = product.copy(
                    stockQuantityByWarehouse = stock,
                    costPrice = baseUnitCost.toDouble(),
                    isSynced = false
                )
                if (request.updateProductSalePrice) {
                    updated = updated.copy(price = baseSalePrice.toDouble())
                }
                productDao.insertProduct(updated)

                layerDao.insertPriceChanges(
                    listOf(
                        PriceChangeEntity(
                            id = UUID.randomUUID().toString(),
                            productId = request.productId,
                            layerId = layerId,
                            occurredAt = now,
                            scope = "PRODUCT",
                            oldCost = MoneyAdapter.toLong(product.costPrice),
                            newCost = baseUnitCost,
                            oldSale = oldSalePrice,
                            newSale = baseSalePrice,
                            reason = "ورود کالا",
                            refType = "STOCK_IN",
                            refId = layerId
                        )
                    )
                )

                val totalAmount = Money.roundMulDiv(request.unitCostToman, Quantity.toMicros(request.qty), Quantity.SCALE)
                val displayUnit = request.unit.ifBlank { product.unit }
                ledgerDao.insertLedgerEntry(
                    LedgerEntry(
                        orgId = request.orgId,
                        storeId = request.storeId,
                        entryNumber = "SIN-${now.toString().takeLast(6)}",
                        type = LedgerType.CREDIT,
                        category = LedgerCategory.PURCHASE,
                        amount = totalAmount.toDouble(),
                        description = "افزایش موجودی ${PersianFormatter.formatQuantity(request.qty)} $displayUnit از ${product.name}",
                        referenceId = request.productId
                    ).toEntity()
                )

                StockInResult.Success(
                    layerId = layerId,
                    previousQty = previousQty,
                    qty = baseQty,
                    salePriceToman = baseSalePrice
                )
            }
        } catch (error: Exception) {
            StockInResult.Failed("ثبت کالا انجام نشد: ${error.localizedMessage ?: "خطای نامشخص"}")
        }
    }

    /** لایه‌های بازِ همهٔ کالاها، گروه‌بندی‌شده بر اساس کالا — برای نمایش تفکیک قیمت روی کارت. */
    fun openLayersByProduct(): Flow<Map<String, List<StockLayerEntity>>> =
        layerDao.allOpenLayers().map { layers -> layers.groupBy { it.productId } }

    /**
     * کسر موجودی (ضایعات/کسری/مصرف داخلی) — فقط از لایه‌ها با FIFO بر حسب واحد پایه.
     */
    suspend fun adjustDown(
        orgId: String,
        storeId: String,
        productId: String,
        warehouseId: String,
        qty: Double,
        reason: String,
        unit: String = "",
        conversionToBase: Double = 1.0,
        occurredAt: Long = System.currentTimeMillis()
    ): StockDownResult {
        if (Quantity.toMicros(qty) <= 0L) return StockDownResult.Rejected("مقدار کسر باید بیشتر از صفر باشد")
        return try {
            database.withTransaction {
                val product = productDao.getProductByIdDirect(productId)
                    ?: return@withTransaction StockDownResult.Rejected("کالا پیدا نشد")

                val factor = conversionToBase.takeIf { it > 0.0 } ?: 1.0
                val baseQty = Quantity.multiply(qty, factor)

                val open = layerDao.openLayers(productId)
                    .filter { it.warehouseId == warehouseId || warehouseId.isBlank() }

                val allocations = try {
                    LayerAllocator.allocate(
                        layers = open.map {
                            Layer(
                                id = it.id,
                                receivedAt = it.receivedAt,
                                remaining = Quantity.fromMicros(it.qtyRemaining),
                                unitCost = it.unitCost,
                                salePrice = it.listSalePrice
                            )
                        },
                        qty = baseQty,
                        productId = productId
                    )
                } catch (error: InsufficientStockException) {
                    val availInUnit = Quantity.divide(error.available, factor)
                    val displayUnit = unit.ifBlank { product.unit }
                    return@withTransaction StockDownResult.Rejected(
                        "موجودی «${product.name}» کافی نیست: ${PersianFormatter.formatQuantity(availInUnit)} $displayUnit در انبار است"
                    )
                }

                val now = System.currentTimeMillis()
                var lossValue = 0L
                allocations.forEach { allocation ->
                    val allocMicros = Quantity.toMicros(allocation.qty)
                    val consumed = layerDao.consume(allocation.layerId, allocMicros)
                    check(consumed == 1) { "کسر هم‌زمان موجودی" }
                    lossValue += Money.roundMulDiv(allocMicros, allocation.unitCost, Quantity.SCALE)
                    layerDao.insertMoves(
                        listOf(
                            StockMoveEntity(
                                id = UUID.randomUUID().toString(),
                                layerId = allocation.layerId,
                                productId = productId,
                                type = "OUT",
                                qty = allocMicros,
                                unitCost = allocation.unitCost,
                                unitSalePrice = null,
                                refType = "ADJUST",
                                refId = null,
                                occurredAt = occurredAt,
                                createdAt = now,
                                reason = reason
                            )
                        )
                    )
                }

                val remainingMicros = layerDao.openLayers(productId)
                    .filter { it.warehouseId == warehouseId || warehouseId.isBlank() }
                    .sumOf { it.qtyRemaining }
                val stock = product.stockQuantityByWarehouse.toMutableMap()
                stock[warehouseId] = Quantity.fromMicros(remainingMicros)
                productDao.insertProduct(product.copy(stockQuantityByWarehouse = stock, isSynced = false))

                val displayUnit = unit.ifBlank { product.unit }
                ledgerDao.insertLedgerEntry(
                    LedgerEntry(
                        orgId = orgId,
                        storeId = storeId,
                        entryNumber = "ADJ-${now.toString().takeLast(6)}",
                        type = LedgerType.DEBIT,
                        category = LedgerCategory.INVENTORY_ADJUSTMENT,
                        amount = lossValue.toDouble(),
                        description = "کسر ${PersianFormatter.formatQuantity(qty)} $displayUnit از ${product.name}: $reason",
                        referenceId = productId
                    ).toEntity()
                )

                StockDownResult.Success(qty = baseQty, lossValue = lossValue)
            }
        } catch (error: Exception) {
            StockDownResult.Rejected("کسر موجودی انجام نشد: ${error.localizedMessage ?: "خطای نامشخص"}")
        }
    }

    /** «قیمت فروش موجودی قبلی هم بالا برود؟» → همهٔ لایه‌های باز این کالا. */
    suspend fun applySalePriceToOpenLayers(productId: String, price: Long): Int {
        if (price <= 0L) return 0
        return database.withTransaction {
            val affected = layerDao.relabelOpenLayers(productId, price)
            if (affected > 0) {
                val product = productDao.getProductByIdDirect(productId)
                if (product != null) {
                    layerDao.insertPriceChanges(
                        listOf(
                            PriceChangeEntity(
                                id = UUID.randomUUID().toString(),
                                productId = productId,
                                occurredAt = System.currentTimeMillis(),
                                scope = "LAYER_BULK",
                                oldSale = MoneyAdapter.toLong(product.price),
                                newSale = price,
                                reason = "قیمت موجودی قبلی به‌روز شد",
                                refType = "STOCK_IN"
                            )
                        )
                    )
                }
            }
            affected
        }
    }
}
