package com.braveboy.resto.domain.inventory

import com.braveboy.resto.domain.quantity.Quantity

/**
 * قاعدهٔ ۳ سند: هیچ ورود کالایی بدون بهای خرید و بدون قیمت فروش ثبت نمی‌شود.
 * این اعتبارسنجی قبل از ساخت لایه اجرا می‌شود؛ اگر رد شود هیچ لایه‌ای ساخته نمی‌شود.
 */
data class StockInCommand(
    val productId: String,
    val warehouseId: String,
    val qty: Double,
    val unitCostToman: Long,
    val salePriceToman: Long
) {
    constructor(
        productId: String,
        warehouseId: String,
        qty: Int,
        unitCostToman: Long,
        salePriceToman: Long
    ) : this(productId, warehouseId, qty.toDouble(), unitCostToman, salePriceToman)
}

object StockInValidator {

    fun validate(command: StockInCommand) {
        require(command.productId.isNotBlank()) { "کالا باید مشخص باشد" }
        require(command.warehouseId.isNotBlank()) { "انبار باید مشخص باشد" }
        require(Quantity.toMicros(command.qty) > 0L) { "مقدار ورود باید بزرگ‌تر از صفر باشد" }
        require(command.unitCostToman > 0L) {
            "بهای خرید هر واحد باید ثبت شود؛ ورود کالا بدون قیمت خرید مجاز نیست"
        }
        require(command.salePriceToman > 0L) {
            "قیمت فروش باید ثبت شود؛ ورود کالا بدون قیمت فروش مجاز نیست"
        }
    }

    fun isValid(command: StockInCommand): Boolean =
        runCatching { validate(command) }.isSuccess
}
