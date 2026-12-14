package com.braveboy.resto.ui.purchases

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.braveboy.resto.data.model.Cheque
import com.braveboy.resto.data.model.CreditDebt
import com.braveboy.resto.data.model.FinancialAccountWithBalance
import com.braveboy.resto.data.model.Product
import com.braveboy.resto.data.model.ProductUnit
import com.braveboy.resto.data.model.Purchase
import com.braveboy.resto.data.model.PurchaseItem
import com.braveboy.resto.data.model.Supplier
import com.braveboy.resto.data.model.TenantState
import com.braveboy.resto.data.model.Warehouse
import com.braveboy.resto.data.repository.ProductRepository
import com.braveboy.resto.data.repository.PurchaseMutationResult
import com.braveboy.resto.data.repository.PurchaseReceiveResult
import com.braveboy.resto.data.repository.PurchaseRepository
import com.braveboy.resto.data.repository.SupplierRepository
import com.braveboy.resto.data.repository.TenantRepository
import com.braveboy.resto.data.repository.TreasuryRepository
import com.braveboy.resto.domain.money.MoneyAdapter
import com.braveboy.resto.domain.treasury.PaymentSplitPlan
import com.braveboy.resto.domain.treasury.TreasuryMath
import com.braveboy.resto.util.PersianFormatter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PurchasesViewModel(
    private val tenantRepository: TenantRepository,
    private val purchaseRepository: PurchaseRepository,
    private val supplierRepository: SupplierRepository,
    private val productRepository: ProductRepository,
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

    @OptIn(ExperimentalCoroutinesApi::class)
    val warehouses: StateFlow<List<Warehouse>> = tenantState.flatMapLatest { state ->
        if (state.activeStoreId.isNotBlank()) tenantRepository.getWarehousesForStore(state.activeStoreId)
        else kotlinx.coroutines.flow.flowOf(emptyList())
    }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5000), initialValue = emptyList())

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    init {
        viewModelScope.launch {
            tenantState.collect { state ->
                if (state.activeOrgId.isNotBlank()) {
                    val localPurchases =
                        purchaseRepository.getPurchases(state.activeOrgId).firstOrNull()
                            ?: emptyList()
                    _isLoading.value = localPurchases.isEmpty()

                    viewModelScope.launch {
                        try {
                            purchaseRepository.refreshPurchases(state.activeOrgId)
                        } finally {
                            _isLoading.value = false
                        }
                    }

                    viewModelScope.launch {
                        try {
                            supplierRepository.refreshSuppliers(state.activeOrgId)
                        } catch (_: Exception) {
                        }
                    }

                    viewModelScope.launch {
                        try {
                            productRepository.refreshProducts(state.activeOrgId)
                        } catch (_: Exception) {
                        }
                    }

                    viewModelScope.launch {
                        runCatching {
                            treasuryRepository?.ensureDefaultCashBox(state.activeOrgId, state.activeStoreId)
                        }
                    }
                } else {
                    _isLoading.value = false
                }
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val purchases: StateFlow<List<Purchase>> = tenantState.flatMapLatest { state ->
        purchaseRepository.getPurchases(state.activeOrgId)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val suppliers: StateFlow<List<Supplier>> = tenantState.flatMapLatest { state ->
        supplierRepository.getSuppliers(state.activeOrgId)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val products: StateFlow<List<Product>> = tenantState.flatMapLatest { state ->
        productRepository.getProducts(state.activeOrgId)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _isCreatePurchaseDialogOpen = MutableStateFlow(false)
    val isCreatePurchaseDialogOpen: StateFlow<Boolean> = _isCreatePurchaseDialogOpen.asStateFlow()

    private val _selectedPurchaseDetail = MutableStateFlow<Purchase?>(null)
    val selectedPurchaseDetail: StateFlow<Purchase?> = _selectedPurchaseDetail.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _dialogErrorMessage = MutableStateFlow<String?>(null)
    val dialogErrorMessage: StateFlow<String?> = _dialogErrorMessage.asStateFlow()

    fun openCreatePurchaseDialog() {
        _dialogErrorMessage.value = null
        _isCreatePurchaseDialogOpen.value = true
    }

    fun closeCreatePurchaseDialog() {
        _dialogErrorMessage.value = null
        _isCreatePurchaseDialogOpen.value = false
    }

    fun clearDialogError() {
        _dialogErrorMessage.value = null
    }

    fun selectPurchaseDetail(purchase: Purchase?) {
        _selectedPurchaseDetail.value = purchase
    }

    fun createPurchase(
        supplierId: String,
        supplierName: String,
        warehouseId: String,
        items: List<PurchaseItem>
    ) {
        createPurchaseWithSettlement(
            supplierId = supplierId,
            supplierName = supplierName,
            warehouseId = warehouseId,
            items = items,
            occurredAt = System.currentTimeMillis(),
            expectedDeliveryDate = null,
            plan = PaymentSplitPlan(),
            notes = ""
        )
    }

    fun createPurchaseWithSettlement(
        supplierId: String,
        supplierName: String,
        warehouseId: String,
        items: List<PurchaseItem>,
        occurredAt: Long,
        expectedDeliveryDate: Long?,
        plan: PaymentSplitPlan,
        notes: String
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            _dialogErrorMessage.value = null
            try {
                val state = tenantState.value
                val finalSupplierName = supplierName.ifBlank { "فروشنده بی‌نام" }
                val targetWarehouseId = warehouseId.ifBlank { state.activeWarehouseId }
                val totalToman = MoneyAdapter.toLong(items.sumOf { it.totalCost })
                if (items.isEmpty() || totalToman <= 0L) {
                    val msg = "کالا، تعداد و مبلغ خرید معتبر وارد کنید"
                    _dialogErrorMessage.value = msg
                    _snackbarMessage.value = msg
                    return@launch
                }

                if (!plan.isEmpty) {
                    val err = TreasuryMath.validatePaymentSplit(
                        totalAmount = totalToman,
                        plan = plan,
                        isPayableCheque = true,
                        requireExactMatch = true
                    )
                    if (err != null) {
                        _dialogErrorMessage.value = err
                        _snackbarMessage.value = err
                        return@launch
                    }
                }

                val immediatePaid = if (plan.isEmpty) 0L else plan.immediateTotal
                val payStatus = when {
                    plan.isEmpty -> "UNPAID"
                    immediatePaid >= totalToman -> "PAID"
                    immediatePaid > 0L -> "PARTIAL"
                    else -> "UNPAID"
                }
                val firstDue = plan.creditInstallments.minOfOrNull { it.dueDate }
                    ?: plan.cheques.minOfOrNull { it.dueDate }

                val purchase = purchaseRepository.createPurchaseWithDetails(
                    orgId = state.activeOrgId,
                    storeId = state.activeStoreId,
                    warehouseId = targetWarehouseId,
                    supplierId = supplierId,
                    supplierName = finalSupplierName,
                    items = items,
                    occurredAt = occurredAt,
                    expectedDeliveryDate = expectedDeliveryDate,
                    paymentDueDate = firstDue,
                    paidAmount = immediatePaid.toDouble(),
                    paymentStatus = payStatus,
                    notes = notes
                )

                if (!plan.isEmpty && treasuryRepository != null) {
                    treasuryRepository.recordPurchaseSettlement(
                        orgId = state.activeOrgId,
                        storeId = state.activeStoreId,
                        purchaseId = purchase.id,
                        purchaseNumber = purchase.purchaseNumber,
                        supplierId = supplierId,
                        supplierName = finalSupplierName,
                        totalAmount = totalToman,
                        plan = plan,
                        occurredAt = occurredAt
                    )
                }

                _dialogErrorMessage.value = null
                _snackbarMessage.value =
                    "فاکتور خرید ثبت شد (در انتظار تایید ورود و تحویل کالا به انبار)"
                _isCreatePurchaseDialogOpen.value = false
            } catch (e: Exception) {
                val msg = "خطا در ثبت فاکتور خرید: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
                _dialogErrorMessage.value = msg
                _snackbarMessage.value = msg
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun settlePurchaseAddition(purchaseId: String, plan: PaymentSplitPlan) {
        if (plan.isEmpty) return
        viewModelScope.launch {
            _isSaving.value = true
            try {
                val state = tenantState.value
                treasuryRepository?.settlePurchaseAddition(
                    orgId = state.activeOrgId,
                    storeId = state.activeStoreId,
                    purchaseId = purchaseId,
                    plan = plan,
                    occurredAt = System.currentTimeMillis()
                )
                _snackbarMessage.value = "پرداخت / چک بابت فاکتور خرید ثبت شد"
                _selectedPurchaseDetail.value = null
            } catch (e: Exception) {
                val msg = "خطا در ثبت پرداخت: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
                _dialogErrorMessage.value = msg
                _snackbarMessage.value = msg
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun endorseChequeForPurchase(chequeId: String, purchase: Purchase) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                treasuryRepository?.endorseCheque(
                    chequeId = chequeId,
                    supplierId = purchase.supplierId,
                    supplierName = purchase.supplierName,
                    purchaseId = purchase.id,
                    note = "بابت فاکتور ${purchase.purchaseNumber}"
                )
                _snackbarMessage.value = "چک مشتری بابت فاکتور ${purchase.purchaseNumber} خرج شد"
                _selectedPurchaseDetail.value = null
            } catch (e: Exception) {
                val msg = "خطا در خرج کردن چک: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
                _dialogErrorMessage.value = msg
                _snackbarMessage.value = msg
            } finally {
                _isSaving.value = false
            }
        }
    }

    private val _lastCreatedSupplier = MutableStateFlow<Supplier?>(null)
    val lastCreatedSupplier: StateFlow<Supplier?> = _lastCreatedSupplier.asStateFlow()

    private val _lastCreatedProduct = MutableStateFlow<Product?>(null)
    val lastCreatedProduct: StateFlow<Product?> = _lastCreatedProduct.asStateFlow()

    fun addSupplier(name: String, email: String, phone: String, address: String) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                val state = tenantState.value
                val newSupplier = Supplier(
                    id = "sup_${System.currentTimeMillis()}",
                    orgId = state.activeOrgId,
                    name = name,
                    email = email,
                    phone = phone,
                    address = address
                )
                supplierRepository.addSupplier(newSupplier)
                _lastCreatedSupplier.value = newSupplier
                _snackbarMessage.value = "فروشنده '${newSupplier.name}' ثبت و انتخاب شد"
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا در ثبت فروشنده: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun addProduct(
        name: String,
        sku: String,
        barcode: String,
        category: String,
        unit: String,
        description: String,
        warehouseId: String,
        imageUrl: String,
        tradeUnits: List<ProductUnit> = emptyList(),
        price: Double = 0.0,
        costPrice: Double = 0.0
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                val state = tenantState.value
                val newProduct = Product(
                    orgId = state.activeOrgId,
                    name = name,
                    sku = sku,
                    barcode = barcode,
                    price = price,
                    costPrice = costPrice,
                    category = category,
                    unit = unit,
                    tradeUnits = tradeUnits,
                    description = description,
                    imageUrl = imageUrl
                )
                productRepository.addProduct(newProduct, initialStock = 0.0, warehouseId = warehouseId)
                _lastCreatedProduct.value = newProduct
                _snackbarMessage.value = "کالای '${newProduct.name}' تعریف و انتخاب شد"
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا در تعریف کالا: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun receiveGoods(purchase: Purchase) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                when (val result = purchaseRepository.receivePurchase(purchase)) {
                    is PurchaseReceiveResult.Success -> {
                        _snackbarMessage.value =
                            "${PersianFormatter.toPersianDigits(result.itemsCount)} قلم کالا تحویل انبار شد و موجودی به‌روزرسانی شد"
                        _selectedPurchaseDetail.value = null
                    }

                    PurchaseReceiveResult.AlreadyReceived -> {
                        _snackbarMessage.value =
                            "این فاکتور قبلاً تحویل انبار شده است؛ موجودی دوباره افزایش نیافت"
                    }

                    is PurchaseReceiveResult.Failed -> {
                        _snackbarMessage.value = result.message
                    }
                }
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا در تحویل کالا: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun rejectPurchase(purchase: Purchase) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                when (val result = purchaseRepository.rejectPurchase(purchase.id)) {
                    PurchaseMutationResult.Success -> {
                        _snackbarMessage.value =
                            "فاکتور تأمین ${purchase.purchaseNumber} رد شد (موجودی تغییر نکرد)"
                        if (_selectedPurchaseDetail.value?.id == purchase.id) {
                            _selectedPurchaseDetail.value = null
                        }
                    }

                    PurchaseMutationResult.AlreadyReceived -> {
                        _snackbarMessage.value =
                            "این تأمین قبلاً وارد انبار شده و قابل رد شدن نیست"
                    }

                    is PurchaseMutationResult.Failed -> {
                        _snackbarMessage.value = result.message
                    }
                }
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا در رد تأمین: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun deletePurchase(purchase: Purchase) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                when (val result = purchaseRepository.deletePurchase(purchase.id)) {
                    PurchaseMutationResult.Success -> {
                        _snackbarMessage.value =
                            "فاکتور تأمین ${purchase.purchaseNumber} حذف شد"
                        if (_selectedPurchaseDetail.value?.id == purchase.id) {
                            _selectedPurchaseDetail.value = null
                        }
                    }

                    PurchaseMutationResult.AlreadyReceived -> {
                        _snackbarMessage.value =
                            "این تأمین قبلاً وارد انبار شده و قابل حذف نیست"
                    }

                    is PurchaseMutationResult.Failed -> {
                        _snackbarMessage.value = result.message
                    }
                }
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا در حذف تأمین: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun paySupplier(purchaseId: String, amount: Double, method: String) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                purchaseRepository.payPurchase(purchaseId, amount, method)
                _snackbarMessage.value = "پرداخت به تأمین‌کننده ثبت شد!"
                _selectedPurchaseDetail.value = null
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا در ثبت پرداخت: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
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
        private val purchaseRepository: PurchaseRepository,
        private val supplierRepository: SupplierRepository,
        private val productRepository: ProductRepository,
        private val treasuryRepository: TreasuryRepository? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PurchasesViewModel(
                tenantRepository,
                purchaseRepository,
                supplierRepository,
                productRepository,
                treasuryRepository
            ) as T
        }
    }
}
