package com.braveboy.resto.ui.pos

import androidx.camera.core.ExperimentalGetImage
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.braveboy.resto.R
import com.braveboy.resto.data.model.CartItem
import com.braveboy.resto.data.model.Customer
import com.braveboy.resto.data.model.FinancialAccountWithBalance
import com.braveboy.resto.data.model.PaymentMethod
import com.braveboy.resto.data.model.Product
import com.braveboy.resto.data.model.ProductUnit
import com.braveboy.resto.data.model.ProductVariant
import com.braveboy.resto.data.model.SalesChannel
import com.braveboy.resto.data.model.SalesOrder
import com.braveboy.resto.data.model.TenantState
import com.braveboy.resto.data.service.SalePreview
import com.braveboy.resto.data.service.SaleResult
import com.braveboy.resto.domain.quantity.Quantity
import com.braveboy.resto.domain.treasury.PaymentSplitPlan
import com.braveboy.resto.domain.unit.UnitCatalog
import com.braveboy.resto.domain.validation.PhoneValidator
import com.braveboy.resto.ui.components.RestoChip
import com.braveboy.resto.ui.components.RestoDialog
import com.braveboy.resto.ui.components.RestoEmptyState
import com.braveboy.resto.ui.components.RestoLoadingState
import com.braveboy.resto.ui.components.RestoSearchField
import com.braveboy.resto.ui.components.RestoTextField
import com.braveboy.resto.ui.components.RestoTopBar
import com.braveboy.resto.ui.theme.RestoSpacing
import com.braveboy.resto.ui.theme.RestoTheme
import com.braveboy.resto.util.PersianFormatter
import kotlinx.coroutines.launch

@androidx.annotation.OptIn(ExperimentalGetImage::class)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosScreen(
    viewModel: PosViewModel,
    modifier: Modifier = Modifier,
    currencyUnit: String = "تومان",
    onBackClick: () -> Unit = {},
    onNavigateToTenantSwitch: () -> Unit = {}
) {
    val tenantState by viewModel.tenantState.collectAsState()
    val products by viewModel.products.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val cartItems by viewModel.cartItems.collectAsState()
    val selectedCustomer by viewModel.selectedCustomer.collectAsState()
    val selectedChannel by viewModel.selectedChannel.collectAsState()
    val customGuestName by viewModel.customGuestName.collectAsState()
    val customInvoiceNumber by viewModel.customInvoiceNumber.collectAsState()
    val isCheckoutModalOpen by viewModel.isCheckoutModalOpen.collectAsState()
    val isCheckingOut by viewModel.isCheckingOut.collectAsState()
    val lastCompletedOrder by viewModel.lastCompletedOrder.collectAsState()
    val selectedVariantProduct by viewModel.selectedVariantProduct.collectAsState()
    val pendingScaleAdd by viewModel.pendingScaleAdd.collectAsState()
    val isBarcodeScannerOpen by viewModel.isBarcodeScannerOpen.collectAsState()
    val customers by viewModel.customers.collectAsState()
    val allCustomers by viewModel.allCustomers.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val snackbarMessage by viewModel.snackbarMessage.collectAsState()
    val salePreview by viewModel.salePreview.collectAsState()
    val checkoutBlockedReason by viewModel.checkoutBlockedReason.collectAsState()
    val checkoutErrorMessage by viewModel.checkoutErrorMessage.collectAsState()
    val lastSale by viewModel.lastSale.collectAsState()
    val customerSearchQuery by viewModel.customerSearchQuery.collectAsState()
    val accounts by viewModel.accounts.collectAsState()

    val coroutineScope = rememberCoroutineScope()

    PosScreenContent(
        tenantState = tenantState,
        products = products,
        categories = categories,
        selectedCategory = selectedCategory,
        searchQuery = searchQuery,
        cartItems = cartItems,
        selectedCustomer = selectedCustomer,
        selectedChannel = selectedChannel,
        customGuestName = customGuestName,
        customInvoiceNumber = customInvoiceNumber,
        isCheckoutModalOpen = isCheckoutModalOpen,
        isCheckingOut = isCheckingOut,
        lastCompletedOrder = lastCompletedOrder,
        selectedVariantProduct = selectedVariantProduct,
        pendingScaleAdd = pendingScaleAdd,
        isBarcodeScannerOpen = isBarcodeScannerOpen,
        customers = customers,
        allCustomers = allCustomers,
        isLoading = isLoading,
        snackbarMessage = snackbarMessage,
        salePreview = salePreview,
        checkoutBlockedReason = checkoutBlockedReason,
        checkoutErrorMessage = checkoutErrorMessage,
        lastSale = lastSale,
        customerSearchQuery = customerSearchQuery,
        accounts = accounts,
        onClearCheckoutError = { viewModel.clearCheckoutError() },
        modifier = modifier,
        currencyUnit = currencyUnit,
        onBackClick = onBackClick,
        onNavigateToTenantSwitch = onNavigateToTenantSwitch,
        onOpenBarcodeScanner = { viewModel.openBarcodeScanner() },
        onCloseBarcodeScanner = { viewModel.closeBarcodeScanner() },
        onBarcodeScanned = { barcode ->
            viewModel.onBarcodeScanned(barcode)
            viewModel.closeBarcodeScanner()
        },
        onSearchQueryChange = { viewModel.setSearchQuery(it) },
        onCategorySelect = { viewModel.selectCategory(it) },
        onProductClick = { viewModel.onProductClicked(it) },
        onSelectChannel = { viewModel.selectSalesChannel(it) },
        onUpdateCartQuantity = { item, delta -> viewModel.updateCartQuantity(item, delta) },
        onSetCartQuantity = { item, qty -> viewModel.setCartQuantity(item, qty) },
        onChangeCartItemUnit = { item, unit -> viewModel.changeCartItemUnit(item, unit) },
        onRemoveFromCart = { viewModel.removeFromCart(it) },
        onEditCartItemPricing = { item, newPrice, discountPercent, taxRate ->
            viewModel.updateCartItemPricing(item, newPrice, discountPercent, taxRate)
        },
        onSelectCustomer = { viewModel.selectCustomer(it) },
        onSetCustomGuestName = { viewModel.setCustomGuestName(it) },
        onSetCustomInvoiceNumber = { viewModel.setCustomInvoiceNumber(it) },
        onOpenCheckoutModal = { viewModel.openCheckoutModal() },
        onCloseCheckoutModal = { viewModel.closeCheckoutModal() },
        onProcessCheckout = { method, notes, channel ->
            viewModel.processCheckout(method, notes, channel)
        },
        onProcessCheckoutWithPlan = { plan, method, notes, channel, deliveryDate ->
            viewModel.processCheckoutWithPlan(plan, method, notes, channel, deliveryDate)
        },
        onCreateQuickCustomer = { name, phone, address, onComplete ->
            viewModel.createQuickCustomer(name, phone, address, onComplete)
        },
        onClearSnackbarMessage = { viewModel.clearSnackbarMessage() },
        onCustomerSearchQueryChange = { viewModel.setCustomerSearchQuery(it) },
        onVariantSelected = { product, variant -> viewModel.onVariantSelected(product, variant) },
        onDismissVariantDialog = { viewModel.dismissVariantDialog() },
        onDismissScaleAdd = { viewModel.dismissScaleAdd() },
        onConfirmScaleAdd = { product, variant, unit, qty, customPrice ->
            viewModel.confirmScaleAdd(product, variant, unit, qty, customPrice)
        },
        onDismissReceipt = {
            viewModel.dismissReceipt()
            coroutineScope.launch {
                viewModel.setCustomInvoiceNumber(viewModel.getSuggestedInvoiceNumber())
            }
        },
        onSuggestedInvoiceNumberNeeded = {
            coroutineScope.launch {
                viewModel.setCustomInvoiceNumber(viewModel.getSuggestedInvoiceNumber())
            }
        }
    )
}

