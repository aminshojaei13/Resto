package com.braveboy.resto.data.local.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.braveboy.resto.domain.quantity.Quantity

/**
 * موجودیت‌های حسابداری نسخهٔ ۲ (بخش ۶ سند پیاده‌سازی).
 *
 * همهٔ مبالغ `Long` تومان، درصدها `Int` basis point و مقادیر انبار `Long` میکروواحد
 * (ضریب ۱۰٬۰۰۰ برای ۴ رقم اعشار) بر مبنای واحد پایهٔ کالا ذخیره می‌شوند.
 * `warehouseId` به spec اضافه شده چون اپ چند انباره است و بدون آن سهم هر انبار از لایه گم می‌شود.
 */

@Entity(
    tableName = "stock_layers",
    indices = [Index("productId"), Index("productId", "receivedAt"), Index("warehouseId")]
)
data class StockLayerEntity(
    @PrimaryKey val id: String,
    val productId: String,
    /** انبار این لایه؛ برای بک‌فیل مهاجرت خالی است. */
    val warehouseId: String = "",
    /** تاریخ وقوع ورود (epoch millis) — مبنای ترتیب FIFO */
    val receivedAt: Long,
    val createdAt: Long,
    /** مقدار ورودی در مقیاس میکروواحد پایه (Quantity.SCALE = 10_000). */
    val qtyIn: Long,
    /** مقدار باقی‌مانده در مقیاس میکروواحد پایه (Quantity.SCALE = 10_000). */
    val qtyRemaining: Long,
    /** بهای هر واحد پایه پس از تخفیف و سهم کرایه، بدون مالیات */
    val unitCost: Long,
    /** قیمت فروش هر واحد پایه */
    val listSalePrice: Long,
    /** INITIAL | PURCHASE | ADJUST_UP | RETURN */
    val sourceType: String,
    val sourceId: String? = null,
    val note: String? = null
) {
    val qtyInDisplay: Double get() = Quantity.fromMicros(qtyIn)
    val qtyRemainingDisplay: Double get() = Quantity.fromMicros(qtyRemaining)
}

@Entity(tableName = "stock_moves", indices = [Index("layerId"), Index("productId"), Index("refId")])
data class StockMoveEntity(
    @PrimaryKey val id: String,
    val layerId: String,
    val productId: String,
    /** IN | OUT */
    val type: String,
    /** مقدار حرکت بر حسب واحد پایه (میکروواحد × 10_000). */
    val qty: Long,
    val unitCost: Long,
    val unitSalePrice: Long? = null,
    /** SALE | PURCHASE | ADJUST | RETURN | VOID */
    val refType: String,
    val refId: String? = null,
    val occurredAt: Long,
    val createdAt: Long,
    val reason: String? = null
)

@Entity(tableName = "price_changes", indices = [Index("productId"), Index("occurredAt")])
data class PriceChangeEntity(
    @PrimaryKey val id: String,
    val productId: String,
    val layerId: String? = null,
    val occurredAt: Long,
    /** PRODUCT | LAYER | LAYER_BULK */
    val scope: String,
    val oldCost: Long? = null,
    val newCost: Long? = null,
    val oldSale: Long? = null,
    val newSale: Long? = null,
    val reason: String? = null,
    val refType: String? = null,
    val refId: String? = null,
    val userId: String? = null
)

@Entity(tableName = "sales_invoices", indices = [Index("occurredAt"), Index("status")])
data class SalesInvoiceEntity(
    @PrimaryKey val id: String,
    val number: Long,
    val occurredAt: Long,
    val customerName: String? = null,
    val subtotal: Long,
    val docDiscountAmount: Long,
    /** PERCENT | AMOUNT */
    val docDiscountMode: String,
    val docDiscountValue: Long,
    /** DOCUMENT | LINE */
    val taxMode: String,
    val taxRateBp: Int,
    val taxAmount: Long,
    val shippingCost: Long,
    val roundingAdjustment: Long,
    val total: Long,
    val paidAmount: Long,
    /** DRAFT | ISSUED | VOID */
    val status: String,
    val note: String? = null,
    val parentInvoiceId: String? = null,
    val createdAt: Long,
    val issuedBy: String? = null,
    val voidReason: String? = null
)

@Entity(
    tableName = "sales_lines",
    indices = [Index("invoiceId"), Index("productId"), Index("layerId")]
)
data class SalesLineEntity(
    @PrimaryKey val id: String,
    val invoiceId: String,
    val lineNo: Int,
    /** = productId؛ برای گروه‌بندی چند لایهٔ یک کالا در UI */
    val groupKey: String,
    val productId: String,
    val layerId: String,
    /** مقدار کسرشده از لایه بر حسب واحد پایه (میکروواحد × 10_000). */
    val qty: Long,
    val unit: String = "",
    /** مقدار فروخته‌شده در واحد انتخابی فاکتور (میکروواحد × 10_000). */
    val saleQty: Long = qty,
    val listUnitPrice: Long,
    val unitPrice: Long,
    /** NONE | PERCENT | AMOUNT */
    val discountMode: String,
    val discountValue: Long,
    val discountAmount: Long,
    val taxRateBp: Int,
    val taxAmount: Long,
    val netAmount: Long,
    val lineTotal: Long,
    val unitCost: Long,
    val cogsAmount: Long,
    val marginAmount: Long,
    /** LIST | LAYER | EDITED */
    val priceSource: String,
    val isEstimatedCost: Boolean = false
)

@Entity(tableName = "purchase_items", indices = [Index("purchaseId"), Index("productId")])
data class PurchaseItemEntity(
    @PrimaryKey val id: String,
    val purchaseId: String,
    val lineNo: Int,
    val productId: String,
    /** مقدار واردشده به انبار بر حسب واحد پایه (میکروواحد × 10_000). */
    val qty: Long,
    val unit: String = "",
    /** مقدار ثبت‌شده در واحد خرید (میکروواحد × 10_000). */
    val purchaseQty: Long = qty,
    /** بهای واحد پیش از کرایه */
    val unitCost: Long,
    val discountMode: String,
    val discountValue: Long,
    val discountAmount: Long,
    val taxRateBp: Int,
    val taxAmount: Long,
    /** سهم این ردیف از کرایهٔ سند */
    val shippingShare: Long,
    /** (qty*unitCost − discount + shippingShare) / qty */
    val landedUnitCost: Long,
    val suggestedSalePrice: Long,
    val appliedSalePrice: Long,
    val lineTotal: Long,
    val updateProductPrice: Boolean,
    /** شناسهٔ لایه‌ای که هنگام دریافت ساخته شد */
    val createdLayerId: String? = null
)

@Entity(tableName = "expense_categories")
data class ExpenseCategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val icon: String? = null,
    val isUtility: Boolean = false,
    val isSystem: Boolean = false,
    val sortOrder: Int = 0,
    val isActive: Boolean = true
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val defaultTaxRateBp: Int = 0,
    /** DOCUMENT | LINE */
    val taxMode: String = "DOCUMENT",
    /** 1 = بدون گرد کردن */
    val invoiceRoundingStep: Long = 1,
    val salePriceRoundTo: Long = 1_000,
    val askBeforeRaisingOldPrices: Boolean = true,
    val includePurchaseTaxInCost: Boolean = false,
    val allowNegativeStock: Boolean = false,
    val simpleMode: Boolean = true,
    val targetCoverDays: Int = 7,
    val isSetupDone: Boolean = false
)
