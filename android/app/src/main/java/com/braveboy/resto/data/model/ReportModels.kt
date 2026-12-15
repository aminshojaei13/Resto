package com.braveboy.resto.data.model

enum class ReportTimeFrame(val labelFa: String, val labelEn: String) {
    TODAY("امروز", "Today"),
    LAST_7_DAYS("۷ روز اخیر", "Last 7 Days"),
    THIS_MONTH("ماه جاری", "This Month"),
    LAST_3_MONTHS("۳ ماه اخیر", "Last 3 Months"),
    ALL_TIME("همه زمان‌ها", "All Time"),
    CUSTOM("بازه دلخواه (شمسی)", "Custom Range")
}

enum class ReportTab(val labelFa: String, val labelEn: String) {
    COMPREHENSIVE("جامع (سود و زیان)", "Profit & Loss"),
    SALES("فروش و سفارشات", "Sales & Orders"),
    KARDEX("کاردکس کالا و انبار", "Stock Kardex"),
    INVENTORY("موجودی انبار", "Inventory Assets"),
    EXPENSES("هزینه‌های جاری", "Expenses"),
    PURCHASES("خرید و تامین", "Purchases"),
    CUSTOMERS("مشتریان و CRM", "Customers")
}

enum class KardexType(val labelFa: String, val isInward: Boolean) {
    PURCHASE("خرید از تامین‌کننده", true),
    STOCK_IN("افزایش موجودی دستی", true),
    INITIAL_STOCK("موجودی اولیه", true),
    SALE("فروش به مشتری", false),
    ADJUSTMENT("اصلاح / کسر موجودی", false)
}

data class KardexEntry(
    val id: String,
    val timestamp: Long,
    val dateShamsi: String,
    val productId: String,
    val productName: String,
    val sku: String = "",
    val unit: String = "",
    val type: KardexType,
    val referenceNumber: String,
    val partyName: String = "",
    val inwardQty: Double = 0.0,
    val inwardUnitCost: Double = 0.0,
    val inwardTotalCost: Double = 0.0,
    val outwardQty: Double = 0.0,
    val outwardUnitPrice: Double = 0.0,
    val outwardTotalRevenue: Double = 0.0,
    val balanceAfter: Double = 0.0
)

data class KardexReportData(
    val selectedProductId: String? = null,
    val totalInwardQty: Double = 0.0,
    val totalInwardValue: Double = 0.0,
    val avgInwardUnitCost: Double = 0.0,
    val totalOutwardQty: Double = 0.0,
    val totalOutwardValue: Double = 0.0,
    val avgOutwardUnitPrice: Double = 0.0,
    val netQtyChange: Double = 0.0,
    val entries: List<KardexEntry> = emptyList()
)

data class ComprehensiveReportData(
    val totalRevenue: Double = 0.0,
    val totalCogs: Double = 0.0,
    val grossProfit: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val totalPurchases: Double = 0.0,
    val cumulativeExpenses: Double = totalExpenses + totalPurchases,
    val netProfit: Double = 0.0,
    val totalOrdersCount: Int = 0,
    val averageOrderValue: Double = 0.0,
    /** بهای خرید حداقل یک قلم نامشخص بوده؛ سود فقط با بهای ثبت‌شده حساب شده است. */
    val hasEstimatedCost: Boolean = false,
    val unpricedItemsCount: Int = 0
)

data class SalesReportData(
    val totalRevenue: Double = 0.0,
    val totalOrdersCount: Int = 0,
    val averageOrderValue: Double = 0.0,
    val channelBreakdown: Map<String, Double> = emptyMap(),
    val paymentMethodBreakdown: Map<String, Double> = emptyMap(),
    val orders: List<SalesOrder> = emptyList()
)

data class InventoryReportData(
    val totalProductTypesCount: Int = 0,
    val totalPhysicalStockUnits: Double = 0.0,
    val totalInventoryValue: Double = 0.0,
    val lowStockCount: Int = 0,
    val products: List<Product> = emptyList()
)

data class ExpensesReportData(
    val totalExpenses: Double = 0.0,
    val categoryBreakdown: Map<String, Double> = emptyMap(),
    val expenses: List<Expense> = emptyList()
)

data class PurchasesReportData(
    val totalPurchasesValue: Double = 0.0,
    val totalPurchaseOrdersCount: Int = 0,
    val supplierBreakdown: Map<String, Double> = emptyMap(),
    val purchases: List<Purchase> = emptyList()
)

data class CustomersReportData(
    val totalCustomersCount: Int = 0,
    val totalCustomerSpentValue: Double = 0.0,
    val totalLoyaltyPoints: Int = 0,
    val customers: List<Customer> = emptyList()
)
