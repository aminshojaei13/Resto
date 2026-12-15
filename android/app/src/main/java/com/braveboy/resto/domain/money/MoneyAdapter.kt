package com.braveboy.resto.domain.money

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * مرز data → domain.
 *
 * اپ مبالغ را Double نگه می‌دارد (`ProductEntity.price`، `CartItemEntity.price`، `SalesOrderEntity.totalAmount`)،
 * اما موتور مالی فقط Long تومان و نرخ basis point می‌شناسد. این adapter تنها جای تبدیل است،
 * با یک قاعدهٔ واحد: گرد کردن نیم‌به‌بالا به نزدیک‌ترین تومان.
 */
object MoneyAdapter {

    fun toLong(amount: Double): Long {
        requireFinite(amount)
        val rounded = BigDecimal.valueOf(amount).setScale(0, RoundingMode.HALF_UP)
        return try {
            rounded.longValueExact()
        } catch (error: ArithmeticException) {
            throw IllegalArgumentException("amount out of range: $amount", error)
        }
    }

    fun toDouble(amount: Long): Double = amount.toDouble()

    /** ۹٪ ⇒ 900 */
    fun percentToBasisPoints(percent: Double): Int {
        requireFinite(percent)
        return try {
            BigDecimal.valueOf(percent).movePointRight(2).setScale(0, RoundingMode.HALF_UP).intValueExact()
        } catch (error: ArithmeticException) {
            throw IllegalArgumentException("percent out of range: $percent", error)
        }
    }

    /**
     * نرخ مالیات به صورت کسر (۰٫۰۹ = ۹٪) ⇒ 900 bp.
     * P1-01: نرخ مالیات POS و سبد به صورت کسر ذخیره می‌شود؛ استفادهٔ مستقیم از percentToBasisPoints
     * آن را ۱۰۰ برابر کوچک‌تر (۰٫۰۹٪) ثبت می‌کرد.
     */
    fun fractionToBasisPoints(fraction: Double): Int {
        requireFinite(fraction)
        return try {
            BigDecimal.valueOf(fraction).movePointRight(4).setScale(0, RoundingMode.HALF_UP).intValueExact()
        } catch (error: ArithmeticException) {
            throw IllegalArgumentException("fraction out of range: $fraction", error)
        }
    }

    fun basisPointsToPercent(basisPoints: Int): Double = basisPoints / 100.0

    /** فقط نمایش؛ هیچ عدد مالی از این مسیر ساخته نمی‌شود. */
    fun marginPercent(profit: Long, revenue: Long): Double? =
        if (revenue == 0L) null else profit.toDouble() / revenue.toDouble()

    private fun requireFinite(value: Double) {
        require(!value.isNaN() && !value.isInfinite()) { "value must be finite, was $value" }
    }
}
