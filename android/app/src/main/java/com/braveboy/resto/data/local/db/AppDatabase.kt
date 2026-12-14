package com.braveboy.resto.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.braveboy.resto.data.local.db.dao.AccountTransactionDao
import com.braveboy.resto.data.local.db.dao.AppSettingsDao
import com.braveboy.resto.data.local.db.dao.BankSmsDao
import com.braveboy.resto.data.local.db.dao.CartDao
import com.braveboy.resto.data.local.db.dao.ChequeDao
import com.braveboy.resto.data.local.db.dao.CreditDebtDao
import com.braveboy.resto.data.local.db.dao.CustomerDao
import com.braveboy.resto.data.local.db.dao.ExpenseCategoryDao
import com.braveboy.resto.data.local.db.dao.ExpenseDao
import com.braveboy.resto.data.local.db.dao.FinancialAccountDao
import com.braveboy.resto.data.local.db.dao.LedgerDao
import com.braveboy.resto.data.local.db.dao.ProductDao
import com.braveboy.resto.data.local.db.dao.PurchaseDao
import com.braveboy.resto.data.local.db.dao.PurchaseItemDao
import com.braveboy.resto.data.local.db.dao.SalesInvoiceDao
import com.braveboy.resto.data.local.db.dao.SalesOrderDao
import com.braveboy.resto.data.local.db.dao.StockLayerDao
import com.braveboy.resto.data.local.db.dao.SupplierDao
import com.braveboy.resto.data.local.db.dao.TenantDao
import com.braveboy.resto.data.local.db.entity.AccountTransactionEntity
import com.braveboy.resto.data.local.db.entity.AppSettingsEntity
import com.braveboy.resto.data.local.db.entity.BankSmsRecordEntity
import com.braveboy.resto.data.local.db.entity.CartItemEntity
import com.braveboy.resto.data.local.db.entity.ChequeEntity
import com.braveboy.resto.data.local.db.entity.CreditDebtEntity
import com.braveboy.resto.data.local.db.entity.CustomerEntity
import com.braveboy.resto.data.local.db.entity.ExpenseCategoryEntity
import com.braveboy.resto.data.local.db.entity.ExpenseEntity
import com.braveboy.resto.data.local.db.entity.FinancialAccountEntity
import com.braveboy.resto.data.local.db.entity.LedgerEntryEntity
import com.braveboy.resto.data.local.db.entity.OrganizationEntity
import com.braveboy.resto.data.local.db.entity.PriceChangeEntity
import com.braveboy.resto.data.local.db.entity.ProductEntity
import com.braveboy.resto.data.local.db.entity.PurchaseEntity
import com.braveboy.resto.data.local.db.entity.PurchaseItemEntity
import com.braveboy.resto.data.local.db.entity.SalesInvoiceEntity
import com.braveboy.resto.data.local.db.entity.SalesLineEntity
import com.braveboy.resto.data.local.db.entity.SalesOrderEntity
import com.braveboy.resto.data.local.db.entity.StockLayerEntity
import com.braveboy.resto.data.local.db.entity.StockMoveEntity
import com.braveboy.resto.data.local.db.entity.StoreEntity
import com.braveboy.resto.data.local.db.entity.SupplierEntity
import com.braveboy.resto.data.local.db.entity.WarehouseEntity

@Database(
    entities = [
        OrganizationEntity::class,
        StoreEntity::class,
        WarehouseEntity::class,
        ProductEntity::class,
        CustomerEntity::class,
        SupplierEntity::class,
        PurchaseEntity::class,
        ExpenseEntity::class,
        SalesOrderEntity::class,
        LedgerEntryEntity::class,
        CartItemEntity::class,
        StockLayerEntity::class,
        StockMoveEntity::class,
        PriceChangeEntity::class,
        SalesInvoiceEntity::class,
        SalesLineEntity::class,
        PurchaseItemEntity::class,
        ExpenseCategoryEntity::class,
        AppSettingsEntity::class,
        FinancialAccountEntity::class,
        AccountTransactionEntity::class,
        ChequeEntity::class,
        CreditDebtEntity::class,
        BankSmsRecordEntity::class
    ],
    version = 7
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun tenantDao(): TenantDao
    abstract fun productDao(): ProductDao
    abstract fun customerDao(): CustomerDao
    abstract fun supplierDao(): SupplierDao
    abstract fun purchaseDao(): PurchaseDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun salesOrderDao(): SalesOrderDao
    abstract fun ledgerDao(): LedgerDao
    abstract fun cartDao(): CartDao
    abstract fun stockLayerDao(): StockLayerDao
    abstract fun salesInvoiceDao(): SalesInvoiceDao
    abstract fun purchaseItemDao(): PurchaseItemDao
    abstract fun expenseCategoryDao(): ExpenseCategoryDao
    abstract fun appSettingsDao(): AppSettingsDao
    abstract fun financialAccountDao(): FinancialAccountDao
    abstract fun accountTransactionDao(): AccountTransactionDao
    abstract fun chequeDao(): ChequeDao
    abstract fun creditDebtDao(): CreditDebtDao
    abstract fun bankSmsDao(): BankSmsDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "resto_db"
                )
                    .addMigrations(
                        RestoMigrations.MIGRATION_4_5,
                        RestoMigrations.MIGRATION_5_6,
                        RestoMigrations.MIGRATION_6_7
                    )
                    .fallbackToDestructiveMigration()
                    .addCallback(AccountingSeed.callback)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
