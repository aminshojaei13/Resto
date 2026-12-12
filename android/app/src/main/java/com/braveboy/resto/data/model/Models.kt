package com.braveboy.resto.data.model

import com.braveboy.resto.domain.quantity.Quantity
import com.braveboy.resto.domain.tax.SaleTax
import com.braveboy.resto.domain.unit.UnitCatalog
import java.util.UUID

enum class PaymentMethod(val displayName: String, val displayNameFa: String) {
    CASH("Cash", "نقدی"),
    CARD("Card / POS Terminal", "کارتخوان"),
    MOBILE_PAYMENT("Mobile / QR Payment", "کارت به کارت / موبایل"),
    STORE_CREDIT("Store Credit / Account", "نسیه / حساب دفتری"),
    CHEQUE("Cheque", "چک"),
    MIXED("Mixed / Installments", "پرداخت ترکیبی / اقساطی")
}

enum class SalesChannel(
    val code: String,
    val titleFa: String,
    val titleEn: String,
    val defaultCustomerNameFa: String,
    val defaultCustomerNameEn: String
) {
    WALK_IN("POS", "مشتری حضوری", "Walk-in (POS)", "(بی نام)", "Unnamed Customer"),
    PHONE("PHONE", "مشتری تلفنی", "Phone Order", "(بی نام)", "Unnamed Customer"),
    ONLINE("ONLINE", "مشتری اینترنتی", "Online Order", "(بی نام)", "Unnamed Customer"),
    INSTAGRAM("INSTAGRAM", "مشتری اینستاگرام", "Instagram", "(بی نام)", "Unnamed Customer"),
    WHATSAPP("WHATSAPP", "مشتری واتساپ", "WhatsApp", "(بی نام)", "Unnamed Customer"),
    TELEGRAM("TELEGRAM", "مشتری تلگرام", "Telegram", "(بی نام)", "Unnamed Customer"),
    OTHER("OTHER", "مشتری متفرقه", "Other", "(بی نام)", "Unnamed Customer");

    companion object {
        fun fromCode(code: String?): SalesChannel {
            if (code == null) return WALK_IN
            return entries.find { it.code.equals(code, ignoreCase = true) } ?: WALK_IN
        }
    }
}

enum class PaymentStatus(val displayName: String) {
    PAID("Paid"),
    PENDING("Pending"),
    PARTIAL("Partial"),
    REFUNDED("Refunded")
}

enum class FulfillmentStatus(val displayName: String) {
    COMPLETED("Completed"),
    PROCESSING("Processing"),
    PENDING("Pending"),
    CANCELLED("Cancelled")
}

enum class LedgerType {
    DEBIT,  // Expense, Cash Out, Inventory Purchase
    CREDIT  // Income, Sales, Cash In
}

enum class LedgerCategory(val displayName: String) {
    SALES("Sales Income"),
    PURCHASE("Supplier Purchase"),
    INITIAL_STOCK("Initial Inventory"),
    INVENTORY_ADJUSTMENT("Stock Adjustment"),
    EXPENSE("Operating Expense"),
    CASH_IN("Cash Deposit / Float"),
    CASH_OUT("Cash Withdrawal / Payout"),
    REFUND("Customer Refund")
}

data class TenantState(
    val activeOrgId: String = "",
    val activeStoreId: String = "",
    val activeWarehouseId: String = "",
    val userId: String = "",
    val userName: String = "",
    val userRole: String = "",
    val userAvatarUrl: String = "",
    val storeName: String = "",
    val language: String = "fa",
    val isLoggedIn: Boolean = false
)

data class Organization(
    val id: String,
    val name: String,
    val code: String,
    val logoUrl: String = "",
    val currencySymbol: String = "$",
    val currencyCode: String = "USD",
    val subscriptionTier: String = "ENTERPRISE",
    val stores: List<Store> = emptyList()
)

data class Store(
    val id: String,
    val orgId: String,
    val name: String,
    val code: String,
    val address: String,
    val phone: String = "",
    val warehouses: List<Warehouse> = emptyList()
)

data class Warehouse(
    val id: String,
    val storeId: String,
    val orgId: String,
    val name: String,
    val code: String,
    val address: String
)

