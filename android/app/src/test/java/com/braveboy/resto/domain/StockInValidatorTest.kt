package com.braveboy.resto.domain

import com.braveboy.resto.domain.inventory.StockInCommand
import com.braveboy.resto.domain.inventory.StockInValidator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** تست ۱۰ سند: ورود کالا بدون بهای خرید یا بدون قیمت فروش مجاز نیست. */
class StockInValidatorTest {

    private fun command(qty: Int = 5, unitCost: Long = 1_000, salePrice: Long = 1_000) =
        StockInCommand(
            productId = "p1",
            warehouseId = "w1",
            qty = qty,
            unitCostToman = unitCost,
            salePriceToman = salePrice
        )

    @Test
    fun `valid stock in passes`() {
        StockInValidator.validate(command())
        assertTrue(StockInValidator.isValid(command()))
    }

    @Test
    fun `stock in without purchase cost is rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            StockInValidator.validate(command(unitCost = 0))
        }
        assertFalse(StockInValidator.isValid(command(unitCost = 0)))
    }

    @Test
    fun `stock in without sale price is rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            StockInValidator.validate(command(salePrice = 0))
        }
        assertFalse(StockInValidator.isValid(command(salePrice = 0)))
    }

    @Test
    fun `zero or negative quantity is rejected`() {
        assertThrows(IllegalArgumentException::class.java) { StockInValidator.validate(command(qty = 0)) }
        assertThrows(IllegalArgumentException::class.java) { StockInValidator.validate(command(qty = -3)) }
    }

    @Test
    fun `blank product or warehouse is rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            StockInValidator.validate(command().copy(productId = " "))
        }
        assertThrows(IllegalArgumentException::class.java) {
            StockInValidator.validate(command().copy(warehouseId = ""))
        }
    }
}
