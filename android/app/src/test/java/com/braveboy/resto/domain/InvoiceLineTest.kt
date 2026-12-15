package com.braveboy.resto.domain

import com.braveboy.resto.domain.invoice.Discount
import com.braveboy.resto.domain.invoice.InvoiceCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

/** تست ۱ سند پیاده‌سازی — محاسبهٔ ردیف فروش. */
class InvoiceLineTest {

    @Test
    fun `line with ten percent discount and nine percent tax`() {
        val line = InvoiceCalculator.calcLine(
            qty = 3,
            unitPrice = 153_000L,
            discount = Discount.percent(1_000),
            taxRateBp = 900,
            unitCost = 102_000L
        )

        assertEquals(459_000L, 3L * 153_000L)          // gross
        assertEquals(45_900L, line.discountAmount)
        assertEquals(413_100L, line.netAmount)
        assertEquals(37_179L, line.taxAmount)
        assertEquals(450_279L, line.lineTotal)
        assertEquals(107_100L, line.marginAmount)
    }

    @Test
    fun `tax never enters the margin`() {
        val line = InvoiceCalculator.calcLine(
            qty = 3,
            unitPrice = 153_000L,
            discount = Discount.NONE,
            taxRateBp = 900,
            unitCost = 102_000L
        )

        assertEquals(459_000L, line.netAmount)
        assertEquals(41_310L, line.taxAmount)
        assertEquals(153_000L, line.marginAmount)
    }
}