data class ProductUnit(
    val unitName: String,
    /** هر ۱ واحدِ این مقیاس معادل چند واحد پایه (`Product.unit`) است؟ مثلاً مثقال در پایهٔ گرم = 4.608 */
    val conversionToBase: Double = 1.0,
    /** قیمت فروش اختصاصی این واحد (اختیاری). اگر null یا صفر باشد از قیمت پایه × ضریب حساب می‌شود. */
    val salePrice: Double? = null,
    /** گام پیش‌فرض +/- در سبد خرید برای این واحد. */
    val step: Double = 1.0
)

data class ProductVariant(
    val id: String = UUID.randomUUID().toString(),
    val productId: String,
    val sku: String,
    val barcode: String,
    val name: String,
    val price: Double,
    val costPrice: Double,
    val stockQuantityByWarehouse: Map<String, Double> = emptyMap()
)

data class Product(
    val id: String = UUID.randomUUID().toString(),
    val orgId: String,
    val sku: String,
    val barcode: String,
    val name: String,
    val description: String = "",
    val price: Double,
    val costPrice: Double,
    val category: String,
    val imageUrl: String = "",
    val unit: String = "عدد",
    val tradeUnits: List<ProductUnit> = emptyList(),
    val variants: List<ProductVariant> = emptyList(),
    val stockQuantityByWarehouse: Map<String, Double> = emptyMap() // warehouseId -> qty in base unit
) {
    fun getTotalStock(): Double =
        Quantity.fromMicros(stockQuantityByWarehouse.values.sumOf { Quantity.toMicros(it) })

    fun getStockForWarehouse(warehouseId: String): Double {
        if (warehouseId.isBlank()) return getTotalStock()
        return stockQuantityByWarehouse[warehouseId] ?: stockQuantityByWarehouse.values.firstOrNull() ?: getTotalStock()
    }

    /** فهرست واحدهای قابل معامله: همیشه واحد پایه اول است و واحدهای اضافه بدون تکرار به دنبالش می‌آیند. */
    fun effectiveTradeUnits(): List<ProductUnit> {
        val baseName = unit.trim().ifBlank { "عدد" }
        val baseUnit = ProductUnit(
            unitName = baseName,
            conversionToBase = 1.0,
            salePrice = price.takeIf { it > 0.0 },
            step = UnitCatalog.defaultStepFor(baseName)
        )
        val extras = tradeUnits
            .filter { it.unitName.isNotBlank() && !it.unitName.equals(baseName, ignoreCase = true) && it.conversionToBase > 0.0 }
            .distinctBy { it.unitName.trim().lowercase() }
        return listOf(baseUnit) + extras
    }

    fun hasMultipleUnits(): Boolean = effectiveTradeUnits().size > 1

    /** آیا این کالا وزنی/مقیاسی یا چندواحدی است و در POS باید مقدار و واحد آن انتخاب شود؟ */
    fun isScaleable(): Boolean =
        hasMultipleUnits() || (UnitCatalog.specOf(unit)?.allowDecimal == true)

    fun resolveTradeUnit(unitName: String?): ProductUnit {
        val all = effectiveTradeUnits()
        if (unitName.isNullOrBlank()) return all.first()
        val exact = all.find { it.unitName.equals(unitName.trim(), ignoreCase = true) }
        if (exact != null) return exact
        val autoRatio = UnitCatalog.conversionBetween(unitName.trim(), unit)
        return if (autoRatio != null && autoRatio > 0.0) {
            ProductUnit(
                unitName = UnitCatalog.normalizeName(unitName),
                conversionToBase = autoRatio,
                salePrice = null,
                step = UnitCatalog.defaultStepFor(unitName)
            )
        } else {
            all.first()
        }
    }

    fun priceForUnit(unitName: String?): Double {
        val resolved = resolveTradeUnit(unitName)
        val overridePrice = resolved.salePrice
        return if (overridePrice != null && overridePrice > 0.0) overridePrice
        else price * resolved.conversionToBase
    }

    fun conversionForUnit(unitName: String?): Double =
        resolveTradeUnit(unitName).conversionToBase

    fun stepForUnit(unitName: String?): Double =
        resolveTradeUnit(unitName).step.takeIf { it > 0.0 } ?: UnitCatalog.defaultStepFor(unitName ?: unit)

    fun stockInUnit(warehouseId: String, unitName: String?): Double {
        val baseStock = getStockForWarehouse(warehouseId)
        val factor = conversionForUnit(unitName)
        return if (factor <= 0.0) baseStock else Quantity.divide(baseStock, factor)
    }
}

