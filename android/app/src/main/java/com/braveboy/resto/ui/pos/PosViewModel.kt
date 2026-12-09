package com.braveboy.resto.ui.pos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.braveboy.resto.data.model.CartItem
import com.braveboy.resto.data.model.Customer
import com.braveboy.resto.data.model.FulfillmentStatus
import com.braveboy.resto.data.model.PaymentMethod
import com.braveboy.resto.data.model.PaymentStatus
import com.braveboy.resto.data.model.Product
import com.braveboy.resto.data.model.ProductVariant
import com.braveboy.resto.data.model.SalesChannel
import com.braveboy.resto.data.model.SalesOrder
import com.braveboy.resto.data.model.TenantState
import com.braveboy.resto.data.repository.CartRepository
import com.braveboy.resto.data.repository.CustomerRepository
import com.braveboy.resto.data.repository.ProductRepository
import com.braveboy.resto.data.repository.SalesOrderRepository
import com.braveboy.resto.data.repository.TenantRepository
import com.braveboy.resto.data.service.SaleLineRequest
import com.braveboy.resto.data.service.SalePreview
import com.braveboy.resto.data.service.SaleRequest
import com.braveboy.resto.data.service.SaleResult
import com.braveboy.resto.data.service.SaleService
import com.braveboy.resto.domain.money.MoneyAdapter
import com.braveboy.resto.domain.validation.PhoneValidator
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

