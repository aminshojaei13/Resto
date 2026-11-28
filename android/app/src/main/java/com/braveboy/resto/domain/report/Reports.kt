package com.braveboy.resto.domain.report

import kotlin.math.ceil

/**
 * گزارش‌های حسابداری نسخهٔ ۲ (بخش ۷ و ۹ سند) — منطق خالص و تست‌پذیر.
 *
 * قاعده‌ها: مالیات در سود نمی‌آید؛ سود منفی منفی می‌ماند؛ میانگین قیمت فروش وزنی و
 * پس از تخفیف است؛ هیچ Double در مبالغ (Double فقط برای حاشیه و پوشش نمایشی).
 */

data class ProfitReport(
    val grossSales: Long,
    val lineDiscounts: Long,
    val docDiscounts: Long,
    val netRevenue: Long,
    val cogs: Long,
    val grossProfit: Long,
    val expenses: Long,
    val inventoryLoss: Long,
    val netProfit: Long,
    val purchaseTotal: Long,
    val cashProfit: Long,
    val marginPercent: Double?
)

/** ورودی خام گزارش سود؛ همهٔ مبالغ تومان و گرد‌نشده. */
data class ProfitInputs(
    val grossSales: Long = 0L,
    val lineDiscounts: Long = 0L,
    val docDiscounts: Long = 0L,
    val cogs: Long = 0L,
    val expenses: Long = 0L,
    val inventoryLoss: Long = 0L,
    val purchaseTotal: Long = 0L
)

object ProfitReportBuilder {

    fun build(inputs: ProfitInputs): ProfitReport {
        val netRevenue = inputs.grossSales - inputs.lineDiscounts - inputs.docDiscounts
        val grossProfit = netRevenue - inputs.cogs
        val netProfit = grossProfit - inputs.expenses - inputs.inventoryLoss
        val cashProfit = netRevenue - inputs.purchaseTotal - inputs.expenses
        val margin = if (netRevenue == 0L) null else netProfit.toDouble() / netRevenue.toDouble()
        return ProfitReport(
            grossSales = inputs.grossSales,
            lineDiscounts = inputs.lineDiscounts,
            docDiscounts = inputs.docDiscounts,
            netRevenue = netRevenue,
            cogs = inputs.cogs,
            grossProfit = grossProfit,
            expenses = inputs.expenses,
            inventoryLoss = inputs.inventoryLoss,
            netProfit = netProfit,
            purchaseTotal = inputs.purchaseTotal,
            cashProfit = cashProfit,
            marginPercent = margin
        )
    }
}

/** تجمیع فروش یک کالا در یک بازه. */
data class ProductSalesAgg(
    val productId: String,
    val qty: Int,
    val netRevenue: Long,
    val discountTotal: Long,
    val taxTotal: Long,
    val cogs: Long
)

/** تجمیع خرید یک کالا در یک بازه (از purchase_items؛ تا PR 5 خالی است). */
data class ProductPurchaseAgg(
    val productId: String,
    val qty: Int,
    val minCost: Long,
    val maxCost: Long,
    val avgCost: Long
)

data class ProductReportRow(
    val productId: String,
    val qtySold: Int,
    val netRevenue: Long,
    val avgSalePrice: Long,
    val discountTotal: Long,
    val taxTotal: Long,
    val cogs: Long,
    val profit: Long,
    val marginPercent: Double?,
    val purchaseQty: Int,
    val purchaseMin: Long,
    val purchaseMax: Long,
    val purchaseAvg: Long
)

object ProductReportBuilder {

    fun build(
        sales: List<ProductSalesAgg>,
        purchases: List<ProductPurchaseAgg> = emptyList()
    ): List<ProductReportRow> {
        val purchaseByProduct = purchases.associateBy { it.productId }
        return sales.map { row ->
            val purchase = purchaseByProduct[row.productId]
            val profit = row.netRevenue - row.cogs
            val margin = if (row.netRevenue == 0L) null else profit.toDouble() / row.netRevenue.toDouble()
            ProductReportRow(
                productId = row.productId,
                qtySold = row.qty,
                netRevenue = row.netRevenue,
                avgSalePrice = if (row.qty > 0) row.netRevenue / row.qty else 0L,
                discountTotal = row.discountTotal,
                taxTotal = row.taxTotal,
                cogs = row.cogs,
                profit = profit,
                marginPercent = margin,
                purchaseQty = purchase?.qty ?: 0,
                purchaseMin = purchase?.minCost ?: 0L,
                purchaseMax = purchase?.maxCost ?: 0L,
                purchaseAvg = purchase?.avgCost ?: 0L
            )
        }.sortedByDescending { it.profit }
    }
}

/** تجمیع موجودی و فروش یک کالا برای گزارش سفارش. */
data class StockAgg(
    val productId: String,
    val stock: Int,
    val stockValue: Long,
    val qtySold30: Int,
    val qtySold60: Int
)

data class StockReportRow(
    val productId: String,
    val stock: Int,
    val stockValue: Long,
    val qtySold30: Int,
    val daylySales: Double,
    val coverDays: Double?,
    val suggestedQty: Int,
    val isDead: Boolean
)

object StockReportBuilder {

    fun build(rows: List<StockAgg>, targetCoverDays: Int): List<StockReportRow> = rows.map { row ->
        val daily = row.qtySold30 / 30.0
        val cover = if (daily <= 0.0) null else row.stock / daily
        val suggested = if (daily <= 0.0) 0
        else ceil(daily * targetCoverDays - row.stock).toInt().coerceAtLeast(0)
        StockReportRow(
            productId = row.productId,
            stock = row.stock,
            stockValue = row.stockValue,
            qtySold30 = row.qtySold30,
            daylySales = daily,
            coverDays = cover,
            suggestedQty = suggested,
            isDead = row.qtySold60 == 0 && row.stock > 0
        )
    }.sortedByDescending { it.qtySold30 }
}
