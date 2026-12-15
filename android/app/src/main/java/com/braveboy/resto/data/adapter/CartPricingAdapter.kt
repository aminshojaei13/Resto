package com.braveboy.resto.data.adapter

import com.braveboy.resto.data.local.db.entity.CartItemEntity
import com.braveboy.resto.domain.invoice.Discount
import com.braveboy.resto.domain.invoice.InvoiceCalculator
import com.braveboy.resto.domain.invoice.LineAmounts
import com.braveboy.resto.domain.money.MoneyAdapter
import com.braveboy.resto.domain.quantity.Quantity

/**
 * پل دادهٔ واقعی سبد فروش به موتور مالی.
 *
 * `CartItemEntity` قیمت و درصدها را Double نگه می‌دارد؛ اینجا به Long تومان و basis point
 * تبدیل می‌شوند و محاسبه فقط با `InvoiceCalculator` انجام می‌شود — هیچ فرمولی اینجا نوشته نمی‌شود.
 * `unitCostToman` باید از لایهٔ مصرف‌شده بیاید (بهای قفل‌شده)، نه از قیمت فعلی کالا.
 */
object CartPricingAdapter {

    fun toLineAmounts(item: CartItemEntity, unitCostToman: Long): LineAmounts {
        val unitPrice = MoneyAdapter.toLong(item.price)
        require(unitPrice >= 0) { "unit price must not be negative: ${item.price}" }

        val discountBasisPoints = MoneyAdapter.percentToBasisPoints(item.discountPercent)
        val discount = if (discountBasisPoints > 0) Discount.percent(discountBasisPoints) else Discount.NONE
        val taxRateBasisPoints = MoneyAdapter.fractionToBasisPoints(item.taxRate)

        return InvoiceCalculator.calcLine(
            qty = item.quantity,
            unitPrice = unitPrice,
            discount = discount,
            taxRateBp = taxRateBasisPoints,
            unitCost = unitCostToman,
            baseQty = Quantity.multiply(item.quantity, item.conversionToBase)
        )
    }
}
