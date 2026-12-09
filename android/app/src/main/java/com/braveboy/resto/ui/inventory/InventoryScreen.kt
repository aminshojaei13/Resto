package com.braveboy.resto.ui.inventory

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.braveboy.resto.R
import com.braveboy.resto.data.local.db.entity.StockLayerEntity
import com.braveboy.resto.data.model.Product
import com.braveboy.resto.data.model.ProductUnit
import com.braveboy.resto.data.model.TenantState
import com.braveboy.resto.data.model.Warehouse
import com.braveboy.resto.domain.inventory.Layer
import com.braveboy.resto.domain.inventory.LayerAllocator
import com.braveboy.resto.domain.money.Money
import com.braveboy.resto.domain.quantity.Quantity
import com.braveboy.resto.domain.unit.UnitCatalog
import com.braveboy.resto.ui.components.RestoButton
import com.braveboy.resto.ui.components.RestoButtonVariant
import com.braveboy.resto.ui.components.RestoChip
import com.braveboy.resto.ui.components.RestoDialog
import com.braveboy.resto.ui.components.RestoDropdownField
import com.braveboy.resto.ui.components.RestoEmptyState
import com.braveboy.resto.ui.components.RestoLoadingState
import com.braveboy.resto.ui.components.RestoSearchField
import com.braveboy.resto.ui.components.RestoTextField
import com.braveboy.resto.ui.components.RestoTopBar
import com.braveboy.resto.ui.theme.RestoSpacing
import com.braveboy.resto.ui.theme.RestoTheme
import com.braveboy.resto.util.ImageStorageManager
import com.braveboy.resto.util.PersianFormatter
import com.braveboy.resto.util.ProductErrorMapper

@Composable
fun InventoryScreen(
    viewModel: InventoryViewModel,
    modifier: Modifier = Modifier,
    currencyUnit: String = "تومان",
    onNavigateToPurchases: () -> Unit = {},
    onBackClick: () -> Unit = {}
) {
    val tenantState by viewModel.tenantState.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val products by viewModel.products.collectAsState()
    val warehouses by viewModel.warehouses.collectAsState()
    val selectedProductForAdjustment by viewModel.selectedProductForAdjustment.collectAsState()
    val selectedProductForEdit by viewModel.selectedProductForEdit.collectAsState()
    val selectedProductForDelete by viewModel.selectedProductForDelete.collectAsState()
    val isAddProductDialogOpen by viewModel.isAddProductDialogOpen.collectAsState()
    val selectedProductForStockIn by viewModel.selectedProductForStockIn.collectAsState()
    val oldPricePrompt by viewModel.oldPricePrompt.collectAsState()
    val snackbarMessage by viewModel.snackbarMessage.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()

    val availableUnits by viewModel.availableUnits.collectAsState()
    val availableCategories by viewModel.availableCategories.collectAsState()
    val openLayersByProduct by viewModel.openLayersByProduct.collectAsState()
    val showOnlyLowStock by viewModel.showOnlyLowStock.collectAsState()
    val suppliers by viewModel.suppliers.collectAsState()

    InventoryScreenContent(
        tenantState = tenantState,
        searchQuery = searchQuery,
        selectedCategory = selectedCategory,
        products = products,
        showOnlyLowStock = showOnlyLowStock,
        onFilterLowStock = { viewModel.filterLowStock(it) },
        openLayersByProduct = openLayersByProduct,
        warehouses = warehouses,
        suppliers = suppliers,
        selectedProductForAdjustment = selectedProductForAdjustment,
        selectedProductForEdit = selectedProductForEdit,
        selectedProductForDelete = selectedProductForDelete,
        isAddProductDialogOpen = isAddProductDialogOpen,
        snackbarMessage = snackbarMessage,
        isLoading = isLoading,
        isSaving = isSaving,
        currencyUnit = currencyUnit,
        availableUnits = availableUnits,
        availableCategories = availableCategories,
        onAddCustomUnit = { viewModel.addCustomUnit(it) },
        onDeleteUnit = { viewModel.deleteUnit(it) },
        onAddCustomCategory = { viewModel.addCustomCategory(it) },
        onDeleteCategory = { viewModel.deleteCategory(it) },
        onBackClick = onBackClick,
        onClearSnackbarMessage = { viewModel.clearSnackbarMessage() },
        onOpenAddProductDialog = { viewModel.openAddProductDialog() },
        onCloseAddProductDialog = { viewModel.closeAddProductDialog() },
        onSearchQueryChange = { viewModel.setSearchQuery(it) },
        onSelectCategory = { viewModel.selectCategory(it) },
        onOpenEditProduct = { viewModel.openEditProduct(it) },
        onCloseEditProduct = { viewModel.closeEditProduct() },
        onOpenDeleteProduct = { viewModel.openDeleteProduct(it) },
        onCloseDeleteProduct = { viewModel.closeDeleteProduct() },
        onOpenStockAdjustment = { viewModel.openStockAdjustment(it) },
        onCloseStockAdjustment = { viewModel.closeStockAdjustment() },
        selectedProductForStockIn = selectedProductForStockIn,
        oldPricePrompt = oldPricePrompt,
        onOpenStockIn = { viewModel.openStockIn(it) },
        onCloseStockIn = { viewModel.closeStockIn() },
        onSubmitStockIn = { supplierId, supplierName, warehouseId, qty, unitCost, salePrice, updatePrice, unit, conversionToBase ->
            viewModel.submitStockIn(supplierId, supplierName, warehouseId, qty, unitCost, salePrice, updatePrice, unit, conversionToBase)
        },
        onAddSupplier = { name, email, phone, address ->
            viewModel.addSupplier(name, email, phone, address)
        },
        onNavigateToPurchases = onNavigateToPurchases,
        onApplyPriceToPreviousStock = { viewModel.applyPriceToPreviousStock() },
        onDismissOldPricePrompt = { viewModel.keepOldPriceForPreviousStock() },
        onAddProduct = { name, sku, barcode, price, costPrice, category, unit, description, warehouseId, imageUrl, tradeUnits ->
            viewModel.addProduct(
                name = name,
                sku = sku,
                barcode = barcode,
                price = price,
                costPrice = costPrice,
                category = category,
                unit = unit,
                description = description,
                warehouseId = warehouseId,
                imageUrl = imageUrl,
                tradeUnits = tradeUnits
            )
        },
        onSubmitStockAdjustment = { productId, warehouseId, delta, reason, unit, conversionToBase ->
            viewModel.submitStockAdjustment(productId, warehouseId, delta, reason, unit, conversionToBase)
        },
        onUpdateProduct = { viewModel.updateProduct(it) },
        onDeleteProduct = { viewModel.deleteProduct(it) },
        modifier = modifier
    )
}

