package com.braveboy.resto.domain.report

import com.braveboy.resto.domain.money.Money
import com.braveboy.resto.domain.quantity.Quantity
import kotlin.math.ceil

/**
 * گزارش‌های حسابداری نسخهٔ ۲ (بخش ۷ و ۹ سند) — منطق خالص و تست‌پذیر.
 *
 * قاعده‌ها: مالیات در سود نمی‌آید؛ سود منفی منفی می‌ماند؛ میانگین قیمت فروش وزنی و
 * پس از تخفیف است؛ هیچ Double در مبالغ (Double فقط برای حاشیه، مقدار غیرصحیح و پوشش نمایشی).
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

/** تجمیع فروش یک کالا در یک بازه (مقدار بر حسب واحد پایهٔ کالا). */
data class ProductSalesAgg(
    val productId: String,
    val qty: Double,
    val netRevenue: Long,
    val discountTotal: Long,
    val taxTotal: Long,
    val cogs: Long
) {
    constructor(
        productId: String,
        qty: Int,
        netRevenue: Long,
        discountTotal: Long,
        taxTotal: Long,
        cogs: Long
    ) : this(productId, qty.toDouble(), netRevenue, discountTotal, taxTotal, cogs)
}

/** تجمیع خرید یک کالا در یک بازه (مقدار بر حسب واحد پایهٔ کالا). */
data class ProductPurchaseAgg(
    val productId: String,
    val qty: Double,
    val minCost: Long,
    val maxCost: Long,
    val avgCost: Long
) {
    constructor(
        productId: String,
        qty: Int,
        minCost: Long,
        maxCost: Long,
        avgCost: Long
    ) : this(productId, qty.toDouble(), minCost, maxCost, avgCost)
}

data class ProductReportRow(
    val productId: String,
    val qtySold: Double,
    val netRevenue: Long,
    val avgSalePrice: Long,
    val discountTotal: Long,
    val taxTotal: Long,
    val cogs: Long,
    val profit: Long,
    val marginPercent: Double?,
    val purchaseQty: Double,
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
            val qtyMicros = Quantity.toMicros(row.qty)
            val avgSale = if (qtyMicros > 0L) {
                Money.roundMulDiv(row.netRevenue, Quantity.SCALE, qtyMicros)
            } else 0L
            ProductReportRow(
                productId = row.productId,
                qtySold = row.qty,
                netRevenue = row.netRevenue,
                avgSalePrice = avgSale,
                discountTotal = row.discountTotal,
                taxTotal = row.taxTotal,
                cogs = row.cogs,
                profit = profit,
                marginPercent = margin,
                purchaseQty = purchase?.qty ?: 0.0,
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
    val stock: Double,
    val stockValue: Long,
    val qtySold30: Double,
    val qtySold60: Double
) {
    constructor(
        productId: String,
        stock: Int,
        stockValue: Long,
        qtySold30: Int,
        qtySold60: Int
    ) : this(productId, stock.toDouble(), stockValue, qtySold30.toDouble(), qtySold60.toDouble())
}

data class StockReportRow(
    val productId: String,
    val stock: Double,
    val stockValue: Long,
    val qtySold30: Double,
    val daylySales: Double,
    val coverDays: Double?,
    val suggestedQty: Double,
    val isDead: Boolean
)

object StockReportBuilder {

    fun build(rows: List<StockAgg>, targetCoverDays: Int): List<StockReportRow> = rows.map { row ->
        val daily = row.qtySold30 / 30.0
        val cover = if (daily <= 0.0) null else row.stock / daily
        val suggested = if (daily <= 0.0) 0.0
        else ceil(daily * targetCoverDays - row.stock).coerceAtLeast(0.0)
        StockReportRow(
            productId = row.productId,
            stock = row.stock,
            stockValue = row.stockValue,
            qtySold30 = row.qtySold30,
            daylySales = daily,
            coverDays = cover,
            suggestedQty = suggested,
            isDead = row.qtySold60 <= 0.0 && row.stock > 0.0
        )
    }.sortedByDescending { it.qtySold30 }
}
