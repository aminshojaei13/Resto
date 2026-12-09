package com.braveboy.resto.data.local.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.braveboy.resto.domain.inventory.InitialLayerBackfill
import com.braveboy.resto.domain.inventory.StockSnapshot
import java.util.UUID

/**
 * مهاجرت ۴ → ۵: اسکیمای حسابداری نسخهٔ ۲ (بخش ۱۳ سند پیاده‌سازی).
 *
 * قاعده‌ها: هیچ ستون یا رکوردی حذف نمی‌شود؛ `products.stockQuantityByWarehouse` مرجع باقی می‌ماند
 * ولی از این پس لایه‌ها منبع موجودی‌اند؛ اجرای دوبارهٔ بک‌فیل لایهٔ تکراری نمی‌سازد.
 */
object RestoMigrations {

    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            createTables(db)
            migrateExpenses(db)
            backfillInitialLayers(db)
            AccountingSeed.seed(db)
        }
    }

    private fun createTables(db: SupportSQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS `stock_layers` (
                `id` TEXT NOT NULL,
                `productId` TEXT NOT NULL,
                `warehouseId` TEXT NOT NULL,
                `receivedAt` INTEGER NOT NULL,
                `createdAt` INTEGER NOT NULL,
                `qtyIn` INTEGER NOT NULL,
                `qtyRemaining` INTEGER NOT NULL,
                `unitCost` INTEGER NOT NULL,
                `listSalePrice` INTEGER NOT NULL,
                `sourceType` TEXT NOT NULL,
                `sourceId` TEXT,
                `note` TEXT,
                PRIMARY KEY(`id`)
            )"""
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_stock_layers_productId` ON `stock_layers` (`productId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_stock_layers_productId_receivedAt` ON `stock_layers` (`productId`, `receivedAt`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_stock_layers_warehouseId` ON `stock_layers` (`warehouseId`)")

        db.execSQL(
            """CREATE TABLE IF NOT EXISTS `stock_moves` (
                `id` TEXT NOT NULL,
                `layerId` TEXT NOT NULL,
                `productId` TEXT NOT NULL,
                `type` TEXT NOT NULL,
                `qty` INTEGER NOT NULL,
                `unitCost` INTEGER NOT NULL,
                `unitSalePrice` INTEGER,
                `refType` TEXT NOT NULL,
                `refId` TEXT,
                `occurredAt` INTEGER NOT NULL,
                `createdAt` INTEGER NOT NULL,
                `reason` TEXT,
                PRIMARY KEY(`id`)
            )"""
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_stock_moves_layerId` ON `stock_moves` (`layerId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_stock_moves_productId` ON `stock_moves` (`productId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_stock_moves_refId` ON `stock_moves` (`refId`)")

        db.execSQL(
            """CREATE TABLE IF NOT EXISTS `price_changes` (
                `id` TEXT NOT NULL,
                `productId` TEXT NOT NULL,
                `layerId` TEXT,
                `occurredAt` INTEGER NOT NULL,
                `scope` TEXT NOT NULL,
                `oldCost` INTEGER,
                `newCost` INTEGER,
                `oldSale` INTEGER,
                `newSale` INTEGER,
                `reason` TEXT,
                `refType` TEXT,
                `refId` TEXT,
                `userId` TEXT,
                PRIMARY KEY(`id`)
            )"""
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_price_changes_productId` ON `price_changes` (`productId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_price_changes_occurredAt` ON `price_changes` (`occurredAt`)")

        db.execSQL(
            """CREATE TABLE IF NOT EXISTS `sales_invoices` (
                `id` TEXT NOT NULL,
                `number` INTEGER NOT NULL,
                `occurredAt` INTEGER NOT NULL,
                `customerName` TEXT,
                `subtotal` INTEGER NOT NULL,
                `docDiscountAmount` INTEGER NOT NULL,
                `docDiscountMode` TEXT NOT NULL,
                `docDiscountValue` INTEGER NOT NULL,
                `taxMode` TEXT NOT NULL,
                `taxRateBp` INTEGER NOT NULL,
                `taxAmount` INTEGER NOT NULL,
                `shippingCost` INTEGER NOT NULL,
                `roundingAdjustment` INTEGER NOT NULL,
                `total` INTEGER NOT NULL,
                `paidAmount` INTEGER NOT NULL,
                `status` TEXT NOT NULL,
                `note` TEXT,
                `parentInvoiceId` TEXT,
                `createdAt` INTEGER NOT NULL,
                `issuedBy` TEXT,
                `voidReason` TEXT,
                PRIMARY KEY(`id`)
            )"""
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_sales_invoices_occurredAt` ON `sales_invoices` (`occurredAt`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_sales_invoices_status` ON `sales_invoices` (`status`)")

        db.execSQL(
            """CREATE TABLE IF NOT EXISTS `sales_lines` (
                `id` TEXT NOT NULL,
                `invoiceId` TEXT NOT NULL,
                `lineNo` INTEGER NOT NULL,
                `groupKey` TEXT NOT NULL,
                `productId` TEXT NOT NULL,
                `layerId` TEXT NOT NULL,
                `qty` INTEGER NOT NULL,
                `listUnitPrice` INTEGER NOT NULL,
                `unitPrice` INTEGER NOT NULL,
                `discountMode` TEXT NOT NULL,
                `discountValue` INTEGER NOT NULL,
                `discountAmount` INTEGER NOT NULL,
                `taxRateBp` INTEGER NOT NULL,
                `taxAmount` INTEGER NOT NULL,
                `netAmount` INTEGER NOT NULL,
                `lineTotal` INTEGER NOT NULL,
                `unitCost` INTEGER NOT NULL,
                `cogsAmount` INTEGER NOT NULL,
                `marginAmount` INTEGER NOT NULL,
                `priceSource` TEXT NOT NULL,
                `isEstimatedCost` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )"""
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_sales_lines_invoiceId` ON `sales_lines` (`invoiceId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_sales_lines_productId` ON `sales_lines` (`productId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_sales_lines_layerId` ON `sales_lines` (`layerId`)")

        db.execSQL(
            """CREATE TABLE IF NOT EXISTS `purchase_items` (
                `id` TEXT NOT NULL,
                `purchaseId` TEXT NOT NULL,
                `lineNo` INTEGER NOT NULL,
                `productId` TEXT NOT NULL,
                `qty` INTEGER NOT NULL,
                `unitCost` INTEGER NOT NULL,
                `discountMode` TEXT NOT NULL,
                `discountValue` INTEGER NOT NULL,
                `discountAmount` INTEGER NOT NULL,
                `taxRateBp` INTEGER NOT NULL,
                `taxAmount` INTEGER NOT NULL,
                `shippingShare` INTEGER NOT NULL,
                `landedUnitCost` INTEGER NOT NULL,
                `suggestedSalePrice` INTEGER NOT NULL,
                `appliedSalePrice` INTEGER NOT NULL,
                `lineTotal` INTEGER NOT NULL,
                `updateProductPrice` INTEGER NOT NULL,
                `createdLayerId` TEXT,
                PRIMARY KEY(`id`)
            )"""
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_purchase_items_purchaseId` ON `purchase_items` (`purchaseId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_purchase_items_productId` ON `purchase_items` (`productId`)")

        db.execSQL(
            """CREATE TABLE IF NOT EXISTS `expense_categories` (
                `id` TEXT NOT NULL,
                `name` TEXT NOT NULL,
                `icon` TEXT,
                `isUtility` INTEGER NOT NULL,
                `isSystem` INTEGER NOT NULL,
                `sortOrder` INTEGER NOT NULL,
                `isActive` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )"""
        )

        db.execSQL(
            """CREATE TABLE IF NOT EXISTS `app_settings` (
                `id` INTEGER NOT NULL,
                `defaultTaxRateBp` INTEGER NOT NULL,
                `taxMode` TEXT NOT NULL,
                `invoiceRoundingStep` INTEGER NOT NULL,
                `salePriceRoundTo` INTEGER NOT NULL,
                `askBeforeRaisingOldPrices` INTEGER NOT NULL,
                `includePurchaseTaxInCost` INTEGER NOT NULL,
                `allowNegativeStock` INTEGER NOT NULL,
                `simpleMode` INTEGER NOT NULL,
                `targetCoverDays` INTEGER NOT NULL,
                `isSetupDone` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )"""
        )
    }

    private fun migrateExpenses(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `expenses` ADD COLUMN `occurredOn` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `expenses` ADD COLUMN `categoryId` TEXT")
        db.execSQL("ALTER TABLE `expenses` ADD COLUMN `taxAmount` INTEGER NOT NULL DEFAULT 0")
        // تاریخ وقوع از زمان ثبت پر می‌شود تا گزارش‌های بازه‌ای از روز اول درست باشند.
        db.execSQL("UPDATE `expenses` SET `occurredOn` = `createdAt` WHERE `occurredOn` = 0")
    }

    private fun backfillInitialLayers(db: SupportSQLiteDatabase) {
        val converters = Converters()
        val snapshots = mutableListOf<StockSnapshot>()

        db.query(
            "SELECT `id`, `stockQuantityByWarehouse`, `costPrice`, `price` FROM `products`"
        ).use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow("id")
            val stockIndex = cursor.getColumnIndexOrThrow("stockQuantityByWarehouse")
            val costIndex = cursor.getColumnIndexOrThrow("costPrice")
            val priceIndex = cursor.getColumnIndexOrThrow("price")
            while (cursor.moveToNext()) {
                val stockJson = if (cursor.isNull(stockIndex)) "{}" else cursor.getString(stockIndex)
                snapshots += StockSnapshot(
                    productId = cursor.getString(idIndex),
                    stockByWarehouse = converters.toStringDoubleMap(stockJson).mapValues { it.value.toInt() },
                    costPriceToman = cursor.getDouble(costIndex).toLong(),
                    salePriceToman = cursor.getDouble(priceIndex).toLong()
                )
            }
        }

        val withLayers = mutableSetOf<String>()
        db.query("SELECT DISTINCT `productId` FROM `stock_layers`").use { cursor ->
            while (cursor.moveToNext()) withLayers += cursor.getString(0)
        }

        val now = System.currentTimeMillis()
        val plans = InitialLayerBackfill.build(
            snapshots = snapshots,
            productsWithLayers = withLayers,
            newId = { _, _ -> UUID.randomUUID().toString() }
        )

        for (plan in plans) {
            db.execSQL(
                "INSERT INTO `stock_layers` " +
                    "(`id`, `productId`, `warehouseId`, `receivedAt`, `createdAt`, `qtyIn`, " +
                    "`qtyRemaining`, `unitCost`, `listSalePrice`, `sourceType`, `sourceId`, `note`) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'INITIAL', NULL, ?)",
                arrayOf(
                    plan.id,
                    plan.productId,
                    plan.warehouseId,
                    now,
                    now,
                    plan.qty,
                    plan.qty,
                    plan.unitCost,
                    plan.listSalePrice,
                    plan.note
                )
            )
        }
    }
}
