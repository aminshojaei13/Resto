package com.braveboy.resto.domain

import com.braveboy.resto.data.adapter.CartPricingAdapter
import com.braveboy.resto.data.local.db.entity.CartItemEntity
import org.junit.Assert.assertEquals
import org.junit.Test

/** پل سبد واقعی اپ (Double) به موتور مالی (Long). */
class CartPricingAdapterTest {

    private fun item(
        price: Double,
        quantity: Int,
        discountPercent: Double = 0.0,
        taxRate: Double = 0.0
    ) = CartItemEntity(
        id = "cart-1",
        orgId = "org-1",
        storeId = "store-1",
        productId = "p-cake",
        variantId = null,
        productName = "کیک شکلاتی",
        variantName = null,
        sku = "CAKE-01",
        barcode = "6260000000011",
        price = price,
        quantity = quantity.toDouble(),
        discountPercent = discountPercent,
        taxRate = taxRate,
        imageUrl = ""
    )

    @Test
    fun `cart item matches the document line scenario`() {
        val line = CartPricingAdapter.toLineAmounts(
            item = item(price = 153_000.0, quantity = 3, discountPercent = 10.0, taxRate = 0.09),
            unitCostToman = 102_000L
        )

        assertEquals(45_900L, line.discountAmount)
        assertEquals(413_100L, line.netAmount)
        assertEquals(37_179L, line.taxAmount)
        assertEquals(450_279L, line.lineTotal)
        assertEquals(107_100L, line.marginAmount)
    }

    @Test
    fun `cart item without discount or tax is a plain multiplication`() {
        val line = CartPricingAdapter.toLineAmounts(
            item = item(price = 120_000.0, quantity = 20),
            unitCostToman = 90_000L
        )

        assertEquals(0L, line.discountAmount)
        assertEquals(0L, line.taxAmount)
        assertEquals(2_400_000L, line.lineTotal)
        assertEquals(600_000L, line.marginAmount)
    }
}
