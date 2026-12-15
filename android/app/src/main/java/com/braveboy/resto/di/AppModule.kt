package com.braveboy.resto.di

import com.braveboy.resto.data.local.datastore.SessionStore
import com.braveboy.resto.data.local.datastore.TenantPreferences
import com.braveboy.resto.data.local.db.AppDatabase
import com.braveboy.resto.data.remote.NetworkModule
import com.braveboy.resto.data.repository.AccountingReportRepository
import com.braveboy.resto.data.repository.AccountingReportRepositoryImpl
import com.braveboy.resto.data.repository.AuthRepository
import com.braveboy.resto.data.repository.AuthRepositoryImpl
import com.braveboy.resto.data.repository.BankSmsRepository
import com.braveboy.resto.data.repository.BankSmsRepositoryImpl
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
import com.braveboy.resto.data.repository.TenantRepositoryImpl
import com.braveboy.resto.data.repository.TreasuryRepository
import com.braveboy.resto.data.repository.TreasuryRepositoryImpl
import com.braveboy.resto.data.service.PurchaseService
import com.braveboy.resto.data.service.SaleService
import com.braveboy.resto.data.service.StockInService
import com.braveboy.resto.data.sync.SyncManager
import com.braveboy.resto.ui.auth.BusinessSetupViewModel
import com.braveboy.resto.ui.auth.LoginViewModel
import com.braveboy.resto.ui.customer.CustomerViewModel
import com.braveboy.resto.ui.dashboard.DashboardViewModel
import com.braveboy.resto.ui.expenses.ExpensesViewModel
import com.braveboy.resto.ui.inventory.InventoryViewModel
import com.braveboy.resto.ui.messages.MessagesViewModel
import com.braveboy.resto.ui.orders.SalesOrdersViewModel
import com.braveboy.resto.ui.pos.PosViewModel
import com.braveboy.resto.ui.purchases.PurchasesViewModel
import com.braveboy.resto.ui.reports.ReportsViewModel
import com.braveboy.resto.ui.supplier.SupplierViewModel
import com.braveboy.resto.ui.treasury.BankAccountsViewModel
import com.braveboy.resto.ui.treasury.BankSmsViewModel
import com.braveboy.resto.ui.treasury.ChequesAndCreditsViewModel
import com.braveboy.resto.ui.treasury.PartyStatementViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val databaseModule = module {
    single { AppDatabase.getInstance(androidContext()) }
    single { get<AppDatabase>().tenantDao() }
    single { get<AppDatabase>().productDao() }
    single { get<AppDatabase>().stockLayerDao() }
    single { get<AppDatabase>().salesOrderDao() }
    single { get<AppDatabase>().customerDao() }
    single { get<AppDatabase>().supplierDao() }
    single { get<AppDatabase>().purchaseDao() }
    single { get<AppDatabase>().purchaseItemDao() }
    single { get<AppDatabase>().expenseDao() }
    single { get<AppDatabase>().ledgerDao() }
    single { get<AppDatabase>().cartDao() }
    single { get<AppDatabase>().salesInvoiceDao() }
    single { get<AppDatabase>().financialAccountDao() }
    single { get<AppDatabase>().accountTransactionDao() }
    single { get<AppDatabase>().chequeDao() }
    single { get<AppDatabase>().creditDebtDao() }
    single { get<AppDatabase>().bankSmsDao() }

    single { SessionStore(androidContext()) }
    single { TenantPreferences(androidContext()) }
}

val networkModule = module {
    single { NetworkModule.apiService }
}

