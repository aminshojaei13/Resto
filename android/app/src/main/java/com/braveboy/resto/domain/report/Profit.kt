package com.braveboy.resto.domain.report

import com.braveboy.resto.domain.money.Money
import com.braveboy.resto.domain.quantity.Quantity

/**
 * فرمول مشترک سود. داشبورد و گزارش‌ها باید از همین توابع استفاده کنند
 * تا دو عدد متفاوت برای یک کسب‌وکار نبینیم (فاز ۰ سند پیاده‌سازی، بند ۰٫۴).
 *
 * قاعده: `سود = فروش − بهای تمام‌شده − هزینه‌های جاری`، و سود منفی **منفی می‌ماند**.
 */
data class CostLine(
    val productId: String,
    val quantity: Double
) {
    constructor(productId: String, quantity: Int) : this(productId, quantity.toDouble())
}

data class CogsResult(
    val cogsToman: Long,
    /** تعداد قلم‌هایی که بهای خریدشان معلوم بود. */
    val pricedLines: Int,
    /** تعداد قلم‌هایی که بهای خریدشان معلوم نبود و در بهای تمام‌شده حساب نشدند. */
    val unpricedLines: Int
) {
    /** اگر حتی یک قلم بی‌بها باشد، سود «تخمینی» است و باید در UI علامت بخورد. */
    val isComplete: Boolean get() = unpricedLines == 0
}

object ProfitMath {

    /** بهای تمام‌شده از بهای ثبت‌شدهٔ هر کالا؛ هیچ عدد ساختگی (مثل ۷۰٪ قیمت فروش) ساخته نمی‌شود. */
    fun cogs(lines: List<CostLine>, costByProductId: Map<String, Long>): CogsResult {
        var cogs = 0L
        var priced = 0
        var unpriced = 0
        for (line in lines) {
            val unitCost = costByProductId[line.productId]
            if (unitCost == null || unitCost <= 0L) {
                unpriced++
                continue
            }
            cogs += Money.roundMulDiv(unitCost, Quantity.toMicros(line.quantity), Quantity.SCALE)
            priced++
        }
        return CogsResult(cogsToman = cogs, pricedLines = priced, unpricedLines = unpriced)
    }

    fun grossProfit(revenue: Long, cogs: Long): Long = revenue - cogs

    fun netProfit(revenue: Long, cogs: Long, operatingExpenses: Long): Long =
        revenue - cogs - operatingExpenses
}
