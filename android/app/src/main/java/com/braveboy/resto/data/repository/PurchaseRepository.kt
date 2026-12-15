package com.braveboy.resto.data.repository

import androidx.room.withTransaction
import com.braveboy.resto.data.local.db.AppDatabase
import com.braveboy.resto.data.local.db.dao.ProductDao
import com.braveboy.resto.data.local.db.dao.PurchaseDao
import com.braveboy.resto.data.local.db.entity.ProductEntity
import com.braveboy.resto.data.local.db.entity.StockLayerEntity
import com.braveboy.resto.data.local.db.entity.StockMoveEntity
import com.braveboy.resto.data.local.db.entity.toEntity
import com.braveboy.resto.data.model.Purchase
import com.braveboy.resto.data.model.PurchaseItem
import com.braveboy.resto.domain.money.Money
import com.braveboy.resto.domain.money.MoneyAdapter
import com.braveboy.resto.domain.quantity.Quantity
import com.braveboy.resto.data.remote.RestoApiService
import com.braveboy.resto.data.remote.NetworkModule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID
import kotlin.time.Duration.Companion.milliseconds

interface PurchaseRepository {
    fun getPurchases(orgId: String): Flow<List<Purchase>>
    fun getPurchaseById(id: String): Flow<Purchase?>
    suspend fun createPurchase(
        orgId: String,
        storeId: String,
        warehouseId: String,
        supplierId: String,
        supplierName: String,
        items: List<PurchaseItem>
    )
    suspend fun createPurchaseWithDetails(
        orgId: String,
        storeId: String,
        warehouseId: String,
        supplierId: String,
        supplierName: String,
        items: List<PurchaseItem>,
        occurredAt: Long = System.currentTimeMillis(),
        expectedDeliveryDate: Long? = null,
        paymentDueDate: Long? = null,
        paidAmount: Double = 0.0,
        paymentStatus: String = "UNPAID",
        notes: String = ""
    ): Purchase {
        createPurchase(orgId, storeId, warehouseId, supplierId, supplierName, items)
        return Purchase(
            purchaseNumber = "PO-${occurredAt.toString().takeLast(6)}",
            orgId = orgId,
            storeId = storeId,
            warehouseId = warehouseId,
            supplierId = supplierId,
            supplierName = supplierName,
            items = items,
            totalAmount = items.sumOf { it.totalCost },
            paidAmount = paidAmount,
            paymentStatus = paymentStatus,
            expectedDeliveryDate = expectedDeliveryDate,
            paymentDueDate = paymentDueDate,
            notes = notes,
            createdAt = occurredAt
        )
    }
    suspend fun receivePurchase(purchase: Purchase): PurchaseReceiveResult
    suspend fun rejectPurchase(purchaseId: String): PurchaseMutationResult
    suspend fun deletePurchase(purchaseId: String): PurchaseMutationResult
    suspend fun payPurchase(purchaseId: String, amount: Double, method: String)
    suspend fun refreshPurchases(orgId: String)
}

sealed interface PurchaseReceiveResult {
    data class Success(val itemsCount: Int, val warehouseId: String) : PurchaseReceiveResult
    data object AlreadyReceived : PurchaseReceiveResult
    data class Failed(val message: String) : PurchaseReceiveResult
}

sealed interface PurchaseMutationResult {
    data object Success : PurchaseMutationResult
    data object AlreadyReceived : PurchaseMutationResult
    data class Failed(val message: String) : PurchaseMutationResult
}

