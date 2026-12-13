package com.braveboy.resto.ui.supplier

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.braveboy.resto.data.model.Supplier
import com.braveboy.resto.data.model.TenantState
import com.braveboy.resto.data.repository.SupplierRepository
import com.braveboy.resto.data.repository.TenantRepository
import com.braveboy.resto.data.repository.TreasuryRepository
import com.braveboy.resto.domain.treasury.PartyFinancialSummary
import com.braveboy.resto.domain.treasury.PartyType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import kotlinx.coroutines.flow.firstOrNull

class SupplierViewModel(
    private val tenantRepository: TenantRepository,
    private val supplierRepository: SupplierRepository,
    private val treasuryRepository: TreasuryRepository? = null
) : ViewModel() {

    val tenantState: StateFlow<TenantState> = tenantRepository.getTenantState().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TenantState()
    )

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    init {
        viewModelScope.launch {
            tenantState.collect { state ->
                if (state.activeOrgId.isNotBlank()) {
                    val localSuppliers = supplierRepository.getSuppliers(state.activeOrgId).firstOrNull() ?: emptyList()
                    _isLoading.value = localSuppliers.isEmpty()

                    viewModelScope.launch {
                        try {
                            supplierRepository.refreshSuppliers(state.activeOrgId)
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

    @OptIn(ExperimentalCoroutinesApi::class)
    val suppliers: StateFlow<List<Supplier>> = combine(
        tenantState,
        _searchQuery
    ) { state, query ->
        Pair(state.activeOrgId, query)
    }.flatMapLatest { (orgId, query) ->
        supplierRepository.searchSuppliers(orgId, query)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _isAddSupplierDialogOpen = MutableStateFlow(false)
    val isAddSupplierDialogOpen: StateFlow<Boolean> = _isAddSupplierDialogOpen.asStateFlow()

    private val _selectedSupplierForDetail = MutableStateFlow<Supplier?>(null)
    val selectedSupplierForDetail: StateFlow<Supplier?> = _selectedSupplierForDetail.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val supplierSummaries: StateFlow<Map<String, PartyFinancialSummary>> = tenantState.flatMapLatest { state ->
        if (state.activeOrgId.isNotBlank() && treasuryRepository != null) {
            treasuryRepository.getAllPartySummaries(state.activeOrgId, PartyType.SUPPLIER)
        } else {
            kotlinx.coroutines.flow.flowOf(emptyMap())
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyMap()
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedSupplierSummary: StateFlow<PartyFinancialSummary> = combine(
        tenantState,
        _selectedSupplierForDetail
    ) { state, sup -> state.activeOrgId to sup?.id }
        .flatMapLatest { (orgId, supId) ->
            if (orgId.isNotBlank() && !supId.isNullOrBlank() && treasuryRepository != null) {
                treasuryRepository.getPartySummary(orgId, PartyType.SUPPLIER, supId)
            } else {
                kotlinx.coroutines.flow.flowOf(PartyFinancialSummary())
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = PartyFinancialSummary()
        )

    private val _selectedSupplierForEdit = MutableStateFlow<Supplier?>(null)
    val selectedSupplierForEdit: StateFlow<Supplier?> = _selectedSupplierForEdit.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun openAddSupplierDialog() {
        _isAddSupplierDialogOpen.value = true
    }

    fun closeAddSupplierDialog() {
        _isAddSupplierDialogOpen.value = false
    }

    fun openEditSupplier(supplier: Supplier) {
        _selectedSupplierForEdit.value = supplier
    }

    fun closeEditSupplier() {
        _selectedSupplierForEdit.value = null
    }

    fun selectSupplierForDetail(supplier: Supplier?) {
        _selectedSupplierForDetail.value = supplier
    }

    fun addSupplier(name: String, email: String, phone: String, address: String) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                val state = tenantState.value
                val cleanPhone = phone.trim()
                if (cleanPhone.isBlank()) {
                    _snackbarMessage.value = "شماره موبایل تأمین‌کننده الزامی است"
                    return@launch
                }
                val existing = supplierRepository.getSupplierByPhone(state.activeOrgId, cleanPhone)
                if (existing != null) {
                    _snackbarMessage.value = "تأمین‌کننده دیگری با شماره '$cleanPhone' قبلاً ثبت شده است"
                    return@launch
                }
                val supplier = Supplier(
                    orgId = state.activeOrgId,
                    name = name.trim(),
                    email = email.trim(),
                    phone = cleanPhone,
                    address = address.trim()
                )
                supplierRepository.addSupplier(supplier)
                _selectedSupplierForDetail.value = supplier
                _snackbarMessage.value = "تأمین‌کننده '${supplier.name}' با موفقیت ثبت شد"
                _isAddSupplierDialogOpen.value = false
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا در ثبت تأمین‌کننده: ${e.localizedMessage}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun updateSupplier(supplier: Supplier) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                val state = tenantState.value
                val cleanPhone = supplier.phone.trim()
                if (cleanPhone.isBlank()) {
                    _snackbarMessage.value = "شماره موبایل تأمین‌کننده الزامی است"
                    return@launch
                }
                val existing = supplierRepository.getSupplierByPhone(state.activeOrgId, cleanPhone)
                if (existing != null && existing.id != supplier.id) {
                    _snackbarMessage.value = "شماره موبایل '$cleanPhone' متعلق به تأمین‌کننده دیگری است"
                    return@launch
                }
                supplierRepository.updateSupplier(supplier.copy(phone = cleanPhone, name = supplier.name.trim()))
                _snackbarMessage.value = "تأمین‌کننده '${supplier.name}' به روز شد"
                _selectedSupplierForEdit.value = null
                _selectedSupplierForDetail.value = null
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا در به روز رسانی تأمین‌کننده: ${e.localizedMessage}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun deleteSupplier(supplier: Supplier) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                supplierRepository.deleteSupplier(supplier.id)
                _snackbarMessage.value = "تأمین‌کننده '${supplier.name}' حذف شد"
                _selectedSupplierForDetail.value = null
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا در حذف تأمین‌کننده: ${e.localizedMessage}"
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
        private val supplierRepository: SupplierRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SupplierViewModel(tenantRepository, supplierRepository) as T
        }
    }
}
