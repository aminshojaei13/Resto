package com.braveboy.resto.ui.treasury

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.braveboy.resto.data.model.AccountTransaction
import com.braveboy.resto.data.model.Cheque
import com.braveboy.resto.data.model.CreditDebt
import com.braveboy.resto.data.model.Customer
import com.braveboy.resto.data.model.FinancialAccountWithBalance
import com.braveboy.resto.data.model.Purchase
import com.braveboy.resto.data.model.Supplier
import com.braveboy.resto.data.model.TenantState
import com.braveboy.resto.data.model.TreasuryOverview
import com.braveboy.resto.data.repository.CustomerRepository
import com.braveboy.resto.data.repository.PurchaseRepository
import com.braveboy.resto.data.repository.SupplierRepository
import com.braveboy.resto.data.repository.TenantRepository
import com.braveboy.resto.data.repository.TreasuryRepository
import com.braveboy.resto.domain.treasury.ChequeDirection
import com.braveboy.resto.domain.treasury.ChequeInput
import com.braveboy.resto.domain.treasury.CreditGuaranteeType
import com.braveboy.resto.domain.treasury.DebtDirection
import com.braveboy.resto.domain.treasury.PartyType
import com.braveboy.resto.domain.treasury.PaymentSplitPlan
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
class ChequesAndCreditsViewModel(
    tenantRepository: TenantRepository,
    private val treasuryRepository: TreasuryRepository,
    private val customerRepository: CustomerRepository,
    private val supplierRepository: SupplierRepository,
    private val purchaseRepository: PurchaseRepository
) : ViewModel() {

    val tenantState: StateFlow<TenantState> = tenantRepository.getTenantState().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TenantState()
    )

    val accounts: StateFlow<List<FinancialAccountWithBalance>> = tenantState.flatMapLatest { state ->
        treasuryRepository.getAccountsWithBalances(state.activeOrgId)
    }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5000), initialValue = emptyList())

    val cheques: StateFlow<List<Cheque>> = tenantState.flatMapLatest { state ->
        treasuryRepository.getCheques(state.activeOrgId)
    }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5000), initialValue = emptyList())

    val creditDebts: StateFlow<List<CreditDebt>> = tenantState.flatMapLatest { state ->
        treasuryRepository.getCreditDebts(state.activeOrgId)
    }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5000), initialValue = emptyList())

    val allTransactions: StateFlow<List<AccountTransaction>> = tenantState.flatMapLatest { state ->
        treasuryRepository.getTransactions(state.activeOrgId)
    }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5000), initialValue = emptyList())

    val overview: StateFlow<TreasuryOverview> = tenantState.flatMapLatest { state ->
        treasuryRepository.getTreasuryOverview(state.activeOrgId)
    }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5000), initialValue = TreasuryOverview())

    val customers: StateFlow<List<Customer>> = tenantState.flatMapLatest { state ->
        customerRepository.getCustomers(state.activeOrgId)
    }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5000), initialValue = emptyList())

    val suppliers: StateFlow<List<Supplier>> = tenantState.flatMapLatest { state ->
        supplierRepository.getSuppliers(state.activeOrgId)
    }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5000), initialValue = emptyList())

    val purchases: StateFlow<List<Purchase>> = tenantState.flatMapLatest { state ->
        purchaseRepository.getPurchases(state.activeOrgId)
    }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5000), initialValue = emptyList())

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    fun clearSnackbarMessage() {
        _snackbarMessage.value = null
    }

    fun createStandaloneCreditDebt(
        direction: DebtDirection,
        partyType: PartyType,
        partyId: String,
        partyName: String,
        amount: Long,
        dueDate: Long,
        installmentLabel: String,
        refNumber: String,
        guaranteeType: CreditGuaranteeType,
        guaranteeRef: String,
        guaranteeImagePath: String?,
        note: String
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                val state = tenantState.value
                treasuryRepository.createStandaloneCreditDebt(
                    orgId = state.activeOrgId,
                    storeId = state.activeStoreId,
                    direction = direction,
                    partyType = partyType,
                    partyId = partyId,
                    partyName = partyName,
                    amount = amount,
                    dueDate = dueDate,
                    installmentLabel = installmentLabel,
                    refNumber = refNumber,
                    guaranteeType = guaranteeType,
                    guaranteeRef = guaranteeRef,
                    guaranteeImagePath = guaranteeImagePath,
                    note = note
                )
                _snackbarMessage.value = "نسیه جدید برای «$partyName» ثبت شد"
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا در ثبت نسیه: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun createStandaloneCheque(
        direction: ChequeDirection,
        partyType: PartyType,
        partyId: String,
        partyName: String,
        input: ChequeInput
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                val state = tenantState.value
                treasuryRepository.createStandaloneCheque(
                    orgId = state.activeOrgId,
                    storeId = state.activeStoreId,
                    direction = direction,
                    partyType = partyType,
                    partyId = partyId,
                    partyName = partyName,
                    input = input
                )
                _snackbarMessage.value = "چک شماره ${input.chequeNumber} ثبت شد"
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا در ثبت چک: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun depositCheque(chequeId: String, bankAccountId: String) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                treasuryRepository.depositCheque(chequeId, bankAccountId)
                _snackbarMessage.value = "چک به بانک واگذار شد"
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun clearCheque(chequeId: String, bankAccountId: String, clearedAt: Long) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                treasuryRepository.clearCheque(chequeId, bankAccountId, clearedAt)
                _snackbarMessage.value = "چک پاس شد و موجودی حساب به‌روزرسانی گردید"
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا در پاس کردن چک: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun bounceCheque(chequeId: String, note: String) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                treasuryRepository.bounceCheque(chequeId, note)
                _snackbarMessage.value = "وضعیت چک به برگشتی تغییر کرد"
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun endorseCheque(
        chequeId: String,
        supplierId: String,
        supplierName: String,
        purchaseId: String?,
        note: String
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                treasuryRepository.endorseCheque(chequeId, supplierId, supplierName, purchaseId, note)
                _snackbarMessage.value = "چک برای «$supplierName» خرج شد"
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا در خرج کردن چک: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun cancelCheque(chequeId: String, note: String) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                treasuryRepository.cancelCheque(chequeId, note)
                _snackbarMessage.value = "چک ابطال شد"
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun settleDebt(
        debtId: String,
        accountId: String,
        method: TransactionMethod,
        amount: Long,
        receiptRefNumber: String,
        receiptImagePath: String?,
        occurredAt: Long,
        note: String
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                treasuryRepository.settleCreditDebt(
                    debtId = debtId,
                    accountId = accountId,
                    method = method,
                    amount = amount,
                    receiptRefNumber = receiptRefNumber,
                    receiptImagePath = receiptImagePath,
                    occurredAt = occurredAt,
                    note = note
                )
                _snackbarMessage.value = "تسویه با موفقیت ثبت و به حساب منظور شد"
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا در ثبت تسویه: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun settleDebtWithCheque(debtId: String, chequeInput: ChequeInput) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                treasuryRepository.settleCreditDebtWithCheque(debtId, chequeInput)
                _snackbarMessage.value = "چک بابت تسویه نسیه ثبت شد"
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun settleDebtWithPlan(
        debtId: String,
        plan: PaymentSplitPlan,
        occurredAt: Long,
        note: String
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                treasuryRepository.settleCreditDebtWithPlan(debtId, plan, occurredAt, note)
                _snackbarMessage.value = "تسویه تدریجی / ترکیبی نسیه با موفقیت ثبت شد"
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا در ثبت تسویه: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun settlePartyDebtsGradually(
        partyType: PartyType,
        partyId: String,
        partyName: String,
        plan: PaymentSplitPlan,
        occurredAt: Long,
        note: String
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                val state = tenantState.value
                val res = treasuryRepository.settlePartyDebtsGradually(
                    orgId = state.activeOrgId,
                    storeId = state.activeStoreId,
                    partyType = partyType,
                    partyId = partyId,
                    partyName = partyName,
                    plan = plan,
                    occurredAt = occurredAt,
                    note = note
                )
                val settledTxt = PersianFormatter.formatTomans((plan.immediateTotal + plan.chequesTotal).toDouble())
                _snackbarMessage.value =
                    "تسویه تدریجی $settledTxt تومان برای «$partyName» ثبت شد (${PersianFormatter.toPersianDigits(res.settledDebtsCount)} کامل · ${PersianFormatter.toPersianDigits(res.partialDebtsCount)} جزئی)"
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا در تسویه تدریجی: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun settleOrConvertCheque(
        chequeId: String,
        plan: PaymentSplitPlan,
        keepChequeOpenIfPartial: Boolean,
        occurredAt: Long,
        note: String
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                val res = treasuryRepository.settleOrConvertCheque(
                    chequeId = chequeId,
                    plan = plan,
                    keepChequeOpenIfPartial = keepChequeOpenIfPartial,
                    occurredAt = occurredAt,
                    note = note
                )
                _snackbarMessage.value = if (res.partialUpdated) {
                    "پرداخت جزئی روی چک ثبت شد · مانده چک: ${PersianFormatter.formatTomans(res.remainingOnCheque.toDouble())} تومان"
                } else {
                    "چک با روش انتخابی تسویه / تبدیل شد"
                }
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا در تسویه یا تبدیل چک: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
            } finally {
                _isSaving.value = false
            }
        }
    }
}
