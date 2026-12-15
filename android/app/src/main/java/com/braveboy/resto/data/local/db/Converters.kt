package com.braveboy.resto.data.local.db

import androidx.room.TypeConverter
import com.braveboy.resto.data.model.FulfillmentStatus
import com.braveboy.resto.data.model.LedgerCategory
import com.braveboy.resto.data.model.LedgerType
import com.braveboy.resto.data.model.OrderItem
import com.braveboy.resto.data.model.PaymentMethod
import com.braveboy.resto.data.model.PaymentStatus
import com.braveboy.resto.data.model.ProductUnit
import com.braveboy.resto.data.model.ProductVariant
import com.braveboy.resto.data.model.PurchaseItem
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

class Converters {

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    @TypeConverter
    fun fromProductVariantList(value: List<ProductVariant>?): String {
        if (value == null) return "[]"
        val type = Types.newParameterizedType(List::class.java, ProductVariant::class.java)
        val adapter = moshi.adapter<List<ProductVariant>>(type)
        return adapter.toJson(value)
    }

    @TypeConverter
    fun toProductVariantList(value: String): List<ProductVariant> {
        if (value.isBlank()) return emptyList()
        val type = Types.newParameterizedType(List::class.java, ProductVariant::class.java)
        val adapter = moshi.adapter<List<ProductVariant>>(type)
        return try {
            adapter.fromJson(value) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    @TypeConverter
    fun fromProductUnitList(value: List<ProductUnit>?): String {
        if (value == null) return "[]"
        val type = Types.newParameterizedType(List::class.java, ProductUnit::class.java)
        val adapter = moshi.adapter<List<ProductUnit>>(type)
        return adapter.toJson(value)
    }

    @TypeConverter
    fun toProductUnitList(value: String): List<ProductUnit> {
        if (value.isBlank()) return emptyList()
        val type = Types.newParameterizedType(List::class.java, ProductUnit::class.java)
        val adapter = moshi.adapter<List<ProductUnit>>(type)
        return try {
            adapter.fromJson(value) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    @TypeConverter
    fun fromStringDoubleMap(value: Map<String, Double>?): String {
        if (value == null) return "{}"
        val type = Types.newParameterizedType(Map::class.java, String::class.java, Double::class.javaObjectType)
        val adapter = moshi.adapter<Map<String, Double>>(type)
        return adapter.toJson(value)
    }

    @TypeConverter
    fun toStringDoubleMap(value: String): Map<String, Double> {
        if (value.isBlank()) return emptyMap()
        val type = Types.newParameterizedType(Map::class.java, String::class.java, Double::class.javaObjectType)
        val adapter = moshi.adapter<Map<String, Double>>(type)
        return try {
            adapter.fromJson(value) ?: emptyMap()
        } catch (e: Exception) {
            emptyMap()
        }
    }

    @TypeConverter
    fun fromOrderItemList(value: List<OrderItem>?): String {
        if (value == null) return "[]"
        val type = Types.newParameterizedType(List::class.java, OrderItem::class.java)
        val adapter = moshi.adapter<List<OrderItem>>(type)
        return adapter.toJson(value)
    }

    @TypeConverter
    fun toOrderItemList(value: String): List<OrderItem> {
        if (value.isBlank()) return emptyList()
        val type = Types.newParameterizedType(List::class.java, OrderItem::class.java)
        val adapter = moshi.adapter<List<OrderItem>>(type)
        return try {
            adapter.fromJson(value) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    @TypeConverter
    fun fromPurchaseItemList(value: List<PurchaseItem>?): String {
        if (value == null) return "[]"
        val type = Types.newParameterizedType(List::class.java, PurchaseItem::class.java)
        val adapter = moshi.adapter<List<PurchaseItem>>(type)
        return adapter.toJson(value)
    }

    @TypeConverter
    fun toPurchaseItemList(value: String): List<PurchaseItem> {
        if (value.isBlank()) return emptyList()
        val type = Types.newParameterizedType(List::class.java, PurchaseItem::class.java)
        val adapter = moshi.adapter<List<PurchaseItem>>(type)
        return try {
            adapter.fromJson(value) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    @TypeConverter
    fun fromPaymentMethod(value: PaymentMethod): String = value.name

    @TypeConverter
    fun toPaymentMethod(value: String): PaymentMethod = try {
        PaymentMethod.valueOf(value)
    } catch (e: Exception) {
        PaymentMethod.CASH
    }

    @TypeConverter
    fun fromPaymentStatus(value: PaymentStatus): String = value.name

    @TypeConverter
    fun toPaymentStatus(value: String): PaymentStatus = try {
        PaymentStatus.valueOf(value.uppercase())
    } catch (_: Exception) {
        PaymentStatus.PENDING
    }

    @TypeConverter
    fun fromFulfillmentStatus(value: FulfillmentStatus): String = value.name

    @TypeConverter
    fun toFulfillmentStatus(value: String): FulfillmentStatus = when (value.uppercase()) {
        "NEW", "PENDING" -> FulfillmentStatus.PENDING
        "PREPARING", "PROCESSING" -> FulfillmentStatus.PROCESSING
        "COMPLETED" -> FulfillmentStatus.COMPLETED
        "CANCELLED" -> FulfillmentStatus.CANCELLED
        else -> FulfillmentStatus.PENDING
    }

    @TypeConverter
    fun fromLedgerType(value: LedgerType): String = value.name

    @TypeConverter
    fun toLedgerType(value: String): LedgerType = try {
        LedgerType.valueOf(value)
    } catch (e: Exception) {
        LedgerType.CREDIT
    }

    @TypeConverter
    fun fromLedgerCategory(value: LedgerCategory): String = value.name

    @TypeConverter
    fun toLedgerCategory(value: String): LedgerCategory = try {
        LedgerCategory.valueOf(value)
    } catch (e: Exception) {
        LedgerCategory.SALES
    }
}