@Composable
fun CompactInventoryStatsBar(
    modifier: Modifier = Modifier,
    totalSkus: Int,
    totalStockUnits: Double,
    lowStockCount: Int,
    outOfStockCount: Int,
    showOnlyLowStock: Boolean = false,
    onFilterLowStock: (Boolean) -> Unit = {}
) {
    val alertTotal = lowStockCount + outOfStockCount

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Stat 1: تنوع کالا
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            modifier = Modifier.size(10.dp),
                            imageVector = Icons.Rounded.Inventory,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )

                        Spacer(modifier = Modifier.width(4.dp))

                        Text(
                            text = "تنوع کالا",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${PersianFormatter.toPersianDigits(totalSkus)} کالا",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Divider 1
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(20.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            )

            // Stat 2: موجودی انبار
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            modifier = Modifier.size(10.dp),
                            imageVector = Icons.Rounded.Inventory2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )

                        Spacer(modifier = Modifier.width(4.dp))

                        Text(
                            text = "موجودی انبار",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = PersianFormatter.formatQuantity(totalStockUnits),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Divider 2
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(20.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            )

            // Stat 3: هشدار موجودی (قابل کلیک برای فیلتر کردن کالاهای دارای کمبود)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onFilterLowStock(!showOnlyLowStock) }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                val hasAlert = alertTotal > 0 || showOnlyLowStock
                val iconTint =
                    if (hasAlert) RestoTheme.colors.warning else MaterialTheme.colorScheme.onSurfaceVariant
                val textColor =
                    if (hasAlert) RestoTheme.colors.warning else MaterialTheme.colorScheme.onSurfaceVariant

                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            modifier = Modifier.size(10.dp),
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = iconTint
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "هشدار موجودی",
                            fontSize = 10.sp,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${PersianFormatter.toPersianDigits(alertTotal)} کالا",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun InventoryScreenContent(
    modifier: Modifier = Modifier,
    tenantState: TenantState,
    searchQuery: String,
    selectedCategory: String?,
    products: List<Product>,
    showOnlyLowStock: Boolean = false,
    onFilterLowStock: (Boolean) -> Unit = {},
    openLayersByProduct: Map<String, List<StockLayerEntity>> = emptyMap(),
    warehouses: List<Warehouse>,
    suppliers: List<com.braveboy.resto.data.model.Supplier> = emptyList(),
    selectedProductForAdjustment: Product?,
    selectedProductForEdit: Product?,
    selectedProductForDelete: Product?,
    isAddProductDialogOpen: Boolean,
    snackbarMessage: String?,
    isLoading: Boolean,
    isSaving: Boolean,
    availableUnits: List<String> = emptyList(),
    availableCategories: List<String> = emptyList(),
    onAddCustomUnit: (String) -> Unit = {},
    onDeleteUnit: (String) -> Unit = {},
    onAddCustomCategory: (String) -> Unit = {},
    onDeleteCategory: (String) -> Unit = {},
    onBackClick: () -> Unit = {},
    onClearSnackbarMessage: () -> Unit = {},
    onOpenAddProductDialog: () -> Unit = {},
    onCloseAddProductDialog: () -> Unit = {},
    onSearchQueryChange: (String) -> Unit = {},
    onSelectCategory: (String?) -> Unit = {},
    onOpenEditProduct: (Product) -> Unit = {},
    onCloseEditProduct: () -> Unit = {},
    onOpenDeleteProduct: (Product) -> Unit = {},
    onCloseDeleteProduct: () -> Unit = {},
    onOpenStockAdjustment: (Product) -> Unit = {},
    onCloseStockAdjustment: () -> Unit = {},
    onAddProduct: (
        name: String,
        sku: String,
        barcode: String,
        price: Double,
        costPrice: Double,
        category: String,
        unit: String,
        description: String,
        warehouseId: String,
        imageUrl: String,
        tradeUnits: List<ProductUnit>
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _ -> },
    onSubmitStockAdjustment: (
        productId: String,
        warehouseId: String,
        delta: Double,
        reason: String,
        unit: String,
        conversionToBase: Double
    ) -> Unit = { _, _, _, _, _, _ -> },
    onUpdateProduct: (Product) -> Unit = {},
    onDeleteProduct: (Product) -> Unit = {},
    selectedProductForStockIn: Product? = null,
    oldPricePrompt: InventoryViewModel.OldPricePrompt? = null,
    onOpenStockIn: (Product) -> Unit = {},
    onCloseStockIn: () -> Unit = {},
    onSubmitStockIn: (
        supplierId: String,
        supplierName: String,
        warehouseId: String,
        qty: Double,
        unitCostToman: Long,
        salePriceToman: Long,
        updateProductSalePrice: Boolean,
        unit: String,
        conversionToBase: Double
    ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onAddSupplier: (name: String, email: String, phone: String, address: String) -> Unit = { _, _, _, _ -> },
    onNavigateToPurchases: () -> Unit = {},
    currencyUnit: String = "تومان",
    onApplyPriceToPreviousStock: () -> Unit = {},
    onDismissOldPricePrompt: () -> Unit = {}
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            if (msg.contains("بخش خریدها") || msg.contains("تایید ورود")) {
                val result = snackbarHostState.showSnackbar(
                    message = msg,
                    actionLabel = "تایید ورود به انبار",
                    duration = androidx.compose.material3.SnackbarDuration.Long
                )
                if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                    onNavigateToPurchases()
                }
            } else {
                snackbarHostState.showSnackbar(msg)
            }
            onClearSnackbarMessage()
        }
    }

    val totalSkus = products.size
    val totalStockUnits = products.sumOf { it.getTotalStock() }
    val lowStockCount = products.count { it.getTotalStock() > 0.0 && it.getTotalStock() < 10.0 }
    val outOfStockCount = products.count { it.getTotalStock() <= 0.0 }

    val categories = remember(availableCategories, products) {
        (availableCategories + products.map { it.category }).filter { it.isNotBlank() }.distinct()
            .sorted()
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { com.braveboy.resto.ui.components.RestoSnackbarHost(snackbarHostState) },
        topBar = {
            RestoTopBar(
                title = stringResource(R.string.inventory_title),
                onNavigationClick = onBackClick
            )
        },
        floatingActionButton = {
            if (products.isNotEmpty()){
                FloatingActionButton(
                    onClick = onOpenAddProductDialog,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = RestoSpacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(RestoSpacing.xs)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.add_product_title)
                        )
                        Text(
                            text = stringResource(R.string.add_product_title),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .padding(top = innerPadding.calculateTopPadding())
                .fillMaxSize()
                .padding(horizontal = RestoSpacing.md),
            contentPadding = PaddingValues(bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. STATS SUMMARY BAR (COMPACT REDESIGN - CLICKABLE FOR LOW STOCK FILTER)
            item {
                Spacer(modifier = Modifier.height(2.dp))
                CompactInventoryStatsBar(
                    totalSkus = totalSkus,
                    totalStockUnits = totalStockUnits,
                    lowStockCount = lowStockCount,
                    outOfStockCount = outOfStockCount,
                    showOnlyLowStock = showOnlyLowStock,
                    onFilterLowStock = onFilterLowStock
                )
            }

            // 2. STICKY HEADER: SEARCH FIELD & CATEGORY CHIPS
            stickyHeader {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RestoSearchField(
                            query = searchQuery,
                            onQueryChange = onSearchQueryChange,
                            placeholder = stringResource(R.string.search_product_hint)
                        )

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(RestoSpacing.xs),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            item {
                                RestoChip(
                                    text = stringResource(R.string.all_categories_chip),
                                    selected = selectedCategory == null && !showOnlyLowStock,
                                    onClick = {
                                        onFilterLowStock(false)
                                        onSelectCategory(null)
                                    }
                                )
                            }

                            if (lowStockCount > 0 || outOfStockCount > 0 || showOnlyLowStock) {
                                item {
                                    RestoChip(
                                        text = "کمبود موجودی ⚠️",
                                        selected = showOnlyLowStock,
                                        onClick = { onFilterLowStock(!showOnlyLowStock) }
                                    )
                                }
                            }

                            items(categories) { category ->
                                RestoChip(
                                    text = category,
                                    selected = selectedCategory == category && !showOnlyLowStock,
                                    onClick = { onSelectCategory(category) }
                                )
                            }
                        }
                    }
                }
            }

            // 3. PRODUCT LIST / LOADING / EMPTY STATE
            if (isLoading && products.isEmpty()) {
                item {
                    RestoLoadingState(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 40.dp),
                        message = stringResource(R.string.loading_inventory)
                    )
                }
            } else if (products.isEmpty()) {
                item {
                    RestoEmptyState(
                        title = stringResource(R.string.no_products_title),
                        description = stringResource(R.string.no_products_desc),
                        actionText = stringResource(R.string.add_first_product),
                        onActionClick = onOpenAddProductDialog,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 40.dp)
                    )
                }
            } else {
                items(products, key = { it.id }) { product ->
                    InventoryItemCard(
                        product = product,
                        layers = openLayersByProduct[product.id].orEmpty(),
                        currencyUnit = currencyUnit,
                        onEditProductClick = { onOpenEditProduct(product) },
                        onDeleteProductClick = { onOpenDeleteProduct(product) },
                        onAdjustStockClick = { onOpenStockAdjustment(product) },
                        onStockInClick = { onOpenStockIn(product) }
                    )
                }
            }
        }
    }

    // Add Product Dialog
    if (isAddProductDialogOpen) {
        AddProductDialog(
            warehouses = warehouses,
            activeWarehouseId = tenantState.activeWarehouseId,
            confirmLoading = isSaving,
            onSubmit = onAddProduct,
            onDismiss = onCloseAddProductDialog,
            currencyUnit = currencyUnit,
            availableUnits = availableUnits,
            availableCategories = availableCategories,
            onAddCustomUnit = onAddCustomUnit,
            onDeleteUnit = onDeleteUnit,
            onAddCustomCategory = onAddCustomCategory,
            onDeleteCategory = onDeleteCategory
        )
    }

    // Stock Adjustment Dialog
    selectedProductForAdjustment?.let { product ->
        StockAdjustmentDialog(
            product = product,
            warehouses = warehouses,
            activeWarehouseId = tenantState.activeWarehouseId,
            confirmLoading = isSaving,
            onSubmitAdjustment = onSubmitStockAdjustment,
            onDismiss = onCloseStockAdjustment
        )
    }

    // Stock In Screen — صفحه مجزای افزایش موجودی
    var isAddSupplierDialogOpen by remember { mutableStateOf(false) }

    selectedProductForStockIn?.let { product ->
        StockInScreen(
            product = product,
            warehouses = warehouses,
            suppliers = suppliers,
            activeWarehouseId = tenantState.activeWarehouseId,
            currencyUnit = currencyUnit,
            isSaving = isSaving,
            onDismiss = onCloseStockIn,
            onAddSupplierClick = { isAddSupplierDialogOpen = true },
            onSubmit = { input ->
                onSubmitStockIn(
                    input.supplierId,
                    input.supplierName,
                    input.warehouseId,
                    input.qty,
                    input.unitCostToman,
                    input.salePriceToman,
                    input.updateProductSalePrice,
                    input.unit,
                    input.conversionToBase
                )
            }
        )
    }

    if (isAddSupplierDialogOpen) {
        com.braveboy.resto.ui.supplier.SupplierFormDialog(
            title = "افزودن تأمین‌کننده جدید",
            initialSupplier = null,
            onSubmit = { name, email, phone, address ->
                onAddSupplier(name, email, phone, address)
                isAddSupplierDialogOpen = false
            },
            onDismiss = { isAddSupplierDialogOpen = false },
            confirmLoading = isSaving
        )
    }

    // پرسش قیمت موجودی قبلی
    oldPricePrompt?.let { prompt ->
        OldPriceDialog(
            productName = prompt.productName,
            oldStockQty = prompt.oldStockQty,
            oldSalePrice = prompt.oldSalePrice,
            newSalePrice = prompt.newSalePrice,
            currencyUnit = currencyUnit,
            onApplyToAll = onApplyPriceToPreviousStock,
            onKeepOldPrice = onDismissOldPricePrompt
        )
    }

    // Edit Product Dialog
    selectedProductForEdit?.let { product ->
        EditProductDialog(
            product = product,
            confirmLoading = isSaving,
            onSubmit = onUpdateProduct,
            onDismiss = onCloseEditProduct,
            currencyUnit = currencyUnit,
            availableUnits = availableUnits,
            availableCategories = availableCategories,
            onAddCustomUnit = onAddCustomUnit,
            onDeleteUnit = onDeleteUnit,
            onAddCustomCategory = onAddCustomCategory,
            onDeleteCategory = onDeleteCategory
        )
    }

    // Delete Product Confirmation Dialog
    selectedProductForDelete?.let { product ->
        RestoDialog(
            title = stringResource(R.string.delete_product_title),
            confirmText = stringResource(R.string.delete),
            confirmLoading = isSaving,
            onConfirm = { onDeleteProduct(product) },
            onDismissRequest = onCloseDeleteProduct
        ) {
            Text(
                text = stringResource(R.string.delete_product_confirm_message, product.name),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
fun InventoryItemCard(
    product: Product,
    layers: List<StockLayerEntity> = emptyList(),
    currencyUnit: String,
    onEditProductClick: () -> Unit,
    onDeleteProductClick: () -> Unit,
    onAdjustStockClick: () -> Unit,
    onStockInClick: () -> Unit = {}
) {
    val totalStock = product.getTotalStock()
    val totalValue = LayerAllocator.totalValue(
        layers.map {
            Layer(
                id = it.id,
                receivedAt = it.receivedAt,
                remaining = it.qtyRemainingDisplay,
                unitCost = it.unitCost,
                salePrice = it.listSalePrice
            )
        }
    )
    val totalMicros = Quantity.toMicros(totalStock)
    val avgCost = if (totalMicros > 0L) Money.roundMulDiv(totalValue, Quantity.SCALE, totalMicros) else 0L
    val isOutOfStock = totalStock <= 0.0
    val isLowStock = !isOutOfStock && totalStock < 10.0

    val stockBg = when {
        isOutOfStock -> MaterialTheme.colorScheme.errorContainer
        isLowStock -> RestoTheme.colors.warningContainer
        else -> RestoTheme.colors.successContainer
    }

    val stockTextColor = when {
        isOutOfStock -> MaterialTheme.colorScheme.onErrorContainer
        isLowStock -> RestoTheme.colors.onWarningContainer
        else -> RestoTheme.colors.onSuccessContainer
    }

    val stockBadgeText = when {
        isOutOfStock -> stringResource(R.string.out_of_stock)
        isLowStock -> "کمبود موجودی (${PersianFormatter.formatQuantity(totalStock)} ${product.unit})"
        else -> "${PersianFormatter.formatQuantity(totalStock)} ${product.unit}"
    }

    val formattedPrice = "${PersianFormatter.formatTomans(product.price)} $currencyUnit"

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(RestoTheme.colors.successContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        if (product.imageUrl.isNotBlank()) {
                            AsyncImage(
                                model = product.imageUrl,
                                contentDescription = product.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Inventory2,
                                contentDescription = null,
                                tint = RestoTheme.colors.success,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = product.name,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${stringResource(R.string.stock_code)} ${product.sku}  •  ${product.category}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (product.hasMultipleUnits()) {
                            val unitSummary = product.effectiveTradeUnits()
                                .joinToString(" · ") { it.unitName }
                            Text(
                                text = "واحدها: $unitSummary",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Text(
                    text = formattedPrice,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Stock badge & Action buttons row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(stockBg)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = stockBadgeText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = stockTextColor
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        modifier = Modifier.size(34.dp),
                        onClick = onEditProductClick
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.edit),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(onClick = onDeleteProductClick, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.delete),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                }
            }

            // لایه‌های قیمتی — تفکیک موجودی بر اساس بهای خرید هر بسته
            if (layers.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text(
                    text = "بسته‌های موجود — ${PersianFormatter.toPersianDigits(layers.size)} بسته",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                layers.forEach { layer ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = layerLabel(layer),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = PersianFormatter.formatQuantity(layer.qtyRemainingDisplay) + " " + product.unit,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = " قیمت ${PersianFormatter.formatTomans(layer.unitCost.toDouble())} ",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(RestoTheme.colors.warningContainer)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ارزش انبار · میانگین خرید ${PersianFormatter.formatTomans(avgCost.toDouble())}",
                        fontSize = 11.sp,
                        color = RestoTheme.colors.onWarningContainer
                    )
                    Text(
                        text = "${PersianFormatter.formatTomans(totalValue.toDouble())} $currencyUnit",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = RestoTheme.colors.onWarningContainer
                    )
                }
            }

            // Actions: ثبت کالا (لایه جدید) و تغییر موجودی — تمام عرض تا سرریز نشوند
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable { onStockInClick() }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "افزایش موجودی",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { onAdjustStockClick() }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "کسر موجودی",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

/** برچسب فارسی هر لایه: نوع ورود + تاریخ شمسی (برای لایهٔ قدیمی فقط نوع). */
private fun layerLabel(layer: StockLayerEntity): String {
    val date =
        if (layer.receivedAt > 0L) PersianFormatter.formatShamsiDate(layer.receivedAt) else null
    val base = when (layer.sourceType) {
        "PURCHASE" -> "خرید"
        "INITIAL" -> "موجودی اولیه"
        "ADJUST_UP" -> "ورود کالا"
        "LEGACY" -> "موجودی قبلی"
        else -> layer.note?.takeIf { it.isNotBlank() } ?: "ورود"
    }
    return if (date != null) "$base · $date" else base
}

@Composable
fun EditProductDialog(
    product: Product,
    onSubmit: (updatedProduct: Product) -> Unit,
    onDismiss: () -> Unit,
    currencyUnit: String = stringResource(R.string.currency_unit),
    confirmLoading: Boolean = false,
    availableUnits: List<String> = emptyList(),
    availableCategories: List<String> = emptyList(),
    onAddCustomUnit: (String) -> Unit = {},
    onDeleteUnit: (String) -> Unit = {},
    onAddCustomCategory: (String) -> Unit = {},
    onDeleteCategory: (String) -> Unit = {}
) {
    var name by remember { mutableStateOf(product.name) }
    var sku by remember { mutableStateOf(product.sku) }
    var barcode by remember { mutableStateOf(product.barcode) }
    var description by remember { mutableStateOf(product.description) }
    var priceStr by remember {
        mutableStateOf(
            if (product.price > 0) product.price.toLong().toString() else ""
        )
    }
    var costPriceStr by remember {
        mutableStateOf(
            if (product.costPrice > 0) product.costPrice.toLong().toString() else ""
        )
    }
    var category by remember { mutableStateOf(product.category) }
    var unit by remember { mutableStateOf(product.unit) }
    var tradeUnits by remember { mutableStateOf(product.tradeUnits) }
    var imageUrl by remember { mutableStateOf(product.imageUrl) }
    var showErrors by remember { mutableStateOf(false) }

    var isAddNewUnitPromptOpen by remember { mutableStateOf(false) }
    var newUnitInput by remember { mutableStateOf("") }

    var isAddNewCategoryPromptOpen by remember { mutableStateOf(false) }
    var newCategoryInput by remember { mutableStateOf("") }

    val errors = ProductErrorMapper.validate(
        name = name,
        sku = sku,
        priceStr = priceStr,
        costPriceStr = costPriceStr,
        category = category,
        unit = unit
    )

    val context = LocalContext.current
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val savedPath = ImageStorageManager.saveImageLocally(
                context = context,
                uri = uri,
                folderName = "product_images",
                fileName = "prod_${System.currentTimeMillis()}"
            )
            if (!savedPath.isNullOrBlank()) {
                imageUrl = savedPath
            }
        }
    }

    RestoDialog(
        title = stringResource(R.string.edit_product_title),
        confirmText = stringResource(R.string.save_changes),
        confirmLoading = confirmLoading,
        onConfirm = {
            if (!errors.hasError) {
                val priceVal = PersianFormatter.parsePrice(priceStr)
                val costVal = PersianFormatter.parsePrice(costPriceStr)
                onSubmit(
                    product.copy(
                        name = name.trim(),
                        sku = sku.trim(),
                        barcode = barcode.trim(),
                        description = description.trim(),
                        price = priceVal,
                        costPrice = costVal,
                        category = category.trim(),
                        unit = unit.trim(),
                        tradeUnits = tradeUnits,
                        imageUrl = imageUrl.trim()
                    )
                )
            } else {
                showErrors = true
            }
        },
        confirmEnabled = true,
        onDismissRequest = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(RestoSpacing.sm)) {
            // Product Image Picker Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable { imagePickerLauncher.launch("image/*") }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    if (imageUrl.isNotBlank()) {
                        AsyncImage(
                            model = imageUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AddAPhoto,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = if (imageUrl.isNotBlank()) stringResource(R.string.image_selected) else "افزودن تصویر کالا",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.tap_to_change_photo),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            RestoTextField(
                value = name,
                onValueChange = { name = it },
                label = stringResource(R.string.product_name_label),
                errorText = if (showErrors) errors.nameError else null
            )

            Row(horizontalArrangement = Arrangement.spacedBy(RestoSpacing.xs)) {
                RestoTextField(
                    value = sku,
                    onValueChange = { sku = it },
                    label = stringResource(R.string.sku_label),
                    errorText = if (showErrors) errors.skuError else null,
                    modifier = Modifier.weight(1f)
                )
                RestoTextField(
                    value = barcode,
                    onValueChange = { barcode = it },
                    label = stringResource(R.string.barcode_label),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(RestoSpacing.xs)) {
                RestoTextField(
                    value = priceStr,
                    onValueChange = {
                        priceStr = it.filter { ch -> ch.isDigit() || ch in '۰'..'۹' }
                    },
                    visualTransformation = com.braveboy.resto.util.ThousandsSeparatorVisualTransformation(
                        true
                    ),
                    label = "${stringResource(R.string.selling_price_label)} ($currencyUnit)",
                    errorText = if (showErrors) errors.priceError else null,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                RestoTextField(
                    value = costPriceStr,
                    onValueChange = {
                        costPriceStr = it.filter { ch -> ch.isDigit() || ch in '۰'..'۹' }
                    },
                    visualTransformation = com.braveboy.resto.util.ThousandsSeparatorVisualTransformation(
                        true
                    ),
                    label = "${stringResource(R.string.cost_price_label)} * ($currencyUnit)",
                    errorText = if (showErrors) errors.costPriceError else null,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(RestoSpacing.xs)) {
                RestoDropdownField(
                    selectedOption = category,
                    onOptionSelected = { category = it },
                    options = availableCategories,
                    label = stringResource(R.string.category_label),
                    errorText = if (showErrors) errors.categoryError else null,
                    addNewLabel = "+ افزودن دسته‌بندی جدید",
                    onAddNewOption = { isAddNewCategoryPromptOpen = true },
                    onDeleteOption = onDeleteCategory,
                    modifier = Modifier.weight(1f)
                )
                RestoDropdownField(
                    selectedOption = unit,
                    onOptionSelected = { unit = it },
                    options = availableUnits,
                    label = stringResource(R.string.unit_label),
                    errorText = if (showErrors) errors.unitError else null,
                    addNewLabel = "+ افزودن واحد جدید",
                    onAddNewOption = { isAddNewUnitPromptOpen = true },
                    onDeleteOption = onDeleteUnit,
                    modifier = Modifier.weight(1f)
                )
            }

            TradeUnitsSection(
                baseUnit = unit,
                basePrice = PersianFormatter.parsePrice(priceStr),
                tradeUnits = tradeUnits,
                currencyUnit = currencyUnit,
                initiallyExpanded = tradeUnits.isNotEmpty(),
                onAddTradeUnit = { newTu ->
                    tradeUnits = tradeUnits.filterNot { it.unitName.equals(newTu.unitName, ignoreCase = true) } + newTu
                },
                onRemoveTradeUnit = { toRemove ->
                    tradeUnits = tradeUnits.filterNot { it.unitName.equals(toRemove.unitName, ignoreCase = true) }
                }
            )

            RestoTextField(
                value = description,
                onValueChange = { description = it },
                label = stringResource(R.string.description_optional_label),
                singleLine = false,
                maxLines = 2
            )
        }
    }

    if (isAddNewCategoryPromptOpen) {
        RestoDialog(
            title = "افزودن دسته‌بندی جدید",
            confirmText = "افزودن",
            onConfirm = {
                if (newCategoryInput.isNotBlank()) {
                    onAddCustomCategory(newCategoryInput)
                    category = newCategoryInput.trim()
                    isAddNewCategoryPromptOpen = false
                    newCategoryInput = ""
                }
            },
            confirmEnabled = newCategoryInput.isNotBlank(),
            onDismissRequest = { isAddNewCategoryPromptOpen = false }
        ) {
            RestoTextField(
                value = newCategoryInput,
                onValueChange = { newCategoryInput = it },
                label = "نام دسته‌بندی جدید"
            )
        }
    }

    if (isAddNewUnitPromptOpen) {
        RestoDialog(
            title = "افزودن واحد سنجش جدید",
            confirmText = "افزودن",
            onConfirm = {
                if (newUnitInput.isNotBlank()) {
                    onAddCustomUnit(newUnitInput)
                    unit = newUnitInput.trim()
                    isAddNewUnitPromptOpen = false
                    newUnitInput = ""
                }
            },
            confirmEnabled = newUnitInput.isNotBlank(),
            onDismissRequest = { isAddNewUnitPromptOpen = false }
        ) {
            RestoTextField(
                value = newUnitInput,
                onValueChange = { newUnitInput = it },
                label = "نام واحد سنجش جدید"
            )
        }
    }
}

@Composable
fun AddProductDialog(
    warehouses: List<Warehouse>,
    activeWarehouseId: String,
    onSubmit: (
        name: String,
        sku: String,
        barcode: String,
        price: Double,
        costPrice: Double,
        category: String,
        unit: String,
        description: String,
        warehouseId: String,
        imageUrl: String,
        tradeUnits: List<ProductUnit>
    ) -> Unit,
    onDismiss: () -> Unit,
    currencyUnit: String = stringResource(R.string.currency_unit),
    confirmLoading: Boolean = false,
    availableUnits: List<String> = emptyList(),
    availableCategories: List<String> = emptyList(),
    onAddCustomUnit: (String) -> Unit = {},
    onDeleteUnit: (String) -> Unit = {},
    onAddCustomCategory: (String) -> Unit = {},
    onDeleteCategory: (String) -> Unit = {}
) {
    var name by remember { mutableStateOf("") }
    var sku by remember {
        mutableStateOf(
            "PRD-${
                System.currentTimeMillis().toString().takeLast(5)
            }"
        )
    }
    var barcode by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("عمومی") }
    var unit by remember { mutableStateOf("عدد") }
    var priceStr by remember { mutableStateOf("") }
    var tradeUnits by remember { mutableStateOf<List<ProductUnit>>(emptyList()) }
    var description by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("") }
    var showErrors by remember { mutableStateOf(false) }

    var isAddNewUnitPromptOpen by remember { mutableStateOf(false) }
    var newUnitInput by remember { mutableStateOf("") }

    var isAddNewCategoryPromptOpen by remember { mutableStateOf(false) }
    var newCategoryInput by remember { mutableStateOf("") }

    val errors = ProductErrorMapper.validate(
        name = name,
        sku = sku,
        priceStr = priceStr,
        costPriceStr = "",
        category = category,
        unit = unit,
        stockStr = "0"
    )

    val context = LocalContext.current
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val savedPath = ImageStorageManager.saveImageLocally(
                context = context,
                uri = uri,
                folderName = "product_images",
                fileName = "prod_${System.currentTimeMillis()}"
            )
            if (!savedPath.isNullOrBlank()) {
                imageUrl = savedPath
            }
        }
    }

    val selectedWarehouseId = remember {
        mutableStateOf(
            activeWarehouseId.ifBlank { warehouses.firstOrNull()?.id ?: "" }
        )
    }

    RestoDialog(
        title = stringResource(R.string.add_product_title),
        confirmText = stringResource(R.string.add_product_to_warehouse),
        confirmLoading = confirmLoading,
        onConfirm = {
            if (!errors.hasError) {
                val initialSalePrice = PersianFormatter.parsePrice(priceStr)
                onSubmit(
                    name.trim(),
                    sku.trim(),
                    barcode.trim(),
                    initialSalePrice,
                    0.0,
                    category.trim(),
                    unit.trim(),
                    description.trim(),
                    selectedWarehouseId.value,
                    imageUrl.trim(),
                    tradeUnits
                )
            } else {
                showErrors = true
            }
        },
        confirmEnabled = true,
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(RestoSpacing.sm)
        ) {
            // Product Image Picker Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable { imagePickerLauncher.launch("image/*") }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    if (imageUrl.isNotBlank()) {
                        AsyncImage(
                            model = imageUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AddAPhoto,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = if (imageUrl.isNotBlank()) stringResource(R.string.image_selected) else "افزودن تصویر کالا",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.tap_to_choose_photo),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            RestoTextField(
                value = name,
                onValueChange = { name = it },
                label = stringResource(R.string.product_name_label),
                errorText = if (showErrors) errors.nameError else null
            )

            Row(horizontalArrangement = Arrangement.spacedBy(RestoSpacing.xs)) {
                RestoTextField(
                    value = sku,
                    onValueChange = { sku = it },
                    label = stringResource(R.string.sku_label),
                    errorText = if (showErrors) errors.skuError else null,
                    modifier = Modifier.weight(1f)
                )
                RestoTextField(
                    value = barcode,
                    onValueChange = { barcode = it },
                    label = stringResource(R.string.barcode_label),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(RestoSpacing.xs)) {
                RestoDropdownField(
                    selectedOption = unit,
                    onOptionSelected = { unit = it },
                    options = availableUnits,
                    label = stringResource(R.string.unit_label),
                    modifier = Modifier.weight(1f),
                    addNewLabel = "+ افزودن واحد جدید",
                    onAddNewOption = { isAddNewUnitPromptOpen = true },
                    onDeleteOption = onDeleteUnit
                )
                RestoTextField(
                    value = priceStr,
                    onValueChange = {
                        priceStr = it.filter { ch -> ch.isDigit() || ch in '۰'..'۹' }
                    },
                    visualTransformation = com.braveboy.resto.util.ThousandsSeparatorVisualTransformation(true),
                    label = "قیمت فروش هر $unit ($currencyUnit)",
                    helperText = "اختیاری",
                    errorText = if (showErrors) errors.priceError else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            TradeUnitsSection(
                baseUnit = unit,
                basePrice = PersianFormatter.parsePrice(priceStr),
                tradeUnits = tradeUnits,
                currencyUnit = currencyUnit,
                initiallyExpanded = false,
                onAddTradeUnit = { newTu ->
                    tradeUnits = tradeUnits.filterNot { it.unitName.equals(newTu.unitName, ignoreCase = true) } + newTu
                },
                onRemoveTradeUnit = { toRemove ->
                    tradeUnits = tradeUnits.filterNot { it.unitName.equals(toRemove.unitName, ignoreCase = true) }
                }
            )

            RestoDropdownField(
                selectedOption = category,
                onOptionSelected = { category = it },
                options = availableCategories,
                label = stringResource(R.string.category_label),
                errorText = if (showErrors) errors.categoryError else null,
                addNewLabel = "+ افزودن دسته‌بندی جدید",
                onAddNewOption = { isAddNewCategoryPromptOpen = true },
                onDeleteOption = onDeleteCategory
            )

            RestoTextField(
                value = description,
                onValueChange = { description = it },
                label = stringResource(R.string.description_optional_label),
                singleLine = false,
                maxLines = 2
            )
        }
    }

    if (isAddNewCategoryPromptOpen) {
        RestoDialog(
            title = "افزودن دسته‌بندی جدید",
            confirmText = "افزودن",
            onConfirm = {
                if (newCategoryInput.isNotBlank()) {
                    onAddCustomCategory(newCategoryInput)
                    category = newCategoryInput.trim()
                    isAddNewCategoryPromptOpen = false
                    newCategoryInput = ""
                }
            },
            confirmEnabled = newCategoryInput.isNotBlank(),
            onDismissRequest = { isAddNewCategoryPromptOpen = false }
        ) {
            RestoTextField(
                value = newCategoryInput,
                onValueChange = { newCategoryInput = it },
                label = "نام دسته‌بندی جدید"
            )
        }
    }

    if (isAddNewUnitPromptOpen) {
        RestoDialog(
            title = "افزودن واحد سنجش جدید",
            confirmText = "افزودن",
            onConfirm = {
                if (newUnitInput.isNotBlank()) {
                    onAddCustomUnit(newUnitInput)
                    unit = newUnitInput.trim()
                    isAddNewUnitPromptOpen = false
                    newUnitInput = ""
                }
            },
            confirmEnabled = newUnitInput.isNotBlank(),
            onDismissRequest = { isAddNewUnitPromptOpen = false }
        ) {
            RestoTextField(
                value = newUnitInput,
                onValueChange = { newUnitInput = it },
                label = "نام واحد سنجش جدید"
            )
        }
    }
}

@Composable
fun TradeUnitsSection(
    baseUnit: String,
    basePrice: Double,
    tradeUnits: List<ProductUnit>,
    currencyUnit: String,
    initiallyExpanded: Boolean = false,
    onAddTradeUnit: (ProductUnit) -> Unit,
    onRemoveTradeUnit: (ProductUnit) -> Unit
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    var showAddDialog by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "واحدهای فروش/خرید دیگر (اختیاری)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (tradeUnits.isEmpty()) {
                            "مثلاً مثقال، کیلوگرم، بسته یا تن علاوه بر $baseUnit"
                        } else {
                            "${PersianFormatter.toPersianDigits(tradeUnits.size)} واحد اضافه تعریف شده"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (expanded) {
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    tradeUnits.forEach { tu ->
                        val effectivePrice = tu.salePrice?.takeIf { it > 0.0 } ?: (basePrice * tu.conversionToBase)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${tu.unitName} = ${PersianFormatter.formatQuantity(tu.conversionToBase)} $baseUnit",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                                val priceText = if (effectivePrice > 0.0) {
                                    if (tu.salePrice != null && tu.salePrice > 0.0) {
                                        "قیمت اختصاصی: ${PersianFormatter.formatTomans(effectivePrice)} $currencyUnit"
                                    } else {
                                        "قیمت خودکار: ${PersianFormatter.formatTomans(effectivePrice)} $currencyUnit"
                                    }
                                } else {
                                    "قیمت خودکار بر اساس ضریب"
                                }
                                Text(
                                    text = "$priceText  •  گام ${PersianFormatter.formatQuantity(tu.step)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { onRemoveTradeUnit(tu) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "حذف واحد",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    RestoButton(
                        text = "+ افزودن واحد جدید",
                        variant = RestoButtonVariant.Outlined,
                        compact = true,
                        fullWidth = true,
                        onClick = { showAddDialog = true }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddTradeUnitDialog(
            baseUnit = baseUnit,
            basePrice = basePrice,
            currencyUnit = currencyUnit,
            onDismiss = { showAddDialog = false },
            onConfirm = { tu ->
                onAddTradeUnit(tu)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddTradeUnitDialog(
    baseUnit: String,
    basePrice: Double,
    currencyUnit: String,
    onDismiss: () -> Unit,
    onConfirm: (ProductUnit) -> Unit
) {
    val suggestions = remember(baseUnit) {
        UnitCatalog.suggestedTradeUnitsFor(baseUnit).ifEmpty {
            UnitCatalog.defaultUnitNames.filter { !it.equals(baseUnit, ignoreCase = true) }
        }
    }
    var unitName by remember { mutableStateOf(suggestions.firstOrNull() ?: "بسته") }
    var conversionText by remember(unitName, baseUnit) {
        val auto = UnitCatalog.conversionBetween(unitName, baseUnit)
        mutableStateOf(
            if (auto != null) java.math.BigDecimal.valueOf(auto).stripTrailingZeros().toPlainString()
            else "1"
        )
    }
    var salePriceStr by remember { mutableStateOf("") }
    var stepText by remember(unitName) {
        val defStep = UnitCatalog.defaultStepFor(unitName)
        mutableStateOf(java.math.BigDecimal.valueOf(defStep).stripTrailingZeros().toPlainString())
    }

    val conversionVal = Quantity.parseDecimal(conversionText) ?: 0.0
    val stepVal = (Quantity.parseDecimal(stepText) ?: 1.0).coerceAtLeast(0.0001)
    val customPrice = PersianFormatter.parsePrice(salePriceStr)
    val autoPrice = if (basePrice > 0.0 && conversionVal > 0.0) basePrice * conversionVal else 0.0

    RestoDialog(
        title = "افزودن واحد معامله",
        confirmText = "افزودن",
        confirmEnabled = unitName.isNotBlank() && !unitName.equals(baseUnit, ignoreCase = true) && conversionVal > 0.0,
        onConfirm = {
            onConfirm(
                ProductUnit(
                    unitName = unitName.trim(),
                    conversionToBase = conversionVal,
                    salePrice = customPrice.takeIf { it > 0.0 },
                    step = stepVal
                )
            )
        },
        onDismissRequest = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(RestoSpacing.sm)) {
            if (suggestions.isNotEmpty()) {
                Text(
                    text = "پیشنهادهای سریع:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(suggestions) { s ->
                        RestoChip(
                            text = s,
                            selected = unitName.equals(s, ignoreCase = true),
                            onClick = { unitName = s }
                        )
                    }
                }
            }

            RestoTextField(
                value = unitName,
                onValueChange = { unitName = it },
                label = "نام واحد (مثلاً مثقال، کیلوگرم، بسته)"
            )

            Row(horizontalArrangement = Arrangement.spacedBy(RestoSpacing.xs)) {
                RestoTextField(
                    value = conversionText,
                    onValueChange = { conversionText = Quantity.normalizeDecimalInput(it) },
                    label = "معادل چند $baseUnit؟",
                    helperText = "۱ $unitName = ${PersianFormatter.formatQuantity(conversionVal)} $baseUnit",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1.3f)
                )
                RestoTextField(
                    value = stepText,
                    onValueChange = { stepText = Quantity.normalizeDecimalInput(it) },
                    label = "گام +/-",
                    helperText = "در سبد",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(0.7f)
                )
            }

            RestoTextField(
                value = salePriceStr,
                onValueChange = { salePriceStr = it.filter { ch -> ch.isDigit() || ch in '۰'..'۹' } },
                visualTransformation = com.braveboy.resto.util.ThousandsSeparatorVisualTransformation(true),
                label = "قیمت فروش هر $unitName ($currencyUnit - اختیاری)",
                helperText = if (autoPrice > 0.0) {
                    "اگر خالی بماند: ${PersianFormatter.formatTomans(autoPrice)} $currencyUnit"
                } else {
                    "اختیاری — خالی = محاسبه از ضریب"
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun InventoryItemCardPreview() {
    RestoTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            InventoryItemCard(
                product = Product(
                    id = "1",
                    orgId = "org1",
                    sku = "PRD-1001",
                    barcode = "123456789",
                    name = "اسپرسو سینگل",
                    description = "قهوه اسپرسو ۱۰۰٪ عربیکا",
                    price = 45000.0,
                    costPrice = 20000.0,
                    category = "نوشیدنی",
                    unit = "عدد",
                    stockQuantityByWarehouse = mapOf("w1" to 15.0)
                ),
                currencyUnit = "تومان",
                onEditProductClick = {},
                onDeleteProductClick = {},
                onAdjustStockClick = {}
            )
        }
    }
}

@Preview(name = "Edit Product Dialog Preview", showBackground = true)
@Composable
fun EditProductDialogPreview() {
    RestoTheme {
        EditProductDialog(
            product = Product(
                id = "1",
                orgId = "org1",
                sku = "PRD-1001",
                barcode = "123456789",
                name = "اسپرسو سینگل",
                description = "قهوه اسپرسو ۱۰۰٪ عربیکا",
                price = 45000.0,
                costPrice = 20000.0,
                category = "نوشیدنی",
                unit = "عدد",
                imageUrl = "",
                stockQuantityByWarehouse = mapOf("w1" to 15.0)
            ),
            onSubmit = {},
            onDismiss = {}
        )
    }
}

@Preview(name = "Add Product Dialog Preview", showBackground = true)
@Composable
fun AddProductDialogPreview() {
    RestoTheme {
        AddProductDialog(
            warehouses = listOf(
                Warehouse(
                    id = "wh-1",
                    storeId = "store-1",
                    orgId = "org-1",
                    name = "انبار مرکزی",
                    code = "WH-01",
                    address = "تهران، خیابان اصلی"
                ),
                Warehouse(
                    id = "wh-2",
                    storeId = "store-1",
                    orgId = "org-1",
                    name = "انبار شماره ۲",
                    code = "WH-02",
                    address = "تهران، خیابان دوم"
                )
            ),
            activeWarehouseId = "wh-1",
            onSubmit = { _, _, _, _, _, _, _, _, _, _, _ -> },
            onDismiss = {}
        )
    }
}

@Preview(name = "Inventory Screen Preview", showBackground = true)
@Composable
fun InventoryScreenPreview() {
    val sampleWarehouse = Warehouse(
        id = "w1",
        storeId = "s1",
        orgId = "o1",
        name = "انبار مرکزی",
        code = "WH-01",
        address = "تهران، خیابان اصلی"
    )
    val sampleProducts = listOf(
        Product(
            id = "p1",
            orgId = "o1",
            sku = "PRD-1001",
            barcode = "626000000001",
            name = "پیتزا پپرونی",
            description = "پیتزا پپرونی تند با پنیر موزارلا",
            price = 280000.0,
            costPrice = 180000.0,
            category = "پیتزا",
            unit = "عدد",
            stockQuantityByWarehouse = mapOf("w1" to 25.0)
        ),
        Product(
            id = "p2",
            orgId = "o1",
            sku = "PRD-1002",
            barcode = "626000000002",
            name = "همبرگر مخصوص",
            description = "برگر گوشت تازه به همراه قارچ و پنیر",
            price = 220000.0,
            costPrice = 140000.0,
            category = "برگر",
            unit = "عدد",
            stockQuantityByWarehouse = mapOf("w1" to 5.0)
        ),
        Product(
            id = "p3",
            orgId = "o1",
            sku = "PRD-1003",
            barcode = "626000000003",
            name = "نوشابه قوطی",
            description = "نوشابه کوکاکولا ۳۳۰ میلی‌لیتر",
            price = 30000.0,
            costPrice = 20000.0,
            category = "نوشیدنی",
            unit = "عدد",
            stockQuantityByWarehouse = mapOf("w1" to 0.0)
        )
    )

    RestoTheme {
        InventoryScreenContent(
            tenantState = TenantState(
                activeOrgId = "o1",
                activeWarehouseId = "w1"
            ),
            searchQuery = "",
            selectedCategory = null,
            products = sampleProducts,
            warehouses = listOf(sampleWarehouse),
            selectedProductForAdjustment = null,
            selectedProductForEdit = null,
            selectedProductForDelete = null,
            isAddProductDialogOpen = false,
            snackbarMessage = null,
            isLoading = false,
            isSaving = false
        )
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
fun CompactInventoryStatsBarPreview() {
    RestoTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(modifier = Modifier.padding(12.dp)) {
                CompactInventoryStatsBar(
                    totalSkus = 48,
                    totalStockUnits = 620.0,
                    lowStockCount = 3,
                    outOfStockCount = 1
                )
            }
        }
    }
}

