package com.braveboy.resto.domain

import com.braveboy.resto.domain.invoice.Discount
import com.braveboy.resto.domain.invoice.InvoiceCalculator
import com.braveboy.resto.domain.invoice.LineAmounts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** تست ۲ و ۸ سند پیاده‌سازی — جمع فاکتور و سازگاری جمع‌ها. */
class InvoiceTotalsTest {

    private fun line(qty: Int, price: Long, cost: Long): LineAmounts =
        InvoiceCalculator.calcLine(qty, price, Discount.NONE, 0, cost)

    @Test
    fun `scenario four totals match the product document`() {
        val lines = listOf(
            line(20, 120_000L, 90_000L),
            line(5, 153_000L, 102_000L),
            line(2, 135_000L, 108_000L)
        )
        val totals = InvoiceCalculator.calcInvoice(
            lines = lines,
            docDiscount = Discount.NONE,
            taxMode = "DOCUMENT",
            docTaxRateBp = 0,
            shipping = 0L,
            roundingStep = 1L
        )

        assertEquals(3_435_000L, lines.sumOf { it.lineTotal })
        assertEquals(3_435_000L, totals.total)
        assertEquals(2_526_000L, 20L * 90_000L + 5L * 102_000L + 2L * 108_000L)
        assertEquals(909_000L, totals.subtotal - (20L * 90_000L + 5L * 102_000L + 2L * 108_000L))
    }

    /** AC12: با ۵۰ ترکیب تصادفی، جمع اقلام با مبلغ نهایی می‌خواند و مبلغ مضرب گام گرد کردن است. */
    @Test
    fun `fifty random invoices keep line totals and grand total consistent`() {
        val random = Random(42)
        repeat(50) { iteration ->
            val qty = random.nextInt(1, 21)
            val unitPrice = random.nextInt(1_000, 500_001).toLong()
            val unitCost = random.nextInt(10_000, 200_001).toLong()
            val lineTaxRateBp = if (random.nextBoolean()) 900 else 0
            val taxMode = if (random.nextBoolean()) "DOCUMENT" else "LINE"
            val docTaxRateBp = if (taxMode == "DOCUMENT") lineTaxRateBp else 0

            val lineDiscount = when (random.nextInt(3)) {
                0 -> Discount.NONE
                1 -> Discount.percent(random.nextInt(0, 2_001))
                else -> Discount.amount(random.nextInt(0, 200_001).toLong())
            }
            val line = InvoiceCalculator.calcLine(
                qty = qty,
                unitPrice = unitPrice,
                discount = lineDiscount,
                taxRateBp = if (taxMode == "LINE") lineTaxRateBp else 0,
                unitCost = unitCost
            )

            val docDiscount = when (random.nextInt(3)) {
                0 -> Discount.NONE
                1 -> Discount.percent(random.nextInt(0, 1_001))
                else -> Discount.amount(random.nextInt(0, 300_001).toLong())
            }
            val shipping = random.nextInt(0, 50_001).toLong()
            val step = listOf(1L, 1_000L, 5_000L)[random.nextInt(3)]

            val totals = InvoiceCalculator.calcInvoice(
                lines = listOf(line),
                docDiscount = docDiscount,
                taxMode = taxMode,
                docTaxRateBp = docTaxRateBp,
                shipping = shipping,
                roundingStep = step
            )

            val docTax = if (taxMode == "DOCUMENT") totals.taxAmount else 0L
            val expectedTotal = line.lineTotal - totals.docDiscountAmount + shipping + docTax

            assertEquals(
                "iteration $iteration: total must equal line total minus discount plus tax plus shipping",
                expectedTotal + totals.roundingAdjustment,
                totals.total
            )
            assertEquals(0L, totals.total % step)
            if (step == 1L) {
                assertEquals(0L, totals.roundingAdjustment)
                assertEquals(expectedTotal, totals.total)
            }
            assertTrue(totals.docDiscountAmount <= line.netAmount)
            assertTrue(totals.total >= 0L)
        }
    }
}
