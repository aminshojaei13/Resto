package com.braveboy.resto.domain

import com.braveboy.resto.domain.inventory.InsufficientStockException
import com.braveboy.resto.domain.inventory.Layer
import com.braveboy.resto.domain.inventory.LayerAllocator
import com.braveboy.resto.domain.invoice.Discount
import com.braveboy.resto.domain.invoice.InvoiceCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/** تست ۵ و ۶ سند پیاده‌سازی — تخصیص FIFO و پایداری تاریخی. */
class LayerAllocatorTest {

    private val layerA = Layer(id = "A", receivedAt = 1_760_000_000_000, remaining = 20, unitCost = 90_000L, salePrice = 120_000L)
    private val layerB = Layer(id = "B", receivedAt = 1_760_300_000_000, remaining = 10, unitCost = 102_000L, salePrice = 153_000L)

    @Test
    fun `allocating twenty five units crosses from the old layer into the new one`() {
        val allocations = LayerAllocator.allocate(listOf(layerB, layerA), 25)

        assertEquals(2, allocations.size)
        assertEquals("A", allocations[0].layerId)
        assertEquals(20.0, allocations[0].qty, 0.0001)
        assertEquals(90_000L, allocations[0].unitCost)
        assertEquals("B", allocations[1].layerId)
        assertEquals(5.0, allocations[1].qty, 0.0001)
        assertEquals(102_000L, allocations[1].unitCost)
    }

    @Test
    fun `allocating ten units stays inside the oldest layer`() {
        val allocations = LayerAllocator.allocate(listOf(layerA, layerB), 10)

        assertEquals(1, allocations.size)
        assertEquals("A", allocations.single().layerId)
        assertEquals(10.0, allocations.single().qty, 0.0001)
    }

    @Test
    fun `allocating more than the stock throws`() {
        assertThrows(InsufficientStockException::class.java) {
            LayerAllocator.allocate(listOf(layerA, layerB), 31, productId = "cake")
        }
    }

    @Test
    fun `after consuming twenty and five, stock is five units worth five hundred ten thousand`() {
        val remaining = listOf(
            layerA.copy(remaining = 0.0),
            layerB.copy(remaining = 5.0)
        )

        assertEquals(5.0, LayerAllocator.totalRemaining(remaining), 0.0001)
        assertEquals(510_000L, LayerAllocator.totalValue(remaining))
    }

    /** AC2: تغییر بهای خرید، سود فاکتور صادرشدهٔ قبلی را تغییر نمی‌دهد. */
    @Test
    fun `a later purchase never rewrites the profit of an issued sale`() {
        val allocation = LayerAllocator.allocate(listOf(layerA, layerB), 20).single()
        val line = InvoiceCalculator.calcLine(
            qty = allocation.qty,
            unitPrice = 120_000L,
            discount = Discount.NONE,
            taxRateBp = 0,
            unitCost = allocation.unitCost
        )
        assertEquals(600_000L, line.marginAmount)

        // لایهٔ جدید با بهای ۱۵۰٬۰۰۰ می‌رسد؛ ردیف قبلی بهای قفل‌شدهٔ خودش را دارد.
        val expensiveLayer = Layer(id = "C", receivedAt = 1_760_600_000_000, remaining = 50, unitCost = 150_000L, salePrice = 200_000L)
        val recomputedWithNewCost = InvoiceCalculator.calcLine(
            qty = 20,
            unitPrice = 120_000L,
            discount = Discount.NONE,
            taxRateBp = 0,
            unitCost = expensiveLayer.unitCost
        )

        assertEquals(600_000L, line.marginAmount)
        assertEquals(-600_000L, recomputedWithNewCost.marginAmount)
    }
}
