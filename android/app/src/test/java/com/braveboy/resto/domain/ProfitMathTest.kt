package com.braveboy.resto.domain

import com.braveboy.resto.domain.money.MoneyAdapter
import com.braveboy.resto.domain.report.CostLine
import com.braveboy.resto.domain.report.ProfitMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** فاز ۰ سند پیاده‌سازی: یک فرمول سود برای داشبورد و گزارش، بدون عدد ساختگی و بدون کف صفر. */
class ProfitMathTest {

    private val costs = mapOf("cake" to 102_000L, "coffee" to 80_000L)

    @Test
    fun `cogs uses recorded purchase cost only`() {
        val result = ProfitMath.cogs(
            lines = listOf(CostLine("cake", 3), CostLine("coffee", 2)),
            costByProductId = costs
        )

        assertEquals(466_000L, result.cogsToman) // ۳×۱۰۲٬۰۰۰ + ۲×۸۰٬۰۰۰
        assertTrue(result.isComplete)
        assertEquals(2, result.pricedLines)
    }

    @Test
    fun `missing or zero cost is flagged instead of invented`() {
        val result = ProfitMath.cogs(
            lines = listOf(CostLine("cake", 1), CostLine("unknown", 5), CostLine("zero", 2)),
            costByProductId = costs + mapOf("zero" to 0L)
        )

        assertEquals(102_000L, result.cogsToman)
        assertEquals(2, result.unpricedLines)
        assertFalse(result.isComplete)
    }

    @Test
    fun `negative gross profit is not clamped to zero`() {
        assertEquals(-50_000L, ProfitMath.grossProfit(revenue = 1_000_000L, cogs = 1_050_000L))
    }

    @Test
    fun `net profit matches the document scenario`() {
        val netProfit = ProfitMath.netProfit(
            revenue = 3_848_100L,
            cogs = 2_832_000L,
            operatingExpenses = 5_500_000L
        )

        assertEquals(-4_483_900L, netProfit)
        assertEquals(-4_483_900.0, MoneyAdapter.toDouble(netProfit), 0.0)
    }

    @Test
    fun `no sales means no cost and zero profit`() {
        val result = ProfitMath.cogs(emptyList(), costs)
        assertEquals(0L, result.cogsToman)
        assertTrue(result.isComplete)
        assertEquals(0L, ProfitMath.netProfit(0L, result.cogsToman, 0L))
    }
}
