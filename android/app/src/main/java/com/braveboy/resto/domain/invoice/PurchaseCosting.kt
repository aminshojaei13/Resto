package com.braveboy.resto.domain.invoice

import com.braveboy.resto.domain.money.Money

data class PurchaseLineInput(
    val qty: Int,
    val unitCost: Long,
    val discountAmount: Long = 0,
    val taxRateBp: Int = 0
)

/**
 * بهای واقعی هر واحد در فاکتور خرید: کرایه به نسبت ارزش بین ردیف‌ها توزیع می‌شود
 * و باقی‌ماندهٔ گرد کردن به ردیف آخر می‌رود تا جمع دقیقاً برابر کرایه باشد.
 */
object PurchaseCosting {

    fun allocateShipping(lines: List<PurchaseLineInput>, shipping: Long): List<Long> {
        val base = lines.map { it.qty.toLong() * it.unitCost - it.discountAmount }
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
        require(line.qty > 0) { "qty must be positive" }
        return Money.roundDiv(
            line.qty.toLong() * line.unitCost - line.discountAmount + shippingShare,
            line.qty.toLong()
        )
    }
}
