package com.braveboy.resto.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.braveboy.resto.data.local.datastore.TenantPreferences
import com.braveboy.resto.data.model.Expense
import com.braveboy.resto.data.model.FinancialAccountWithBalance
import com.braveboy.resto.data.model.LedgerCategory
import com.braveboy.resto.data.model.LedgerEntry
import com.braveboy.resto.data.model.LedgerType
import com.braveboy.resto.data.model.MetricsSummary
import com.braveboy.resto.data.model.SalesOrder
import com.braveboy.resto.data.model.TenantState
import com.braveboy.resto.data.model.TreasuryOverview
import com.braveboy.resto.data.repository.AccountingReportRepository
import com.braveboy.resto.data.repository.ExpenseRepository
import com.braveboy.resto.data.repository.LedgerRepository
import com.braveboy.resto.data.repository.ProductRepository
import com.braveboy.resto.data.repository.SalesOrderRepository
import com.braveboy.resto.data.repository.SupplierRepository
import com.braveboy.resto.data.repository.TenantRepository
import com.braveboy.resto.data.repository.TreasuryRepository
import com.braveboy.resto.domain.money.MoneyAdapter
import com.braveboy.resto.domain.report.ProfitReport
import com.braveboy.resto.domain.treasury.TransactionDirection
import com.braveboy.resto.domain.treasury.TransactionMethod
import com.braveboy.resto.util.PersianFormatter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

