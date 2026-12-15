package com.braveboy.resto.domain

import com.braveboy.resto.domain.pricing.PricingEngine
import com.braveboy.resto.domain.pricing.SalePriceMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/** بخش ۷٫۱ سند پیاده‌سازی — قیمت فروش پیشنهادی. */
class PricingEngineTest {

    @Test
    fun `manual mode leaves the decision to the user`() {
        assertEquals(0L, PricingEngine.suggestSalePrice(102_000L, SalePriceMode.MANUAL, 5_000L))
    }

    @Test
    fun `layer only mode returns the landed cost`() {
        assertEquals(102_000L, PricingEngine.suggestSalePrice(102_000L, SalePriceMode.LAYER_ONLY, 0L))
    }

    @Test
    fun `fifty percent markup on cake matches the document scenario`() {
        // ۱۰۲٬۰۰۰ + ۵۰٪ = ۱۵۳٬۰۰۰ (سناریوی بخش ۱۸)
        assertEquals(153_000L, PricingEngine.suggestSalePrice(102_000L, SalePriceMode.MARKUP_PERCENT, 5_000L))
    }

    @Test
    fun `markup percent rounds up to the nearest thousand`() {
        // ۱۰۳٬۰۰۰ × ۱٫۵ = ۱۵۴٬۵۰۰ ⇒ ۱۵۵٬۰۰۰ با گرد کردن نیم‌به‌بالا
        assertEquals(155_000L, PricingEngine.suggestSalePrice(103_000L, SalePriceMode.MARKUP_PERCENT, 5_000L))
    }

    @Test
    fun `markup percent accepts non round rates`() {
        // ۱۰۰٬۰۰۰ × ۱٫۳۳۳۳ = ۱۳۳٬۳۳۰ ⇒ ۱۳۳٬۰۰۰
        assertEquals(133_000L, PricingEngine.suggestSalePrice(100_000L, SalePriceMode.MARKUP_PERCENT, 3_333L))
    }

    @Test
    fun `markup amount adds tomans and still rounds`() {
        assertEquals(117_000L, PricingEngine.suggestSalePrice(102_000L, SalePriceMode.MARKUP_AMOUNT, 15_000L))
        // ۱۰۰٬۰۰۰ + ۱٬۲۳۴ = ۱۰۱٬۲۳۴ ⇒ ۱۰۱٬۰۰۰
        assertEquals(101_000L, PricingEngine.suggestSalePrice(100_000L, SalePriceMode.MARKUP_AMOUNT, 1_234L))
    }

    @Test
    fun `roundTo one keeps the exact suggestion and zero-cost is allowed`() {
        assertEquals(101_234L, PricingEngine.suggestSalePrice(100_000L, SalePriceMode.MARKUP_AMOUNT, 1_234L, roundTo = 1L))
        assertEquals(0L, PricingEngine.suggestSalePrice(0L, SalePriceMode.MARKUP_PERCENT, 5_000L))
    }

    @Test
    fun `negative landed cost is rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            PricingEngine.suggestSalePrice(-1_000L, SalePriceMode.MARKUP_PERCENT, 5_000L)
        }
    }
}
