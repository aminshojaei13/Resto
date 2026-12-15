package com.braveboy.resto.domain.inventory

import com.braveboy.resto.domain.money.Money
import com.braveboy.resto.domain.quantity.Quantity

/** یک لایهٔ قیمتی باز؛ receivedAt مبنای ترتیب FIFO است. */
data class Layer(
    val id: String,
    val receivedAt: Long,
    val remaining: Double,
    val unitCost: Long,
    val salePrice: Long
) {
    constructor(
        id: String,
        receivedAt: Long,
        remaining: Int,
        unitCost: Long,
        salePrice: Long
    ) : this(id, receivedAt, remaining.toDouble(), unitCost, salePrice)
}

/** سهم یک لایه از یک فروش (بر حسب واحد پایهٔ کالا). */
data class Allocation(
    val layerId: String,
    val qty: Double,
    val unitCost: Long,
    val listSalePrice: Long
) {
    constructor(
        layerId: String,
        qty: Int,
        unitCost: Long,
        listSalePrice: Long
    ) : this(layerId, qty.toDouble(), unitCost, listSalePrice)
}

class InsufficientStockException(
    val productId: String,
    val needed: Double,
    val available: Double
) : Exception("insufficient stock for product '$productId': needed $needed, available $available") {
    constructor(
        productId: String,
        needed: Int,
        available: Int
    ) : this(productId, needed.toDouble(), available.toDouble())
}

/**
 * تخصیص FIFO با دقت ثابت ۴ رقم اعشار (مناسب از سوت و مثقال تا تن).
 * موجودی هرگز از فاکتورها حساب نمی‌شود؛ فقط از همین لایه‌ها.
 */
object LayerAllocator {

    fun allocate(
        layers: List<Layer>,
        qty: Int,
        manual: Map<String, Int>? = null,
        productId: String = ""
    ): List<Allocation> = allocate(
        layers = layers,
        qty = qty.toDouble(),
        manual = manual?.mapValues { it.value.toDouble() },
        productId = productId
    )

    fun allocate(
        layers: List<Layer>,
        qty: Double,
        manual: Map<String, Double>? = null,
        productId: String = ""
    ): List<Allocation> {
        val qtyMicros = Quantity.toMicros(qty)
        require(qtyMicros > 0L) { "qty must be positive" }

        if (manual != null) {
            val totalMicros = manual.values.sumOf { Quantity.toMicros(it) }
            require(totalMicros == qtyMicros) { "manual allocation must cover $qty" }
            return manual.filterValues { Quantity.toMicros(it) > 0L }
                .map { (layerId, take) ->
                    val layer = layers.firstOrNull { it.id == layerId }
                        ?: throw IllegalArgumentException("unknown layer $layerId")
                    require(Quantity.toMicros(take) <= Quantity.toMicros(layer.remaining)) {
                        "layer ${layer.id} has only ${layer.remaining}"
                    }
                    Allocation(layer.id, Quantity.fromMicros(Quantity.toMicros(take)), layer.unitCost, layer.salePrice)
                }
                .sortedBy { allocation -> layers.first { it.id == allocation.layerId }.receivedAt }
        }

        var needMicros = qtyMicros
        val out = mutableListOf<Allocation>()
        for (layer in layers.sortedWith(compareBy({ it.receivedAt }, { it.id }))) {
            if (needMicros == 0L) break
            val remMicros = Quantity.toMicros(layer.remaining)
            val takeMicros = minOf(needMicros, remMicros)
            if (takeMicros > 0L) {
                out += Allocation(
                    layerId = layer.id,
                    qty = Quantity.fromMicros(takeMicros),
                    unitCost = layer.unitCost,
                    listSalePrice = layer.salePrice
                )
                needMicros -= takeMicros
            }
        }
        if (needMicros > 0L) {
            throw InsufficientStockException(
                productId = productId,
                needed = qty,
                available = Quantity.fromMicros(qtyMicros - needMicros)
            )
        }
        return out
    }

    /** stock(product) = Σ layer.remaining */
    fun totalRemaining(layers: List<Layer>): Double =
        Quantity.fromMicros(layers.sumOf { Quantity.toMicros(it.remaining) })

    /** ارزش انبار = Σ (remaining × unitCost) */
    fun totalValue(layers: List<Layer>): Long =
        layers.sumOf { Money.roundMulDiv(Quantity.toMicros(it.remaining), it.unitCost, Quantity.SCALE) }
}
