package com.braveboy.resto.domain.money

/**
 * پول، درصد و گرد کردن — تنها منبع عملیات عددی مالی.
 * قاعدهٔ سند: هیچ Double در مسیر پول؛ همه‌چیز Long تومان.
 */
object Money {

    private val PERSIAN_DIGITS = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

    /** تقسیم با گرد کردن نیم‌به‌بالا، مقاوم به علامت. */
    fun roundDiv(value: Long, divisor: Long): Long {
        require(divisor > 0) { "divisor must be positive" }
        val negative = value < 0
        val abs = if (negative) -value else value
        val q = (abs + divisor / 2) / divisor
        return if (negative) -q else q
    }

    /** نرخ‌ها همیشه basis point: ۹٪ = 900 */
    fun percentOf(amount: Long, rateBp: Int): Long = roundDiv(amount * rateBp, 10_000)

    fun roundTo(amount: Long, step: Long): Long =
        if (step <= 1) amount else roundDiv(amount, step) * step

    /** نمایش فارسی: ۱۸٬۴۰۰٬۰۰۰ و منفی: −۱٬۲۰۰ */
    fun format(amount: Long): String {
        val negative = amount < 0
        val digits = (if (negative) -amount else amount).toString()
        val grouped = StringBuilder(digits.length + digits.length / 3)
        for ((index, ch) in digits.withIndex()) {
            if (index > 0 && (digits.length - index) % 3 == 0) grouped.append('٬')
            grouped.append(ch)
        }
        val persian = buildString(grouped.length) {
            for (ch in grouped) append(if (ch in '0'..'9') PERSIAN_DIGITS[ch - '0'] else ch)
        }
        return if (negative) "−$persian" else persian
    }
}
