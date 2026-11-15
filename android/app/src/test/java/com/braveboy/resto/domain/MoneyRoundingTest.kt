package com.braveboy.resto.domain

import com.braveboy.resto.domain.money.Money
import org.junit.Assert.assertEquals
import org.junit.Test

/** تست ۷ سند پیاده‌سازی — گرد کردن و درصد. */
class MoneyRoundingTest {

    @Test
    fun `percentOf uses basis points and half-up rounding`() {
        assertEquals(41_310L, Money.percentOf(459_000L, 900))
    }

    @Test
    fun `roundTo snaps to the requested step`() {
        assertEquals(1_496_000L, Money.roundTo(1_496_400L, 1_000L))
    }

    @Test
    fun `roundDiv keeps the sign`() {
        assertEquals(-4L, Money.roundDiv(-7L, 2L))
        assertEquals(4L, Money.roundDiv(7L, 2L))
    }

    @Test
    fun `format groups in threes with persian digits`() {
        assertEquals("۱۸٬۴۰۰٬۰۰۰", Money.format(18_400_000L))
        assertEquals("−۱٬۲۰۰", Money.format(-1_200L))
    }
}