data class CartItem(
    val id: String = UUID.randomUUID().toString(),
    val orgId: String,
    val storeId: String,
    val productId: String,
    val variantId: String? = null,
    val productName: String,
    val variantName: String? = null,
    val sku: String,
    val barcode: String,
    val price: Double,
    val quantity: Double = 1.0,
    val unit: String = "",
    val conversionToBase: Double = 1.0,
    val discountPercent: Double = 0.0,
    val taxRate: Double = 0.0, // Dynamic from business settings
    val imageUrl: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    constructor(
        id: String = UUID.randomUUID().toString(),
        orgId: String,
        storeId: String,
        productId: String,
        variantId: String? = null,
        productName: String,
        variantName: String? = null,
        sku: String,
        barcode: String,
        price: Double,
        quantity: Int,
        unit: String = "",
        conversionToBase: Double = 1.0,
        discountPercent: Double = 0.0,
        taxRate: Double = 0.0,
        imageUrl: String = "",
        createdAt: Long = System.currentTimeMillis()
    ) : this(
        id = id,
        orgId = orgId,
        storeId = storeId,
        productId = productId,
        variantId = variantId,
        productName = productName,
        variantName = variantName,
        sku = sku,
        barcode = barcode,
        price = price,
        quantity = quantity.toDouble(),
        unit = unit,
        conversionToBase = conversionToBase,
        discountPercent = discountPercent,
        taxRate = taxRate,
        imageUrl = imageUrl,
        createdAt = createdAt
    )

    val baseQuantity: Double get() = Quantity.multiply(quantity, conversionToBase)
    val subtotal: Double get() = SaleTax.lineSubtotal(price, quantity)
    val discountAmount: Double get() = SaleTax.lineDiscount(subtotal, discountPercent)
    val taxableAmount: Double get() = SaleTax.lineTaxable(subtotal, discountAmount)
    val taxAmount: Double get() = SaleTax.lineTax(taxableAmount, taxRate)
    val total: Double get() = Math.round((taxableAmount + taxAmount) * 100.0) / 100.0
}

