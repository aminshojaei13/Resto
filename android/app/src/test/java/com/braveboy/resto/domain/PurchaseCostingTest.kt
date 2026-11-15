package com.braveboy.resto.domain

import com.braveboy.resto.domain.invoice.PurchaseCosting
import com.braveboy.resto.domain.invoice.PurchaseLineInput
import org.junit.Assert.assertEquals
import org.junit.Test

/** تست ۳ و ۴ سند پیاده‌سازی — بهای واقعی و تخصیص کرایه. */
class PurchaseCostingTest {

    @Test
    fun `landed unit cost includes shipping share`() {
        val line = PurchaseLineInput(qty = 10, unitCost = 100_000L)
        val share = PurchaseCosting.allocateShipping(listOf(line), 20_000L).single()

        assertEquals(20_000L, share)
        assertEquals(102_000L, PurchaseCosting.landedUnitCost(line, share))
    }

    @Test
    fun `shipping is allocated by value and the remainder lands on the last line`() {
        val lines = listOf(
            PurchaseLineInput(qty = 100, unitCost = 10_000L),   // 1,000,000
            PurchaseLineInput(qty = 30, unitCost = 19_000L),    //   570,000
            PurchaseLineInput(qty = 17, unitCost = 24_000L)     //   408,000
        )

        val shares = PurchaseCosting.allocateShipping(lines, 20_000L)

        assertEquals(listOf(10_111L, 5_763L, 4_126L), shares)
        assertEquals(20_000L, shares.sum())
    }

    @Test
    fun `line discount lowers the landed cost`() {
        val line = PurchaseLineInput(qty = 10, unitCost = 100_000L, discountAmount = 50_000L)
        val share = PurchaseCosting.allocateShipping(listOf(line), 0L).single()

        assertEquals(0L, share)
        assertEquals(95_000L, PurchaseCosting.landedUnitCost(line, share))
    }
}
