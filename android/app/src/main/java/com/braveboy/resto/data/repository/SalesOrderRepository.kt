package com.braveboy.resto.data.repository

import android.util.Log
import com.braveboy.resto.data.local.db.dao.CartDao
import com.braveboy.resto.data.local.db.dao.CustomerDao
import com.braveboy.resto.data.local.db.dao.LedgerDao
import com.braveboy.resto.data.local.db.dao.ProductDao
import com.braveboy.resto.data.local.db.dao.SalesOrderDao
import com.braveboy.resto.data.local.db.entity.toEntity
import com.braveboy.resto.data.model.CartItem
import com.braveboy.resto.data.model.Customer
import com.braveboy.resto.data.model.FulfillmentStatus
import com.braveboy.resto.data.model.LedgerCategory
import com.braveboy.resto.data.model.LedgerEntry
import com.braveboy.resto.data.model.LedgerType
import com.braveboy.resto.data.model.OrderItem
import com.braveboy.resto.data.model.PaymentMethod
import com.braveboy.resto.data.model.PaymentStatus
import com.braveboy.resto.data.model.SalesOrder
import com.braveboy.resto.data.remote.RestoApiService
import com.braveboy.resto.data.remote.NetworkModule
import com.braveboy.resto.data.remote.dto.CheckoutItemDto
import com.braveboy.resto.data.remote.dto.CheckoutRequestDto
import com.braveboy.resto.data.remote.dto.OrderDto
import com.braveboy.resto.domain.quantity.Quantity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID
import kotlin.time.Duration.Companion.milliseconds

interface SalesOrderRepository {
    fun getOrdersByStore(orgId: String, storeId: String): Flow<List<SalesOrder>>
    fun getAllOrdersByOrg(orgId: String): Flow<List<SalesOrder>>
    fun getOrderById(id: String): Flow<SalesOrder?>
    suspend fun confirmOrderPayment(
        orderId: String,
        paymentMethod: PaymentMethod,
        referenceNumber: String,
        notes: String
    )
    suspend fun processCheckout(
        orgId: String,
        storeId: String,
        warehouseId: String,
        customer: Customer?,
        cartItems: List<CartItem>,
        paymentMethod: PaymentMethod,
        notes: String = "",
        idempotencyKey: String = UUID.randomUUID().toString(),
        source: String = "POS",
        paymentStatus: PaymentStatus = PaymentStatus.PENDING,
        fulfillmentStatus: FulfillmentStatus = FulfillmentStatus.COMPLETED,
        /** false یعنی موجودی/دفتر کل قبلاً جای دیگری ثبت شده است (SaleService). */
        applyStockChanges: Boolean = true,
        customOrderNumber: String? = null
    ): SalesOrder

    suspend fun processCheckoutWithSchedule(
        orgId: String,
        storeId: String,
        warehouseId: String,
        customer: Customer?,
        cartItems: List<CartItem>,
        paymentMethod: PaymentMethod,
        notes: String = "",
        idempotencyKey: String = UUID.randomUUID().toString(),
        source: String = "POS",
        paymentStatus: PaymentStatus = PaymentStatus.PENDING,
        fulfillmentStatus: FulfillmentStatus = FulfillmentStatus.COMPLETED,
        applyStockChanges: Boolean = true,
        customOrderNumber: String? = null,
        paidAmount: Double = 0.0,
        expectedDeliveryDate: Long? = null,
        deliveredAt: Long? = null,
        paymentDueDate: Long? = null
    ): SalesOrder = processCheckout(
        orgId = orgId,
        storeId = storeId,
        warehouseId = warehouseId,
        customer = customer,
        cartItems = cartItems,
        paymentMethod = paymentMethod,
        notes = notes,
        idempotencyKey = idempotencyKey,
        source = source,
        paymentStatus = paymentStatus,
        fulfillmentStatus = fulfillmentStatus,
        applyStockChanges = applyStockChanges,
        customOrderNumber = customOrderNumber
    )

    suspend fun updateOrderStatus(
        orderId: String,
        paymentStatus: PaymentStatus? = null,
        fulfillmentStatus: FulfillmentStatus? = null
    )
    suspend fun refreshOrders(orgId: String)
}

