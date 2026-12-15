package com.braveboy.resto.ui.treasury

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.braveboy.resto.data.model.Customer
import com.braveboy.resto.data.model.Supplier
import com.braveboy.resto.data.model.TenantState
import com.braveboy.resto.data.repository.CustomerRepository
import com.braveboy.resto.data.repository.SupplierRepository
import com.braveboy.resto.data.repository.TenantRepository
import com.braveboy.resto.data.repository.TreasuryRepository
import com.braveboy.resto.domain.treasury.PartyAccountStatus
import com.braveboy.resto.domain.treasury.PartyFinancialSummary
import com.braveboy.resto.domain.treasury.PartyStatement
import com.braveboy.resto.domain.treasury.PartyStatementCalculator
import com.braveboy.resto.domain.treasury.PartyStatementTimeRange
import com.braveboy.resto.domain.treasury.PartyType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

enum class PartyDirectoryFilter(val labelFa: String) {
    ALL("همه"),
    OPEN_OR_EXPOSURE("مانده / چک دار"),
    HAS_CHEQUES("دارای چک"),
    ALERTS("معوق / برگشتی"),
    SETTLED("تسویه کامل")
}

data class PartyDirectoryItem(
    val partyType: PartyType,
    val id: String,
    val name: String,
    val phone: String,
    val summary: PartyFinancialSummary
)

data class PartySelectionKey(
    val partyType: PartyType,
    val partyId: String
)

