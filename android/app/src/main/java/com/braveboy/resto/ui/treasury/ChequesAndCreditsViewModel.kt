package com.braveboy.resto.ui.treasury

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import com.braveboy.resto.domain.treasury.PartyType
import com.braveboy.resto.domain.treasury.TransactionMethod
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
                _snackbarMessage.value = "خطا در ثبت چک: ${e.localizedMessage}"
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
                _snackbarMessage.value = "خطا: ${e.localizedMessage}"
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
                _snackbarMessage.value = "خطا در پاس کردن چک: ${e.localizedMessage}"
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
                _snackbarMessage.value = "خطا: ${e.localizedMessage}"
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
                _snackbarMessage.value = "خطا در خرج کردن چک: ${e.localizedMessage}"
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
                _snackbarMessage.value = "خطا: ${e.localizedMessage}"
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
                _snackbarMessage.value = "خطا در ثبت تسویه: ${e.localizedMessage}"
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
                _snackbarMessage.value = "خطا: ${e.localizedMessage}"
            } finally {
                _isSaving.value = false
            }
        }
    }
}
