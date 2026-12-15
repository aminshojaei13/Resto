package com.braveboy.resto.domain

import com.braveboy.resto.domain.inventory.InitialLayerBackfill
import com.braveboy.resto.domain.inventory.StockSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** تست ۹ سند (سمت منطق خالص): بک‌فیل لایهٔ اولیه، یک‌بار و بدون تکرار. */
class InitialLayerBackfillTest {

    private fun snapshots() = listOf(
        StockSnapshot("p-stock", mapOf("w1" to 12), costPriceToman = 90_000, salePriceToman = 120_000),
        StockSnapshot("p-zero", mapOf("w1" to 0), costPriceToman = 50_000, salePriceToman = 70_000),
        StockSnapshot("p-nocost", mapOf("w1" to 4), costPriceToman = 0, salePriceToman = 0),
        StockSnapshot("p-two-warehouses", mapOf("w1" to 3, "w2" to 5), costPriceToman = 10_000, salePriceToman = 20_000)
    )

    @Test
    fun `each product with stock gets one layer per warehouse and the same quantity`() {
        val plans = InitialLayerBackfill.build(
            snapshots = snapshots(),
            productsWithLayers = emptySet(),
            newId = { productId, warehouseId -> "$productId-$warehouseId" }
        )

        assertEquals(4, plans.size) // p-stock، p-nocost و دو انبار p-two-warehouses
        val stockLayer = plans.single { it.productId == "p-stock" }
        assertEquals(12, stockLayer.qty)
        assertEquals(90_000L, stockLayer.unitCost)
        assertEquals(120_000L, stockLayer.listSalePrice)
        assertEquals(InitialLayerBackfill.NOTE, stockLayer.note)

        val twoWarehouses = plans.filter { it.productId == "p-two-warehouses" }
        assertEquals(2, twoWarehouses.size)
        assertEquals(8, twoWarehouses.sumOf { it.qty })
        assertEquals(setOf("w1", "w2"), twoWarehouses.map { it.warehouseId }.toSet())
    }

    @Test
    fun `zero stock products get no layer`() {
        val plans = InitialLayerBackfill.build(snapshots(), emptySet()) { p, w -> "$p-$w" }
        assertTrue(plans.none { it.productId == "p-zero" })
    }

    @Test
    fun `missing cost is replaced with one toman and flagged as estimated`() {
        val plans = InitialLayerBackfill.build(snapshots(), emptySet()) { p, w -> "$p-$w" }
        val layer = plans.single { it.productId == "p-nocost" }

        assertEquals(1L, layer.unitCost)
        assertEquals(1L, layer.listSalePrice)
        assertEquals(InitialLayerBackfill.ESTIMATED_NOTE, layer.note)
    }

    @Test
    fun `running twice creates no duplicate layer`() {
        val first = InitialLayerBackfill.build(snapshots(), emptySet()) { p, w -> "$p-$w" }
        val second = InitialLayerBackfill.build(
            snapshots = snapshots(),
            productsWithLayers = first.map { it.productId }.toSet(),
            newId = { p, w -> "$p-$w" }
        )

        assertTrue(second.isEmpty())
    }
}