val repositoryModule = module {
    single<AuthRepository> {
        AuthRepositoryImpl(
            apiService = get(),
            sessionStore = get(),
            tenantPreferences = get(),
            database = get()
        )
    }
    single<TenantRepository> { TenantRepositoryImpl(tenantDao = get(), tenantPreferences = get()) }
    single<ProductRepository> { ProductRepositoryImpl(productDao = get(), ledgerDao = get()) }
    single<CartRepository> { CartRepositoryImpl(cartDao = get()) }
    single<SalesOrderRepository> {
        SalesOrderRepositoryImpl(
            salesOrderDao = get(),
            productDao = get(),
            ledgerDao = get(),
            cartDao = get(),
            customerDao = get()
        )
    }
    single<CustomerRepository> { CustomerRepositoryImpl(customerDao = get()) }
    single<SupplierRepository> { SupplierRepositoryImpl(supplierDao = get()) }
    single<PurchaseRepository> {
        PurchaseRepositoryImpl(
            purchaseDao = get(),
            productDao = get(),
            database = get(),
            apiService = get()
        )
    }
    single<ExpenseRepository> { ExpenseRepositoryImpl(expenseDao = get(), apiService = get(), txDao = get()) }
    single<TreasuryRepository> {
        TreasuryRepositoryImpl(
            database = get(),
            accountDao = get(),
            txDao = get(),
            chequeDao = get(),
            debtDao = get(),
            salesOrderDao = get(),
            purchaseDao = get(),
            ledgerDao = get()
        )
    }
    single<MessageRepository> { MessageRepositoryImpl() }
    single<LedgerRepository> {
        LedgerRepositoryImpl(
            ledgerDao = get(),
            salesOrderDao = get(),
            productDao = get(),
            expenseDao = get()
        )
    }
    single<AccountingReportRepository> {
        AccountingReportRepositoryImpl(
            salesInvoiceDao = get(),
            stockLayerDao = get(),
            purchaseItemDao = get(),
            purchaseDao = get(),
            expenseDao = get()
        )
    }
    single<BankSmsRepository> {
        BankSmsRepositoryImpl(
            database = get(),
            bankSmsDao = get(),
            accountDao = get(),
            treasuryRepository = get(),
            expenseRepository = get()
        )
    }
}

val serviceModule = module {
    single {
        StockInService(
            database = get(),
            productDao = get(),
            layerDao = get(),
            ledgerDao = get()
        )
    }
    single {
        SaleService(
            database = get(),
            productDao = get(),
            layerDao = get(),
            invoiceDao = get(),
            ledgerDao = get()
        )
    }
    single {
        PurchaseService(
            database = get(),
            productDao = get(),
            layerDao = get(),
            purchaseDao = get(),
            purchaseItemDao = get(),
            ledgerDao = get()
        )
    }
    single {
        SyncManager(
            database = get(),
            apiService = get(),
            productRepository = get(),
            customerRepository = get(),
            supplierRepository = get(),
            salesOrderRepository = get(),
            expenseRepository = get(),
            purchaseRepository = get()
        )
    }
}

val viewModelModule = module {
    viewModel { LoginViewModel(get()) }
    viewModel { BusinessSetupViewModel(get()) }
    viewModel { DashboardViewModel(get(), get(), get(), get(), get(), get(), get(), get(), get()) }
    viewModel {
        PosViewModel(
            tenantRepository = get(),
            productRepository = get(),
            cartRepository = get(),
            salesOrderRepository = get(),
            customerRepository = get(),
            saleService = get(),
            tenantPreferences = get(),
            treasuryRepository = get()
        )
    }
    viewModel { InventoryViewModel(get(), get(), get(), get(), get()) }
    viewModel { CustomerViewModel(get(), get(), get()) }
    viewModel { SupplierViewModel(get(), get(), get()) }
    viewModel { PurchasesViewModel(get(), get(), get(), get(), get()) }
    viewModel { ExpensesViewModel(get(), get(), get(), get()) }
    viewModel { MessagesViewModel(get(), get(), get(), get(), get(), get()) }
    viewModel { SalesOrdersViewModel(get(), get(), get()) }
    viewModel { ReportsViewModel(get(), get(), get(), get(), get(), get(), get(), getOrNull()) }
    viewModel { BankAccountsViewModel(get(), get()) }
    viewModel { ChequesAndCreditsViewModel(get(), get(), get(), get(), get()) }
    viewModel { PartyStatementViewModel(get(), get(), get(), get()) }
    viewModel { BankSmsViewModel(get(), get(), get(), get(), get(), get(), get(), get()) }
}

val appModule = listOf(
    databaseModule,
    networkModule,
    repositoryModule,
    serviceModule,
    viewModelModule
)
