package com.braveboy.resto.di

import android.content.Context
import com.braveboy.resto.data.local.datastore.TenantPreferences
import com.braveboy.resto.data.local.db.AppDatabase
import com.braveboy.resto.data.repository.CartRepository
import com.braveboy.resto.data.repository.CartRepositoryImpl
import com.braveboy.resto.data.repository.CustomerRepository
import com.braveboy.resto.data.repository.CustomerRepositoryImpl
import com.braveboy.resto.data.repository.ExpenseRepository
import com.braveboy.resto.data.repository.ExpenseRepositoryImpl
import com.braveboy.resto.data.repository.LedgerRepository
import com.braveboy.resto.data.repository.LedgerRepositoryImpl
import com.braveboy.resto.data.repository.MessageRepository
import com.braveboy.resto.data.repository.MessageRepositoryImpl
import com.braveboy.resto.data.repository.ProductRepository
import com.braveboy.resto.data.repository.ProductRepositoryImpl
import com.braveboy.resto.data.repository.PurchaseRepository
import com.braveboy.resto.data.repository.PurchaseRepositoryImpl
import com.braveboy.resto.data.repository.SalesOrderRepository
import com.braveboy.resto.data.repository.SalesOrderRepositoryImpl
import com.braveboy.resto.data.repository.SupplierRepository
import com.braveboy.resto.data.repository.SupplierRepositoryImpl
import com.braveboy.resto.data.repository.TenantRepository
import com.braveboy.resto.data.repository.TreasuryRepository
import com.braveboy.resto.data.repository.TreasuryRepositoryImpl
import com.braveboy.resto.data.local.datastore.SessionStore
import com.braveboy.resto.data.remote.NetworkModule
import com.braveboy.resto.data.repository.AccountingReportRepository
import com.braveboy.resto.data.repository.AccountingReportRepositoryImpl
import com.braveboy.resto.data.repository.AuthRepository
import com.braveboy.resto.data.repository.AuthRepositoryImpl
import com.braveboy.resto.data.repository.TenantRepositoryImpl
import com.braveboy.resto.data.service.PurchaseService
import com.braveboy.resto.data.service.SaleService
import com.braveboy.resto.data.service.StockInService
import com.braveboy.resto.data.sync.SyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.getValue

class AppContainer(private val context: Context) {

    val database: AppDatabase by lazy {
        AppDatabase.getInstance(context)
    }

    val sessionStore: SessionStore by lazy {
        SessionStore(context)
    }

    val tenantPreferences: TenantPreferences by lazy {
        TenantPreferences(context)
    }

    val authRepository: AuthRepository by lazy {
        AuthRepositoryImpl(
            apiService = NetworkModule.apiService,
            sessionStore = sessionStore,
            tenantPreferences = tenantPreferences,
            database = database
        )
    }

    init {
        NetworkModule.initialize(sessionStore) {
            CoroutineScope(Dispatchers.IO).launch {
                authRepository.invalidateSession()
            }
        }
    }

    val tenantRepository: TenantRepository by lazy {
        TenantRepositoryImpl(
            tenantDao = database.tenantDao(),
            tenantPreferences = tenantPreferences
        )
    }

    val productRepository: ProductRepository by lazy {
        ProductRepositoryImpl(
            productDao = database.productDao(),
            ledgerDao = database.ledgerDao()
        )
    }

    val stockInService: StockInService by lazy {
        StockInService(
            database = database,
            productDao = database.productDao(),
            layerDao = database.stockLayerDao(),
            ledgerDao = database.ledgerDao()
        )
    }

    val saleService: SaleService by lazy {
        SaleService(
            database = database,
            productDao = database.productDao(),
            layerDao = database.stockLayerDao(),
            invoiceDao = database.salesInvoiceDao(),
            ledgerDao = database.ledgerDao()
        )
    }

    val cartRepository: CartRepository by lazy {
        CartRepositoryImpl(
            cartDao = database.cartDao()
        )
    }

    val salesOrderRepository: SalesOrderRepository by lazy {
        SalesOrderRepositoryImpl(
            salesOrderDao = database.salesOrderDao(),
            productDao = database.productDao(),
            ledgerDao = database.ledgerDao(),
            cartDao = database.cartDao(),
            customerDao = database.customerDao()
        )
    }

    val customerRepository: CustomerRepository by lazy {
        CustomerRepositoryImpl(
            customerDao = database.customerDao()
        )
    }

    val supplierRepository: SupplierRepository by lazy {
        SupplierRepositoryImpl(
            supplierDao = database.supplierDao()
        )
    }

    val purchaseRepository: PurchaseRepository by lazy {
        PurchaseRepositoryImpl(
            purchaseDao = database.purchaseDao(),
            productDao = database.productDao(),
            database = database
        )
    }

    val expenseRepository: ExpenseRepository by lazy {
        ExpenseRepositoryImpl(
            expenseDao = database.expenseDao(),
            txDao = database.accountTransactionDao()
        )
    }

    val treasuryRepository: TreasuryRepository by lazy {
        TreasuryRepositoryImpl(
            database = database,
            accountDao = database.financialAccountDao(),
            txDao = database.accountTransactionDao(),
            chequeDao = database.chequeDao(),
            debtDao = database.creditDebtDao(),
            salesOrderDao = database.salesOrderDao(),
            purchaseDao = database.purchaseDao(),
            ledgerDao = database.ledgerDao()
        )
    }

    val messageRepository: MessageRepository by lazy {
        MessageRepositoryImpl()
    }

    val accountingReportRepository: AccountingReportRepository by lazy {
        AccountingReportRepositoryImpl(
            salesInvoiceDao = database.salesInvoiceDao(),
            stockLayerDao = database.stockLayerDao(),
            purchaseItemDao = database.purchaseItemDao(),
            purchaseDao = database.purchaseDao(),
            expenseDao = database.expenseDao()
        )
    }

    val purchaseService: PurchaseService by lazy {
        PurchaseService(
            database = database,
            productDao = database.productDao(),
            layerDao = database.stockLayerDao(),
            purchaseDao = database.purchaseDao(),
            purchaseItemDao = database.purchaseItemDao(),
            ledgerDao = database.ledgerDao()
        )
    }

    val ledgerRepository: LedgerRepository by lazy {
        LedgerRepositoryImpl(
            ledgerDao = database.ledgerDao(),
            salesOrderDao = database.salesOrderDao(),
            productDao = database.productDao(),
            expenseDao = database.expenseDao()
        )
    }

    val syncManager: SyncManager by lazy {
        SyncManager(
            database = database,
            apiService = NetworkModule.apiService,
            productRepository = productRepository,
            customerRepository = customerRepository,
            supplierRepository = supplierRepository,
            salesOrderRepository = salesOrderRepository,
            expenseRepository = expenseRepository,
            purchaseRepository = purchaseRepository
        )
    }
}
