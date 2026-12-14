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
            createTreasuryTables(db)
            migrateExpenses(db)
            migrateExistingOrderAndPurchaseColumns(db)
            backfillInitialLayers(db)
            AccountingSeed.seed(db)
        }
    }

    val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            addColumnIfMissing(db, "cheques", "settledAmount", "INTEGER NOT NULL DEFAULT 0")
            db.execSQL(
                """CREATE TABLE IF NOT EXISTS `bank_sms_records` (
                    `id` TEXT NOT NULL,
                    `orgId` TEXT NOT NULL,
                    `sender` TEXT NOT NULL,
                    `rawBody` TEXT NOT NULL,
                    `messageHash` TEXT NOT NULL,
                    `receivedAt` INTEGER NOT NULL,
                    `bankName` TEXT NOT NULL DEFAULT '',
                    `direction` TEXT NOT NULL,
                    `amountToman` INTEGER NOT NULL,
                    `originalAmountRaw` INTEGER NOT NULL DEFAULT 0,
                    `rawUnit` TEXT NOT NULL DEFAULT 'RIAL',
                    `method` TEXT NOT NULL DEFAULT 'CARD_TO_CARD',
                    `cardLast4` TEXT NOT NULL DEFAULT '',
                    `accountFragment` TEXT NOT NULL DEFAULT '',
                    `refNumber` TEXT NOT NULL DEFAULT '',
                    `balanceAfter` INTEGER,
                    `isChequeHint` INTEGER NOT NULL DEFAULT 0,
                    `chequeNumber` TEXT NOT NULL DEFAULT '',
                    `counterpartyHint` TEXT NOT NULL DEFAULT '',
                    `matchedAccountId` TEXT,
                    `status` TEXT NOT NULL DEFAULT 'PENDING',
                    `appliedTargetType` TEXT,
                    `appliedTargetId` TEXT,
                    `note` TEXT NOT NULL DEFAULT '',
                    `createdAt` INTEGER NOT NULL DEFAULT 0,
                    PRIMARY KEY(`id`)
                )"""
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_bank_sms_records_orgId` ON `bank_sms_records` (`orgId`)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_bank_sms_records_orgId_messageHash` ON `bank_sms_records` (`orgId`, `messageHash`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_bank_sms_records_status` ON `bank_sms_records` (`status`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_bank_sms_records_receivedAt` ON `bank_sms_records` (`receivedAt`)")
        }
    }

    val MIGRATION_6_7 = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            addColumnIfMissing(db, "credit_debts", "guaranteeType", "TEXT NOT NULL DEFAULT 'NONE'")
            addColumnIfMissing(db, "credit_debts", "guaranteeRef", "TEXT NOT NULL DEFAULT ''")
            addColumnIfMissing(db, "credit_debts", "guaranteeImagePath", "TEXT")
        }
    }

    private fun hasColumn(db: SupportSQLiteDatabase, table: String, column: String): Boolean {
        db.query("PRAGMA table_info(`$table`)").use { cursor ->
            val nameIdx = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) {
                if (nameIdx >= 0 && cursor.getString(nameIdx) == column) return true
            }
        }
        return false
    }

    private fun addColumnIfMissing(db: SupportSQLiteDatabase, table: String, column: String, definition: String) {
        if (!hasColumn(db, table, column)) {
            db.execSQL("ALTER TABLE `$table` ADD COLUMN `$column` $definition")
        }
    }

    private fun migrateExistingOrderAndPurchaseColumns(db: SupportSQLiteDatabase) {
        addColumnIfMissing(db, "purchases", "paidAmount", "REAL NOT NULL DEFAULT 0.0")
        addColumnIfMissing(db, "purchases", "expectedDeliveryDate", "INTEGER")
        addColumnIfMissing(db, "purchases", "deliveredAt", "INTEGER")
        addColumnIfMissing(db, "purchases", "paymentDueDate", "INTEGER")
        addColumnIfMissing(db, "purchases", "notes", "TEXT NOT NULL DEFAULT ''")

        addColumnIfMissing(db, "sales_orders", "paidAmount", "REAL NOT NULL DEFAULT 0.0")
        addColumnIfMissing(db, "sales_orders", "expectedDeliveryDate", "INTEGER")
        addColumnIfMissing(db, "sales_orders", "deliveredAt", "INTEGER")
        addColumnIfMissing(db, "sales_orders", "paymentDueDate", "INTEGER")

        addColumnIfMissing(db, "expenses", "accountId", "TEXT")
        addColumnIfMissing(db, "expenses", "receiptRefNumber", "TEXT NOT NULL DEFAULT ''")
        addColumnIfMissing(db, "expenses", "receiptImagePath", "TEXT")

        addColumnIfMissing(db, "ledger_entries", "accountId", "TEXT")
        addColumnIfMissing(db, "ledger_entries", "receiptRefNumber", "TEXT NOT NULL DEFAULT ''")
        addColumnIfMissing(db, "ledger_entries", "receiptImagePath", "TEXT")
    }

    private fun createTreasuryTables(db: SupportSQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS `financial_accounts` (
                `id` TEXT NOT NULL,
                `orgId` TEXT NOT NULL,
                `storeId` TEXT NOT NULL,
                `type` TEXT NOT NULL,
                `title` TEXT NOT NULL,
                `bankName` TEXT NOT NULL,
                `ownerName` TEXT NOT NULL,
                `cardNumber` TEXT NOT NULL,
                `iban` TEXT NOT NULL,
                `accountNumber` TEXT NOT NULL,
                `initialBalance` INTEGER NOT NULL,
                `initialBalanceDate` INTEGER NOT NULL,
                `isDefault` INTEGER NOT NULL,
                `isActive` INTEGER NOT NULL,
                `note` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )"""
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_financial_accounts_orgId` ON `financial_accounts` (`orgId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_financial_accounts_storeId` ON `financial_accounts` (`storeId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_financial_accounts_type` ON `financial_accounts` (`type`)")

        db.execSQL(
            """CREATE TABLE IF NOT EXISTS `account_transactions` (
                `id` TEXT NOT NULL,
                `orgId` TEXT NOT NULL,
                `storeId` TEXT NOT NULL,
                `accountId` TEXT NOT NULL,
                `relatedAccountId` TEXT,
                `direction` TEXT NOT NULL,
                `amount` INTEGER NOT NULL,
                `method` TEXT NOT NULL,
                `sourceType` TEXT NOT NULL,
                `sourceId` TEXT,
                `partyType` TEXT,
                `partyId` TEXT,
                `partyName` TEXT NOT NULL,
                `receiptRefNumber` TEXT NOT NULL,
                `receiptImagePath` TEXT,
                `occurredAt` INTEGER NOT NULL,
                `note` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )"""
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_account_transactions_orgId` ON `account_transactions` (`orgId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_account_transactions_accountId` ON `account_transactions` (`accountId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_account_transactions_occurredAt` ON `account_transactions` (`occurredAt`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_account_transactions_sourceType_sourceId` ON `account_transactions` (`sourceType`, `sourceId`)")

        db.execSQL(
            """CREATE TABLE IF NOT EXISTS `cheques` (
                `id` TEXT NOT NULL,
                `orgId` TEXT NOT NULL,
                `storeId` TEXT NOT NULL,
                `direction` TEXT NOT NULL,
                `chequeNumber` TEXT NOT NULL,
                `sayadId` TEXT NOT NULL,
                `issuerBankName` TEXT NOT NULL,
                `bankAccountId` TEXT,
                `partyType` TEXT NOT NULL,
                `partyId` TEXT NOT NULL,
                `partyName` TEXT NOT NULL,
                `refType` TEXT NOT NULL,
                `refId` TEXT,
                `refNumber` TEXT NOT NULL,
                `amount` INTEGER NOT NULL,
                `issueDate` INTEGER NOT NULL,
                `dueDate` INTEGER NOT NULL,
                `status` TEXT NOT NULL,
                `endorsedToPartyId` TEXT,
                `endorsedToPartyName` TEXT,
                `endorsedRefId` TEXT,
                `imagePath` TEXT,
                `clearedAt` INTEGER,
                `clearedTransactionId` TEXT,
                `note` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )"""
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_cheques_orgId` ON `cheques` (`orgId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_cheques_bankAccountId` ON `cheques` (`bankAccountId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_cheques_dueDate` ON `cheques` (`dueDate`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_cheques_status` ON `cheques` (`status`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_cheques_refType_refId` ON `cheques` (`refType`, `refId`)")

        db.execSQL(
            """CREATE TABLE IF NOT EXISTS `credit_debts` (
                `id` TEXT NOT NULL,
                `orgId` TEXT NOT NULL,
                `storeId` TEXT NOT NULL,
                `direction` TEXT NOT NULL,
                `partyType` TEXT NOT NULL,
                `partyId` TEXT NOT NULL,
                `partyName` TEXT NOT NULL,
                `refType` TEXT NOT NULL,
                `refId` TEXT NOT NULL,
                `refNumber` TEXT NOT NULL,
                `installmentLabel` TEXT NOT NULL,
                `totalAmount` INTEGER NOT NULL,
                `paidAmount` INTEGER NOT NULL,
                `dueDate` INTEGER NOT NULL,
                `status` TEXT NOT NULL,
                `note` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL,
                `settledAt` INTEGER,
                PRIMARY KEY(`id`)
            )"""
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_credit_debts_orgId` ON `credit_debts` (`orgId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_credit_debts_partyType_partyId` ON `credit_debts` (`partyType`, `partyId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_credit_debts_dueDate` ON `credit_debts` (`dueDate`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_credit_debts_status` ON `credit_debts` (`status`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_credit_debts_refType_refId` ON `credit_debts` (`refType`, `refId`)")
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
        addColumnIfMissing(db, "expenses", "occurredOn", "INTEGER NOT NULL DEFAULT 0")
        addColumnIfMissing(db, "expenses", "categoryId", "TEXT")
        addColumnIfMissing(db, "expenses", "taxAmount", "INTEGER NOT NULL DEFAULT 0")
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