class PosViewModel(
    tenantRepository: TenantRepository,
    private val productRepository: ProductRepository,
    private val cartRepository: CartRepository,
    private val salesOrderRepository: SalesOrderRepository,
    private val customerRepository: CustomerRepository,
    private val saleService: SaleService,
    private val tenantPreferences: com.braveboy.resto.data.local.datastore.TenantPreferences? = null
) : ViewModel() {

    val tenantState: StateFlow<TenantState> = tenantRepository.getTenantState().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TenantState()
    )

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isCheckingOut = MutableStateFlow(false)
    val isCheckingOut: StateFlow<Boolean> = _isCheckingOut.asStateFlow()

    /** پیش‌نمایش فاکتور از موتور مالی؛ سبد، شیت تسویه و رسید همه از همین می‌خوانند. */
    private val _salePreview = MutableStateFlow<SalePreview?>(null)
    val salePreview: StateFlow<SalePreview?> = _salePreview.asStateFlow()

    private val _checkoutBlockedReason = MutableStateFlow<String?>(null)
    val checkoutBlockedReason: StateFlow<String?> = _checkoutBlockedReason.asStateFlow()

    private val _lastSale = MutableStateFlow<SaleResult.Success?>(null)
    val lastSale: StateFlow<SaleResult.Success?> = _lastSale.asStateFlow()

    private val _defaultTaxRate = MutableStateFlow(0.0)

    init {
        // نرخ مالیات از تنظیمات محلی (همان منبعی که پیامک‌ها استفاده می‌کنند)
        viewModelScope.launch {
            tenantPreferences?.defaultTaxRate?.collect { _defaultTaxRate.value = it / 100.0 }
        }
    }

    init {
        viewModelScope.launch {
            tenantState.collect { state ->
                if (state.activeOrgId.isNotBlank()) {
                    val localProducts = productRepository.getProducts(state.activeOrgId).firstOrNull() ?: emptyList()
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
                            if (_customInvoiceNumber.value.isBlank()) {
                                val count = (salesOrderRepository.getAllOrdersByOrg(state.activeOrgId).firstOrNull()?.size ?: 0) + 1001
                                _customInvoiceNumber.value = count.toString()
                            }
                        } catch (_: Exception) {}
                    }

                    viewModelScope.launch {
                        try {
                            customerRepository.refreshCustomers(state.activeOrgId)
                        } catch (_: Exception) {}
                    }

                } else {
                    _isLoading.value = false
                }
            }
        }
    }

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val products: StateFlow<List<Product>> = combine(
        tenantState,
        _searchQuery,
        _selectedCategory
    ) { state, query, category ->
        Triple(state.activeOrgId, query, category)
    }.flatMapLatest { (orgId, query, category) ->
        productRepository.searchProducts(orgId, query).map { list ->
            if (category == null) list else list.filter { it.category.equals(category, ignoreCase = true) }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val categories: StateFlow<List<String>> = tenantState.flatMapLatest { state ->
        productRepository.getProducts(state.activeOrgId).map { list ->
            list.map { it.category }.distinct().sorted()
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val cartItems: StateFlow<List<CartItem>> = combine(
        tenantState.flatMapLatest { state ->
            cartRepository.getCart(state.activeOrgId, state.activeStoreId)
        },
        tenantState.flatMapLatest { state ->
            productRepository.getProducts(state.activeOrgId)
        }
    ) { rawCartItems, productList ->
        val productMap = productList.associateBy { it.id }
        rawCartItems.map { item ->
            val product = productMap[item.productId]
            if (product != null && (item.price != product.price || item.productName != product.name)) {
                item.copy(
                    price = product.price,
                    productName = product.name
                )
            } else {
                item
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _customerSearchQuery = MutableStateFlow("")
    val customerSearchQuery: StateFlow<String> = _customerSearchQuery.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val allCustomers: StateFlow<List<Customer>> = tenantState
        .flatMapLatest { state ->
            customerRepository.getCustomers(state.activeOrgId)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val customers: StateFlow<List<Customer>> = combine(
        tenantState,
        _customerSearchQuery
    ) { state, query ->
        Pair(state.activeOrgId, query)
    }.flatMapLatest { (orgId, query) ->
        customerRepository.searchCustomers(orgId, query)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _selectedCustomer = MutableStateFlow<Customer?>(null)
    val selectedCustomer: StateFlow<Customer?> = _selectedCustomer.asStateFlow()

    private val _selectedChannel = MutableStateFlow(SalesChannel.WALK_IN)
    val selectedChannel: StateFlow<SalesChannel> = _selectedChannel.asStateFlow()

    private val _customGuestName = MutableStateFlow("")
    val customGuestName: StateFlow<String> = _customGuestName.asStateFlow()

    private val _customInvoiceNumber = MutableStateFlow("")
    val customInvoiceNumber: StateFlow<String> = _customInvoiceNumber.asStateFlow()

    private val _selectedVariantProduct = MutableStateFlow<Product?>(null)
    val selectedVariantProduct: StateFlow<Product?> = _selectedVariantProduct.asStateFlow()

    private val _isCheckoutModalOpen = MutableStateFlow(false)
    val isCheckoutModalOpen: StateFlow<Boolean> = _isCheckoutModalOpen.asStateFlow()

    private val _isBarcodeScannerOpen = MutableStateFlow(false)
    val isBarcodeScannerOpen: StateFlow<Boolean> = _isBarcodeScannerOpen.asStateFlow()

    private val _lastCompletedOrder = MutableStateFlow<SalesOrder?>(null)
    val lastCompletedOrder: StateFlow<SalesOrder?> = _lastCompletedOrder.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setCustomerSearchQuery(query: String) {
        _customerSearchQuery.value = query
    }

    fun selectCategory(category: String?) {
        _selectedCategory.value = if (_selectedCategory.value == category) null else category
    }

    fun selectSalesChannel(channel: SalesChannel) {
        _selectedChannel.value = channel
    }

    fun setCustomGuestName(name: String) {
        _customGuestName.value = name
    }

    fun setCustomInvoiceNumber(number: String) {
        _customInvoiceNumber.value = number
    }

    suspend fun getSuggestedInvoiceNumber(): String {
        val state = tenantState.value
        val count = (salesOrderRepository.getAllOrdersByOrg(state.activeOrgId).firstOrNull()?.size ?: 0) + 1001
        return count.toString()
    }

    fun createQuickCustomer(name: String, phone: String, address: String, onSuccess: (Customer) -> Unit) {
        viewModelScope.launch {
            val state = tenantState.value
            val cleanPhone = PhoneValidator.normalize(phone)
            if (cleanPhone.isNotBlank()) {
                val existing = customerRepository.getCustomerByPhone(state.activeOrgId, cleanPhone)
                if (existing != null) {
                    _selectedCustomer.value = existing
                    _snackbarMessage.value = "مشتری '${existing.name}' با این شماره یافت و انتخاب شد"
                    onSuccess(existing)
                    return@launch
                }
            }
            val finalName = name.trim().ifBlank { "(بی نام)" }
            val newCustomer = Customer(
                orgId = state.activeOrgId,
                name = finalName,
                phone = cleanPhone,
                address = address.trim()
            )
            customerRepository.addCustomer(newCustomer)
            _selectedCustomer.value = newCustomer
            _snackbarMessage.value = "مشتری '${newCustomer.name}' با موفقیت ایجاد و انتخاب شد"
            onSuccess(newCustomer)
        }
    }

    fun onProductClicked(product: Product) {
        if (product.variants.isNotEmpty()) {
            _selectedVariantProduct.value = product
        } else {
            addToCart(product)
        }
    }

    fun dismissVariantDialog() {
        _selectedVariantProduct.value = null
    }

    fun onVariantSelected(product: Product, variant: ProductVariant) {
        addToCart(product, variant)
        _selectedVariantProduct.value = null
    }

    fun addToCart(product: Product, variant: ProductVariant? = null, qty: Int = 1) {
        viewModelScope.launch {
            val state = tenantState.value
            val activeWhId = state.activeWarehouseId
            val availableStock = product.getStockForWarehouse(activeWhId)

            val existingItem = cartItems.value.find { it.productId == product.id && it.variantId == variant?.id }
            val currentInCart = existingItem?.quantity ?: 0
            val requestedTotal = currentInCart + qty

            if (availableStock <= 0) {
                _snackbarMessage.value = "موجودی کالای '${product.name}' صفر است و امکان افزودن به سبد وجود ندارد"
                return@launch
            }

            if (requestedTotal > availableStock) {
                val canAdd = availableStock - currentInCart
                if (canAdd > 0) {
                    cartRepository.addToCart(
                        orgId = state.activeOrgId,
                        storeId = state.activeStoreId,
                        product = product,
                        variant = variant,
                        quantity = canAdd,
                        taxRate = _defaultTaxRate.value
                    )
                    _snackbarMessage.value = "موجودی کافی نیست؛ فقط ${PersianFormatter.toPersianDigits(canAdd)} عدد دیگر اضافه شد (کل موجودی: ${PersianFormatter.toPersianDigits(availableStock)} عدد)"
                } else {
                    _snackbarMessage.value = "امکان افزودن بیش از ${PersianFormatter.toPersianDigits(availableStock)} عدد (کل موجودی انبار) وجود ندارد"
                }
                return@launch
            }

            cartRepository.addToCart(
                orgId = state.activeOrgId,
                storeId = state.activeStoreId,
                product = product,
                variant = variant,
                quantity = qty,
                taxRate = _defaultTaxRate.value
            )
            _snackbarMessage.value = "کالای '${product.name}' به سبد افزوده شد"
        }
    }

    fun updateCartQuantity(cartItem: CartItem, delta: Int) {
        viewModelScope.launch {
            val state = tenantState.value
            val newQty = cartItem.quantity + delta
            if (delta > 0) {
                val product = products.value.find { it.id == cartItem.productId }
                    ?: productRepository.getProductById(cartItem.productId).firstOrNull()
                val availableStock = product?.getStockForWarehouse(state.activeWarehouseId) ?: Int.MAX_VALUE
                if (newQty > availableStock) {
                    _snackbarMessage.value = "امکان افزایش وجود ندارد؛ حداکثر موجودی انبار ${PersianFormatter.toPersianDigits(availableStock)} عدد است"
                    return@launch
                }
            }
            cartRepository.updateQuantity(cartItem.id, newQty)
        }
    }

    fun applyCartItemDiscount(cartItemId: String, discountPercent: Double) {
        viewModelScope.launch {
            cartRepository.applyItemDiscount(cartItemId, discountPercent)
        }
    }

    fun updateCartItemPricing(cartItem: CartItem, price: Double, discountPercent: Double, taxRate: Double) {
        viewModelScope.launch {
            cartRepository.updateItemPricing(cartItem.id, price, discountPercent, taxRate)
        }
    }

    fun removeFromCart(cartItemId: String) {
        viewModelScope.launch {
            cartRepository.removeFromCart(cartItemId)
        }
    }

    fun clearCart() {
        viewModelScope.launch {
            val state = tenantState.value
            cartRepository.clearCart(state.activeOrgId, state.activeStoreId)
        }
    }

    fun selectCustomer(customer: Customer?) {
        _selectedCustomer.value = customer
    }

    fun openCheckoutModal() {
        if (cartItems.value.isNotEmpty()) {
            _isCheckoutModalOpen.value = true
        } else {
            _snackbarMessage.value = "سبد خرید خالی است"
        }
    }

    fun closeCheckoutModal() {
        _isCheckoutModalOpen.value = false
    }

    fun openBarcodeScanner() {
        _isBarcodeScannerOpen.value = true
    }

    fun closeBarcodeScanner() {
        _isBarcodeScannerOpen.value = false
    }

    fun onBarcodeScanned(barcode: String) {
        val cleanBarcode = buildString {
            for (ch in barcode.trim()) {
                when (ch) {
                    in '۰'..'۹' -> append('0' + (ch - '۰'))
                    in '٠'..'٩' -> append('0' + (ch - '٠'))
                    else -> append(ch)
                }
            }
        }
        if (cleanBarcode.isBlank()) return
        viewModelScope.launch {
            val state = tenantState.value
            val matchedProduct = productRepository.getProductByBarcode(state.activeOrgId, cleanBarcode).firstOrNull()
            if (matchedProduct != null) {
                onProductClicked(matchedProduct)
            } else {
                _snackbarMessage.value = "کالایی با بارکد $cleanBarcode یافت نشد"
            }
        }
    }

    fun processCheckout(paymentMethod: PaymentMethod, notes: String, channel: SalesChannel = _selectedChannel.value) {
        viewModelScope.launch {
            _isCheckingOut.value = true
            try {
                val state = tenantState.value
                val items = cartItems.value
                if (items.isEmpty()) return@launch

                val effectiveCustomer = selectedCustomer.value ?: run {
                    val customName = customGuestName.value.trim()
                    val guestName = customName.ifBlank { channel.defaultCustomerNameFa }
                    Customer(orgId = state.activeOrgId, name = guestName)
                }



                // ۱) لایه‌ها مصرف و فاکتور با بهای قفل‌شده ثبت می‌شود (اتمیک).
                when (val result = saleService.sale(buildSaleRequest(items, effectiveCustomer.name, notes))) {
                    is SaleResult.Rejected -> {
                        _snackbarMessage.value = result.message
                        return@launch
                    }
                    is SaleResult.Failed -> {
                        _snackbarMessage.value = result.message
                        return@launch
                    }
                    is SaleResult.Success -> {
                        _lastSale.value = result
                        _salePreview.value = result.preview

                        // ۲) سفارش برای فهرست فروش و همگام‌سازی؛ موجودی دیگر اینجا کسر نمی‌شود.
                        val order = salesOrderRepository.processCheckout(
                            orgId = state.activeOrgId,
                            storeId = state.activeStoreId,
                            warehouseId = state.activeWarehouseId,
                            customer = effectiveCustomer,
                            cartItems = items,
                            paymentMethod = paymentMethod,
                            paymentStatus = PaymentStatus.PENDING,
                            fulfillmentStatus = FulfillmentStatus.PENDING,
                            notes = notes,
                            source = channel.code,
                            applyStockChanges = false,
                            customOrderNumber = _customInvoiceNumber.value.ifBlank { null }
                        )

                        _lastCompletedOrder.value = order
                        _isCheckoutModalOpen.value = false
                        _selectedCustomer.value = null
                        _customGuestName.value = ""
                        _customInvoiceNumber.value = ""
                        _selectedChannel.value = SalesChannel.WALK_IN
                        _snackbarMessage.value = "فاکتور ${order.orderNumber} صادر شد"
                    }
                }
            } catch (e: Exception) {
                _snackbarMessage.value = "خطا در تسویه حساب: ${e.localizedMessage}"
            } finally {
                _isCheckingOut.value = false
            }
        }
    }

    /** پیش‌نمایش فاکتورِ سبد فعلی: تخصیص لایه + مبالغ از InvoiceCalculator. */
    private suspend fun refreshSalePreview(items: List<CartItem>) {
        if (items.isEmpty()) {
            _salePreview.value = null
            _checkoutBlockedReason.value = null
            return
        }
        when (val result = saleService.preview(buildSaleRequest(items, null, ""))) {
            is SaleResult.Success -> {
                _salePreview.value = result.preview
                _checkoutBlockedReason.value = null
            }
            is SaleResult.Rejected -> {
                _salePreview.value = null
                _checkoutBlockedReason.value = result.message
            }
            is SaleResult.Failed -> {
                _salePreview.value = null
                _checkoutBlockedReason.value = result.message
            }
        }
    }

    private fun buildSaleRequest(
        items: List<CartItem>,
        customerName: String?,
        notes: String
    ): SaleRequest {
        val state = tenantState.value
        return SaleRequest(
            orgId = state.activeOrgId,
            storeId = state.activeStoreId,
            warehouseId = state.activeWarehouseId,
            customerName = customerName ?: customGuestName.value.takeIf { it.isNotBlank() },
            lines = items.map { item ->
                SaleLineRequest(
                    productId = item.productId,
                    productName = item.productName,
                    sku = item.sku,
                    qty = item.quantity,
                    unitPriceToman = MoneyAdapter.toLong(item.price),
                    discountBasisPoints = MoneyAdapter.percentToBasisPoints(item.discountPercent),
                    taxRateBasisPoints = MoneyAdapter.fractionToBasisPoints(item.taxRate)
                )
            },
            taxMode = "LINE",
            roundingStep = 1_000L,
            note = notes.ifBlank { null }
        )
    }

    init {
        viewModelScope.launch {
            cartItems.collect { items -> refreshSalePreview(items) }
        }
    }

    fun dismissReceipt() {
        _lastCompletedOrder.value = null
        _lastSale.value = null
    }

    fun clearSnackbarMessage() {
        _snackbarMessage.value = null
    }

    class Factory(
        private val tenantRepository: TenantRepository,
        private val productRepository: ProductRepository,
        private val cartRepository: CartRepository,
        private val salesOrderRepository: SalesOrderRepository,
        private val customerRepository: CustomerRepository,
        private val saleService: SaleService,
        private val tenantPreferences: com.braveboy.resto.data.local.datastore.TenantPreferences? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PosViewModel(
                tenantRepository,
                productRepository,
                cartRepository,
                salesOrderRepository,
                customerRepository,
                saleService,
                tenantPreferences
            ) as T
        }
    }
}
