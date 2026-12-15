package com.braveboy.resto.ui.treasury

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.braveboy.resto.data.model.AccountTransaction
import com.braveboy.resto.data.model.Cheque
import com.braveboy.resto.data.model.FinancialAccount
import com.braveboy.resto.data.model.FinancialAccountWithBalance
import com.braveboy.resto.data.model.TenantState
import com.braveboy.resto.data.repository.DeleteAccountOutcome
import com.braveboy.resto.data.repository.TenantRepository
import com.braveboy.resto.data.repository.TreasuryRepository
import com.braveboy.resto.domain.treasury.AccountType
import com.braveboy.resto.domain.treasury.TransactionDirection
import com.braveboy.resto.domain.treasury.TransactionMethod
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class BankAccountsViewModel(
    tenantRepository: TenantRepository,
    private val treasuryRepository: TreasuryRepository
) : ViewModel() {

    val tenantState: StateFlow<TenantState> = tenantRepository.getTenantState().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TenantState()
    )

    val accounts: StateFlow<List<FinancialAccountWithBalance>> = tenantState.flatMapLatest { state ->
        treasuryRepository.getAccountsWithBalances(state.activeOrgId)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val allTransactions: StateFlow<List<AccountTransaction>> = tenantState.flatMapLatest { state ->
        treasuryRepository.getTransactions(state.activeOrgId)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val allCheques: StateFlow<List<Cheque>> = tenantState.flatMapLatest { state ->
        treasuryRepository.getCheques(state.activeOrgId)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        viewModelScope.launch {
            tenantState
                .distinctUntilChangedBy { it.activeOrgId }
                .collect { state ->
                    if (state.activeOrgId.isNotBlank()) {
                        runCatching {
                            treasuryRepository.ensureDefaultCashBox(state.activeOrgId, state.activeStoreId)
                        }
                    }
                }
        }
    }

    fun clearSnackbarMessage() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun saveAccount(
        editingId: String?,
        type: AccountType,
        title: String,
        bankName: String,
        ownerName: String,
        cardNumber: String,
        iban: String,
        accountNumber: String,
        initialBalance: Long,
        initialBalanceDate: Long,
        isDefault: Boolean,
        note: String
    ) {
        val cleanTitle = title.trim().ifBlank {
            if (type == AccountType.CASH_BOX) "صندوق نقدی" else bankName.trim()
        }
        if (cleanTitle.isBlank()) {
            _snackbarMessage.value = "عنوان حساب یا نام بانک را وارد کنید"
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            try {
                val state = tenantState.value
                val existing = editingId?.let { id -> accounts.value.find { it.account.id == id }?.account }
                val account = FinancialAccount(
                    id = existing?.id ?: java.util.UUID.randomUUID().toString(),
                    orgId = state.activeOrgId,
                    storeId = state.activeStoreId,
                    type = type,
                    title = cleanTitle,
                    bankName = if (type == AccountType.CASH_BOX) "" else bankName.trim(),
                    ownerName = ownerName.trim(),
                    cardNumber = if (type == AccountType.CASH_BOX) "" else cardNumber.filter { it.isDigit() || it in '۰'..'۹' },
                    iban = if (type == AccountType.CASH_BOX) "" else iban.trim().uppercase(),
                    accountNumber = if (type == AccountType.CASH_BOX) "" else accountNumber.trim(),
                    initialBalance = initialBalance,
                    initialBalanceDate = initialBalanceDate,
                    isDefault = isDefault,
                    isActive = true,
                    note = note.trim(),
                    createdAt = existing?.createdAt ?: System.currentTimeMillis()
                )
                treasuryRepository.upsertAccount(account)
                _snackbarMessage.value = "حساب «${account.title}» ذخیره شد"
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا در ذخیره حساب: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun archiveAccount(account: FinancialAccount) {
        viewModelScope.launch {
            try {
                treasuryRepository.archiveAccount(account.id)
                _snackbarMessage.value = "حساب «${account.title}» بایگانی شد"
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا در بایگانی حساب: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
            }
        }
    }

    fun deleteAccount(account: FinancialAccount) {
        val typeLabel = if (account.type == AccountType.CASH_BOX) "صندوق" else "حساب"
        viewModelScope.launch {
            _isSaving.value = true
            try {
                when (val outcome = treasuryRepository.deleteAccount(account.id)) {
                    is DeleteAccountOutcome.Deleted -> {
                        _snackbarMessage.value = "$typeLabel «${account.title}» حذف شد"
                    }
                    is DeleteAccountOutcome.Archived -> {
                        _snackbarMessage.value =
                            "$typeLabel «${account.title}» به دلیل داشتن سوابق مالی (${outcome.transactionCount} تراکنش، ${outcome.chequeCount} چک) بایگانی و از لیست فعال حذف شد"
                    }
                }
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا در حذف $typeLabel: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun recordManualTransaction(
        accountId: String,
        direction: TransactionDirection,
        amount: Long,
        method: TransactionMethod,
        partyName: String,
        receiptRefNumber: String,
        receiptImagePath: String?,
        occurredAt: Long,
        note: String
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                val state = tenantState.value
                treasuryRepository.recordManualTransaction(
                    orgId = state.activeOrgId,
                    storeId = state.activeStoreId,
                    accountId = accountId,
                    direction = direction,
                    amount = amount,
                    method = method,
                    partyName = partyName,
                    receiptRefNumber = receiptRefNumber,
                    receiptImagePath = receiptImagePath,
                    occurredAt = occurredAt,
                    note = note
                )
                _snackbarMessage.value = "${direction.titleFa} با موفقیت ثبت شد"
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا در ثبت تراکنش: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun transferBetweenAccounts(
        fromAccountId: String,
        toAccountId: String,
        amount: Long,
        receiptRefNumber: String,
        receiptImagePath: String?,
        occurredAt: Long,
        note: String
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                val state = tenantState.value
                treasuryRepository.transferBetweenAccounts(
                    orgId = state.activeOrgId,
                    storeId = state.activeStoreId,
                    fromAccountId = fromAccountId,
                    toAccountId = toAccountId,
                    amount = amount,
                    receiptRefNumber = receiptRefNumber,
                    receiptImagePath = receiptImagePath,
                    occurredAt = occurredAt,
                    note = note
                )
                _snackbarMessage.value = "انتقال وجه با موفقیت ثبت شد"
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا در انتقال وجه: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
            } finally {
                _isSaving.value = false
            }
        }
    }
}
