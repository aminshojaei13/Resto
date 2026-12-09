package com.braveboy.resto.data.repository

import com.braveboy.resto.data.local.db.dao.CartDao
import com.braveboy.resto.data.local.db.entity.toEntity
import com.braveboy.resto.data.model.CartItem
import com.braveboy.resto.data.model.Product
import com.braveboy.resto.data.model.ProductUnit
import com.braveboy.resto.data.model.ProductVariant
import com.braveboy.resto.domain.quantity.Quantity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface CartRepository {
    fun getCart(orgId: String, storeId: String): Flow<List<CartItem>>
    suspend fun addToCart(
        orgId: String,
        storeId: String,
        product: Product,
        variant: ProductVariant? = null,
        unit: String? = null,
        quantity: Double = 1.0,
        taxRate: Double = 0.0,
        unitPriceOverride: Double? = null
    )
    suspend fun updateQuantity(cartItemId: String, quantity: Double)
    suspend fun changeUnit(
        cartItemId: String,
        product: Product,
        newUnit: ProductUnit,
        taxRate: Double
    )
    suspend fun applyItemDiscount(cartItemId: String, discountPercent: Double)
    suspend fun updateItemPricing(cartItemId: String, price: Double, discountPercent: Double, taxRate: Double)
    suspend fun removeFromCart(cartItemId: String)
    suspend fun clearCart(orgId: String, storeId: String)
}

class CartRepositoryImpl(
    private val cartDao: CartDao
) : CartRepository {

    override fun getCart(orgId: String, storeId: String): Flow<List<CartItem>> {
        return cartDao.getCartItems(orgId, storeId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun addToCart(
        orgId: String,
        storeId: String,
        product: Product,
        variant: ProductVariant?,
        unit: String?,
        quantity: Double,
        taxRate: Double,
        unitPriceOverride: Double?
    ) {
        val resolvedUnit = product.resolveTradeUnit(unit)
        val cartItemId = buildCartItemId(product.id, variant?.id, resolvedUnit.unitName)
        val existingItemEntity = cartDao.getCartItemById(cartItemId)
        val currentPrice = unitPriceOverride?.takeIf { it > 0.0 } ?: if (variant != null) {
            variant.price * resolvedUnit.conversionToBase
        } else {
            product.priceForUnit(resolvedUnit.unitName)
        }
        val currentSku = variant?.sku ?: product.sku
        val currentBarcode = variant?.barcode ?: product.barcode

        if (existingItemEntity != null) {
            val updated = existingItemEntity.toDomain().copy(
                price = currentPrice,
                productName = product.name,
                sku = currentSku,
                barcode = currentBarcode,
                unit = resolvedUnit.unitName,
                conversionToBase = resolvedUnit.conversionToBase,
                quantity = Quantity.add(existingItemEntity.quantity, quantity),
                taxRate = taxRate
            )
            cartDao.insertOrUpdateCartItem(updated.toEntity())
        } else {
            val newItem = CartItem(
                id = cartItemId,
                orgId = orgId,
                storeId = storeId,
                productId = product.id,
                variantId = variant?.id,
                productName = product.name,
                variantName = variant?.name,
                sku = currentSku,
                barcode = currentBarcode,
                price = currentPrice,
                quantity = quantity,
                unit = resolvedUnit.unitName,
                conversionToBase = resolvedUnit.conversionToBase,
                discountPercent = 0.0,
                taxRate = taxRate,
                imageUrl = product.imageUrl
            )
            cartDao.insertOrUpdateCartItem(newItem.toEntity())
        }
    }

    override suspend fun updateQuantity(cartItemId: String, quantity: Double) {
        if (Quantity.toMicros(quantity) <= 0L) {
            cartDao.deleteCartItem(cartItemId)
        } else {
            val existing = cartDao.getCartItemById(cartItemId) ?: return
            val updated = existing.toDomain().copy(quantity = quantity)
            cartDao.insertOrUpdateCartItem(updated.toEntity())
        }
    }

    override suspend fun changeUnit(
        cartItemId: String,
        product: Product,
        newUnit: ProductUnit,
        taxRate: Double
    ) {
        val existing = cartDao.getCartItemById(cartItemId)?.toDomain() ?: return
        if (existing.unit.equals(newUnit.unitName, ignoreCase = true)) return

        val targetId = buildCartItemId(product.id, existing.variantId, newUnit.unitName)
        val newPrice = if (existing.variantId != null) {
            val variant = product.variants.find { it.id == existing.variantId }
            (variant?.price ?: product.price) * newUnit.conversionToBase
        } else {
            product.priceForUnit(newUnit.unitName)
        }

        val targetExisting = cartDao.getCartItemById(targetId)?.toDomain()
        cartDao.deleteCartItem(cartItemId)

        if (targetExisting != null && targetId != cartItemId) {
            val merged = targetExisting.copy(
                price = newPrice,
                unit = newUnit.unitName,
                conversionToBase = newUnit.conversionToBase,
                quantity = Quantity.add(targetExisting.quantity, existing.quantity),
                taxRate = taxRate
            )
            cartDao.insertOrUpdateCartItem(merged.toEntity())
        } else {
            val updated = existing.copy(
                id = targetId,
                price = newPrice,
                unit = newUnit.unitName,
                conversionToBase = newUnit.conversionToBase
            )
            cartDao.insertOrUpdateCartItem(updated.toEntity())
        }
    }

    override suspend fun applyItemDiscount(cartItemId: String, discountPercent: Double) {
        val existing = cartDao.getCartItemById(cartItemId) ?: return
        val updated = existing.toDomain().copy(discountPercent = discountPercent.coerceIn(0.0, 100.0))
        cartDao.insertOrUpdateCartItem(updated.toEntity())
    }

    override suspend fun updateItemPricing(
        cartItemId: String,
        price: Double,
        discountPercent: Double,
        taxRate: Double
    ) {
        val existing = cartDao.getCartItemById(cartItemId) ?: return
        val updated = existing.toDomain().copy(
            price = price.coerceAtLeast(0.0),
            discountPercent = discountPercent.coerceIn(0.0, 100.0),
            taxRate = taxRate.coerceIn(0.0, 1.0)
        )
        cartDao.insertOrUpdateCartItem(updated.toEntity())
    }

    override suspend fun removeFromCart(cartItemId: String) {
        cartDao.deleteCartItem(cartItemId)
    }

    override suspend fun clearCart(orgId: String, storeId: String) {
        cartDao.clearCart(orgId, storeId)
    }

    companion object {
        fun buildCartItemId(productId: String, variantId: String?, unitName: String): String =
            "${productId}_${variantId ?: "base"}_${unitName.trim().ifBlank { "base" }}"
    }
}
