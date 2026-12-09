package com.braveboy.resto.ui.inventory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.braveboy.resto.data.local.db.entity.StockLayerEntity
import com.braveboy.resto.data.model.Product
import com.braveboy.resto.data.model.ProductUnit
import com.braveboy.resto.data.model.PurchaseItem
import com.braveboy.resto.data.model.Store
import com.braveboy.resto.data.model.Supplier
import com.braveboy.resto.data.model.TenantState
import com.braveboy.resto.data.model.Warehouse
import com.braveboy.resto.data.repository.ProductRepository
import com.braveboy.resto.data.repository.PurchaseRepository
import com.braveboy.resto.data.repository.SupplierRepository
import com.braveboy.resto.data.repository.TenantRepository
import com.braveboy.resto.data.service.StockDownResult
import com.braveboy.resto.data.service.StockInService
import com.braveboy.resto.domain.money.Money
import com.braveboy.resto.domain.money.MoneyAdapter
import com.braveboy.resto.domain.quantity.Quantity
import com.braveboy.resto.domain.unit.UnitCatalog
import com.braveboy.resto.util.PersianFormatter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class InventoryViewModel(
    private val tenantRepository: TenantRepository,
    private val productRepository: ProductRepository,
    private val stockInService: StockInService,
    private val supplierRepository: SupplierRepository,
    private val purchaseRepository: PurchaseRepository
) : ViewModel() {

    /** پرسش «قیمت فروش موجودی قبلی هم بالا برود؟» */
    data class OldPricePrompt(
        val productId: String,
        val productName: String,
        val oldStockQty: Double,
        val oldSalePrice: Long,
        val newSalePrice: Long
    )

    val defaultUnits = UnitCatalog.defaultUnitNames
    val defaultCategories = listOf("عمومی")

    private val _customUnits = MutableStateFlow<List<String>>(emptyList())
    private val _customCategories = MutableStateFlow<List<String>>(emptyList())
    private val _deletedUnits = MutableStateFlow<Set<String>>(emptySet())
    private val _deletedCategories = MutableStateFlow<Set<String>>(emptySet())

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
                    val localProducts =
                        productRepository.getProducts(state.activeOrgId).firstOrNull()
                            ?: emptyList()
                    _isLoading.value = localProducts.isEmpty()

                    viewModelScope.launch {
                        try {
                            productRepository.refreshProducts(state.activeOrgId)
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
                } else {
                    _isLoading.value = false
                }
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val suppliers: StateFlow<List<Supplier>> = tenantState.flatMapLatest { state ->
        supplierRepository.getSuppliers(state.activeOrgId)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    private val _showOnlyLowStock = MutableStateFlow(false)
    val showOnlyLowStock: StateFlow<Boolean> = _showOnlyLowStock.asStateFlow()

    fun filterLowStock(onlyLowStock: Boolean) {
        _showOnlyLowStock.value = onlyLowStock
        if (onlyLowStock) {
            _selectedCategory.value = null
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val products: StateFlow<List<Product>> = combine(
        tenantState,
        _searchQuery,
        _selectedCategory,
        _showOnlyLowStock
    ) { state, query, category, onlyLowStock ->
        listOf(state.activeOrgId as Any, query as Any, category as Any?, onlyLowStock as Any)
    }.flatMapLatest { params ->
        val orgId = params[0] as String
        val query = params[1] as String

        @Suppress("UNCHECKED_CAST")
        val category = params[2] as String?
        val onlyLowStock = params[3] as Boolean

        productRepository.searchProducts(orgId, query).map { list ->
            list.filter { prod ->
                val matchCategory =
                    (category == null || prod.category.equals(category, ignoreCase = true))
                val matchLowStock = (!onlyLowStock || (prod.getTotalStock() > 0.0 && prod.getTotalStock() <= 9.0) || prod.getTotalStock() == 0.0)
                matchCategory && matchLowStock
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val stores: StateFlow<List<Store>> = tenantState.flatMapLatest { state ->
        tenantRepository.getStoresForOrg(state.activeOrgId)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    /** لایه‌های بازِ هر کالا، برای نمایش تفکیک قیمت روی کارت موجودی. */
    val openLayersByProduct: StateFlow<Map<String, List<StockLayerEntity>>> =
        stockInService.openLayersByProduct().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyMap()
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val warehouses: StateFlow<List<Warehouse>> = tenantState.flatMapLatest { state ->
        tenantRepository.getWarehousesForStore(state.activeStoreId)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val allProducts: StateFlow<List<Product>> = tenantState.flatMapLatest { state ->
        productRepository.getProducts(state.activeOrgId)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val availableUnits: StateFlow<List<String>> =
        combine(allProducts, _customUnits, _deletedUnits) { productList, custom, deleted ->
            ((defaultUnits + custom + productList.map { it.unit }.filter { it.isNotBlank() })
                .filter { !deleted.contains(it) })
                .distinct()
                .sorted()
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = defaultUnits
        )

    val availableCategories: StateFlow<List<String>> = combine(
        allProducts,
        _customCategories,
        _deletedCategories
    ) { productList, custom, deleted ->
        ((defaultCategories + custom + productList.map { it.category }.filter { it.isNotBlank() })
            .filter { !deleted.contains(it) })
            .distinct()
            .sorted()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = defaultCategories
    )

    fun addCustomUnit(unit: String) {
        val clean = unit.trim()
        if (clean.isNotBlank() && !_customUnits.value.contains(clean)) {
            _customUnits.value += clean
            _deletedUnits.value -= clean
            _snackbarMessage.value = "واحد سنجش '$clean' به لیست گزینه‌ها اضافه شد"
        }
    }

    fun deleteUnit(unit: String) {
        val clean = unit.trim()
        val count = products.value.count { it.unit.equals(clean, ignoreCase = true) }
        if (count > 0) {
            _snackbarMessage.value =
                "امکان حذف واحد '$clean' وجود ندارد زیرا $count کالا تحت این واحد تعریف شده‌اند"
        } else {
            _customUnits.value = _customUnits.value.filter { !it.equals(clean, ignoreCase = true) }
            _deletedUnits.value += clean
            _snackbarMessage.value = "واحد سنجش '$clean' با موفقیت حذف شد"
        }
    }

    fun addCustomCategory(category: String) {
        val clean = category.trim()
        if (clean.isNotBlank() && !_customCategories.value.contains(clean)) {
            _customCategories.value += clean
            _deletedCategories.value -= clean
            _snackbarMessage.value = "دسته‌بندی '$clean' به لیست گزینه‌ها اضافه شد"
        }
    }

    fun deleteCategory(category: String) {
        val clean = category.trim()
        val count = products.value.count { it.category.equals(clean, ignoreCase = true) }
        if (count > 0) {
            _snackbarMessage.value =
                "امکان حذف دسته‌بندی '$clean' وجود ندارد زیرا $count کالا تحت این دسته‌بندی تعریف شده‌اند"
        } else {
            _customCategories.value =
                _customCategories.value.filter { !it.equals(clean, ignoreCase = true) }
            _deletedCategories.value += clean
            _snackbarMessage.value = "دسته‌بندی '$clean' با موفقیت حذف شد"
        }
    }

    private val _isAddProductDialogOpen = MutableStateFlow(false)
    val isAddProductDialogOpen: StateFlow<Boolean> = _isAddProductDialogOpen.asStateFlow()

    private val _selectedProductForAdjustment = MutableStateFlow<Product?>(null)
    val selectedProductForAdjustment: StateFlow<Product?> =
        _selectedProductForAdjustment.asStateFlow()

    private val _selectedProductForEdit = MutableStateFlow<Product?>(null)
    val selectedProductForEdit: StateFlow<Product?> = _selectedProductForEdit.asStateFlow()

    private val _selectedProductForDelete = MutableStateFlow<Product?>(null)
    val selectedProductForDelete: StateFlow<Product?> = _selectedProductForDelete.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    fun openAddProductDialog() {
        _isAddProductDialogOpen.value = true
    }

    fun closeAddProductDialog() {
        _isAddProductDialogOpen.value = false
    }

    fun addProduct(
        name: String,
        sku: String,
        barcode: String,
        price: Double,
        costPrice: Double,
        category: String,
        unit: String,
        description: String,
        warehouseId: String,
        imageUrl: String = "",
        tradeUnits: List<ProductUnit> = emptyList()
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                val state = tenantState.value
                val newProduct = Product(
                    id = java.util.UUID.randomUUID().toString(),
                    orgId = state.activeOrgId,
                    sku = sku.trim(),
                    barcode = barcode.trim(),
                    name = name.trim(),
                    description = description.trim(),
                    price = price,
                    costPrice = costPrice,
                    category = category.trim().ifBlank { "عمومی" },
                    unit = unit.trim().ifBlank { "عدد" },
                    tradeUnits = tradeUnits,
                    imageUrl = imageUrl.trim()
                )
                val targetWarehouseId = warehouseId.ifBlank { state.activeWarehouseId }
                // کالا بدون موجودی ساخته می‌شود؛ موجودی اولیه فقط از مسیر لایه‌ساز (StockIn) ثبت می‌شود.
                productRepository.addProduct(
                    product = newProduct,
                    initialStock = 0.0,
                    warehouseId = targetWarehouseId,
                    storeId = state.activeStoreId
                )
                _snackbarMessage.value = "کالای '${newProduct.name}' با موفقیت تعریف شد"
                _isAddProductDialogOpen.value = false
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا در تعریف کالا: ${e.localizedMessage}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: String?) {
        _selectedCategory.value = if (_selectedCategory.value == category) null else category
        if (_selectedCategory.value != null) {
            _showOnlyLowStock.value = false
        }
    }

    fun openStockAdjustment(product: Product) {
        _selectedProductForAdjustment.value = product
    }

    fun closeStockAdjustment() {
        _selectedProductForAdjustment.value = null
    }

    fun openEditProduct(product: Product) {
        _selectedProductForEdit.value = product
    }

    fun closeEditProduct() {
        _selectedProductForEdit.value = null
    }

    fun updateProduct(product: Product) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                productRepository.updateProduct(product)
                _snackbarMessage.value = "کالای '${product.name}' با موفقیت بروزرسانی شد"
                _selectedProductForEdit.value = null
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا در بروزرسانی کالا: ${e.localizedMessage}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun openDeleteProduct(product: Product) {
        _selectedProductForDelete.value = product
    }

    fun closeDeleteProduct() {
        _selectedProductForDelete.value = null
    }

    fun deleteProduct(product: Product) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                productRepository.deleteProduct(product.id)
                _snackbarMessage.value = "کالای '${product.name}' با موفقیت حذف شد"
                _selectedProductForDelete.value = null
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا در حذف کالا: ${e.localizedMessage}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun submitStockAdjustment(
        productId: String,
        warehouseId: String,
        delta: Double,
        reason: String,
        unit: String = "",
        conversionToBase: Double = 1.0
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                val state = tenantState.value
                if (delta >= 0.0) {
                    // افزایش موجودی فقط با ثبت قیمت و از مسیر «ثبت کالا» مجاز است.
                    _snackbarMessage.value = "برای افزایش موجودی از «ثبت کالا» استفاده کنید"
                    return@launch
                }
                when (
                    val result = stockInService.adjustDown(
                        orgId = state.activeOrgId,
                        storeId = state.activeStoreId,
                        productId = productId,
                        warehouseId = warehouseId,
                        qty = -delta,
                        reason = reason,
                        unit = unit,
                        conversionToBase = conversionToBase
                    )
                ) {
                    is StockDownResult.Success ->
                        _snackbarMessage.value =
                            "${PersianFormatter.formatQuantity(result.qty)} واحد پایه از موجودی کسر شد"

                    is StockDownResult.Rejected -> _snackbarMessage.value = result.message
                }
                _selectedProductForAdjustment.value = null
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا در تغییر موجودی: ${e.localizedMessage}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    private val _selectedProductForStockIn = MutableStateFlow<Product?>(null)
    val selectedProductForStockIn: StateFlow<Product?> = _selectedProductForStockIn.asStateFlow()

    private val _oldPricePrompt = MutableStateFlow<OldPricePrompt?>(null)
    val oldPricePrompt: StateFlow<OldPricePrompt?> = _oldPricePrompt.asStateFlow()

    fun openStockIn(product: Product) {
        _selectedProductForStockIn.value = product
    }

    fun closeStockIn() {
        _selectedProductForStockIn.value = null
    }

    fun submitStockIn(
        supplierId: String,
        supplierName: String,
        warehouseId: String,
        qty: Double,
        unitCostToman: Long,
        salePriceToman: Long,
        updateProductSalePrice: Boolean,
        unit: String = "",
        conversionToBase: Double = 1.0
    ) {
        val product = _selectedProductForStockIn.value ?: return
        viewModelScope.launch {
            _isSaving.value = true
            try {
                val state = tenantState.value
                val finalSupplierName = supplierName.ifBlank { "تامین‌کننده (سیستمی)" }
                val salePriceDouble = MoneyAdapter.toDouble(salePriceToman)
                val resolvedUnit = unit.ifBlank { product.unit }
                val factor = conversionToBase.takeIf { it > 0.0 } ?: 1.0
                val totalCostToman = Money.roundMulDiv(unitCostToman, Quantity.toMicros(qty), Quantity.SCALE)

                purchaseRepository.createPurchase(
                    orgId = state.activeOrgId,
                    storeId = state.activeStoreId,
                    warehouseId = warehouseId,
                    supplierId = supplierId,
                    supplierName = finalSupplierName,
                    items = listOf(
                        PurchaseItem(
                            productId = product.id,
                            productName = product.name,
                            quantity = qty,
                            unit = resolvedUnit,
                            conversionToBase = factor,
                            unitCost = MoneyAdapter.toDouble(unitCostToman),
                            totalCost = MoneyAdapter.toDouble(totalCostToman),
                            newSalePrice = salePriceDouble,
                            updateSalePrice = updateProductSalePrice || product.price <= 0.0
                        )
                    )
                )

                _snackbarMessage.value =
                    "سند افزایش موجودی (به عنوان خرید) ثبت شد. برای تایید ورود کالا و به‌روزرسانی قیمت، به بخش خریدها مراجعه کنید."
                _selectedProductForStockIn.value = null

            } catch (e: Exception) {
                _snackbarMessage.value = "خطا در ثبت افزایش موجودی: ${e.localizedMessage}"
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun applyPriceToPreviousStock() {
        val prompt = _oldPricePrompt.value ?: return
        viewModelScope.launch {
            try {
                val affected =
                    stockInService.applySalePriceToOpenLayers(prompt.productId, prompt.newSalePrice)
                _snackbarMessage.value =
                    "قیمت فروش ${PersianFormatter.toPersianDigits(affected)} لایهٔ موجود به‌روزرسانی شد"
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا در به‌روزرسانی قیمت موجودی: ${e.localizedMessage}"
            } finally {
                _oldPricePrompt.value = null
            }
        }
    }

    fun keepOldPriceForPreviousStock() {
        _oldPricePrompt.value = null
    }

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
                _snackbarMessage.value = "تأمین‌کننده جدید با موفقیت ثبت شد"
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا در ثبت تأمین‌کننده: ${e.localizedMessage}"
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
        private val productRepository: ProductRepository,
        private val stockInService: StockInService,
        private val supplierRepository: SupplierRepository,
        private val purchaseRepository: PurchaseRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return InventoryViewModel(
                tenantRepository,
                productRepository,
                stockInService,
                supplierRepository,
                purchaseRepository
            ) as T
        }
    }
}