data class Customer(
    val id: String = UUID.randomUUID().toString(),
    val orgId: String,
    val name: String,
    val email: String = "",
    val phone: String = "",
    val address: String = "",
    val totalPurchases: Double = 0.0,
    val loyaltyPoints: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

data class Supplier(
    val id: String = UUID.randomUUID().toString(),
    val orgId: String,
    val name: String,
    val email: String = "",
    val phone: String = "",
    val address: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class PurchaseItem(
    val id: String = UUID.randomUUID().toString(),
    val purchaseId: String = "",
    val productId: String,
    val productName: String = "",
    val quantity: Double,
    val unit: String = "",
    val conversionToBase: Double = 1.0,
    val unitCost: Double,
    val totalCost: Double = Math.round(quantity * unitCost * 100.0) / 100.0,
    val newSalePrice: Double? = null,
    val updateSalePrice: Boolean = false
) {
    constructor(
        id: String = UUID.randomUUID().toString(),
        purchaseId: String = "",
        productId: String,
        productName: String = "",
        quantity: Int,
        unit: String = "",
        conversionToBase: Double = 1.0,
        unitCost: Double,
        totalCost: Double = Math.round(quantity * unitCost * 100.0) / 100.0,
        newSalePrice: Double? = null,
        updateSalePrice: Boolean = false
    ) : this(
        id = id,
        purchaseId = purchaseId,
        productId = productId,
        productName = productName,
        quantity = quantity.toDouble(),
        unit = unit,
        conversionToBase = conversionToBase,
        unitCost = unitCost,
        totalCost = totalCost,
        newSalePrice = newSalePrice,
        updateSalePrice = updateSalePrice
    )

    val baseQuantity: Double get() = Quantity.multiply(quantity, conversionToBase)
}

data class Purchase(
    val id: String = UUID.randomUUID().toString(),
    val purchaseNumber: String,
    val orgId: String,
    val storeId: String,
    val warehouseId: String,
    val supplierId: String,
    val supplierName: String = "Supplier",
    val items: List<PurchaseItem>,
    val totalAmount: Double,
    val paidAmount: Double = 0.0,
    val status: String = "ORDERED",
    val paymentStatus: String = "UNPAID",
    val expectedDeliveryDate: Long? = null,
    val deliveredAt: Long? = null,
    val paymentDueDate: Long? = null,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class Expense(
    val id: String = UUID.randomUUID().toString(),
    val orgId: String,
    val storeId: String,
    val category: String,
    val amount: Double,
    val paymentMethod: String = "CASH",
    val accountId: String? = null,
    val receiptRefNumber: String = "",
    val receiptImagePath: String? = null,
    val date: String = "",
    val notes: String = "",
    val userId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val occurredOn: Long = createdAt
)

data class OrderItem(
    val productId: String,
    val variantId: String? = null,
    val productName: String,
    val sku: String,
    val unitPrice: Double,
    val quantity: Double,
    val unit: String = "",
    val baseQuantity: Double = quantity,
    val discountPercent: Double,
    val taxAmount: Double,
    val totalPrice: Double
) {
    constructor(
        productId: String,
        variantId: String? = null,
        productName: String,
        sku: String,
        unitPrice: Double,
        quantity: Int,
        unit: String = "",
        baseQuantity: Double = quantity.toDouble(),
        discountPercent: Double,
        taxAmount: Double,
        totalPrice: Double
    ) : this(
        productId = productId,
        variantId = variantId,
        productName = productName,
        sku = sku,
        unitPrice = unitPrice,
        quantity = quantity.toDouble(),
        unit = unit,
        baseQuantity = baseQuantity,
        discountPercent = discountPercent,
        taxAmount = taxAmount,
        totalPrice = totalPrice
    )
}

data class SalesOrder(
    val id: String = UUID.randomUUID().toString(),
    val orderNumber: String,
    val orgId: String,
    val storeId: String,
    val warehouseId: String,
    val customerId: String? = null,
    val customerName: String = "Walk-in Customer",
    val source: String = "POS",
    val items: List<OrderItem>,
    val subtotal: Double,
    val discountAmount: Double,
    val taxAmount: Double,
    val totalAmount: Double,
    val paidAmount: Double = 0.0,
    val paymentMethod: PaymentMethod,
    val paymentStatus: PaymentStatus = PaymentStatus.PENDING,
    val fulfillmentStatus: FulfillmentStatus = FulfillmentStatus.PENDING,
    val expectedDeliveryDate: Long? = null,
    val deliveredAt: Long? = null,
    val paymentDueDate: Long? = null,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class LedgerEntry(
    val id: String = UUID.randomUUID().toString(),
    val orgId: String,
    val storeId: String,
    val entryNumber: String,
    val type: LedgerType,
    val category: LedgerCategory,
    val amount: Double,
    val description: String,
    val referenceId: String? = null,
    val accountId: String? = null,
    val receiptRefNumber: String = "",
    val receiptImagePath: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class MetricsSummary(
    val totalRevenue: Double = 0.0,
    val todayRevenue: Double = 0.0,
    val totalSalesCount: Int = 0,
    val todaySalesCount: Int = 0,
    val totalExpenses: Double = 0.0,
    val netProfit: Double = 0.0,
    val totalInventoryItems: Int = 0,
    val totalInventoryValue: Double = 0.0,
    val lowStockCount: Int = 0,
    val ordersTrendPercent: Double = 0.0,
    val netProfitTrendPercent: Double = 0.0,
    val revenueTrendPercent: Double = 0.0
)

data class MessageTemplate(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val text: String,
    val category: String = "پیش‌فرض",
    val isUserCustom: Boolean = false
)
