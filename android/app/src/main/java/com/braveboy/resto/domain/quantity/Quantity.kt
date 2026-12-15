package com.braveboy.resto.domain.quantity

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * دقت ثابت مقادیر (۴ رقم اعشار = ۱۰٬۰۰۰ میکروواحد در هر ۱ واحد).
 *
 * دلیل انتخاب مقیاس ۴ رقمی:
 * - ۱ مثقال = ۴.۶۰۸ گرم (۳ رقم اعشار دقیق)
 * - نیم مثقال = ۲.۳۰۴ گرم (۳ رقم اعشار دقیق)
 * - ۱ سوت = ۰.۰۰۱ گرم (۳ رقم اعشار دقیق)
 * - ۱ گرم در مبنای کیلوگرم = ۰.۰۰۱ کیلوگرم
 * - ۱ گرم در مبنای تن = ۰.۰۰۰۰۰۱ (اگر پایه کیلوگرم باشد ۴ رقم تا ۱۰۰ گرم و اگر پایه گرم باشد تا ۱٬۰۰۰٬۰۰۰ تن دقیق در Long جا می‌شود).
 */
object Quantity {

    const val SCALE: Long = 10_000L
    const val DECIMAL_PLACES: Int = 4

    fun toMicros(value: Double): Long {
        require(!value.isNaN() && !value.isInfinite()) { "quantity must be finite, was $value" }
        return BigDecimal.valueOf(value)
            .movePointRight(DECIMAL_PLACES)
            .setScale(0, RoundingMode.HALF_UP)
            .longValueExact()
    }

    fun fromMicros(micros: Long): Double =
        BigDecimal.valueOf(micros)
            .movePointLeft(DECIMAL_PLACES)
            .stripTrailingZeros()
            .toDouble()

    fun add(a: Double, b: Double): Double =
        BigDecimal.valueOf(a).add(BigDecimal.valueOf(b))
            .setScale(DECIMAL_PLACES, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toDouble()

    fun subtract(a: Double, b: Double): Double =
        BigDecimal.valueOf(a).subtract(BigDecimal.valueOf(b))
            .setScale(DECIMAL_PLACES, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toDouble()

    fun multiply(a: Double, b: Double): Double =
        BigDecimal.valueOf(a).multiply(BigDecimal.valueOf(b))
            .setScale(DECIMAL_PLACES, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toDouble()

    fun divide(a: Double, b: Double): Double {
        if (b == 0.0) return 0.0
        return BigDecimal.valueOf(a)
            .divide(BigDecimal.valueOf(b), DECIMAL_PLACES, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toDouble()
    }

    /** تشخیص اینکه عدد عملاً صحیح است (مثلاً 2.0000). */
    fun isWholeNumber(value: Double): Boolean =
        toMicros(value) % SCALE == 0L

    /**
     * پارس ورودی عددی اعشاری با پشتیبانی از ارقام فارسی/عربی و ممیزهای `/`, `٫`, `.`
     */
    fun parseDecimal(raw: String): Double? {
        val normalized = normalizeDecimalInput(raw)
        if (normalized.isBlank() || normalized == ".") return null
        return normalized.toDoubleOrNull()?.takeIf { !it.isNaN() && !it.isInfinite() }
    }

    /** پاک‌سازی ورودی کاربر هنگام تایپ مقدار اعشاری (حداکثر یک ممیز و ۴ رقم اعشار). */
    fun normalizeDecimalInput(raw: String): String {
        val sb = StringBuilder()
        var hasDot = false
        var decimals = 0
        for (ch in raw) {
            val mapped = when (ch) {
                in '0'..'9' -> ch
                in '۰'..'۹' -> ('0' + (ch - '۰'))
                in '٠'..'٩' -> ('0' + (ch - '٠'))
                '.', '٫', '/' -> if (!hasDot) {
                    hasDot = true
                    if (sb.isEmpty()) sb.append('0')
                    '.'
                } else null
                else -> null
            }
            if (mapped != null) {
                if (mapped != '.' && hasDot) {
                    if (decimals >= DECIMAL_PLACES) continue
                    decimals++
                }
                sb.append(mapped)
            }
        }
        return sb.toString()
    }
}