class SalesOrderRepositoryImpl(
    private val salesOrderDao: SalesOrderDao,
    private val productDao: ProductDao,
    private val ledgerDao: LedgerDao,
    private val cartDao: CartDao,
    private val customerDao: CustomerDao,
    private val apiService: RestoApiService = NetworkModule.apiService
) : SalesOrderRepository {

    override suspend fun refreshOrders(orgId: String) {
        if (orgId.isBlank()) return
        try {
            val response = withTimeoutOrNull(2500L.milliseconds) { apiService.getOrders(orgId = orgId) }
            if (response != null && response.isSuccessful && response.body() != null) {
                val dtos = response.body()!!
                val orders = dtos.map { dto ->
                    SalesOrder(
                        id = dto.id,
                        orderNumber = dto.orderNumber,
                        orgId = dto.organizationId,
                        storeId = dto.storeId,
                        warehouseId = dto.warehouseId,
                        customerId = dto.customerId,
                        customerName = dto.customerName,
                        items = emptyList(),
                        subtotal = dto.subtotal,
                        discountAmount = dto.discountAmount,
                        taxAmount = dto.taxAmount,
                        totalAmount = dto.totalAmount,
                        paymentMethod = try { PaymentMethod.valueOf(dto.paymentMethod.uppercase()) } catch (_: Exception) { PaymentMethod.CASH },
                        paymentStatus = try { PaymentStatus.valueOf(dto.paymentStatus.uppercase()) } catch (_: Exception) { PaymentStatus.PENDING },
                        fulfillmentStatus = parseApiFulfillmentStatus(dto.fulfillmentStatus),
                        notes = dto.notes ?: "",
                        createdAt = System.currentTimeMillis()
                    )
                }
                salesOrderDao.insertSalesOrders(orders.map { it.toEntity() })
            }
        } catch (_: Exception) {
            // Keep local cache if offline
        }
    }

    override fun getOrdersByStore(orgId: String, storeId: String): Flow<List<SalesOrder>> {
        return salesOrderDao.getOrdersByStore(orgId, storeId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getAllOrdersByOrg(orgId: String): Flow<List<SalesOrder>> {
        return salesOrderDao.getAllOrdersByOrg(orgId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getOrderById(id: String): Flow<SalesOrder?> {
        return salesOrderDao.getOrderById(id).map { it?.toDomain() }
    }

    override suspend fun processCheckout(
        orgId: String,
        storeId: String,
        warehouseId: String,
        customer: Customer?,
        cartItems: List<CartItem>,
        paymentMethod: PaymentMethod,
        notes: String,
        idempotencyKey: String,
        source: String,
        paymentStatus: PaymentStatus,
        fulfillmentStatus: FulfillmentStatus,
        applyStockChanges: Boolean,
        customOrderNumber: String?
    ): SalesOrder = processCheckoutWithSchedule(
        orgId = orgId,
        storeId = storeId,
        warehouseId = warehouseId,
        customer = customer,
        cartItems = cartItems,
        paymentMethod = paymentMethod,
        notes = notes,
        idempotencyKey = idempotencyKey,
        source = source,
        paymentStatus = paymentStatus,
        fulfillmentStatus = fulfillmentStatus,
        applyStockChanges = applyStockChanges,
        customOrderNumber = customOrderNumber
    )

    override suspend fun processCheckoutWithSchedule(
        orgId: String,
        storeId: String,
        warehouseId: String,
        customer: Customer?,
        cartItems: List<CartItem>,
        paymentMethod: PaymentMethod,
        notes: String,
        idempotencyKey: String,
        source: String,
        paymentStatus: PaymentStatus,
        fulfillmentStatus: FulfillmentStatus,
        applyStockChanges: Boolean,
        customOrderNumber: String?,
        paidAmount: Double,
        expectedDeliveryDate: Long?,
        deliveredAt: Long?,
        paymentDueDate: Long?
    ): SalesOrder {
        val validCartItems = cartItems.filter { it.productId.isNotBlank() }
        require(validCartItems.isNotEmpty()) { "Cart contains no valid products for checkout" }

        // Sync with remote API with Idempotency protection; fallback gracefully if offline
        var isSynced = true
        val remoteOrder: OrderDto? = try {
            val response = withTimeoutOrNull(2500L.milliseconds) {
                apiService.checkout(
                    request = CheckoutRequestDto(
                        orgId = orgId,
                        storeId = storeId,
                        warehouseId = warehouseId,
                        customerId = customer?.id,
                        customerName = customer?.name ?: "بدون نام",
                        paymentMethod = paymentMethod.name,
                        notes = notes,
                        source = source,
                        paymentStatus = paymentStatus.name,
                        fulfillmentStatus = fulfillmentStatus.toApiString(),
                        items = validCartItems.map {
                            CheckoutItemDto(
                                productId = it.productId,
                                variantId = it.variantId,
                                productName = it.productName,
                                sku = it.sku,
                                price = it.price,
                                quantity = it.quantity.toInt().coerceAtLeast(1),
                                discountPercent = it.discountPercent,
                                taxRate = it.taxRate
                            )
                        }
                    ),
                    idempotencyKey = idempotencyKey
                )
            }
            if (response != null && response.isSuccessful && response.body() != null) {
                response.body()
            } else {
                isSynced = false
                null
            }
        } catch (e: Exception) {
            // Offline fallback: complete checkout locally and mark unsynced for SyncManager
            Log.e("error", "processCheckout: $e")
            isSynced = false
            null
        }

        val orderCount = salesOrderDao.getOrderCountForOrg(orgId) + 1001
        val defaultOrderNumber = "ORD-${System.currentTimeMillis().toString().takeLast(4)}-$orderCount"
        val orderNumber = when {
            !customOrderNumber.isNullOrBlank() -> customOrderNumber.trim()
            remoteOrder?.orderNumber != null -> remoteOrder.orderNumber
            else -> defaultOrderNumber
        }

        val orderItems = cartItems.map { cartItem ->
            OrderItem(
                productId = cartItem.productId,
                variantId = cartItem.variantId,
                productName = if (cartItem.variantName != null) "${cartItem.productName} (${cartItem.variantName})" else cartItem.productName,
                sku = cartItem.sku,
                unitPrice = cartItem.price,
                quantity = cartItem.quantity,
                unit = cartItem.unit,
                baseQuantity = cartItem.baseQuantity,
                discountPercent = cartItem.discountPercent,
                taxAmount = cartItem.taxAmount,
                totalPrice = cartItem.total
            )
        }

        val subtotal = remoteOrder?.subtotal ?: cartItems.sumOf { it.subtotal }
        val discountAmount = remoteOrder?.discountAmount ?: cartItems.sumOf { it.discountAmount }
        val taxAmount = remoteOrder?.taxAmount ?: cartItems.sumOf { it.taxAmount }
        val totalAmount = remoteOrder?.totalAmount ?: cartItems.sumOf { it.total }

        val order = SalesOrder(
            id = remoteOrder?.id ?: UUID.randomUUID().toString(),
            orderNumber = orderNumber,
            orgId = orgId,
            storeId = storeId,
            warehouseId = warehouseId,
            customerId = customer?.id,
            customerName = customer?.name ?: (remoteOrder?.customerName ?: "بدون نام"),
            source = source,
            items = orderItems,
            subtotal = subtotal,
            discountAmount = discountAmount,
            taxAmount = taxAmount,
            totalAmount = totalAmount,
            paidAmount = paidAmount,
            paymentMethod = paymentMethod,
            paymentStatus = remoteOrder?.paymentStatus?.let { runCatching { PaymentStatus.valueOf(it.uppercase()) }.getOrNull() } ?: paymentStatus,
            fulfillmentStatus = remoteOrder?.fulfillmentStatus?.let { parseApiFulfillmentStatus(it) } ?: fulfillmentStatus,
            expectedDeliveryDate = expectedDeliveryDate,
            deliveredAt = deliveredAt ?: if (fulfillmentStatus == FulfillmentStatus.COMPLETED) System.currentTimeMillis() else null,
            paymentDueDate = paymentDueDate,
            notes = notes,
            createdAt = System.currentTimeMillis()
        )

        // Save Order to Room DB with sync status
        salesOrderDao.insertSalesOrder(order.toEntity(isSynced = isSynced))

        // Decrement product stock in warehouse (in base unit)
        if (applyStockChanges) for (cartItem in cartItems) {
            val productEntity = productDao.getProductByIdDirect(cartItem.productId) ?: continue
            val product = productEntity.toDomain()
            val currentStockMap = product.stockQuantityByWarehouse.toMutableMap()
            val currentQty = currentStockMap[warehouseId] ?: 0.0
            val newQty = Quantity.subtract(currentQty, cartItem.baseQuantity).coerceAtLeast(0.0)
            currentStockMap[warehouseId] = newQty

            val updatedProduct = product.copy(stockQuantityByWarehouse = currentStockMap)
            productDao.insertProduct(updatedProduct.toEntity())
        }

        // Record Ledger Entry only if stock/ledger wasn't handled by SaleService
        if (applyStockChanges) {
            val ledgerEntry = LedgerEntry(
                orgId = orgId,
                storeId = storeId,
                entryNumber = "LEDG-${order.orderNumber}",
                type = LedgerType.CREDIT,
                category = LedgerCategory.SALES,
                amount = order.totalAmount,
                description = "فاکتور فروش شماره ${order.orderNumber} · ${paymentMethod.displayNameFa}",
                referenceId = order.id
            )
            ledgerDao.insertLedgerEntry(ledgerEntry.toEntity())
        }

        // Update Customer loyalty/total purchases if customer present
        if (customer != null) {
            val updatedCustomer = customer.copy(
                totalPurchases = customer.totalPurchases + order.totalAmount,
                loyaltyPoints = customer.loyaltyPoints + (order.totalAmount / 10.0).toInt()
            )
            customerDao.insertCustomer(updatedCustomer.toEntity())
        }

        // Clear cart
        cartDao.clearCart(orgId, storeId)

        return order
    }

    override suspend fun updateOrderStatus(
        orderId: String,
        paymentStatus: PaymentStatus?,
        fulfillmentStatus: FulfillmentStatus?
    ) {
        val entity = salesOrderDao.getOrderByIdDirect(orderId) ?: return
        val newFulfillment = fulfillmentStatus ?: entity.fulfillmentStatus
        val newDeliveredAt = if (newFulfillment == FulfillmentStatus.COMPLETED && entity.deliveredAt == null) {
            System.currentTimeMillis()
        } else {
            entity.deliveredAt
        }
        val updated = entity.copy(
            paymentStatus = paymentStatus ?: entity.paymentStatus,
            fulfillmentStatus = newFulfillment,
            deliveredAt = newDeliveredAt
        )
        salesOrderDao.insertSalesOrder(updated)
    }

    override suspend fun confirmOrderPayment(
        orderId: String,
        paymentMethod: PaymentMethod,
        referenceNumber: String,
        notes: String
    ) {
        val cleanRef = referenceNumber.trim()
        require(cleanRef.isNotBlank()) { "شماره رسید، کارت به کارت یا حواله الزامی است" }

        val entity = salesOrderDao.getOrderByIdDirect(orderId) ?: return
        val currentNotes = entity.notes
        val refNote = "شماره پیگیری/رسید: $cleanRef"
        val combinedNote = listOfNotNull(currentNotes.ifBlank { null }, refNote, notes.trim().ifBlank { null })
            .joinToString(" | ")

        val updated = entity.copy(
            paymentStatus = PaymentStatus.PAID,
            paymentMethod = paymentMethod,
            notes = combinedNote,
            isSynced = false
        )
        salesOrderDao.insertSalesOrder(updated)
    }

    private fun parseApiFulfillmentStatus(raw: String): FulfillmentStatus = when (raw.uppercase()) {
        "NEW", "PENDING" -> FulfillmentStatus.PENDING
        "PREPARING", "PROCESSING" -> FulfillmentStatus.PROCESSING
        "COMPLETED" -> FulfillmentStatus.COMPLETED
        "CANCELLED" -> FulfillmentStatus.CANCELLED
        else -> FulfillmentStatus.PENDING
    }

    private fun FulfillmentStatus.toApiString(): String = when (this) {
        FulfillmentStatus.PENDING -> "NEW"
        FulfillmentStatus.PROCESSING -> "PREPARING"
        FulfillmentStatus.COMPLETED -> "COMPLETED"
        FulfillmentStatus.CANCELLED -> "CANCELLED"
    }
}

