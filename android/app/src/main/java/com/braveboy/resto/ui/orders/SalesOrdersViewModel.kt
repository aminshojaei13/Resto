package com.braveboy.resto.ui.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.braveboy.resto.data.model.Cheque
import com.braveboy.resto.data.model.CreditDebt
import com.braveboy.resto.data.model.FinancialAccountWithBalance
import com.braveboy.resto.data.model.FulfillmentStatus
import com.braveboy.resto.data.model.PaymentMethod
import com.braveboy.resto.data.model.PaymentStatus
import com.braveboy.resto.data.model.SalesOrder
import com.braveboy.resto.data.model.TenantState
import com.braveboy.resto.data.repository.SalesOrderRepository
import com.braveboy.resto.data.repository.TenantRepository
import com.braveboy.resto.data.repository.TreasuryRepository
import com.braveboy.resto.domain.treasury.PaymentSplitPlan
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import kotlinx.coroutines.flow.firstOrNull

class SalesOrdersViewModel(
    tenantRepository: TenantRepository,
    private val salesOrderRepository: SalesOrderRepository,
    private val treasuryRepository: TreasuryRepository? = null
) : ViewModel() {

    val tenantState: StateFlow<TenantState> = tenantRepository.getTenantState().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TenantState()
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val accounts: StateFlow<List<FinancialAccountWithBalance>> = tenantState.flatMapLatest { state ->
        treasuryRepository?.getAccountsWithBalances(state.activeOrgId)
            ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5000), initialValue = emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val cheques: StateFlow<List<Cheque>> = tenantState.flatMapLatest { state ->
        treasuryRepository?.getCheques(state.activeOrgId)
            ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5000), initialValue = emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val creditDebts: StateFlow<List<CreditDebt>> = tenantState.flatMapLatest { state ->
        treasuryRepository?.getCreditDebts(state.activeOrgId)
            ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5000), initialValue = emptyList())

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    init {
        viewModelScope.launch {
            tenantState.collect { state ->
                if (state.activeOrgId.isNotBlank()) {
                    val localOrders = salesOrderRepository.getAllOrdersByOrg(state.activeOrgId).firstOrNull() ?: emptyList()
                    _isLoading.value = localOrders.isEmpty()

                    viewModelScope.launch {
                        try {
                            salesOrderRepository.refreshOrders(state.activeOrgId)
                        } finally {
                            _isLoading.value = false
                        }
                    }
                } else {
                    _isLoading.value = false
                }
            }
        }
    }

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedPaymentStatus = MutableStateFlow<PaymentStatus?>(null)
    val selectedPaymentStatus: StateFlow<PaymentStatus?> = _selectedPaymentStatus.asStateFlow()

    private val _selectedFulfillmentStatus = MutableStateFlow<FulfillmentStatus?>(null)
    val selectedFulfillmentStatus: StateFlow<FulfillmentStatus?> = _selectedFulfillmentStatus.asStateFlow()

    private val _selectedDateMillis = MutableStateFlow<Long?>(null)
    val selectedDateMillis: StateFlow<Long?> = _selectedDateMillis.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val orders: StateFlow<List<SalesOrder>> = combine(
        tenantState,
        _searchQuery,
        _selectedPaymentStatus,
        _selectedFulfillmentStatus,
        _selectedDateMillis
    ) { state, query, payStatus, fulStatus, dateMillis ->
        Tuple5(state.activeOrgId, state.activeStoreId, query, Pair(payStatus, fulStatus), dateMillis)
    }.flatMapLatest { (orgId, storeId, query, statusPair, dateMillis) ->
        val (payStatus, fulStatus) = statusPair
        salesOrderRepository.getOrdersByStore(orgId, storeId).map { list ->
            list.filter { order ->
                val matchesQuery = query.isBlank() ||
                        order.orderNumber.contains(query, ignoreCase = true) ||
                        order.customerName.contains(query, ignoreCase = true)

                val matchesPay = payStatus == null || order.paymentStatus == payStatus
                val matchesFul = fulStatus == null || order.fulfillmentStatus == fulStatus

                val matchesDate = if (dateMillis != null) {
                    val orderJalali = com.braveboy.resto.util.PersianFormatter.toJalaliParts(order.createdAt)
                    val filterJalali = com.braveboy.resto.util.PersianFormatter.toJalaliParts(dateMillis)
                    orderJalali == filterJalali
                } else true

                matchesQuery && matchesPay && matchesFul && matchesDate
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _selectedOrderForDetail = MutableStateFlow<SalesOrder?>(null)
    val selectedOrderForDetail: StateFlow<SalesOrder?> = _selectedOrderForDetail.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setStatusFilter(paymentStatus: PaymentStatus?, fulfillmentStatus: FulfillmentStatus?) {
        _selectedPaymentStatus.value = paymentStatus
        _selectedFulfillmentStatus.value = fulfillmentStatus
    }

    fun filterPaymentStatus(status: PaymentStatus?) {
        if (_selectedPaymentStatus.value == status) {
            _selectedPaymentStatus.value = null
        } else {
            _selectedPaymentStatus.value = status
            _selectedFulfillmentStatus.value = null
        }
    }

    fun filterFulfillmentStatus(status: FulfillmentStatus?) {
        if (_selectedFulfillmentStatus.value == status) {
            _selectedFulfillmentStatus.value = null
        } else {
            _selectedFulfillmentStatus.value = status
            _selectedPaymentStatus.value = null
        }
    }

    fun selectOrderForDetail(order: SalesOrder?) {
        _selectedOrderForDetail.value = order
    }

    fun updateOrderStatus(
        orderId: String,
        paymentStatus: PaymentStatus? = null,
        fulfillmentStatus: FulfillmentStatus? = null
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                salesOrderRepository.updateOrderStatus(orderId, paymentStatus, fulfillmentStatus)
                _snackbarMessage.value = "وضعیت سفارش به‌روزرسانی شد"
                _selectedOrderForDetail.value?.let { current ->
                    if (current.id == orderId) {
                        _selectedOrderForDetail.value = current.copy(
                            paymentStatus = paymentStatus ?: current.paymentStatus,
                            fulfillmentStatus = fulfillmentStatus ?: current.fulfillmentStatus
                        )
                    }
                }
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا در تغییر وضعیت: ${e.localizedMessage}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun confirmOrderPayment(
        orderId: String,
        paymentMethod: PaymentMethod,
        referenceNumber: String,
        notes: String
    ) {
        val cleanRef = referenceNumber.trim()
        val cleanNotes = notes.trim()
        if (cleanRef.isBlank()) {
            _snackbarMessage.value = "لطفاً شماره رسید، کارت به کارت یا حواله را وارد کنید"
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            try {
                salesOrderRepository.confirmOrderPayment(orderId, paymentMethod, cleanRef, cleanNotes)
                _snackbarMessage.value = "پرداخت سفارش با شماره پیگیری $cleanRef تایید و ثبت شد"

                _selectedOrderForDetail.value?.let { current ->
                    if (current.id == orderId) {
                        val refNote = "شماره پیگیری/رسید: $cleanRef"
                        val combinedNote = listOfNotNull(current.notes.ifBlank { null }, refNote, cleanNotes.ifBlank { null })
                            .joinToString(" | ")
                        _selectedOrderForDetail.value = current.copy(
                            paymentStatus = PaymentStatus.PAID,
                            paymentMethod = paymentMethod,
                            notes = combinedNote
                        )
                    }
                }
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا در تایید پرداخت: ${e.localizedMessage}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun confirmOrderSettlement(
        orderId: String,
        plan: PaymentSplitPlan,
        notes: String
    ) {
        if (plan.isEmpty) return
        viewModelScope.launch {
            _isSaving.value = true
            try {
                val state = tenantState.value
                treasuryRepository?.settleSaleOrderAddition(
                    orgId = state.activeOrgId,
                    storeId = state.activeStoreId,
                    orderId = orderId,
                    plan = plan,
                    occurredAt = System.currentTimeMillis()
                )
                if (notes.isNotBlank()) {
                    val current = _selectedOrderForDetail.value
                    if (current != null && current.id == orderId) {
                        val refNote = plan.immediatePayments.firstOrNull()?.receiptRefNumber?.takeIf { it.isNotBlank() }
                        salesOrderRepository.confirmOrderPayment(
                            orderId = orderId,
                            paymentMethod = current.paymentMethod,
                            referenceNumber = refNote ?: "ثبت‌خزانه",
                            notes = notes
                        )
                    }
                }
                _snackbarMessage.value = "تسویه سفارش ثبت و در حساب‌ها اعمال شد"
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا در ثبت تسویه: ${e.localizedMessage}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun setSelectedDateFilter(dateMillis: Long?) {
        _selectedDateMillis.value = dateMillis
    }

    fun clearSnackbarMessage() {
        _snackbarMessage.value = null
    }

    class Factory(
        private val tenantRepository: TenantRepository,
        private val salesOrderRepository: SalesOrderRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SalesOrdersViewModel(tenantRepository, salesOrderRepository) as T
        }
    }

    private data class Tuple5<A, B, C, D, E>(
        val a: A,
        val b: B,
        val c: C,
        val d: D,
        val e: E
    )
}
