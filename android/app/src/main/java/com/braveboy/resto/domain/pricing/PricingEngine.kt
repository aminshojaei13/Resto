package com.braveboy.resto.domain.pricing

import com.braveboy.resto.domain.money.Money

enum class SalePriceMode { MANUAL, MARKUP_PERCENT, MARKUP_AMOUNT, LAYER_ONLY }

/**
 * پیشنهاد قیمت فروش. خروجی همیشه قابل ویرایش است؛ اگر کاربر عوضش کند
 * priceSource در لایهٔ فروش EDITED می‌شود.
 */
object PricingEngine {

    fun suggestSalePrice(
        landedUnitCost: Long,
        mode: SalePriceMode,
        markupValue: Long,
        roundTo: Long = 1_000
    ): Long {
        require(landedUnitCost >= 0) { "landedUnitCost must not be negative" }
        return when (mode) {
            SalePriceMode.MANUAL -> 0L
            SalePriceMode.LAYER_ONLY -> landedUnitCost
            SalePriceMode.MARKUP_PERCENT ->
                Money.roundTo(landedUnitCost + Money.percentOf(landedUnitCost, markupValue.toInt()), roundTo)
            SalePriceMode.MARKUP_AMOUNT ->
                Money.roundTo(landedUnitCost + markupValue, roundTo)
        }
    }
}
