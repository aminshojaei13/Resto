package com.braveboy.resto.ui.treasury

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.braveboy.resto.data.local.datastore.TenantPreferences
import com.braveboy.resto.data.model.BankSmsRecord
import com.braveboy.resto.data.model.Cheque
import com.braveboy.resto.data.model.CreditDebt
import com.braveboy.resto.data.model.Customer
import com.braveboy.resto.data.model.FinancialAccountWithBalance
import com.braveboy.resto.data.model.Purchase
import com.braveboy.resto.data.model.SalesOrder
import com.braveboy.resto.data.model.Supplier
import com.braveboy.resto.data.model.TenantState
import com.braveboy.resto.data.repository.BankSmsMatchSuggestions
import com.braveboy.resto.data.repository.BankSmsRepository
import com.braveboy.resto.data.repository.CustomerRepository
import com.braveboy.resto.data.repository.PurchaseRepository
import com.braveboy.resto.data.repository.SalesOrderRepository
import com.braveboy.resto.data.repository.SupplierRepository
import com.braveboy.resto.data.repository.TenantRepository
import com.braveboy.resto.data.repository.TreasuryRepository
import com.braveboy.resto.domain.treasury.PartyType
import com.braveboy.resto.domain.treasury.TransactionDirection
import com.braveboy.resto.domain.treasury.TransactionMethod
import com.braveboy.resto.util.PersianFormatter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class BankSmsViewModel(
    tenantRepository: TenantRepository,
    private val tenantPreferences: TenantPreferences,
    private val bankSmsRepository: BankSmsRepository,
    private val treasuryRepository: TreasuryRepository,
    private val customerRepository: CustomerRepository,
    private val supplierRepository: SupplierRepository,
    private val salesOrderRepository: SalesOrderRepository,
    private val purchaseRepository: PurchaseRepository
) : ViewModel() {

    val tenantState: StateFlow<TenantState> = tenantRepository.getTenantState().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TenantState()
    )

    val autoCaptureEnabled: StateFlow<Boolean> = tenantPreferences.bankSmsAutoCaptureEnabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val currencyUnit: StateFlow<String> = tenantPreferences.currencyUnit.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "تومان"
    )

    val smsRecords: StateFlow<List<BankSmsRecord>> = tenantState.flatMapLatest { state ->
        bankSmsRepository.getSmsRecords(state.activeOrgId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingCount: StateFlow<Int> = tenantState.flatMapLatest { state ->
        bankSmsRepository.getPendingCount(state.activeOrgId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val accounts: StateFlow<List<FinancialAccountWithBalance>> = tenantState.flatMapLatest { state ->
        treasuryRepository.getAccountsWithBalances(state.activeOrgId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cheques: StateFlow<List<Cheque>> = tenantState.flatMapLatest { state ->
        treasuryRepository.getCheques(state.activeOrgId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val creditDebts: StateFlow<List<CreditDebt>> = tenantState.flatMapLatest { state ->
        treasuryRepository.getCreditDebts(state.activeOrgId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customers: StateFlow<List<Customer>> = tenantState.flatMapLatest { state ->
        customerRepository.getCustomers(state.activeOrgId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val suppliers: StateFlow<List<Supplier>> = tenantState.flatMapLatest { state ->
        supplierRepository.getSuppliers(state.activeOrgId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val orders: StateFlow<List<SalesOrder>> = tenantState.flatMapLatest { state ->
        salesOrderRepository.getAllOrdersByOrg(state.activeOrgId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val purchases: StateFlow<List<Purchase>> = tenantState.flatMapLatest { state ->
        purchaseRepository.getPurchases(state.activeOrgId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    fun clearSnackbarMessage() {
        _snackbarMessage.value = null
    }

    fun setAutoCaptureEnabled(enabled: Boolean) {
        viewModelScope.launch {
            tenantPreferences.setBankSmsAutoCaptureEnabled(enabled)
        }
    }

    fun scanDeviceInbox(context: Context, daysBack: Int = 30) {
        viewModelScope.launch {
            _isScanning.value = true
            try {
                val orgId = tenantState.value.activeOrgId
                val res = bankSmsRepository.scanDeviceInbox(
                    context = context,
                    orgId = orgId,
                    daysBack = daysBack,
                    appCurrencyUnit = currencyUnit.value
                )
                _snackbarMessage.value = if (res.newBankSmsCount > 0) {
                    "${PersianFormatter.toPersianDigits(res.newBankSmsCount)} پیامک بانکی جدید از میان ${PersianFormatter.toPersianDigits(res.scannedTotal)} پیامک شناسایی شد"
                } else {
                    "پیامک بانکی جدیدی در ${PersianFormatter.toPersianDigits(daysBack)} روز اخیر پیدا نشد"
                }
            } catch (e: SecurityException) {
                _snackbarMessage.value = "دسترسی خواندن پیامک داده نشده است"
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا در اسکن پیامک‌ها: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun ingestManualSms(sender: String, body: String) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                val orgId = tenantState.value.activeOrgId
                val lines = body.trim().split(Regex("\n-{3,}\n|\n{3,}"))
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                var added = 0
                for (chunk in lines) {
                    val saved = bankSmsRepository.ingestSmsText(
                        orgId = orgId,
                        sender = sender.ifBlank { "BankSMS" },
                        rawBody = chunk,
                        receivedAt = System.currentTimeMillis(),
                        appCurrencyUnit = currencyUnit.value
                    )
                    if (saved != null) added++
                }
                _snackbarMessage.value = if (added > 0) {
                    "${PersianFormatter.toPersianDigits(added)} پیامک بانکی با موفقیت تجزیه و اضافه شد"
                } else {
                    "متن واردشده به عنوان تراکنش بانکی جدید تشخیص داده نشد یا تکراری بود"
                }
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun suggestionsFor(sms: BankSmsRecord): BankSmsMatchSuggestions {
        return bankSmsRepository.findSuggestions(
            sms = sms,
            openDebts = creditDebts.value,
            activeCheques = cheques.value,
            orders = orders.value,
            purchases = purchases.value,
            customers = customers.value,
            suppliers = suppliers.value
        )
    }

    fun applyAsAccountTransaction(
        smsId: String,
        accountId: String,
        direction: TransactionDirection,
        amount: Long,
        method: TransactionMethod,
        partyType: PartyType?,
        partyId: String?,
        partyName: String,
        note: String
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                val state = tenantState.value
                bankSmsRepository.applyAsAccountTransaction(
                    smsId = smsId,
                    orgId = state.activeOrgId,
                    storeId = state.activeStoreId,
                    accountId = accountId,
                    direction = direction,
                    amount = amount,
                    method = method,
                    partyType = partyType,
                    partyId = partyId,
                    partyName = partyName,
                    note = note
                )
                _snackbarMessage.value = "تراکنش در حساب بانکی ثبت شد"
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun applyAsCreditDebt(
        smsId: String,
        debtId: String,
        accountId: String,
        amount: Long,
        method: TransactionMethod,
        note: String
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                bankSmsRepository.applyAsCreditDebtSettlement(
                    smsId = smsId,
                    debtId = debtId,
                    accountId = accountId,
                    amount = amount,
                    method = method,
                    note = note
                )
                _snackbarMessage.value = "پیامک به تسویه نسیه متصل و ثبت شد"
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun applyAsPartyGradual(
        smsId: String,
        partyType: PartyType,
        partyId: String,
        partyName: String,
        accountId: String,
        amount: Long,
        method: TransactionMethod,
        note: String
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                val state = tenantState.value
                bankSmsRepository.applyAsPartyGradualSettlement(
                    smsId = smsId,
                    orgId = state.activeOrgId,
                    storeId = state.activeStoreId,
                    partyType = partyType,
                    partyId = partyId,
                    partyName = partyName,
                    accountId = accountId,
                    amount = amount,
                    method = method,
                    note = note
                )
                _snackbarMessage.value = "تسویه تدریجی برای «$partyName» با موفقیت ثبت شد"
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun applyAsChequeClear(smsId: String, chequeId: String, bankAccountId: String) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                bankSmsRepository.applyAsChequeClear(smsId, chequeId, bankAccountId)
                _snackbarMessage.value = "چک بر اساس پیامک بانکی پاس شد"
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun applyAsExpense(
        smsId: String,
        category: String,
        accountId: String,
        amount: Long,
        notes: String
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                val state = tenantState.value
                bankSmsRepository.applyAsExpense(
                    smsId = smsId,
                    orgId = state.activeOrgId,
                    storeId = state.activeStoreId,
                    category = category,
                    accountId = accountId,
                    amount = amount,
                    notes = notes
                )
                _snackbarMessage.value = "هزینه جاری از پیامک بانکی ثبت شد"
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun applyAsOrderOrPurchase(
        smsId: String,
        isSaleOrder: Boolean,
        docId: String,
        accountId: String,
        amount: Long,
        method: TransactionMethod,
        note: String
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                val state = tenantState.value
                bankSmsRepository.applyAsOrderOrPurchaseSettlement(
                    smsId = smsId,
                    orgId = state.activeOrgId,
                    storeId = state.activeStoreId,
                    isSaleOrder = isSaleOrder,
                    docId = docId,
                    accountId = accountId,
                    amount = amount,
                    method = method,
                    note = note
                )
                _snackbarMessage.value = if (isSaleOrder) "واریزی به سفارش فروش متصل شد" else "پرداختی به فاکتور خرید متصل شد"
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun applyAsInternalTransfer(
        smsId: String,
        fromAccountId: String,
        toAccountId: String,
        amount: Long,
        note: String
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                val state = tenantState.value
                bankSmsRepository.applyAsInternalTransfer(
                    smsId = smsId,
                    orgId = state.activeOrgId,
                    storeId = state.activeStoreId,
                    fromAccountId = fromAccountId,
                    toAccountId = toAccountId,
                    amount = amount,
                    note = note
                )
                _snackbarMessage.value = "انتقال بین حساب‌ها ثبت شد"
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun ignoreSms(smsId: String) {
        viewModelScope.launch { bankSmsRepository.ignoreSms(smsId) }
    }

    fun reopenSms(smsId: String) {
        viewModelScope.launch { bankSmsRepository.reopenSms(smsId) }
    }
}
