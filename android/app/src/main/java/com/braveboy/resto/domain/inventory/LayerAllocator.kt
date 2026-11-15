package com.braveboy.resto.domain.inventory

/** یک لایهٔ قیمتی باز؛ receivedAt مبنای ترتیب FIFO است. */
data class Layer(
    val id: String,
    val receivedAt: Long,
    val remaining: Int,
    val unitCost: Long,
    val salePrice: Long
)

/** سهم یک لایه از یک فروش. */
data class Allocation(
    val layerId: String,
    val qty: Int,
    val unitCost: Long,
    val listSalePrice: Long
)

class InsufficientStockException(
    val productId: String,
    val needed: Int,
    val available: Int
) : Exception("insufficient stock for product '$productId': needed $needed, available $available")

/**
 * تخصیص FIFO. موجودی هرگز از فاکتورها حساب نمی‌شود؛ فقط از همین لایه‌ها.
 * manual برای وقتی است که کاربر خودش تعیین می‌کند از کدام لایه چند عدد برداشته شود.
 */
object LayerAllocator {

    fun allocate(
        layers: List<Layer>,
        qty: Int,
        manual: Map<String, Int>? = null,
        productId: String = ""
    ): List<Allocation> {
        require(qty > 0) { "qty must be positive" }

        if (manual != null) {
            val total = manual.values.sum()
            require(total == qty) { "manual allocation must cover $qty" }
            return manual.filterValues { it > 0 }
                .map { (layerId, take) ->
                    val layer = layers.firstOrNull { it.id == layerId }
                        ?: throw IllegalArgumentException("unknown layer $layerId")
                    require(take <= layer.remaining) { "layer ${layer.id} has only ${layer.remaining}" }
                    Allocation(layer.id, take, layer.unitCost, layer.salePrice)
                }
                .sortedBy { allocation -> layers.first { it.id == allocation.layerId }.receivedAt }
        }

        var need = qty
        val out = mutableListOf<Allocation>()
        for (layer in layers.sortedWith(compareBy({ it.receivedAt }, { it.id }))) {
            if (need == 0) break
            val take = minOf(need, layer.remaining)
            if (take > 0) {
                out += Allocation(layer.id, take, layer.unitCost, layer.salePrice)
                need -= take
            }
        }
        if (need > 0) {
            throw InsufficientStockException(
                productId = productId,
                needed = qty,
                available = qty - need
            )
        }
        return out
    }

    /** stock(product) = Σ layer.remaining */
    fun totalRemaining(layers: List<Layer>): Int = layers.sumOf { it.remaining }

    /** ارزش انبار = Σ (remaining × unitCost) */
    fun totalValue(layers: List<Layer>): Long = layers.sumOf { it.remaining.toLong() * it.unitCost }
}
