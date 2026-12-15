package com.braveboy.resto.ui.pos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.braveboy.resto.data.model.CartItem
import com.braveboy.resto.data.model.Customer
import com.braveboy.resto.data.model.FinancialAccountWithBalance
import com.braveboy.resto.data.model.FulfillmentStatus
import com.braveboy.resto.data.model.PaymentMethod
import com.braveboy.resto.data.model.PaymentStatus
import com.braveboy.resto.data.model.Product
import com.braveboy.resto.data.model.ProductUnit
import com.braveboy.resto.data.model.ProductVariant
import com.braveboy.resto.data.model.SalesChannel
import com.braveboy.resto.data.model.SalesOrder
import com.braveboy.resto.data.model.TenantState
import com.braveboy.resto.data.repository.CartRepository
import com.braveboy.resto.data.repository.CustomerRepository
import com.braveboy.resto.data.repository.ProductRepository
import com.braveboy.resto.data.repository.SalesOrderRepository
import com.braveboy.resto.data.repository.TenantRepository
import com.braveboy.resto.data.repository.TreasuryRepository
import com.braveboy.resto.data.service.SaleLineRequest
import com.braveboy.resto.data.service.SalePreview
import com.braveboy.resto.data.service.SaleRequest
import com.braveboy.resto.data.service.SaleResult
import com.braveboy.resto.data.service.SaleService
import com.braveboy.resto.domain.money.MoneyAdapter
import com.braveboy.resto.domain.quantity.Quantity
import com.braveboy.resto.domain.treasury.PaymentSplitPlan
import com.braveboy.resto.domain.treasury.TreasuryMath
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
    private val tenantPreferences: com.braveboy.resto.data.local.datastore.TenantPreferences? = null,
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
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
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

    private val _checkoutErrorMessage = MutableStateFlow<String?>(null)
    val checkoutErrorMessage: StateFlow<String?> = _checkoutErrorMessage.asStateFlow()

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
                        runCatching {
                            treasuryRepository?.ensureDefaultCashBox(state.activeOrgId, state.activeStoreId)
                        }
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
            if (product != null) {
                val resolvedUnitName = item.unit.ifBlank { product.unit }
                val resolvedConv = product.conversionForUnit(resolvedUnitName)
                val resolvedPrice = if (item.price <= 0.0) {
                    if (item.variantId != null) {
                        val v = product.variants.find { it.id == item.variantId }
                        (v?.price ?: product.price) * resolvedConv
                    } else {
                        product.priceForUnit(resolvedUnitName)
                    }
                } else {
                    item.price
                }
                item.copy(
                    productName = product.name,
                    unit = resolvedUnitName,
                    conversionToBase = resolvedConv,
                    price = resolvedPrice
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

    private val _pendingScaleAdd = MutableStateFlow<Pair<Product, ProductVariant?>?>(null)
    val pendingScaleAdd: StateFlow<Pair<Product, ProductVariant?>?> = _pendingScaleAdd.asStateFlow()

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
        val state = tenantState.value
        val availableBaseStock = product.getStockForWarehouse(state.activeWarehouseId)
        if (Quantity.toMicros(availableBaseStock) <= 0L) {
            _snackbarMessage.value = "موجودی کالای '${product.name}' صفر است و امکان افزودن به سبد وجود ندارد"
            return
        }
        if (product.variants.isNotEmpty()) {
            _selectedVariantProduct.value = product
        } else if (product.isScaleable() || product.price <= 0.0) {
            _pendingScaleAdd.value = product to null
        } else {
            addToCart(product)
        }
    }

    fun dismissVariantDialog() {
        _selectedVariantProduct.value = null
    }

    fun onVariantSelected(product: Product, variant: ProductVariant) {
        _selectedVariantProduct.value = null
        if (product.isScaleable() || variant.price <= 0.0) {
            _pendingScaleAdd.value = product to variant
        } else {
            addToCart(product, variant)
        }
    }

    fun dismissScaleAdd() {
        _pendingScaleAdd.value = null
    }

    fun confirmScaleAdd(
        product: Product,
        variant: ProductVariant?,
        selectedUnit: ProductUnit,
        qty: Double,
        customUnitSalePrice: Double?
    ) {
        viewModelScope.launch {
            if (Quantity.toMicros(qty) <= 0L) {
                _snackbarMessage.value = "مقدار باید بیشتر از صفر باشد"
                return@launch
            }
            var targetProduct = product
            val factor = selectedUnit.conversionToBase.takeIf { it > 0.0 } ?: 1.0
            val defaultUnitPrice = if (variant != null) {
                variant.price * factor
            } else {
                product.priceForUnit(selectedUnit.unitName)
            }
            val effectiveUnitPrice = customUnitSalePrice?.takeIf { it > 0.0 } ?: defaultUnitPrice

            // اگر کالای بدون قیمت بوده و کاربر قیمت را تعیین کرد، روی خود کالا هم ذخیره شود تا دیگر ۰ نماند.
            if (variant == null && targetProduct.price <= 0.0 && effectiveUnitPrice > 0.0) {
                val baseUnitPrice = kotlin.math.round(effectiveUnitPrice / factor).coerceAtLeast(1.0)
                val updatedTradeUnits = if (selectedUnit.unitName.equals(targetProduct.unit, ignoreCase = true)) {
                    targetProduct.tradeUnits
                } else {
                    targetProduct.tradeUnits.map { tu ->
                        if (tu.unitName.equals(selectedUnit.unitName, ignoreCase = true)) {
                            tu.copy(salePrice = effectiveUnitPrice)
                        } else {
                            tu
                        }
                    }
                }
                targetProduct = targetProduct.copy(
                    price = baseUnitPrice,
                    tradeUnits = updatedTradeUnits
                )
                productRepository.updateProduct(targetProduct)
            }

            _pendingScaleAdd.value = null
            addToCart(
                product = targetProduct,
                variant = variant,
                unit = selectedUnit.unitName,
                qty = qty,
                unitPriceOverride = effectiveUnitPrice.takeIf { it > 0.0 }
            )
        }
    }

    fun addToCart(
        product: Product,
        variant: ProductVariant? = null,
        unit: String? = null,
        qty: Double = 1.0,
        unitPriceOverride: Double? = null
    ) {
        viewModelScope.launch {
            val state = tenantState.value
            val activeWhId = state.activeWarehouseId
            val availableBaseStock = product.getStockForWarehouse(activeWhId)
            val resolvedUnit = product.resolveTradeUnit(unit)

            // جمع مصرف کل این کالا در سبد (در تمام واحدها) بر حسب واحد پایه
            val currentBaseInCart = cartItems.value
                .filter { it.productId == product.id && it.variantId == variant?.id }
                .sumOf { it.baseQuantity }
            val addBase = Quantity.multiply(qty, resolvedUnit.conversionToBase)
            val requestedBaseTotal = Quantity.add(currentBaseInCart, addBase)

            if (Quantity.toMicros(availableBaseStock) <= 0L) {
                _snackbarMessage.value = "موجودی کالای '${product.name}' صفر است و امکان افزودن به سبد وجود ندارد"
                return@launch
            }

            if (Quantity.toMicros(requestedBaseTotal) > Quantity.toMicros(availableBaseStock)) {
                val remainingBase = Quantity.subtract(availableBaseStock, currentBaseInCart)
                val canAddInUnit = Quantity.divide(remainingBase, resolvedUnit.conversionToBase)
                if (Quantity.toMicros(canAddInUnit) > 0L) {
                    cartRepository.addToCart(
                        orgId = state.activeOrgId,
                        storeId = state.activeStoreId,
                        product = product,
                        variant = variant,
                        unit = resolvedUnit.unitName,
                        quantity = canAddInUnit,
                        taxRate = _defaultTaxRate.value,
                        unitPriceOverride = unitPriceOverride
                    )
                    val availInUnit = Quantity.divide(availableBaseStock, resolvedUnit.conversionToBase)
                    _snackbarMessage.value = "موجودی کافی نیست؛ فقط ${PersianFormatter.formatQuantity(canAddInUnit)} ${resolvedUnit.unitName} دیگر اضافه شد (کل موجودی: ${PersianFormatter.formatQuantity(availInUnit)} ${resolvedUnit.unitName})"
                } else {
                    _snackbarMessage.value = "امکان افزودن بیش از کل موجودی انبار (${PersianFormatter.formatQuantity(availableBaseStock)} ${product.unit}) وجود ندارد"
                }
                return@launch
            }

            cartRepository.addToCart(
                orgId = state.activeOrgId,
                storeId = state.activeStoreId,
                product = product,
                variant = variant,
                unit = resolvedUnit.unitName,
                quantity = qty,
                taxRate = _defaultTaxRate.value,
                unitPriceOverride = unitPriceOverride
            )
            _snackbarMessage.value = "کالای '${product.name}' به سبد افزوده شد"
        }
    }

    fun updateCartQuantity(cartItem: CartItem, delta: Double) {
        setCartQuantity(cartItem, Quantity.add(cartItem.quantity, delta))
    }

    fun setCartQuantity(cartItem: CartItem, newQty: Double) {
        viewModelScope.launch {
            val state = tenantState.value
            val clampedQty = if (Quantity.toMicros(newQty) <= 0L) 0.0 else newQty
            if (clampedQty > 0.0) {
                val product = products.value.find { it.id == cartItem.productId }
                    ?: productRepository.getProductById(cartItem.productId).firstOrNull()
                if (product != null) {
                    val availableBaseStock = product.getStockForWarehouse(state.activeWarehouseId)
                    val otherBaseInCart = cartItems.value
                        .filter { it.productId == cartItem.productId && it.variantId == cartItem.variantId && it.id != cartItem.id }
                        .sumOf { it.baseQuantity }
                    val newBaseTotal = Quantity.add(otherBaseInCart, Quantity.multiply(clampedQty, cartItem.conversionToBase))
                    if (Quantity.toMicros(newBaseTotal) > Quantity.toMicros(availableBaseStock)) {
                        val maxBaseForLine = Quantity.subtract(availableBaseStock, otherBaseInCart).coerceAtLeast(0.0)
                        val maxInUnit = Quantity.divide(maxBaseForLine, cartItem.conversionToBase)
                        val unitLabel = cartItem.unit.ifBlank { product.unit }
                        _snackbarMessage.value = "حداکثر مقدار قابل‌فروش برای این ردیف ${PersianFormatter.formatQuantity(maxInUnit)} $unitLabel است"
                        return@launch
                    }
                }
            }
            cartRepository.updateQuantity(cartItem.id, clampedQty)
        }
    }

    fun changeCartItemUnit(cartItem: CartItem, newUnit: ProductUnit) {
        viewModelScope.launch {
            val state = tenantState.value
            val product = products.value.find { it.id == cartItem.productId }
                ?: productRepository.getProductById(cartItem.productId).firstOrNull()
                ?: return@launch

            val availableBaseStock = product.getStockForWarehouse(state.activeWarehouseId)
            val otherBaseInCart = cartItems.value
                .filter { it.productId == cartItem.productId && it.variantId == cartItem.variantId && it.id != cartItem.id }
                .sumOf { it.baseQuantity }
            val newLineBase = Quantity.multiply(cartItem.quantity, newUnit.conversionToBase)
            val totalNeededBase = Quantity.add(otherBaseInCart, newLineBase)

            if (Quantity.toMicros(totalNeededBase) > Quantity.toMicros(availableBaseStock)) {
                val maxBase = Quantity.subtract(availableBaseStock, otherBaseInCart).coerceAtLeast(0.0)
                val maxInNewUnit = Quantity.divide(maxBase, newUnit.conversionToBase)
                if (Quantity.toMicros(maxInNewUnit) <= 0L) {
                    _snackbarMessage.value = "موجودی برای واحد «${newUnit.unitName}» کافی نیست"
                    return@launch
                }
                // اگر موجودی برای مقدار فعلی در واحد جدید کم بود، به حداکثر مجاز تعدیل کن
                cartRepository.changeUnit(cartItem.id, product, newUnit, _defaultTaxRate.value)
                val newId = com.braveboy.resto.data.repository.CartRepositoryImpl.buildCartItemId(
                    product.id, cartItem.variantId, newUnit.unitName
                )
                cartRepository.updateQuantity(newId, maxInNewUnit)
                _snackbarMessage.value = "واحد به «${newUnit.unitName}» تغییر کرد و مقدار با سقف موجودی (${PersianFormatter.formatQuantity(maxInNewUnit)}) تنظیم شد"
            } else {
                cartRepository.changeUnit(cartItem.id, product, newUnit, _defaultTaxRate.value)
            }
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
        _checkoutErrorMessage.value = null
    }

    fun openCheckoutModal() {
        if (cartItems.value.isNotEmpty()) {
            _checkoutErrorMessage.value = null
            _isCheckoutModalOpen.value = true
        } else {
            _snackbarMessage.value = "سبد خرید خالی است"
        }
    }

    fun closeCheckoutModal() {
        _checkoutErrorMessage.value = null
        _isCheckoutModalOpen.value = false
    }

    fun clearCheckoutError() {
        _checkoutErrorMessage.value = null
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
        processCheckoutWithPlan(
            plan = PaymentSplitPlan(),
            paymentMethod = paymentMethod,
            notes = notes,
            channel = channel,
            expectedDeliveryDate = null
        )
    }

    fun processCheckoutWithPlan(
        plan: PaymentSplitPlan,
        paymentMethod: PaymentMethod,
        notes: String,
        channel: SalesChannel = _selectedChannel.value,
        expectedDeliveryDate: Long? = null
    ) {
        viewModelScope.launch {
            _isCheckingOut.value = true
            _checkoutErrorMessage.value = null
            try {
                val state = tenantState.value
                val items = cartItems.value
                if (items.isEmpty()) {
                    val msg = "سبد خرید خالی است"
                    _checkoutErrorMessage.value = msg
                    _snackbarMessage.value = msg
                    return@launch
                }

                val totalToman = salePreview.value?.totals?.total ?: MoneyAdapter.toLong(items.sumOf { it.total })
                if (!plan.isEmpty) {
                    val err = TreasuryMath.validatePaymentSplit(
                        totalAmount = totalToman,
                        plan = plan,
                        isPayableCheque = false,
                        requireExactMatch = true
                    )
                    if (err != null) {
                        _checkoutErrorMessage.value = err
                        _snackbarMessage.value = err
                        return@launch
                    }
                }

                val effectiveCustomer = selectedCustomer.value ?: run {
                    val customName = customGuestName.value.trim()
                    if (customName.isNotBlank()) {
                        allCustomers.value.firstOrNull { it.name.trim().equals(customName, ignoreCase = true) }
                            ?: Customer(orgId = state.activeOrgId, name = customName)
                    } else {
                        Customer(orgId = state.activeOrgId, name = channel.defaultCustomerNameFa)
                    }
                }

                val needsNamedCustomer = plan.cheques.isNotEmpty() || plan.creditInstallments.isNotEmpty()
                if (needsNamedCustomer && (effectiveCustomer.name.isBlank() || effectiveCustomer.name == channel.defaultCustomerNameFa)) {
                    val msg = "برای فروش نسیه یا چکی، نام مشتری را وارد یا انتخاب کنید"
                    _checkoutErrorMessage.value = msg
                    _snackbarMessage.value = msg
                    return@launch
                }

                val resolvedMethod = when {
                    plan.cheques.isNotEmpty() && plan.immediatePayments.isEmpty() && plan.creditInstallments.isEmpty() -> PaymentMethod.CHEQUE
                    plan.creditInstallments.isNotEmpty() && plan.immediatePayments.isEmpty() && plan.cheques.isEmpty() -> PaymentMethod.STORE_CREDIT
                    (if (plan.immediatePayments.isNotEmpty()) 1 else 0) +
                        (if (plan.cheques.isNotEmpty()) 1 else 0) +
                        (if (plan.creditInstallments.isNotEmpty()) 1 else 0) > 1 -> PaymentMethod.MIXED
                    else -> paymentMethod
                }

                val immediatePaid = if (plan.isEmpty) 0L else plan.immediateTotal
                val payStatus = when {
                    plan.isEmpty -> PaymentStatus.PENDING
                    immediatePaid >= totalToman -> PaymentStatus.PAID
                    immediatePaid > 0L -> PaymentStatus.PARTIAL
                    else -> PaymentStatus.PENDING
                }
                val firstDue = plan.creditInstallments.minOfOrNull { it.dueDate }
                    ?: plan.cheques.minOfOrNull { it.dueDate }
                val fulfillment = if (channel == SalesChannel.WALK_IN && expectedDeliveryDate == null) {
                    FulfillmentStatus.COMPLETED
                } else {
                    FulfillmentStatus.PENDING
                }

                // ۱) لایه‌ها مصرف و فاکتور با بهای قفل‌شده ثبت می‌شود (اتمیک).
                val req = buildSaleRequest(items, effectiveCustomer.name, notes).copy(
                    paidAmountOverride = if (plan.isEmpty) totalToman else immediatePaid
                )
                when (val result = saleService.sale(req)) {
                    is SaleResult.Rejected -> {
                        _checkoutErrorMessage.value = result.message
                        _snackbarMessage.value = result.message
                        return@launch
                    }
                    is SaleResult.Failed -> {
                        _checkoutErrorMessage.value = result.message
                        _snackbarMessage.value = result.message
                        return@launch
                    }
                    is SaleResult.Success -> {
                        _lastSale.value = result
                        _salePreview.value = result.preview

                        // ۲) سفارش برای فهرست فروش و همگام‌سازی؛ موجودی دیگر اینجا کسر نمی‌شود.
                        val order = salesOrderRepository.processCheckoutWithSchedule(
                            orgId = state.activeOrgId,
                            storeId = state.activeStoreId,
                            warehouseId = state.activeWarehouseId,
                            customer = effectiveCustomer,
                            cartItems = items,
                            paymentMethod = resolvedMethod,
                            paymentStatus = payStatus,
                            fulfillmentStatus = fulfillment,
                            notes = notes,
                            source = channel.code,
                            applyStockChanges = false,
                            customOrderNumber = _customInvoiceNumber.value.ifBlank { null },
                            paidAmount = immediatePaid.toDouble(),
                            expectedDeliveryDate = expectedDeliveryDate,
                            deliveredAt = if (fulfillment == FulfillmentStatus.COMPLETED) System.currentTimeMillis() else null,
                            paymentDueDate = firstDue
                        )

                        if (!plan.isEmpty && treasuryRepository != null) {
                            treasuryRepository.recordSaleSettlement(
                                orgId = state.activeOrgId,
                                storeId = state.activeStoreId,
                                orderId = order.id,
                                orderNumber = order.orderNumber,
                                customerId = effectiveCustomer.id,
                                customerName = effectiveCustomer.name,
                                totalAmount = totalToman,
                                plan = plan,
                                occurredAt = System.currentTimeMillis()
                            )
                        }

                        _lastCompletedOrder.value = order
                        _checkoutErrorMessage.value = null
                        _isCheckoutModalOpen.value = false
                        _selectedCustomer.value = null
                        _customGuestName.value = ""
                        _customInvoiceNumber.value = ""
                        _selectedChannel.value = SalesChannel.WALK_IN
                        _snackbarMessage.value = "فاکتور ${order.orderNumber} صادر شد"
                    }
                }
            } catch (e: Exception) {
                val msg = "خطا در تسویه حساب: ${e.localizedMessage ?: e.message ?: "خطای نامشخص"}"
                _checkoutErrorMessage.value = msg
                _snackbarMessage.value = msg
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
                    unit = item.unit,
                    conversionToBase = item.conversionToBase,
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
        private val tenantPreferences: com.braveboy.resto.data.local.datastore.TenantPreferences? = null,
        private val treasuryRepository: TreasuryRepository? = null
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
                tenantPreferences,
                treasuryRepository
            ) as T
        }
    }
}