@OptIn(ExperimentalCoroutinesApi::class)
class PartyStatementViewModel(
    tenantRepository: TenantRepository,
    private val customerRepository: CustomerRepository,
    private val supplierRepository: SupplierRepository,
    private val treasuryRepository: TreasuryRepository
) : ViewModel() {

    val tenantState: StateFlow<TenantState> = tenantRepository.getTenantState().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TenantState()
    )

    private val _selectedPartyType = MutableStateFlow(PartyType.CUSTOMER)
    val selectedPartyType: StateFlow<PartyType> = _selectedPartyType.asStateFlow()

    private val _selectedParty = MutableStateFlow<PartySelectionKey?>(null)
    val selectedParty: StateFlow<PartySelectionKey?> = _selectedParty.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _directoryFilter = MutableStateFlow(PartyDirectoryFilter.ALL)
    val directoryFilter: StateFlow<PartyDirectoryFilter> = _directoryFilter.asStateFlow()

    private val _selectedTimeRange = MutableStateFlow(PartyStatementTimeRange.ALL_TIME)
    val selectedTimeRange: StateFlow<PartyStatementTimeRange> = _selectedTimeRange.asStateFlow()

    private val _customDateRange = MutableStateFlow<Pair<Long, Long>?>(null)
    val customDateRange: StateFlow<Pair<Long, Long>?> = _customDateRange.asStateFlow()

    private val customers: StateFlow<List<Customer>> = tenantState.flatMapLatest { state ->
        if (state.activeOrgId.isBlank()) flowOf(emptyList())
        else customerRepository.getCustomers(state.activeOrgId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val suppliers: StateFlow<List<Supplier>> = tenantState.flatMapLatest { state ->
        if (state.activeOrgId.isBlank()) flowOf(emptyList())
        else supplierRepository.getSuppliers(state.activeOrgId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val accountNames: StateFlow<Map<String, String>> = tenantState.flatMapLatest { state ->
        if (state.activeOrgId.isBlank()) flowOf(emptyMap())
        else treasuryRepository.getAccountsWithBalances(state.activeOrgId).map { list ->
            list.associate { it.account.id to it.account.title }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val summariesBySelectedType: StateFlow<Map<String, PartyFinancialSummary>> = combine(
        tenantState,
        _selectedPartyType
    ) { state, type -> state.activeOrgId to type }.flatMapLatest { (orgId, type) ->
        if (orgId.isBlank()) flowOf(emptyMap())
        else treasuryRepository.getAllPartySummaries(orgId, type)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val directoryItems: StateFlow<List<PartyDirectoryItem>> = combine(
        _selectedPartyType,
        customers,
        suppliers,
        summariesBySelectedType
    ) { type, custList, supList, summaries ->
        val raw = when (type) {
            PartyType.CUSTOMER -> custList.map { c ->
                PartyDirectoryItem(
                    partyType = PartyType.CUSTOMER,
                    id = c.id,
                    name = c.name,
                    phone = c.phone,
                    summary = summaries[c.id] ?: PartyFinancialSummary()
                )
            }
            PartyType.SUPPLIER -> supList.map { s ->
                PartyDirectoryItem(
                    partyType = PartyType.SUPPLIER,
                    id = s.id,
                    name = s.name,
                    phone = s.phone,
                    summary = summaries[s.id] ?: PartyFinancialSummary()
                )
            }
            PartyType.OTHER -> emptyList()
        }
        raw.sortedWith(
            compareByDescending<PartyDirectoryItem> {
                it.summary.chequesBounced > 0L || it.summary.overdueCredit > 0L || it.summary.overdueChequesCount > 0
            }
                .thenByDescending { it.summary.netOutstanding }
                .thenByDescending { it.summary.chequesPending }
                .thenByDescending { it.summary.totalInvoiced }
                .thenBy { it.name }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredDirectoryItems: StateFlow<List<PartyDirectoryItem>> = combine(
        directoryItems,
        _searchQuery,
        _directoryFilter
    ) { items, query, filter ->
        val q = query.trim().lowercase()
        items.filter { item ->
            val matchesQuery = q.isBlank() ||
                item.name.lowercase().contains(q) ||
                item.phone.contains(q)
            if (!matchesQuery) return@filter false
            val s = item.summary
            when (filter) {
                PartyDirectoryFilter.ALL -> true
                PartyDirectoryFilter.OPEN_OR_EXPOSURE ->
                    s.netOutstanding > 0L || s.openCredit > 0L || s.chequesPending > 0L || s.chequesBounced > 0L
                PartyDirectoryFilter.HAS_CHEQUES -> s.chequesTotalCount > 0
                PartyDirectoryFilter.ALERTS ->
                    s.statusType == PartyAccountStatus.BOUNCED_CHEQUE || s.statusType == PartyAccountStatus.OVERDUE
                PartyDirectoryFilter.SETTLED ->
                    s.statusType == PartyAccountStatus.SETTLED || s.statusType == PartyAccountStatus.PREPAID
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val statement: StateFlow<PartyStatement> = combine(
        tenantState,
        _selectedParty,
        customers,
        suppliers,
        combine(_selectedTimeRange, _customDateRange) { range, custom -> range to custom }
    ) { state, sel, custs, sups, rangePair ->
        Triple(state.activeOrgId, sel, rangePair) to (custs to sups)
    }.flatMapLatest { (triple, lists) ->
        val (orgId, sel, rangePair) = triple
        val (custs, sups) = lists
        if (orgId.isBlank() || sel == null) {
            flowOf(PartyStatement())
        } else {
            val name = when (sel.partyType) {
                PartyType.CUSTOMER -> custs.find { it.id == sel.partyId }?.name ?: "مشتری"
                PartyType.SUPPLIER -> sups.find { it.id == sel.partyId }?.name ?: "تأمین‌کننده"
                PartyType.OTHER -> "طرف حساب"
            }
            val (from, to) = PartyStatementCalculator.resolveBounds(
                range = rangePair.first,
                customRange = rangePair.second
            )
            treasuryRepository.getPartyStatement(
                orgId = orgId,
                partyType = sel.partyType,
                partyId = sel.partyId,
                partyName = name,
                fromMillis = from,
                toMillis = to
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PartyStatement())

    fun selectPartyType(type: PartyType) {
        if (_selectedPartyType.value != type) {
            _selectedPartyType.value = type
            _selectedParty.value = null
            _directoryFilter.value = PartyDirectoryFilter.ALL
        }
    }

    fun openOverview(type: PartyType = _selectedPartyType.value) {
        _selectedPartyType.value = type
        _selectedParty.value = null
    }

    fun openParty(type: PartyType, partyId: String) {
        _selectedPartyType.value = type
        _selectedParty.value = PartySelectionKey(type, partyId)
    }

    fun clearSelectedParty() {
        _selectedParty.value = null
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setDirectoryFilter(filter: PartyDirectoryFilter) {
        _directoryFilter.value = filter
    }

    fun selectTimeRange(range: PartyStatementTimeRange) {
        _selectedTimeRange.value = range
    }

    fun setCustomDateRange(startMillis: Long, endMillis: Long) {
        _customDateRange.value = startMillis to endMillis
        _selectedTimeRange.value = PartyStatementTimeRange.CUSTOM
    }
}