class DashboardViewModel(
    private val tenantRepository: TenantRepository,
    private val ledgerRepository: LedgerRepository,
    private val productRepository: ProductRepository,
    private val supplierRepository: SupplierRepository,
    private val salesOrderRepository: SalesOrderRepository,
    private val accountingReportRepository: AccountingReportRepository,
    private val expenseRepository: ExpenseRepository? = null,
    private val tenantPreferences: TenantPreferences? = null,
    private val treasuryRepository: TreasuryRepository? = null
) : ViewModel() {

    val tenantState: StateFlow<TenantState> = tenantRepository.getTenantState().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TenantState()
    )

    private val _isRefreshing = MutableStateFlow(true)

    @OptIn(ExperimentalCoroutinesApi::class)
    val isLoading: StateFlow<Boolean> = combine(
        tenantState,
        _isRefreshing
    ) { state, refreshing ->
        state.activeOrgId.isBlank() || refreshing
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    val inflowCategories: StateFlow<List<String>> = tenantPreferences?.inflowCategories?.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = listOf("ورود نقدینگی", "شارژ حساب", "تزریق سرمایه", "دریافت وام")
    ) ?: MutableStateFlow(listOf("ورود نقدینگی", "شارژ حساب", "تزریق سرمایه", "دریافت وام"))

    val outflowCategories: StateFlow<List<String>> = tenantPreferences?.outflowCategories?.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = listOf("خروج نقدینگی", "قبوض و شارژ", "اجاره دفتر/مغازه", "حقوق و دستمزد", "خرید ملزومات")
    ) ?: MutableStateFlow(listOf("خروج نقدینگی", "قبوض و شارژ", "اجاره دفتر/مغازه", "حقوق و دستمزد", "خرید ملزومات"))

    fun saveFinancialCategory(isCredit: Boolean, categoryName: String) {
        viewModelScope.launch {
            if (isCredit) {
                tenantPreferences?.saveInflowCategory(categoryName)
            } else {
                tenantPreferences?.saveOutflowCategory(categoryName)
            }
        }
    }

    fun deleteFinancialCategory(isCredit: Boolean, categoryName: String) {
        viewModelScope.launch {
            if (isCredit) {
                tenantPreferences?.deleteInflowCategory(categoryName)
            } else {
                tenantPreferences?.deleteOutflowCategory(categoryName)
            }
        }
    }

    init {
        viewModelScope.launch {
            tenantState.collect { state ->
                if (state.activeOrgId.isNotBlank()) {
                    _isRefreshing.value = true
                    viewModelScope.launch {
                        try {
                            salesOrderRepository.refreshOrders(state.activeOrgId)
                        } catch (_: Exception) {}
                    }
                    viewModelScope.launch {
                        try {
                            productRepository.refreshProducts(state.activeOrgId)
                        } catch (_: Exception) {}
                    }
                    viewModelScope.launch {
                        try {
                            kotlinx.coroutines.delay(600L)
                        } finally {
                            _isRefreshing.value = false
                        }
                    }
                }
            }
        }
    }

    /** سود ماه جاری از مدل جدید؛ اگر فروشی روی مدل جدید نبود null است. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val liveMonthProfit: StateFlow<ProfitReport?> = tenantState.flatMapLatest { state ->
        flow {
            emit(
                if (state.activeOrgId.isBlank()) null
                else accountingReportRepository.profit(
                    state.activeOrgId,
                    monthStartMillis(),
                    System.currentTimeMillis()
                )
            )
        }
    }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5000), initialValue = null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val metricsSummary: StateFlow<MetricsSummary> = combine(
        tenantState.flatMapLatest { state ->
            ledgerRepository.getMetricsSummary(state.activeOrgId, state.activeStoreId)
        },
        liveMonthProfit
    ) { legacy, live ->
        if (live != null && (live.grossSales > 0L || live.cogs > 0L)) {
            legacy.copy(
                totalRevenue = MoneyAdapter.toDouble(live.grossSales),
                totalExpenses = MoneyAdapter.toDouble(live.expenses),
                netProfit = MoneyAdapter.toDouble(live.netProfit)
            )
        } else {
            legacy
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MetricsSummary()
    )

    private fun monthStartMillis(): Long = Calendar.getInstance().apply {
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    @OptIn(ExperimentalCoroutinesApi::class)
    val ledgerEntries: StateFlow<List<LedgerEntry>> = tenantState.flatMapLatest { state ->
        ledgerRepository.getLedgerEntriesByStore(state.activeOrgId, state.activeStoreId)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val recentSalesOrders: StateFlow<List<SalesOrder>> = tenantState.flatMapLatest { state ->
        salesOrderRepository.getOrdersByStore(state.activeOrgId, state.activeStoreId)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val accounts: StateFlow<List<FinancialAccountWithBalance>> = tenantState.flatMapLatest { state ->
        treasuryRepository?.getAccountsWithBalances(state.activeOrgId)
            ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val treasuryOverview: StateFlow<TreasuryOverview> = tenantState.flatMapLatest { state ->
        treasuryRepository?.getTreasuryOverview(state.activeOrgId)
            ?: kotlinx.coroutines.flow.flowOf(TreasuryOverview())
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TreasuryOverview()
    )

    private val _isRecordEntryDialogOpen = MutableStateFlow(false)
    val isRecordEntryDialogOpen: StateFlow<Boolean> = _isRecordEntryDialogOpen.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    fun openRecordEntryDialog() {
        _isRecordEntryDialogOpen.value = true
    }

    fun closeRecordEntryDialog() {
        _isRecordEntryDialogOpen.value = false
    }

    fun recordLedgerEntry(
        type: LedgerType,
        category: LedgerCategory,
        amount: Double,
        description: String,
        accountId: String? = null,
        receiptRefNumber: String = "",
        receiptImagePath: String? = null
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                val state = tenantState.value
                val entryNumber = "MAN-${System.currentTimeMillis().toString().takeLast(6)}"
                val entry = LedgerEntry(
                    orgId = state.activeOrgId,
                    storeId = state.activeStoreId,
                    entryNumber = entryNumber,
                    type = type,
                    category = category,
                    amount = amount,
                    description = description,
                    accountId = accountId,
                    receiptRefNumber = receiptRefNumber,
                    receiptImagePath = receiptImagePath
                )
                ledgerRepository.recordEntry(entry)

                // اگر حساب بانکی/صندوق انتخاب شده و ورود نقدینگی است، روی گردش حساب هم ثبت شود.
                if (type == LedgerType.CREDIT && !accountId.isNullOrBlank() && treasuryRepository != null) {
                    treasuryRepository.recordManualTransaction(
                        orgId = state.activeOrgId,
                        storeId = state.activeStoreId,
                        accountId = accountId,
                        direction = TransactionDirection.IN,
                        amount = MoneyAdapter.toLong(amount),
                        method = TransactionMethod.CARD_TO_CARD,
                        receiptRefNumber = receiptRefNumber,
                        receiptImagePath = receiptImagePath,
                        note = description,
                        recordLedger = false
                    )
                }

                // در صورتی که خروج نقدینگی / هزینه باشد، در expenseRepository نیز درج شود تا در گزارشات محاسبه گردد.
                if (type == LedgerType.DEBIT && expenseRepository != null) {
                    val catName = description.split(" - ").firstOrNull()?.ifBlank { "هزینه‌های جاری" } ?: "هزینه‌های جاری"
                    val expense = Expense(
                        id = java.util.UUID.randomUUID().toString(),
                        orgId = state.activeOrgId,
                        storeId = state.activeStoreId,
                        category = catName,
                        amount = amount,
                        paymentMethod = "نقد / کارت",
                        accountId = accountId,
                        receiptRefNumber = receiptRefNumber,
                        receiptImagePath = receiptImagePath,
                        date = PersianFormatter.formatShamsiDate(System.currentTimeMillis()),
                        occurredOn = System.currentTimeMillis(),
                        notes = description
                    )
                    expenseRepository.addExpense(expense)
                }

                _snackbarMessage.value = "تراکنش $entryNumber ثبت شد"
                _isRecordEntryDialogOpen.value = false
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا در ثبت تراکنش: ${e.localizedMessage}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun clearSnackbarMessage() {
        _snackbarMessage.value = null
    }

    class Factory(
        private val tenantRepository: TenantRepository,
        private val ledgerRepository: LedgerRepository,
        private val productRepository: ProductRepository,
        private val supplierRepository: SupplierRepository,
        private val salesOrderRepository: SalesOrderRepository,
        private val accountingReportRepository: AccountingReportRepository,
        private val expenseRepository: ExpenseRepository? = null,
        private val tenantPreferences: TenantPreferences? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DashboardViewModel(
                tenantRepository,
                ledgerRepository,
                productRepository,
                supplierRepository,
                salesOrderRepository,
                accountingReportRepository,
                expenseRepository,
                tenantPreferences
            ) as T
        }
    }
}
