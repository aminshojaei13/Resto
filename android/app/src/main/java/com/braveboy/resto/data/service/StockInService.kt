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
import com.braveboy.resto.domain.inventory.StockInCommand
import com.braveboy.resto.domain.inventory.StockInValidator
import com.braveboy.resto.domain.money.MoneyAdapter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

data class StockInRequest(
    val orgId: String,
    val storeId: String,
    val productId: String,
    val warehouseId: String,
    val qty: Int,
    val unitCostToman: Long,
    val salePriceToman: Long,
    /** قیمت فروش کالا هم به این مقدار به‌روز شود؟ */
    val updateProductSalePrice: Boolean = true,
    val purchaseId: String? = null,
    val note: String? = null,
    val receivedAt: Long = System.currentTimeMillis()
)

sealed interface StockInResult {
    data class Success(
        val layerId: String,
        /** موجودی همین انبار پیش از این ورود؛ برای پرسش «قیمت موجودی قبلی». */
        val previousQty: Int,
        val qty: Int,
        val salePriceToman: Long
    ) : StockInResult

    data class Rejected(val message: String) : StockInResult
    data class Failed(val message: String) : StockInResult
}

/**
 * ورود کالا به موجودی — تنها مسیری که لایه می‌سازد.
 *
 * قاعده‌ها: بدون بهای خرید و بدون قیمت فروش ثبت نمی‌شود (StockInValidator)؛ موجودی لایه‌ای،
 * فیلد قدیمی `products.stockQuantityByWarehouse` و دفتر کل در یک تراکنش به‌روز می‌شوند.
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

                val previousQty = product.stockQuantityByWarehouse[request.warehouseId] ?: 0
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
                            qtyIn = request.qty,
                            qtyRemaining = request.qty,
                            unitCost = request.unitCostToman,
                            listSalePrice = request.salePriceToman,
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
                            qty = request.qty,
                            unitCost = request.unitCostToman,
                            unitSalePrice = request.salePriceToman,
                            refType = if (request.purchaseId != null) "PURCHASE" else "ADJUST",
                            refId = request.purchaseId,
                            occurredAt = request.receivedAt,
                            createdAt = now,
                            reason = request.note
                        )
                    )
                )

                val stock = product.stockQuantityByWarehouse.toMutableMap()
                stock[request.warehouseId] = previousQty + request.qty

                var updated = product.copy(
                    stockQuantityByWarehouse = stock,
                    costPrice = request.unitCostToman.toDouble(),
                    isSynced = false
                )
                if (request.updateProductSalePrice) {
                    updated = updated.copy(price = request.salePriceToman.toDouble())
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
                            newCost = request.unitCostToman,
                            oldSale = oldSalePrice,
                            newSale = request.salePriceToman,
                            reason = "ورود کالا",
                            refType = "STOCK_IN",
                            refId = layerId
                        )
                    )
                )

                ledgerDao.insertLedgerEntry(
                    LedgerEntry(
                        orgId = request.orgId,
                        storeId = request.storeId,
                        entryNumber = "SIN-${now.toString().takeLast(6)}",
                        type = LedgerType.CREDIT,
                        category = LedgerCategory.INVENTORY_ADJUSTMENT,
                        amount = request.unitCostToman.toDouble() * request.qty,
                        description = "ورود ${request.qty} ${product.unit} از ${product.name}",
                        referenceId = request.productId
                    ).toEntity()
                )

                StockInResult.Success(
                    layerId = layerId,
                    previousQty = previousQty,
                    qty = request.qty,
                    salePriceToman = request.salePriceToman
                )
            }
        } catch (error: Exception) {
            StockInResult.Failed("ثبت کالا انجام نشد: ${error.localizedMessage ?: "خطای نامشخص"}")
        }
    }

    /** لایه‌های بازِ همهٔ کالاها، گروه‌بندی‌شده بر اساس کالا — برای نمایش تفکیک قیمت روی کارت. */
    fun openLayersByProduct(): Flow<Map<String, List<StockLayerEntity>>> =
        layerDao.allOpenLayers().map { layers -> layers.groupBy { it.productId } }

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