@androidx.annotation.OptIn(ExperimentalGetImage::class)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosScreenContent(
    tenantState: TenantState,
    products: List<Product>,
    categories: List<String>,
    selectedCategory: String?,
    searchQuery: String,
    cartItems: List<CartItem>,
    selectedCustomer: Customer?,
    selectedChannel: SalesChannel,
    customGuestName: String,
    customInvoiceNumber: String,
    isCheckoutModalOpen: Boolean,
    isCheckingOut: Boolean,
    lastCompletedOrder: SalesOrder?,
    selectedVariantProduct: Product?,
    pendingScaleAdd: Pair<Product, ProductVariant?>? = null,
    isBarcodeScannerOpen: Boolean,
    customers: List<Customer>,
    allCustomers: List<Customer>,
    isLoading: Boolean,
    snackbarMessage: String?,
    salePreview: SalePreview?,
    checkoutBlockedReason: String? = null,
    checkoutErrorMessage: String? = null,
    lastSale: SaleResult.Success?,
    customerSearchQuery: String,
    accounts: List<FinancialAccountWithBalance> = emptyList(),
    onClearCheckoutError: () -> Unit = {},
    modifier: Modifier = Modifier,
    currencyUnit: String = stringResource(R.string.currency_unit),
    onBackClick: () -> Unit = {},
    onNavigateToTenantSwitch: () -> Unit = {},
    onOpenBarcodeScanner: () -> Unit = {},
    onCloseBarcodeScanner: () -> Unit = {},
    onBarcodeScanned: (String) -> Unit = {},
    onSearchQueryChange: (String) -> Unit = {},
    onCategorySelect: (String?) -> Unit = {},
    onProductClick: (Product) -> Unit = {},
    onSelectChannel: (SalesChannel) -> Unit = {},
    onUpdateCartQuantity: (CartItem, Double) -> Unit = { _, _ -> },
    onSetCartQuantity: (CartItem, Double) -> Unit = { _, _ -> },
    onChangeCartItemUnit: (CartItem, ProductUnit) -> Unit = { _, _ -> },
    onRemoveFromCart: (String) -> Unit = {},
    onEditCartItemPricing: (CartItem, Double, Double, Double) -> Unit = { _, _, _, _ -> },
    onSelectCustomer: (Customer?) -> Unit = {},
    onSetCustomGuestName: (String) -> Unit = {},
    onSetCustomInvoiceNumber: (String) -> Unit = {},
    onOpenCheckoutModal: () -> Unit = {},
    onCloseCheckoutModal: () -> Unit = {},
    onProcessCheckout: (PaymentMethod, String, SalesChannel) -> Unit = { _, _, _ -> },
    onProcessCheckoutWithPlan: ((PaymentSplitPlan, PaymentMethod, String, SalesChannel, Long?) -> Unit)? = null,
    onCreateQuickCustomer: (name: String, phone: String, address: String, onComplete: (Customer) -> Unit) -> Unit = { _, _, _, _ -> },
    onClearSnackbarMessage: () -> Unit = {},
    onCustomerSearchQueryChange: (String) -> Unit = {},
    onVariantSelected: (Product, ProductVariant) -> Unit = { _, _ -> },
    onDismissVariantDialog: () -> Unit = {},
    onDismissScaleAdd: () -> Unit = {},
    onConfirmScaleAdd: (Product, ProductVariant?, ProductUnit, Double, Double?) -> Unit = { _, _, _, _, _ -> },
    onDismissReceipt: () -> Unit = {},
    onSuggestedInvoiceNumberNeeded: () -> Unit = {}
) {
    var isMobileCartSheetOpen by remember { mutableStateOf(false) }
    var customerPhone by remember { mutableStateOf("") }
    var customerName by remember { mutableStateOf("") }

    val matchedCustomer = remember(selectedCustomer, customerPhone, allCustomers) {
        val phoneClean = PhoneValidator.normalize(customerPhone)
        when {
            selectedCustomer != null && (
                    (phoneClean.isBlank() && selectedCustomer.phone.isBlank()) ||
                            (phoneClean.isNotBlank() && PhoneValidator.normalize(selectedCustomer.phone) == phoneClean)
                    ) -> selectedCustomer

            phoneClean.length >= 4 -> allCustomers.find { PhoneValidator.normalize(it.phone) == phoneClean }
            else -> null
        }
    }

    var isCustomerPickerOpen by remember { mutableStateOf(false) }

    fun handleCustomerPhoneChange(newPhone: String) {
        customerPhone = newPhone
        val cleanNew = PhoneValidator.normalize(newPhone)
        val currentSelected = selectedCustomer
        if (currentSelected != null && PhoneValidator.normalize(currentSelected.phone) != cleanNew) {
            onSelectCustomer(null)
        }
        if (cleanNew.length >= 4) {
            val match = allCustomers.find { PhoneValidator.normalize(it.phone) == cleanNew }
            if (match != null) {
                onSelectCustomer(match)
                customerName = match.name
            }
        }
    }

    fun handleClearCustomer() {
        customerPhone = ""
        customerName = ""
        onSelectCustomer(null)
        onSetCustomGuestName("")
    }

    fun handleCheckoutClick() {
        val phoneClean = PhoneValidator.normalize(customerPhone)
        val nameClean = customerName.trim()
        if (matchedCustomer != null) {
            onSelectCustomer(matchedCustomer)
            onOpenCheckoutModal()
        } else if (phoneClean.isNotBlank()) {
            val finalName = nameClean.ifBlank { "مشتری $phoneClean" }
            onCreateQuickCustomer(finalName, phoneClean, "") {
                onOpenCheckoutModal()
            }
        } else if (nameClean.isNotBlank()) {
            onSetCustomGuestName(nameClean)
            onOpenCheckoutModal()
        } else {
            onOpenCheckoutModal()
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(selectedCustomer) {
        if (selectedCustomer != null) {
            customerPhone = selectedCustomer.phone
            customerName = selectedCustomer.name
        }
    }

    LaunchedEffect(tenantState.activeOrgId, cartItems.isNotEmpty()) {
        if (customInvoiceNumber.isBlank() && cartItems.isNotEmpty()) {
            onSuggestedInvoiceNumberNeeded()
        }
    }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            onClearSnackbarMessage()
        }
    }

    val totalCartCount = cartItems.size
    val productsById = remember(products) { products.associateBy { it.id } }

    BoxWithConstraints {
        val isExpandedWidth = maxWidth >= 720.dp

        Scaffold(
            modifier = modifier
                .fillMaxSize()
                .imePadding(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { com.braveboy.resto.ui.components.RestoSnackbarHost(snackbarHostState) },
            topBar = {
                RestoTopBar(
                    title = stringResource(R.string.pos_catalog_title),
                    onNavigationClick = onBackClick,
                    actions = {
                        IconButton(onClick = onOpenBarcodeScanner) {
                            Icon(
                                imageVector = Icons.Rounded.QrCodeScanner,
                                contentDescription = stringResource(R.string.barcode_scanner_title),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = onNavigateToTenantSwitch) {
                            Icon(
                                imageVector = Icons.Rounded.Storefront,
                                contentDescription = stringResource(R.string.switch_tenant),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )
            },
            floatingActionButton = {
                if (!isExpandedWidth) {
                    BadgedBox(
                        badge = {
                            if (totalCartCount > 0) {
                                Badge {
                                    Text(PersianFormatter.toPersianDigits(totalCartCount))
                                }
                            }
                        }
                    ) {
                        FloatingActionButton(
                            onClick = { isMobileCartSheetOpen = true },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ShoppingCart,
                                contentDescription = stringResource(R.string.cart_title)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .padding(top = innerPadding.calculateTopPadding())
                    .fillMaxSize()
            ) {
                // LEFT SIDE: Product Catalog Grid
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = RestoSpacing.md)
                ) {
                    Spacer(modifier = Modifier.height(RestoSpacing.xs))

                    RestoSearchField(
                        query = searchQuery,
                        onQueryChange = onSearchQueryChange,
                        placeholder = stringResource(R.string.search_product_hint)
                    )

                    Spacer(modifier = Modifier.height(RestoSpacing.xs))

                    // Categories LazyRow
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(RestoSpacing.xs),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item {
                            RestoChip(
                                text = stringResource(R.string.all_categories_chip),
                                selected = selectedCategory == null,
                                onClick = { onCategorySelect(null) }
                            )
                        }
                        items(categories) { cat ->
                            RestoChip(
                                text = cat,
                                selected = selectedCategory == cat,
                                onClick = { onCategorySelect(cat) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(RestoSpacing.sm))

                    if (isLoading && products.isEmpty()) {
                        RestoLoadingState(
                            modifier = Modifier.weight(1f),
                            message = stringResource(R.string.loading_pos_catalog)
                        )
                    } else if (products.isEmpty()) {
                        RestoEmptyState(
                            title = stringResource(R.string.no_products_title),
                            description = stringResource(R.string.no_products_desc),
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        val cartQuantityMap = remember(cartItems) {
                            cartItems.groupBy { it.productId }
                                .mapValues { entry -> entry.value.sumOf { it.baseQuantity } }
                        }

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(if (isExpandedWidth) 3 else 2),
                            horizontalArrangement = Arrangement.spacedBy(RestoSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(RestoSpacing.sm),
                            contentPadding = PaddingValues(bottom = 100.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(products, key = { it.id }) { product ->
                                ProductCard(
                                    product = product,
                                    activeWarehouseId = tenantState.activeWarehouseId,
                                    cartQuantity = cartQuantityMap[product.id] ?: 0.0,
                                    onProductClick = onProductClick,
                                    currencyUnit = currencyUnit
                                )
                            }
                        }
                    }
                }

                // RIGHT SIDE: Desktop/Tablet Expanded Cart
                if (isExpandedWidth) {
                    Box(
                        modifier = Modifier
                            .width(360.dp)
                            .fillMaxHeight()
                            .border(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        CartPanel(
                            cartItems = cartItems,
                            productsById = productsById,
                            activeWarehouseId = tenantState.activeWarehouseId,
                            layerSplits = salePreview?.splits.orEmpty(),
                            selectedChannel = selectedChannel,
                            onSelectChannel = onSelectChannel,
                            customerPhone = customerPhone,
                            onCustomerPhoneChange = { handleCustomerPhoneChange(it) },
                            customerName = customerName,
                            onCustomerNameChange = { customerName = it },
                            matchedCustomer = matchedCustomer,
                            invoiceNumber = customInvoiceNumber,
                            onInvoiceNumberChange = onSetCustomInvoiceNumber,
                            onUpdateQuantity = onUpdateCartQuantity,
                            onSetQuantity = onSetCartQuantity,
                            onChangeUnit = onChangeCartItemUnit,
                            onRemoveItem = onRemoveFromCart,
                            onCheckoutClick = { handleCheckoutClick() },
                            onOpenCustomerPicker = { isCustomerPickerOpen = true },
                            onClearCustomer = { handleClearCustomer() },
                            onEditItemPricing = onEditCartItemPricing,
                            currencyUnit = currencyUnit
                        )
                    }
                }
            }
        }

        // Mobile Bottom Sheet Cart
        if (!isExpandedWidth && isMobileCartSheetOpen) {
            ModalBottomSheet(
                modifier = Modifier
                    .navigationBarsPadding()
                    .statusBarsPadding(),
                onDismissRequest = { isMobileCartSheetOpen = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ) {
                CartPanel(
                    cartItems = cartItems,
                    productsById = productsById,
                    activeWarehouseId = tenantState.activeWarehouseId,
                    layerSplits = salePreview?.splits.orEmpty(),
                    selectedChannel = selectedChannel,
                    onSelectChannel = onSelectChannel,
                    customerPhone = customerPhone,
                    onCustomerPhoneChange = { handleCustomerPhoneChange(it) },
                    customerName = customerName,
                    onCustomerNameChange = { customerName = it },
                    matchedCustomer = matchedCustomer,
                    invoiceNumber = customInvoiceNumber,
                    onInvoiceNumberChange = onSetCustomInvoiceNumber,
                    onUpdateQuantity = onUpdateCartQuantity,
                    onSetQuantity = onSetCartQuantity,
                    onChangeUnit = onChangeCartItemUnit,
                    onRemoveItem = onRemoveFromCart,
                    onCheckoutClick = {
                        isMobileCartSheetOpen = false
                        handleCheckoutClick()
                    },
                    onOpenCustomerPicker = { isCustomerPickerOpen = true },
                    onClearCustomer = { handleClearCustomer() },
                    onEditItemPricing = onEditCartItemPricing,
                    currencyUnit = currencyUnit
                )
            }
        }

        // Customer Picker Modal
        if (isCustomerPickerOpen) {
            ModalBottomSheet(
                modifier = Modifier
                    .navigationBarsPadding()
                    .statusBarsPadding(),
                onDismissRequest = {
                    onCustomerSearchQueryChange("")
                    isCustomerPickerOpen = false
                },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ) {
                CustomerPickerContent(
                    customers = customers,
                    selectedCustomer = selectedCustomer,
                    selectedChannel = selectedChannel,
                    customGuestName = customGuestName,
                    searchQuery = customerSearchQuery,
                    onSearchQueryChange = onCustomerSearchQueryChange,
                    onSelectChannel = onSelectChannel,
                    onCustomGuestNameChange = onSetCustomGuestName,
                    onSelectCustomer = { customer ->
                        onSelectCustomer(customer)
                        if (customer != null) {
                            customerPhone = customer.phone
                            customerName = customer.name
                        } else {
                            customerPhone = ""
                            customerName = ""
                        }
                        onCustomerSearchQueryChange("")
                        isCustomerPickerOpen = false
                    },
                    onCreateQuickCustomer = { name, phone, address ->
                        val cleanPhone = PhoneValidator.normalize(phone)
                        customerPhone = cleanPhone
                        customerName = name.trim().ifBlank { "(بی نام)" }
                        onCreateQuickCustomer(name, cleanPhone, address) { saved ->
                            customerPhone = saved.phone
                            customerName = saved.name
                            onCustomerSearchQueryChange("")
                            isCustomerPickerOpen = false
                        }
                    },
                    onDismiss = {
                        onCustomerSearchQueryChange("")
                        isCustomerPickerOpen = false
                    }
                )
            }
        }

        // Product Variants Dialog
        selectedVariantProduct?.let { product ->
            VariantSelectionDialog(
                product = product,
                onVariantSelected = { variant -> onVariantSelected(product, variant) },
                onDismiss = onDismissVariantDialog,
                currencyUnit = currencyUnit
            )
        }

        // Scale / Weight / Multi-Unit / Missing-Price Quick Add Dialog
        pendingScaleAdd?.let { (product, variant) ->
            val currentBaseInCart = cartItems
                .filter { it.productId == product.id && it.variantId == variant?.id }
                .sumOf { it.baseQuantity }
            val availableBaseStock = Quantity.subtract(
                product.getStockForWarehouse(tenantState.activeWarehouseId),
                currentBaseInCart
            ).coerceAtLeast(0.0)
            ScaleAddProductDialog(
                product = product,
                variant = variant,
                availableBaseStock = availableBaseStock,
                currencyUnit = currencyUnit,
                onDismiss = onDismissScaleAdd,
                onConfirm = { chosenUnit, qty, customUnitPrice ->
                    onConfirmScaleAdd(product, variant, chosenUnit, qty, customUnitPrice)
                }
            )
        }

        // Checkout Modal
        if (isCheckoutModalOpen) {
            CheckoutModal(
                cartItems = cartItems,
                selectedCustomer = selectedCustomer,
                selectedChannel = selectedChannel,
                customGuestName = customGuestName,
                invoiceNumber = customInvoiceNumber,
                isCheckingOut = isCheckingOut,
                onProcessCheckout = onProcessCheckout,
                onDismiss = onCloseCheckoutModal,
                currencyUnit = currencyUnit,
                preview = salePreview,
                accounts = accounts,
                customers = allCustomers,
                onSelectCustomer = onSelectCustomer,
                onCustomGuestNameChange = onSetCustomGuestName,
                checkoutError = checkoutErrorMessage,
                blockedReason = checkoutBlockedReason,
                onClearCheckoutError = onClearCheckoutError,
                onProcessCheckoutWithPlan = onProcessCheckoutWithPlan
            )
        }

        // Receipt Dialog
        lastCompletedOrder?.let { order ->
            ReceiptDialog(
                order = order,
                customerPhone = selectedCustomer?.phone ?: customerPhone,
                storeName = tenantState.storeName.ifBlank { tenantState.userName.ifBlank { "فروشگاه" } },
                onDismiss = {
                    customerPhone = ""
                    customerName = ""
                    onDismissReceipt()
                },
                currencyUnit = currencyUnit,
                invoiceNumber = order.orderNumber.toLongOrNull() ?: lastSale?.number,
                saleCogs = lastSale?.preview?.cogsTotal,
                saleProfit = lastSale?.preview?.profit,
                accounts = accounts
            )
        }

        // Barcode scanner (camera + manual fallback)
        if (isBarcodeScannerOpen) {
            BarcodeScannerDialog(
                onBarcodeScanned = onBarcodeScanned,
                onDismiss = onCloseBarcodeScanner
            )
        }
    }
}

/**
 * Simplified 2-Tab Customer & Sales Channel Picker Modal.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerPickerModal(
    customers: List<Customer>,
    selectedCustomer: Customer?,
    selectedChannel: SalesChannel,
    customGuestName: String,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSelectChannel: (SalesChannel) -> Unit,
    onCustomGuestNameChange: (String) -> Unit,
    onSelectCustomer: (Customer?) -> Unit,
    onCreateQuickCustomer: (name: String, phone: String, address: String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        modifier = Modifier
            .navigationBarsPadding()
            .statusBarsPadding(),
        onDismissRequest = onDismiss
    ) {
        CustomerPickerContent(
            customers = customers,
            selectedCustomer = selectedCustomer,
            selectedChannel = selectedChannel,
            customGuestName = customGuestName,
            searchQuery = searchQuery,
            onSearchQueryChange = onSearchQueryChange,
            onSelectChannel = onSelectChannel,
            onCustomGuestNameChange = onCustomGuestNameChange,
            onSelectCustomer = onSelectCustomer,
            onCreateQuickCustomer = onCreateQuickCustomer,
            onDismiss = onDismiss
        )
    }
}

@Composable
fun CustomerPickerContent(
    customers: List<Customer>,
    selectedCustomer: Customer?,
    selectedChannel: SalesChannel,
    customGuestName: String,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSelectChannel: (SalesChannel) -> Unit,
    onCustomGuestNameChange: (String) -> Unit,
    onSelectCustomer: (Customer?) -> Unit,
    onCreateQuickCustomer: (name: String, phone: String, address: String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var isQuickAddOpen by remember { mutableStateOf(false) }
    var newCustomerName by remember { mutableStateOf("") }
    var newCustomerPhone by remember { mutableStateOf("") }
    var newCustomerAddress by remember { mutableStateOf("") }
    var showQuickAddPhoneError by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.customer_and_channel_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.close)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        TabRow(selectedTabIndex = selectedTabIndex) {
            Tab(
                selected = selectedTabIndex == 0,
                onClick = { selectedTabIndex = 0 },
                text = {
                    Text(
                        text = stringResource(R.string.crm_customers_tab),
                        fontWeight = if (selectedTabIndex == 0) FontWeight.Bold else FontWeight.Normal
                    )
                }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            // TAB 1: Registered CRM Customers & Quick Add
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = {
                    Text(stringResource(R.string.search_customer_hint_simple))
                },
                leadingIcon = {
                    Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(imageVector = Icons.Rounded.Clear, contentDescription = null)
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Quick Add New Customer (Prominent at top of CRM tab)
            if (!isQuickAddOpen) {
                FilledTonalButton(
                    onClick = {
                        isQuickAddOpen = true
                        showQuickAddPhoneError = false
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(imageVector = Icons.Rounded.PersonAdd, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.add_new_customer_db),
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(16.dp)
                        )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.quick_new_customer),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            IconButton(
                                onClick = { isQuickAddOpen = false },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cancel),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = newCustomerName,
                            onValueChange = { newCustomerName = it },
                            label = { Text(stringResource(R.string.full_name_label)) },
                            placeholder = { Text("مثلاً: علی محمدی") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        val normalizedQuickPhone = PhoneValidator.normalize(newCustomerPhone)
                        val isQuickPhoneValid = PhoneValidator.isValid(normalizedQuickPhone)
                        OutlinedTextField(
                            value = newCustomerPhone,
                            onValueChange = {
                                newCustomerPhone = it
                                if (showQuickAddPhoneError && PhoneValidator.isValid(
                                        PhoneValidator.normalize(
                                            it
                                        )
                                    )
                                ) {
                                    showQuickAddPhoneError = false
                                }
                            },
                            label = { Text(stringResource(R.string.phone_number_label) + " *") },
                            placeholder = { Text("مثلاً: ۰۹۱۲۱۲۳۴۵۶۷") },
                            leadingIcon = {
                                Icon(imageVector = Icons.Rounded.Phone, contentDescription = null)
                            },
                            isError = showQuickAddPhoneError && !isQuickPhoneValid,
                            supportingText = if (showQuickAddPhoneError && !isQuickPhoneValid) {
                                { Text("شماره تماس معتبر وارد کنید؛ مثال: ۰۹۱۲۱۲۳۴۵۶۷") }
                            } else null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = newCustomerAddress,
                            onValueChange = { newCustomerAddress = it },
                            label = { Text(stringResource(R.string.address_label)) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 2
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { isQuickAddOpen = false },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(stringResource(R.string.cancel))
                            }

                            Button(
                                onClick = {
                                    val cleanPhone = PhoneValidator.normalize(newCustomerPhone)
                                    if (!PhoneValidator.isValid(cleanPhone)) {
                                        showQuickAddPhoneError = true
                                    } else {
                                        val finalName =
                                            newCustomerName.trim().ifBlank { "(بی نام)" }
                                        onCreateQuickCustomer(
                                            finalName,
                                            cleanPhone,
                                            newCustomerAddress.trim()
                                        )
                                        isQuickAddOpen = false
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(stringResource(R.string.save_info))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            // Walk-in / Guest Clear Option
            Card(
                onClick = {
                    onSelectCustomer(null)
                    onSelectChannel(SalesChannel.WALK_IN)
                },
                colors = CardDefaults.cardColors(
                    containerColor = if (selectedCustomer == null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                if (selectedCustomer == null) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceContainerHighest
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = if (selectedCustomer == null) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.walk_in_guest_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedCustomer == null) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.walk_in_guest_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (selectedCustomer == null) MaterialTheme.colorScheme.onPrimaryContainer.copy(
                                alpha = 0.8f
                            ) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (selectedCustomer == null) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (customers.isEmpty()) {
                Text(
                    text = stringResource(R.string.no_matching_customer_found),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    customers.forEach { customer ->
                        val isSelected = selectedCustomer?.id == customer.id
                        Card(
                            onClick = { onSelectCustomer(customer) },
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (isSelected) {
                                        Modifier.border(
                                            width = 1.5.dp,
                                            color = MaterialTheme.colorScheme.primary,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.primaryContainer
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = customer.name.firstOrNull()?.toString() ?: "؟",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = customer.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Phone,
                                                contentDescription = null,
                                                modifier = Modifier.size(13.dp),
                                                tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(
                                                    alpha = 0.8f
                                                ) else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = if (customer.phone.isNotBlank()) {
                                                    PersianFormatter.toPersianDigits(customer.phone)
                                                } else {
                                                    "بدون شماره تماس"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(
                                                    alpha = 0.85f
                                                ) else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        color = if (isSelected) MaterialTheme.colorScheme.primary.copy(
                                            alpha = 0.15f
                                        ) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "امتیاز: ${
                                                PersianFormatter.toPersianDigits(
                                                    customer.loyaltyPoints
                                                )
                                            }",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(
                                                horizontal = 8.dp,
                                                vertical = 4.dp
                                            )
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Customer Picker Content Preview")
@Composable
fun CustomerPickerContentPreview() {
    RestoTheme {
        CustomerPickerContent(
            customers = listOf(
                Customer(
                    id = "c1",
                    orgId = "org1",
                    name = "علی محمدی",
                    phone = "09123456789",
                    loyaltyPoints = 120
                )
            ),
            selectedCustomer = null,
            selectedChannel = SalesChannel.WALK_IN,
            customGuestName = "",
            searchQuery = "",
            onSearchQueryChange = {},
            onSelectChannel = {},
            onCustomGuestNameChange = {},
            onSelectCustomer = {},
            onCreateQuickCustomer = { _, _, _ -> },
            onDismiss = {}
        )
    }
}

@Composable
fun ScaleAddProductDialog(
    product: Product,
    variant: ProductVariant?,
    availableBaseStock: Double,
    currencyUnit: String,
    onDismiss: () -> Unit,
    onConfirm: (unit: ProductUnit, qty: Double, customUnitSalePrice: Double?) -> Unit
) {
    val availableUnits = remember(product.id, product.unit, product.tradeUnits) {
        val defined = product.effectiveTradeUnits()
        val normBase = UnitCatalog.normalizeName(product.unit)
        if (normBase == "گرم") {
            val extraWeightDefaults = listOf("مثقال", "سوت", "کیلوگرم").mapNotNull { candidate ->
                if (defined.any { UnitCatalog.normalizeName(it.unitName) == candidate }) null
                else UnitCatalog.conversionBetween(candidate, product.unit)?.let { ratio ->
                    ProductUnit(
                        unitName = candidate,
                        conversionToBase = ratio,
                        salePrice = null,
                        step = UnitCatalog.defaultStepFor(candidate)
                    )
                }
            }
            defined + extraWeightDefaults
        } else {
            defined
        }
    }

    var selectedUnit by remember(product.id, variant?.id) {
        val preferred = availableUnits.firstOrNull { u ->
            (u.salePrice ?: 0.0) > 0.0
        } ?: availableUnits.first()
        mutableStateOf(preferred)
    }

    val defaultUnitPrice = remember(product, variant, selectedUnit) {
        if (variant != null) {
            variant.price * selectedUnit.conversionToBase
        } else {
            product.priceForUnit(selectedUnit.unitName)
        }
    }

    var qtyText by remember(product.id, selectedUnit.unitName) { mutableStateOf("1") }
    var unitPriceText by remember(product.id, variant?.id, selectedUnit.unitName) {
        mutableStateOf(if (defaultUnitPrice > 0.0) defaultUnitPrice.toLong().toString() else "")
    }

    val qty = Quantity.parseDecimal(qtyText) ?: 0.0
    val unitPriceVal = PersianFormatter.parsePrice(unitPriceText)
    val factor = selectedUnit.conversionToBase.takeIf { it > 0.0 } ?: 1.0
    val baseQty = Quantity.multiply(qty, factor)
    val maxInUnit = Quantity.divide(availableBaseStock, factor).coerceAtLeast(0.0)
    val presets = remember(selectedUnit.unitName, maxInUnit) {
        UnitCatalog.quickPresetsFor(selectedUnit.unitName)
            .filter { Quantity.toMicros(it) <= Quantity.toMicros(maxInUnit) }
            .ifEmpty { listOf(minOf(1.0, maxInUnit)).filter { Quantity.toMicros(it) > 0L } }
    }
    val lineTotal = qty * unitPriceVal
    val baseCostPrice = variant?.costPrice ?: product.costPrice
    val estCogs = baseQty * baseCostPrice
    val estProfit = lineTotal - estCogs

    val isQtyValid = Quantity.toMicros(qty) > 0L && Quantity.toMicros(baseQty) <= Quantity.toMicros(
        availableBaseStock
    )
    val isPriceValid = unitPriceVal > 0.0

    RestoDialog(
        title = if (variant != null) "${product.name} (${variant.name})" else product.name,
        confirmText = "افزودن به سبد",
        confirmEnabled = isQtyValid && isPriceValid,
        onConfirm = {
            onConfirm(selectedUnit, qty, unitPriceVal.takeIf { it > 0.0 })
        },
        onDismissRequest = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(RestoSpacing.sm)) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "موجودی قابل فروش:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (factor != 1.0) {
                            "${PersianFormatter.formatQuantity(maxInUnit)} ${selectedUnit.unitName} (${
                                PersianFormatter.formatQuantity(
                                    availableBaseStock
                                )
                            } ${product.unit})"
                        } else {
                            "${PersianFormatter.formatQuantity(availableBaseStock)} ${product.unit}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (availableUnits.size > 1) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "انتخاب واحد فروش:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(availableUnits) { u ->
                            RestoChip(
                                text = u.unitName,
                                selected = u.unitName.equals(
                                    selectedUnit.unitName,
                                    ignoreCase = true
                                ),
                                onClick = { selectedUnit = u }
                            )
                        }
                    }
                }
            }

            RestoTextField(
                value = qtyText,
                onValueChange = { qtyText = Quantity.normalizeDecimalInput(it) },
                label = "مقدار (${selectedUnit.unitName})",
                helperText = if (factor != 1.0 && qty > 0.0) {
                    "معادل ${PersianFormatter.formatQuantity(baseQty)} ${product.unit}"
                } else null,
                errorText = if (Quantity.toMicros(baseQty) > Quantity.toMicros(availableBaseStock)) {
                    "مقدار بیش از موجودی (${PersianFormatter.formatQuantity(maxInUnit)} ${selectedUnit.unitName}) است"
                } else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )

            if (presets.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(presets) { p ->
                        Surface(
                            onClick = {
                                qtyText = if (Quantity.isWholeNumber(p)) {
                                    p.toLong().toString()
                                } else {
                                    java.math.BigDecimal.valueOf(p).stripTrailingZeros()
                                        .toPlainString()
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        ) {
                            Text(
                                text = "${PersianFormatter.formatQuantity(p)} ${selectedUnit.unitName}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            RestoTextField(
                value = unitPriceText,
                onValueChange = {
                    unitPriceText = it.filter { ch -> ch.isDigit() || ch in '۰'..'۹' }
                },
                visualTransformation = com.braveboy.resto.util.ThousandsSeparatorVisualTransformation(
                    true
                ),
                label = "قیمت فروش هر ${selectedUnit.unitName} ($currencyUnit)",
                errorText = if (!isPriceValid) "قیمت فروش برای افزودن به سبد الزامی است" else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )

            if (qty > 0.0 && unitPriceVal > 0.0) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (baseCostPrice <= 0.0 || estProfit >= 0.0) {
                        RestoTheme.colors.successContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "مبلغ کل ردیف:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${PersianFormatter.formatTomans(lineTotal)} $currencyUnit",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        if (baseCostPrice > 0.0) {
                            val isPositive = estProfit >= 0.0
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isPositive) "سود تخمینی:" else "زیان تخمینی (فروش زیر قیمت خرید):",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isPositive) RestoTheme.colors.onSuccessContainer else MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    text = "${if (isPositive) "+" else "−"}${
                                        PersianFormatter.formatTomans(
                                            kotlin.math.abs(estProfit)
                                        )
                                    } $currencyUnit",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isPositive) RestoTheme.colors.onSuccessContainer else MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private val samplePosProducts = listOf(
    Product(
        id = "p1",
        orgId = "org1",
        sku = "1001",
        barcode = "123456",
        name = "پیتزا مخصوص",
        price = 185000.0,
        costPrice = 120000.0,
        category = "غذا"
    ),
    Product(
        id = "p2",
        orgId = "org1",
        sku = "1002",
        barcode = "123457",
        name = "نوشابه قوطی",
        price = 25000.0,
        costPrice = 18000.0,
        category = "نوشیدنی"
    ),
    Product(
        id = "p3",
        orgId = "org1",
        sku = "1003",
        barcode = "123458",
        name = "سیب زمینی سرخ کرده",
        price = 85000.0,
        costPrice = 45000.0,
        category = "پیش غذا"
    )
)

private val samplePosCartItems = listOf(
    CartItem(
        id = "c1",
        orgId = "org1",
        storeId = "store1",
        productId = "p1",
        productName = "پیتزا مخصوص",
        sku = "1001",
        barcode = "123456",
        price = 185000.0,
        quantity = 2.0
    )
)

@Preview(
    showBackground = true,
    name = "POS Screen Desktop Preview",
    device = "spec:width=1280dp,height=800dp"
)
@Composable
fun PosScreenDesktopPreview() {
    RestoTheme {
        PosScreenContent(
            tenantState = TenantState(storeName = "رستوران نمونه"),
            products = samplePosProducts,
            categories = listOf("غذا", "نوشیدنی", "پیش غذا"),
            selectedCategory = null,
            searchQuery = "",
            cartItems = samplePosCartItems,
            selectedCustomer = Customer(
                id = "cust1",
                orgId = "org1",
                name = "رضا احمدی",
                phone = "09121112233"
            ),
            selectedChannel = SalesChannel.WALK_IN,
            customGuestName = "",
            customInvoiceNumber = "101",
            isCheckoutModalOpen = false,
            isCheckingOut = false,
            lastCompletedOrder = null,
            selectedVariantProduct = null,
            isBarcodeScannerOpen = false,
            customers = listOf(
                Customer(
                    id = "cust1",
                    orgId = "org1",
                    name = "رضا احمدی",
                    phone = "09121112233"
                )
            ),
            allCustomers = listOf(
                Customer(
                    id = "cust1",
                    orgId = "org1",
                    name = "رضا احمدی",
                    phone = "09121112233"
                )
            ),
            isLoading = false,
            snackbarMessage = null,
            salePreview = null,
            lastSale = null,
            customerSearchQuery = ""
        )
    }
}

@Preview(showBackground = true, name = "POS Screen Mobile Preview")
@Composable
fun PosScreenMobilePreview() {
    RestoTheme {
        PosScreenContent(
            tenantState = TenantState(storeName = "رستوران نمونه"),
            products = samplePosProducts,
            categories = listOf("غذا", "نوشیدنی", "پیش غذا"),
            selectedCategory = null,
            searchQuery = "",
            cartItems = samplePosCartItems,
            selectedCustomer = null,
            selectedChannel = SalesChannel.WALK_IN,
            customGuestName = "",
            customInvoiceNumber = "101",
            isCheckoutModalOpen = false,
            isCheckingOut = false,
            lastCompletedOrder = null,
            selectedVariantProduct = null,
            isBarcodeScannerOpen = false,
            customers = emptyList(),
            allCustomers = emptyList(),
            isLoading = false,
            snackbarMessage = null,
            salePreview = null,
            lastSale = null,
            customerSearchQuery = ""
        )
    }
}

