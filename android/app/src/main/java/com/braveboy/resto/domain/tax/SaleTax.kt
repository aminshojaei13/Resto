package com.braveboy.resto.domain.tax

/**
 * قاعدهٔ واحد محاسبهٔ مالیات و مبالغ خط فروش برای POS، پیامک و گزارش‌ها.
 *
 * نرخ‌ها همیشه کسر (0.09 = ۹٪) هستند؛ مبالغ به تومان با دو رقم اعشار گرد می‌شوند.
 * هیچ مسیر فروشی نباید مالیات را خودش حدس بزند؛ نرخ باید از تنظیمات کسب‌وکار بیاید.
 */
object SaleTax {

    fun lineSubtotal(unitPrice: Double, quantity: Double): Double =
        round2(unitPrice * quantity)

    fun lineSubtotal(unitPrice: Double, quantity: Int): Double =
        lineSubtotal(unitPrice, quantity.toDouble())

    fun lineDiscount(subtotal: Double, discountPercent: Double): Double =
        round2(subtotal * (discountPercent / 100.0))

    fun lineTaxable(subtotal: Double, discount: Double): Double =
        round2(subtotal - discount)

    /** مالیات یک خط؛ `rateFraction` مثل 0.09 برای ۹٪. */
    fun lineTax(taxableAmount: Double, rateFraction: Double): Double =
        round2(taxableAmount * rateFraction)

    /** تبدیل نرخ درصدی تنظیمات (مثلاً 9.0) به کسر (0.09). */
    fun percentToFraction(percent: Double): Double = percent / 100.0

    private fun round2(value: Double): Double = Math.round(value * 100.0) / 100.0
}