class PurchaseRepositoryImpl(
    private val purchaseDao: PurchaseDao,
    private val productDao: ProductDao,
    private val database: AppDatabase,
    private val apiService: RestoApiService = NetworkModule.apiService
) : PurchaseRepository {

    override suspend fun refreshPurchases(orgId: String) {
        if (orgId.isBlank()) return
        try {
            val response = withTimeoutOrNull(2500L.milliseconds) { apiService.getPurchases(orgId = orgId) }
            if (response != null && response.isSuccessful && response.body() != null) {
                val dtos = response.body()!!
                val localById = purchaseDao.getAllPurchasesIncludingDeletedDirect().associateBy { it.id }
                val purchases = dtos.mapNotNull { dto ->
                    val existing = localById[dto.id]
                    if (existing?.isDeleted == true) {
                        return@mapNotNull null
                    }
                    val resolvedStatus = if (existing != null && !existing.isSynced &&
                        (existing.status.equals("REJECTED", ignoreCase = true) ||
                            existing.status.equals("CANCELLED", ignoreCase = true))
                    ) {
                        existing.status
                    } else {
                        dto.status
                    }
                    Purchase(
                        id = dto.id,
                        purchaseNumber = dto.purchaseNumber,
                        orgId = dto.organizationId,
                        storeId = dto.storeId,
                        warehouseId = dto.warehouseId,
                        supplierId = dto.supplierId,
                        supplierName = existing?.supplierName.orEmpty(),
                        items = existing?.items ?: emptyList(),
                        totalAmount = dto.totalAmount,
                        status = resolvedStatus,
                        paymentStatus = dto.paymentStatus
                    )
                }
                purchaseDao.insertPurchases(purchases.map { it.toEntity() })
            }
        } catch (_: Exception) {
            // Keep local cache if offline
        }
    }

    override fun getPurchases(orgId: String): Flow<List<Purchase>> {
        return purchaseDao.getPurchasesByOrg(orgId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getPurchaseById(id: String): Flow<Purchase?> {
        return purchaseDao.getPurchaseById(id).map { it?.toDomain() }
    }

    override suspend fun createPurchase(
        orgId: String,
        storeId: String,
        warehouseId: String,
        supplierId: String,
        supplierName: String,
        items: List<PurchaseItem>
    ) {
        createPurchaseWithDetails(
            orgId = orgId,
            storeId = storeId,
            warehouseId = warehouseId,
            supplierId = supplierId,
            supplierName = supplierName,
            items = items
        )
    }

    override suspend fun createPurchaseWithDetails(
        orgId: String,
        storeId: String,
        warehouseId: String,
        supplierId: String,
        supplierName: String,
        items: List<PurchaseItem>,
        occurredAt: Long,
        expectedDeliveryDate: Long?,
        paymentDueDate: Long?,
        paidAmount: Double,
        paymentStatus: String,
        notes: String
    ): Purchase {
        val totalAmount = items.sumOf { it.totalCost }
        val purchaseNumber = "PO-${System.currentTimeMillis().toString().takeLast(6)}"
        val finalSupplierName = supplierName.ifBlank { "فروشنده بی‌نام" }
        val purchase = Purchase(
            id = UUID.randomUUID().toString(),
            purchaseNumber = purchaseNumber,
            orgId = orgId,
            storeId = storeId,
            warehouseId = warehouseId,
            supplierId = supplierId,
            supplierName = finalSupplierName,
            items = items,
            totalAmount = totalAmount,
            paidAmount = paidAmount,
            status = "ORDERED",
            paymentStatus = paymentStatus,
            expectedDeliveryDate = expectedDeliveryDate,
            paymentDueDate = paymentDueDate,
            notes = notes,
            createdAt = occurredAt
        )

        // Save locally first for instant UI response
        purchaseDao.insertPurchase(purchase.toEntity(isSynced = false))

        try {
            val payload = mutableMapOf(
                "store_id" to storeId,
                "warehouse_id" to warehouseId,
                "items" to items.map {
                    mapOf(
                        "product_id" to it.productId,
                        "quantity" to it.quantity,
                        "unit_cost" to it.unitCost
                    )
                }
            )
            if (supplierId.isNotBlank()) {
                payload["supplier_id"] = supplierId
            }
            val response = withTimeoutOrNull(2000L.milliseconds) {
                apiService.createPurchase(payload = payload)
            }
            if (response != null && response.isSuccessful) {
                purchaseDao.markPurchaseSynced(purchase.id)
            }
        } catch (_: Exception) {
            // SyncManager will handle background push
        }
        return purchase
    }

    /**
     * تحویل کالا در یک تراکنش: هر قلم به موجودی همان انبار اضافه می‌شود و فقط اگر همهٔ قلم‌ها
     * سالم به‌روزرسانی شدند وضعیت فاکتور RECEIVED می‌شود. اگر یکی ازاقلام مشکل داشته باشد
     * هیچ تغییری ثبت نمی‌شود و پیام دقیق برمی‌گردد.
     */
    override suspend fun receivePurchase(purchase: Purchase): PurchaseReceiveResult {
        val outcome = try {
            database.withTransaction {
                val stored = purchaseDao.getPurchaseByIdDirect(purchase.id)
                    ?: return@withTransaction PurchaseReceiveResult.Failed("فاکتور خرید در پایگاه داده پیدا نشد")

                if (stored.status.equals("RECEIVED", ignoreCase = true)) {
                    return@withTransaction PurchaseReceiveResult.AlreadyReceived
                }

                if (stored.status.equals("REJECTED", ignoreCase = true) ||
                    stored.status.equals("CANCELLED", ignoreCase = true)
                ) {
                    return@withTransaction PurchaseReceiveResult.Failed(
                        "این فاکتور تأمین رد شده است و امکان ورود به انبار ندارد"
                    )
                }

                val items = stored.items.ifEmpty { purchase.items }
                if (items.isEmpty()) {
                    return@withTransaction PurchaseReceiveResult.Failed(
                        "این فاکتور هیچ قلم کالایی ندارد؛ موجودی افزایش نکرد"
                    )
                }

                val invalidQty = items.firstOrNull { Quantity.toMicros(it.quantity) <= 0L }
                if (invalidQty != null) {
                    return@withTransaction PurchaseReceiveResult.Failed(
                        "تعداد «${invalidQty.productName.ifBlank { invalidQty.productId }}» نامعتبر است"
                    )
                }

                val targetWarehouseId = stored.warehouseId.ifBlank { purchase.warehouseId }
                val now = System.currentTimeMillis()

                val updatedProducts = mutableListOf<ProductEntity>()
                val newLayers = mutableListOf<StockLayerEntity>()
                val newMoves = mutableListOf<StockMoveEntity>()

                for (item in items) {
                    val product = productDao.getProductByIdDirect(item.productId)
                        ?: return@withTransaction PurchaseReceiveResult.Failed(
                            "کالای «${item.productName.ifBlank { item.productId }}» در انبار تعریف نشده است؛ موجودی افزایش نکرد"
                        )

                    val domainProd = product.toDomain()
                    val resolvedFactor = if (item.conversionToBase > 0.0 && item.conversionToBase != 1.0) {
                        item.conversionToBase
                    } else if (item.unit.isNotBlank()) {
                        domainProd.conversionForUnit(item.unit)
                    } else {
                        1.0
                    }
                    val factorMicros = Quantity.toMicros(resolvedFactor)
                    val baseQty = Quantity.multiply(item.quantity, resolvedFactor)
                    val baseQtyMicros = Quantity.toMicros(baseQty)

                    val unitCostPurchaseToman = MoneyAdapter.toLong(item.unitCost)
                    val baseUnitCostToman = if (resolvedFactor == 1.0) unitCostPurchaseToman
                    else Money.roundMulDiv(unitCostPurchaseToman, Quantity.SCALE, factorMicros).coerceAtLeast(1L)

                    val salePriceInput = if (item.newSalePrice != null && item.newSalePrice > 0.0) {
                        item.newSalePrice
                    } else {
                        0.0
                    }
                    val baseSalePriceToman = if (salePriceInput > 0.0) {
                        val rawSale = MoneyAdapter.toLong(salePriceInput)
                        if (resolvedFactor == 1.0) rawSale
                        else Money.roundMulDiv(rawSale, Quantity.SCALE, factorMicros).coerceAtLeast(1L)
                    } else {
                        MoneyAdapter.toLong(product.price)
                    }

                    val layerId = UUID.randomUUID().toString()
                    val layer = StockLayerEntity(
                        id = layerId,
                        productId = item.productId,
                        warehouseId = targetWarehouseId,
                        receivedAt = now,
                        createdAt = now,
                        qtyIn = baseQtyMicros,
                        qtyRemaining = baseQtyMicros,
                        unitCost = baseUnitCostToman,
                        listSalePrice = baseSalePriceToman,
                        sourceType = "PURCHASE",
                        sourceId = stored.id,
                        note = "فاکتور خرید ${stored.purchaseNumber} از ${stored.supplierName.ifBlank { "تأمین‌کننده" }}"
                    )
                    newLayers += layer

                    newMoves += StockMoveEntity(
                        id = UUID.randomUUID().toString(),
                        layerId = layerId,
                        productId = item.productId,
                        type = "IN",
                        qty = baseQtyMicros,
                        unitCost = baseUnitCostToman,
                        unitSalePrice = baseSalePriceToman,
                        refType = "PURCHASE",
                        refId = stored.id,
                        occurredAt = now,
                        createdAt = now,
                        reason = "فاکتور خرید ${stored.purchaseNumber}"
                    )

                    val stock = product.stockQuantityByWarehouse.toMutableMap()
                    stock[targetWarehouseId] = Quantity.add(stock[targetWarehouseId] ?: 0.0, baseQty)

                    val newCostPrice = if (baseUnitCostToman > 0L) baseUnitCostToman.toDouble() else product.costPrice
                    val newSalePrice = if (baseSalePriceToman > 0L && (item.updateSalePrice || product.price <= 0.0)) {
                        baseSalePriceToman.toDouble()
                    } else {
                        product.price
                    }

                    updatedProducts += product.copy(
                        costPrice = newCostPrice,
                        price = newSalePrice,
                        stockQuantityByWarehouse = stock,
                        isSynced = false
                    )
                }

                database.stockLayerDao().insertLayers(newLayers)
                database.stockLayerDao().insertMoves(newMoves)
                productDao.insertProducts(updatedProducts)

                purchaseDao.insertPurchase(
                    stored.copy(status = "RECEIVED", items = items, deliveredAt = now, isSynced = false)
                )

                val ledgerEntry = com.braveboy.resto.data.model.LedgerEntry(
                    orgId = stored.orgId,
                    storeId = stored.storeId,
                    entryNumber = "PUR-${System.currentTimeMillis().toString().takeLast(6)}",
                    type = com.braveboy.resto.data.model.LedgerType.DEBIT,
                    category = com.braveboy.resto.data.model.LedgerCategory.PURCHASE,
                    amount = stored.totalAmount,
                    description = "فاکتور خرید کالا ${stored.purchaseNumber} از ${stored.supplierName.ifBlank { "تامین‌کننده" }}",
                    referenceId = stored.id
                )
                database.ledgerDao().insertLedgerEntry(ledgerEntry.toEntity())

                PurchaseReceiveResult.Success(itemsCount = items.size, warehouseId = targetWarehouseId)
            }
        } catch (error: Exception) {
            PurchaseReceiveResult.Failed(
                "تحویل کالا ثبت نشد: ${error.localizedMessage ?: "خطای نامشخص"}"
            )
        }

        if (outcome is PurchaseReceiveResult.Success) {
            try {
                withTimeoutOrNull(2000L.milliseconds) { apiService.receivePurchase(purchase.id) }
            } catch (_: Exception) {
                // Offline fallback — SyncManager later pushes RECEIVED state
            }
        }
        return outcome
    }

    override suspend fun rejectPurchase(purchaseId: String): PurchaseMutationResult {
        return try {
            database.withTransaction {
                val stored = purchaseDao.getPurchaseByIdDirect(purchaseId)
                    ?: return@withTransaction PurchaseMutationResult.Failed("فاکتور تأمین در پایگاه داده پیدا نشد")

                if (stored.status.equals("RECEIVED", ignoreCase = true)) {
                    return@withTransaction PurchaseMutationResult.AlreadyReceived
                }

                if (stored.status.equals("REJECTED", ignoreCase = true) ||
                    stored.status.equals("CANCELLED", ignoreCase = true)
                ) {
                    return@withTransaction PurchaseMutationResult.Failed("این تأمین قبلاً رد شده است")
                }

                purchaseDao.insertPurchase(stored.copy(status = "REJECTED", isSynced = false))
                PurchaseMutationResult.Success
            }
        } catch (error: Exception) {
            PurchaseMutationResult.Failed(
                "رد تأمین انجام نشد: ${error.localizedMessage ?: "خطای نامشخص"}"
            )
        }
    }

    override suspend fun deletePurchase(purchaseId: String): PurchaseMutationResult {
        return try {
            database.withTransaction {
                val stored = purchaseDao.getPurchaseByIdDirect(purchaseId)
                    ?: return@withTransaction PurchaseMutationResult.Failed("فاکتور تأمین در پایگاه داده پیدا نشد")

                if (stored.status.equals("RECEIVED", ignoreCase = true)) {
                    return@withTransaction PurchaseMutationResult.AlreadyReceived
                }

                purchaseDao.softDeletePurchaseById(purchaseId)
                PurchaseMutationResult.Success
            }
        } catch (error: Exception) {
            PurchaseMutationResult.Failed(
                "حذف تأمین انجام نشد: ${error.localizedMessage ?: "خطای نامشخص"}"
            )
        }
    }

    override suspend fun payPurchase(purchaseId: String, amount: Double, method: String) {
        val existing = purchaseDao.getPurchaseByIdDirect(purchaseId)
        if (existing != null) {
            val domain = existing.toDomain()
            val updated = domain.copy(paymentStatus = "PAID")
            purchaseDao.insertPurchase(updated.toEntity())
        }

        try {
            withTimeoutOrNull(2000L.milliseconds) {
                apiService.payPurchase(purchaseId, amount, method)
            }
        } catch (_: Exception) {
            // Offline fallback
        }
    }
}

