package com.braveboy.resto.data.local.db

import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * دسته‌های پیش‌فرض هزینه (بخش ۶٫۵ سند) و ردیف تنظیمات.
 * idempotent است و در هر بار باز شدن دیتابیس اجرا می‌شود؛ با `INSERT OR IGNORE` چیزی خراب نمی‌شود.
 */
object AccountingSeed {

    private data class SeedCategory(
        val id: String,
        val name: String,
        val icon: String?,
        val isUtility: Boolean,
        val isSystem: Boolean,
        val sortOrder: Int
    )

    private val categories = listOf(
        SeedCategory("cat-rent", "اجاره", "home", false, true, 0),
        SeedCategory("cat-salary", "حقوق", "badge", false, true, 1),
        SeedCategory("cat-electricity", "برق", "bolt", true, false, 2),
        SeedCategory("cat-water", "آب", "water", true, false, 3),
        SeedCategory("cat-gas", "گاز", "flame", true, false, 4),
        SeedCategory("cat-internet", "اینترنت", "wifi", true, false, 5),
        SeedCategory("cat-shipping", "حمل و ارسال", "truck", false, false, 6),
        SeedCategory("cat-packaging", "بسته‌بندی", "box", false, false, 7),
        SeedCategory("cat-repair", "تعمیرات", "tools", false, false, 8),
        SeedCategory("cat-ads", "تبلیغات", "megaphone", false, false, 9),
        SeedCategory("cat-other", "سایر", "tag", false, true, 10)
    )

    /** دستهٔ پیش‌فرض انتخاب‌شده در فرم هزینه. */
    const val DEFAULT_CATEGORY_ID = "cat-other"

    fun seed(db: SupportSQLiteDatabase) {
        db.execSQL(
            "INSERT OR IGNORE INTO app_settings " +
                "(id, defaultTaxRateBp, taxMode, invoiceRoundingStep, salePriceRoundTo, " +
                "askBeforeRaisingOldPrices, includePurchaseTaxInCost, allowNegativeStock, " +
                "simpleMode, targetCoverDays, isSetupDone) " +
                "VALUES (1, 0, 'DOCUMENT', 1, 1000, 1, 0, 0, 1, 7, 0)"
        )
        for (category in categories) {
            db.execSQL(
                "INSERT OR IGNORE INTO expense_categories " +
                    "(id, name, icon, isUtility, isSystem, sortOrder, isActive) " +
                    "VALUES (?, ?, ?, ?, ?, ?, 1)",
                arrayOf(
                    category.id,
                    category.name,
                    category.icon,
                    if (category.isUtility) 1 else 0,
                    if (category.isSystem) 1 else 0,
                    category.sortOrder
                )
            )
        }
    }

    val callback: RoomDatabase.Callback = object : RoomDatabase.Callback() {
        override fun onOpen(db: SupportSQLiteDatabase) {
            super.onOpen(db)
            seed(db)
        }
    }
}
