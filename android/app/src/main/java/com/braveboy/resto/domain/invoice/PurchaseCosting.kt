package com.braveboy.resto.domain.invoice

import com.braveboy.resto.domain.money.Money
import com.braveboy.resto.domain.quantity.Quantity

data class PurchaseLineInput(
    val qty: Double,
    val unitCost: Long,
    val discountAmount: Long = 0,
    val taxRateBp: Int = 0
) {
    constructor(
        qty: Int,
        unitCost: Long,
        discountAmount: Long = 0,
        taxRateBp: Int = 0
    ) : this(qty.toDouble(), unitCost, discountAmount, taxRateBp)
}

/**
 * بهای واقعی هر واحد در فاکتور خرید: کرایه به نسبت ارزش بین ردیف‌ها توزیع می‌شود
 * و باقی‌ماندهٔ گرد کردن به ردیف آخر می‌رود تا جمع دقیقاً برابر کرایه باشد.
 */
object PurchaseCosting {

    fun allocateShipping(lines: List<PurchaseLineInput>, shipping: Long): List<Long> {
        val base = lines.map { line ->
            val qtyMicros = Quantity.toMicros(line.qty)
            Money.roundMulDiv(qtyMicros, line.unitCost, Quantity.SCALE) - line.discountAmount
        }
        val sum = base.sum()
        if (sum <= 0L || shipping == 0L) return List(lines.size) { 0L }
        var assigned = 0L
        return base.mapIndexed { index, value ->
            if (index == lines.lastIndex) {
                shipping - assigned
            } else {
                val share = Money.roundDiv(value * shipping, sum)
                assigned += share
                share
            }
        }
    }

    fun landedUnitCost(line: PurchaseLineInput, shippingShare: Long): Long {
        val qtyMicros = Quantity.toMicros(line.qty)
        require(qtyMicros > 0L) { "qty must be positive" }
        val gross = Money.roundMulDiv(qtyMicros, line.unitCost, Quantity.SCALE)
        val totalLineCost = gross - line.discountAmount + shippingShare
        return Money.roundMulDiv(totalLineCost, Quantity.SCALE, qtyMicros)
    }
}
