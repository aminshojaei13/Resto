package com.braveboy.resto.domain.inventory

/**
 * بک‌فیل لایهٔ اولیه برای محصولاتی که موجودی دارند ولی هنوز هیچ لایه‌ای ندارند
 * (بخش ۱۳ سند پیاده‌سازی). خالص و بی‌وابستگی تا بدون Android تست شود.
 */

data class StockSnapshot(
    val productId: String,
    val stockByWarehouse: Map<String, Int>,
    val costPriceToman: Long,
    val salePriceToman: Long
)

data class InitialLayerPlan(
    val id: String,
    val productId: String,
    val warehouseId: String,
    val qty: Int,
    val unitCost: Long,
    val listSalePrice: Long,
    val note: String
)

object InitialLayerBackfill {

    const val NOTE = "مهاجرت نسخه ۲"
    const val ESTIMATED_NOTE = "مهاجرت نسخه ۲ — تخمینی"

    /**
     * قاعدهٔ ۳ (هیچ لایه‌ای با بهای صفر) در اینجا رعایت می‌شود: بهای صفر با ۱ تومان جایگزین
     * و لایه با note تخمینی علامت‌گذاری می‌شود.
     *
     * @param productsWithLayers محصولاتی که از قبل لایه دارند؛ دوباره لایه نمی‌گیرند (idempotent).
     * @param newId سازندهٔ شناسه؛ در تست ثابت و در مهاجرت تصادفی است.
     */
    fun build(
        snapshots: List<StockSnapshot>,
        productsWithLayers: Set<String>,
        newId: (productId: String, warehouseId: String) -> String
    ): List<InitialLayerPlan> {
        val plans = mutableListOf<InitialLayerPlan>()
        for (snapshot in snapshots) {
            if (snapshot.productId in productsWithLayers) continue
            for ((warehouseId, qty) in snapshot.stockByWarehouse) {
                if (qty <= 0) continue
                val estimated = snapshot.costPriceToman <= 0L
                plans += InitialLayerPlan(
                    id = newId(snapshot.productId, warehouseId),
                    productId = snapshot.productId,
                    warehouseId = warehouseId,
                    qty = qty,
                    unitCost = snapshot.costPriceToman.coerceAtLeast(1L),
                    listSalePrice = snapshot.salePriceToman.coerceAtLeast(1L),
                    note = if (estimated) ESTIMATED_NOTE else NOTE
                )
            }
        }
        return plans
    }
}
