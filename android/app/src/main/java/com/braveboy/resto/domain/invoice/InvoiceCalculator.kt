package com.braveboy.resto.domain.invoice

import com.braveboy.resto.domain.money.Money
import com.braveboy.resto.domain.quantity.Quantity

data class Discount(val mode: String, val value: Long) {
    companion object {
        val NONE = Discount("NONE", 0)
        fun percent(basisPoints: Int) = Discount("PERCENT", basisPoints.toLong())
        fun amount(tomans: Long) = Discount("AMOUNT", tomans)
    }
}

data class LineAmounts(
    val discountAmount: Long,
    val taxAmount: Long,
    val netAmount: Long,
    val lineTotal: Long,
    val marginAmount: Long
)

data class InvoiceTotals(
    val subtotal: Long,
    val docDiscountAmount: Long,
    val taxAmount: Long,
    val roundingAdjustment: Long,
    val total: Long
)

/**
 * تنها منبع محاسبهٔ مبالغ فاکتور. ترتیب محاسبه قفل است:
 * تخفیف روی gross، مالیات روی مبلغ پس از تخفیف، گرد کردن فقط روی مبلغ نهایی.
 * مالیات در سود نمی‌آید؛ marginAmount = netAmount − cogs.
 */
object InvoiceCalculator {

    fun calcLine(
        qty: Int,
        unitPrice: Long,
        discount: Discount,
        taxRateBp: Int,
        unitCost: Long
    ): LineAmounts = calcLine(
        qty = qty.toDouble(),
        unitPrice = unitPrice,
        discount = discount,
        taxRateBp = taxRateBp,
        unitCost = unitCost,
        baseQty = qty.toDouble()
    )

    /**
     * محاسبهٔ خط فروش با پشتیبانی از مقدار اعشاری و تبدیل واحد:
     * - مبلغ فروش بر اساس `qty * unitPrice` (واحد انتخابی فروش، مثلاً مثقال)
     * - بهای تمام‌شده بر اساس `baseQty * unitCost` (واحد پایهٔ انبار، مثلاً گرم)
     */
    fun calcLine(
        qty: Double,
        unitPrice: Long,
        discount: Discount,
        taxRateBp: Int,
        unitCost: Long,
        baseQty: Double = qty
    ): LineAmounts {
        val qtyMicros = Quantity.toMicros(qty)
        val baseQtyMicros = Quantity.toMicros(baseQty)
        require(qtyMicros >= 0L && baseQtyMicros >= 0L) { "qty must not be negative" }

        val gross = Money.roundMulDiv(unitPrice, qtyMicros, Quantity.SCALE)
        val discountAmount = when (discount.mode) {
            "PERCENT" -> Money.percentOf(gross, discount.value.toInt())
            "AMOUNT" -> minOf(discount.value, gross)
            else -> 0L
        }
        val net = gross - discountAmount
        val tax = Money.percentOf(net, taxRateBp)
        val total = net + tax
        val cogs = Money.roundMulDiv(unitCost, baseQtyMicros, Quantity.SCALE)
        return LineAmounts(
            discountAmount = discountAmount,
            taxAmount = tax,
            netAmount = net,
            lineTotal = total,
            marginAmount = net - cogs
        )
    }

    fun calcInvoice(
        lines: List<LineAmounts>,
        docDiscount: Discount,
        taxMode: String,
        docTaxRateBp: Int,
        shipping: Long,
        roundingStep: Long
    ): InvoiceTotals {
        val netSum = lines.sumOf { it.netAmount }
        val docDiscountAmount = when (docDiscount.mode) {
            "PERCENT" -> Money.percentOf(netSum, docDiscount.value.toInt())
            "AMOUNT" -> minOf(docDiscount.value, netSum)
            else -> 0L
        }
        val base = netSum - docDiscountAmount + shipping
        val tax = when (taxMode) {
            "DOCUMENT" -> Money.percentOf(base, docTaxRateBp)
            else -> lines.sumOf { it.taxAmount }
        }
        val raw = base + tax
        val rounded = Money.roundTo(raw, roundingStep)
        return InvoiceTotals(
            subtotal = netSum,
            docDiscountAmount = docDiscountAmount,
            taxAmount = tax,
            roundingAdjustment = rounded - raw,
            total = rounded
        )
    }
}
