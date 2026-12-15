package com.braveboy.resto

import com.braveboy.resto.data.intake.DeterministicMessageParser
import com.braveboy.resto.data.model.CartItem
import com.braveboy.resto.data.model.Product
import com.braveboy.resto.domain.tax.SaleTax
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * P1-01: پیامک نباید مالیات ۹٪ ثابت داشته باشد و مبلغ پیش‌نمایش باید با مبلغ ثبت‌شدهٔ POS یکی باشد.
 */
class SmsTaxParityUnitTest {

    private val catalog = listOf(
        product("prod_cake", "کیک شکلاتی", 200000.0),
        product("prod_coffee", "قهوه اسپرسو", 95000.0)
    )

    private val message = "سفارش دارم:\n2 عدد کیک شکلاتی\n1 عدد قهوه اسپرسو"

    @Test
    fun zeroPercentVatProducesNoTaxAndTotalEqualsSubtotal() {
        val draft = DeterministicMessageParser.parse(message, catalog = catalog, taxRate = 0.0)

        assertEquals(495000.0, draft.subtotal, 0.01)
        assertEquals(0.0, draft.taxAmount, 0.01)
        assertEquals(495000.0, draft.grandTotal, 0.01)
    }

    @Test
    fun nineAndTenPercentVatAreAppliedFromSettings() {
        val nine = DeterministicMessageParser.parse(message, catalog = catalog, taxRate = 9.0)
        val ten = DeterministicMessageParser.parse(message, catalog = catalog, taxRate = 10.0)

        assertEquals(44550.0, nine.taxAmount, 0.01)
        assertEquals(539550.0, nine.grandTotal, 0.01)
        assertEquals(49500.0, ten.taxAmount, 0.01)
        assertEquals(544500.0, ten.grandTotal, 0.01)
    }

    @Test
    fun smsDraftTotalMatchesPosCartTotalForSameBasketAtEveryRate() {
        for (rate in listOf(0.0, 9.0, 10.0)) {
            val draft = DeterministicMessageParser.parse(message, catalog = catalog, taxRate = rate)
            // همان نگاشت پیش‌نمایش → سبد ثبت (MessagesViewModel.confirm...)
            val cart = draft.items.map { item ->
                CartItem(
                    orgId = "org", storeId = "store", productId = item.productId ?: "",
                    productName = item.productName, sku = item.sku ?: "", barcode = "",
                    price = item.unitPrice, quantity = item.quantity,
                    discountPercent = item.discountPercent,
                    taxRate = SaleTax.percentToFraction(draft.taxRate)
                )
            }
            val posTotal = cart.sumOf { it.total }
            val posTax = cart.sumOf { it.taxAmount }

            assertEquals("rate=$rate total", draft.grandTotal, posTotal, 0.01)
            assertEquals("rate=$rate tax", draft.taxAmount, posTax, 0.01)
        }
    }

    @Test
    fun lineTaxIsRoundedToTomanCents() {
        // 1/3 تومان مالیات باید دو رقم اعشار گرد شود، نه خطای ممیز شناور
        assertEquals(33.33, SaleTax.lineTax(100.0, 1.0 / 3.0), 0.001)
    }

    private fun product(id: String, name: String, price: Double) = Product(
        id = id,
        orgId = "org_test",
        sku = "SKU-$id",
        barcode = "0$id",
        name = name,
        description = "",
        price = price,
        costPrice = 0.0,
        category = "نوشیدنی",
        unit = "عدد",
        imageUrl = ""
    )
}
