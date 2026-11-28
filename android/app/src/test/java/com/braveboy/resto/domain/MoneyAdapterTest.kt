package com.braveboy.resto.domain

import com.braveboy.resto.domain.money.MoneyAdapter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

/** مرز Double → Long: قاعدهٔ گرد کردن و تبدیل درصد. */
class MoneyAdapterTest {

    @Test
    fun `whole tomans pass through unchanged`() {
        assertEquals(153_000L, MoneyAdapter.toLong(153_000.0))
        assertEquals(0L, MoneyAdapter.toLong(0.0))
        assertEquals(153_000.0, MoneyAdapter.toDouble(153_000L), 0.0)
    }

    @Test
    fun `halves round away from zero`() {
        assertEquals(1_501L, MoneyAdapter.toLong(1_500.5))
        assertEquals(-1_501L, MoneyAdapter.toLong(-1_500.5))
        assertEquals(99_999L, MoneyAdapter.toLong(99_999.4))
    }

    @Test
    fun `non finite amounts are refused at the boundary`() {
        assertThrows(IllegalArgumentException::class.java) { MoneyAdapter.toLong(Double.NaN) }
        assertThrows(IllegalArgumentException::class.java) { MoneyAdapter.toLong(Double.POSITIVE_INFINITY) }
        assertThrows(IllegalArgumentException::class.java) { MoneyAdapter.toLong(Double.NEGATIVE_INFINITY) }
    }

    @Test
    fun `percent converts to basis points`() {
        assertEquals(900, MoneyAdapter.percentToBasisPoints(9.0))
        assertEquals(1_000, MoneyAdapter.percentToBasisPoints(10.0))
        assertEquals(950, MoneyAdapter.percentToBasisPoints(9.5))
        assertEquals(0, MoneyAdapter.percentToBasisPoints(0.0))
        assertEquals(9.0, MoneyAdapter.basisPointsToPercent(900), 0.0)
    }

    @Test
    fun `margin percent is display only and null without revenue`() {
        assertEquals(-1.1652, MoneyAdapter.marginPercent(-4_483_900L, 3_848_100L)!!, 0.0001)
        assertNull(MoneyAdapter.marginPercent(1_000L, 0L))
    }

    @Test
    fun `tax fraction converts to basis points (P1-01 regression)`() {
        assertEquals(900, MoneyAdapter.fractionToBasisPoints(0.09))
        assertEquals(1500, MoneyAdapter.fractionToBasisPoints(0.15))
        assertEquals(0, MoneyAdapter.fractionToBasisPoints(0.0))
        // ۹٪ به‌عنوان درصد و کسر مقدار متفاوتی می‌دهد؛ مسیر کسر باید همیشه ۹۰۰ بدهد
        assertEquals(9, MoneyAdapter.percentToBasisPoints(0.09))
    }
}
