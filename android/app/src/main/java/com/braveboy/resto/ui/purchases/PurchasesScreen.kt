package com.braveboy.resto.ui.purchases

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddBusiness
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.braveboy.resto.R
import com.braveboy.resto.data.model.Product
import com.braveboy.resto.data.model.Purchase
import com.braveboy.resto.data.model.PurchaseItem
import com.braveboy.resto.data.model.Supplier
import com.braveboy.resto.domain.quantity.Quantity
import com.braveboy.resto.ui.components.PersianDatePickerDialog
import com.braveboy.resto.ui.components.RestoBadge
import com.braveboy.resto.ui.components.RestoBadgeVariant
import com.braveboy.resto.ui.components.RestoBottomSheet
import com.braveboy.resto.ui.components.RestoButton
import com.braveboy.resto.ui.components.RestoButtonVariant
import com.braveboy.resto.ui.components.RestoCard
import com.braveboy.resto.ui.components.RestoDialog
import com.braveboy.resto.ui.components.RestoEmptyState
import com.braveboy.resto.ui.components.RestoLoadingState
import com.braveboy.resto.ui.components.RestoTextField
import com.braveboy.resto.ui.components.RestoTopBar
import com.braveboy.resto.ui.supplier.SupplierFormDialog
import com.braveboy.resto.ui.theme.RestoShapes
import com.braveboy.resto.ui.theme.RestoSpacing
import com.braveboy.resto.ui.theme.RestoTheme
import com.braveboy.resto.util.PersianFormatter

@Composable
fun PurchasesScreen(
    viewModel: PurchasesViewModel,
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {}
) {
    val tenantState by viewModel.tenantState.collectAsState()
    val purchases by viewModel.purchases.collectAsState()
    val suppliers by viewModel.suppliers.collectAsState()
    val products by viewModel.products.collectAsState()
    val isCreatePurchaseDialogOpen by viewModel.isCreatePurchaseDialogOpen.collectAsState()
    val selectedPurchaseDetail by viewModel.selectedPurchaseDetail.collectAsState()
    val snackbarMessage by viewModel.snackbarMessage.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()

    val currencyUnit = stringResource(R.string.currency_unit)
    val snackbarHostState = remember { SnackbarHostState() }
    var purchasePendingReject by remember { mutableStateOf<Purchase?>(null) }
    var purchasePendingDelete by remember { mutableStateOf<Purchase?>(null) }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbarMessage()
        }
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
                title = stringResource(R.string.purchases_title),
                onNavigationClick = onBackClick
            )
        },
        floatingActionButton = {
            if (purchases.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { viewModel.openCreatePurchaseDialog() },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.new_purchase_invoice)
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(top = innerPadding.calculateTopPadding())
                .fillMaxSize()
                .padding(horizontal = RestoSpacing.md)
        ) {
            Spacer(modifier = Modifier.height(RestoSpacing.sm))

            // Informational Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(16.dp)
                    )
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.purchasing_cycle_title),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.purchasing_cycle_desc),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(RestoSpacing.sm))

            if (isLoading && purchases.isEmpty()) {
                RestoLoadingState(
                    modifier = Modifier.weight(1f),
                    message = stringResource(R.string.loading_purchases)
                )
            } else if (purchases.isEmpty()) {
                RestoEmptyState(
                    title = stringResource(R.string.no_purchases_title),
                    description = stringResource(R.string.no_purchases_desc),
                    actionText = stringResource(R.string.new_purchase_invoice),
                    onActionClick = { viewModel.openCreatePurchaseDialog() },
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 100.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(purchases, key = { it.id }) { purchase ->
                        PurchaseItemCard(
                            purchase = purchase,
                            currencyUnit = currencyUnit,
                            onClick = { viewModel.selectPurchaseDetail(purchase) },
                            onReceive = { viewModel.receiveGoods(purchase) },
                            onRejectClick = { purchasePendingReject = purchase },
                            onDeleteClick = { purchasePendingDelete = purchase }
                        )
                    }
                }
            }
        }
    }

    // Create Purchase Dialog
    var isAddSupplierDialogOpen by remember { mutableStateOf(false) }
    var isAddProductDialogOpen by remember { mutableStateOf(false) }

    val lastCreatedSupplier by viewModel.lastCreatedSupplier.collectAsState()
    val lastCreatedProduct by viewModel.lastCreatedProduct.collectAsState()
    val warehouses by viewModel.warehouses.collectAsState()

    if (isCreatePurchaseDialogOpen) {
        CreatePurchaseDialog(
            suppliers = suppliers,
            products = products,
            currencyUnit = currencyUnit,
            lastCreatedSupplier = lastCreatedSupplier,
            lastCreatedProduct = lastCreatedProduct,
            confirmLoading = isSaving,
            onAddSupplierClick = { isAddSupplierDialogOpen = true },
            onAddProductClick = { isAddProductDialogOpen = true },
            onSubmit = { supplierId, supplierName, items ->
                viewModel.createPurchase(
                    supplierId = supplierId,
                    supplierName = supplierName,
                    warehouseId = tenantState.activeWarehouseId,
                    items = items
                )
            },
            onDismiss = { viewModel.closeCreatePurchaseDialog() }
        )
    }

    if (isAddSupplierDialogOpen) {
        SupplierFormDialog(
            title = "افزودن فروشنده جدید",
            initialSupplier = null,
            onSubmit = { name, email, phone, address ->
                viewModel.addSupplier(name, email, phone, address)
                isAddSupplierDialogOpen = false
            },
            onDismiss = { isAddSupplierDialogOpen = false },
            confirmLoading = isSaving
        )
    }

    if (isAddProductDialogOpen) {
        com.braveboy.resto.ui.inventory.AddProductDialog(
            warehouses = warehouses,
            activeWarehouseId = tenantState.activeWarehouseId,
            onSubmit = { name, sku, barcode, price, costPrice, category, unit, description, warehouseId, imageUrl, tradeUnits ->
                viewModel.addProduct(name, sku, barcode, category, unit, description, warehouseId, imageUrl, tradeUnits, price = price, costPrice = costPrice)
                isAddProductDialogOpen = false
            },
            onDismiss = { isAddProductDialogOpen = false },
            currencyUnit = currencyUnit
        )
    }

    // Purchase Detail Sheet
    selectedPurchaseDetail?.let { purchase ->
        PurchaseDetailSheet(
            purchase = purchase,
            currencyUnit = currencyUnit,
            isSaving = isSaving,
            onReceive = {
                viewModel.receiveGoods(purchase)
                viewModel.selectPurchaseDetail(null)
            },
            onRejectClick = { purchasePendingReject = purchase },
            onDeleteClick = { purchasePendingDelete = purchase },
            onDismiss = { viewModel.selectPurchaseDetail(null) }
        )
    }

    purchasePendingReject?.let { purchase ->
        RestoDialog(
            title = "رد تأمین کالا",
            confirmText = stringResource(R.string.reject_supply),
            confirmVariant = RestoButtonVariant.Destructive,
            confirmLoading = isSaving,
            onConfirm = {
                viewModel.rejectPurchase(purchase)
                purchasePendingReject = null
            },
            onDismissRequest = { purchasePendingReject = null }
        ) {
            Text(
                text = "آیا از رد فاکتور تأمین ${purchase.purchaseNumber} مطمئن هستید؟ با رد تأمین، موجودی انبار تغییر نمی‌کند و این فاکتور دیگر قابل ورود به انبار نخواهد بود.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    purchasePendingDelete?.let { purchase ->
        RestoDialog(
            title = "حذف تأمین کالا",
            confirmText = stringResource(R.string.delete_supply),
            confirmVariant = RestoButtonVariant.Destructive,
            confirmLoading = isSaving,
            onConfirm = {
                viewModel.deletePurchase(purchase)
                purchasePendingDelete = null
            },
            onDismissRequest = { purchasePendingDelete = null }
        ) {
            Text(
                text = "آیا از حذف کامل فاکتور تأمین ${purchase.purchaseNumber} مطمئن هستید؟ این عملیات قابل بازگشت نیست.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun PurchaseItemCard(
    purchase: Purchase,
    currencyUnit: String,
    onClick: () -> Unit,
    onReceive: () -> Unit,
    onRejectClick: () -> Unit = {},
    onDeleteClick: () -> Unit = {}
) {
    val isReceived = purchase.status.equals("RECEIVED", ignoreCase = true)
    val isRejected = purchase.status.equals("REJECTED", ignoreCase = true) ||
        purchase.status.equals("CANCELLED", ignoreCase = true)
    val statusText = when {
        isReceived -> stringResource(R.string.received_in_warehouse)
        isRejected -> stringResource(R.string.rejected_supply)
        else -> stringResource(id = R.string.pending_delivery)
    }
    val statusBg = when {
        isReceived -> RestoTheme.colors.successContainer
        isRejected -> MaterialTheme.colorScheme.errorContainer
        else -> RestoTheme.colors.warningContainer
    }
    val statusTextColor = when {
        isReceived -> RestoTheme.colors.onSuccessContainer
        isRejected -> MaterialTheme.colorScheme.onErrorContainer
        else -> RestoTheme.colors.onWarningContainer
    }

    val formattedAmount = "${PersianFormatter.formatTomans(purchase.totalAmount)} $currencyUnit"
    val dateStr = PersianFormatter.formatShamsiDateTime(purchase.createdAt)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.LocalShipping,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = purchase.purchaseNumber,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = formattedAmount,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            val supplierDisplayName =
                if (purchase.supplierName.isNotBlank() && purchase.supplierName != "Supplier") {
                    purchase.supplierName
                } else {
                    stringResource(R.string.unnamed_supplier)
                }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "تأمین‌کننده: $supplierDisplayName",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = dateStr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(statusBg)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = statusText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = statusTextColor
                    )
                }

                if (!isReceived) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isRejected) {
                            IconButton(
                                onClick = onRejectClick,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.reject_supply),
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onDeleteClick,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.delete_supply),
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (!isRejected) {
                            RestoButton(
                                text = stringResource(R.string.receive_stock),
                                onClick = onReceive,
                                variant = RestoButtonVariant.Primary,
                                compact = true
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePurchaseDialog(
    suppliers: List<Supplier>,
    products: List<Product>,
    currencyUnit: String,
    lastCreatedSupplier: Supplier? = null,
    lastCreatedProduct: Product? = null,
    onSubmit: (supplierId: String, supplierName: String, items: List<PurchaseItem>) -> Unit,
    onDismiss: () -> Unit,
    onAddSupplierClick: () -> Unit = {},
    onAddProductClick: () -> Unit = {},
    confirmLoading: Boolean = false
) {
    val unnamedSupplierText = stringResource(R.string.unnamed_supplier)
    var selectedSupplier by remember { mutableStateOf<Supplier?>(lastCreatedSupplier) }
    var supplierDropdownExpanded by remember { mutableStateOf(false) }

    var selectedProduct by remember { mutableStateOf(lastCreatedProduct ?: products.firstOrNull()) }
    var productDropdownExpanded by remember { mutableStateOf(false) }

    val availableUnits = remember(selectedProduct) {
        selectedProduct?.effectiveTradeUnits().orEmpty()
    }
    var selectedUnit by remember(selectedProduct?.id) {
        mutableStateOf(availableUnits.firstOrNull())
    }
    var unitDropdownExpanded by remember { mutableStateOf(false) }

    var quantityText by remember { mutableStateOf("1") }
    var unitCostText by remember(selectedProduct?.id) {
        val conv = selectedUnit?.conversionToBase ?: 1.0
        val initCost = ((selectedProduct?.costPrice ?: 0.0) * conv).toLong()
        mutableStateOf(if (initCost > 0L) initCost.toString() else "")
    }
    var newSalePriceText by remember(selectedProduct?.id) {
        val initSale = (selectedProduct?.priceForUnit(selectedUnit?.unitName) ?: 0.0).toLong()
        mutableStateOf(if (initSale > 0L) initSale.toString() else "")
    }
    var updateSalePrice by remember { mutableStateOf(true) }

    LaunchedEffect(lastCreatedSupplier) {
        if (lastCreatedSupplier != null) {
            selectedSupplier = lastCreatedSupplier
        }
    }

    LaunchedEffect(lastCreatedProduct) {
        if (lastCreatedProduct != null) {
            selectedProduct = lastCreatedProduct
            val firstUnit = lastCreatedProduct.effectiveTradeUnits().firstOrNull()
            selectedUnit = firstUnit
            val initCost = lastCreatedProduct.costPrice.toLong()
            val initSale = lastCreatedProduct.priceForUnit(firstUnit?.unitName).toLong()
            unitCostText = if (initCost > 0L) initCost.toString() else ""
            newSalePriceText = if (initSale > 0L) initSale.toString() else ""
        }
    }

    var purchaseDateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var isDatePickerOpen by remember { mutableStateOf(false) }

    if (isDatePickerOpen) {
        PersianDatePickerDialog(
            initialMillis = purchaseDateMillis,
            onDismiss = { isDatePickerOpen = false },
            onConfirm = { selected ->
                purchaseDateMillis = selected
                isDatePickerOpen = false
            }
        )
    }

    val qty = Quantity.parseDecimal(quantityText) ?: 0.0
    val cost = PersianFormatter.parsePrice(unitCostText)
    val newSalePriceVal = PersianFormatter.parsePrice(newSalePriceText)

    RestoDialog(
        title = stringResource(R.string.new_purchase_invoice),
        confirmText = stringResource(R.string.submit_purchase_order),
        confirmLoading = confirmLoading,
        onConfirm = {
            val prod = selectedProduct ?: return@RestoDialog
            if (qty > 0.0 && cost > 0) {
                val resolvedUnit = selectedUnit ?: prod.resolveTradeUnit(null)
                val item = PurchaseItem(
                    productId = prod.id,
                    productName = prod.name,
                    quantity = qty,
                    unit = resolvedUnit.unitName,
                    conversionToBase = resolvedUnit.conversionToBase,
                    unitCost = cost,
                    totalCost = qty * cost,
                    newSalePrice = if (newSalePriceVal > 0) newSalePriceVal else null,
                    updateSalePrice = newSalePriceVal > 0 && (updateSalePrice || prod.price <= 0.0)
                )
                val supId = selectedSupplier?.id ?: ""
                val supName = selectedSupplier?.name ?: unnamedSupplierText
                onSubmit(supId, supName, listOf(item))
            }
        },
        confirmEnabled = selectedProduct != null && qty > 0.0 && cost > 0,
        onDismissRequest = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(RestoSpacing.sm)) {
            // Purchase Date Picker
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RestoShapes.medium)
                    .clickable { isDatePickerOpen = true }
            ) {
                OutlinedTextField(
                    value = PersianFormatter.formatShamsiDate(purchaseDateMillis),
                    onValueChange = {},
                    readOnly = true,
                    enabled = false,
                    label = { Text("تاریخ فاکتور خرید (شمسی)") },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    shape = RestoShapes.medium,
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledTextColor = MaterialTheme.colorScheme.onSurface,
                        disabledBorderColor = MaterialTheme.colorScheme.outline,
                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledTrailingIconColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Supplier Picker + Add Supplier Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = supplierDropdownExpanded,
                    onExpandedChange = { supplierDropdownExpanded = it },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = selectedSupplier?.name ?: unnamedSupplierText,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.company_supplier_optional_label)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = supplierDropdownExpanded) },
                        shape = RestoShapes.medium,
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = supplierDropdownExpanded,
                        onDismissRequest = { supplierDropdownExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(unnamedSupplierText) },
                            onClick = {
                                selectedSupplier = null
                                supplierDropdownExpanded = false
                            }
                        )
                        suppliers.forEach { sup ->
                            DropdownMenuItem(
                                text = { Text(sup.name) },
                                onClick = {
                                    selectedSupplier = sup
                                    supplierDropdownExpanded = false
                                }
                            )
                        }
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddBusiness,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "افزودن فروشنده جدید...",
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            },
                            onClick = {
                                supplierDropdownExpanded = false
                                onAddSupplierClick()
                            }
                        )
                    }
                }
            }

            // Product Picker
            ExposedDropdownMenuBox(
                expanded = productDropdownExpanded,
                onExpandedChange = { productDropdownExpanded = it }
            ) {
                OutlinedTextField(
                    value = selectedProduct?.name ?: "انتخاب کالا...",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.product_name_label)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = productDropdownExpanded) },
                    shape = RestoShapes.medium,
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = productDropdownExpanded,
                    onDismissRequest = { productDropdownExpanded = false }
                ) {
                    products.forEach { prod ->
                        DropdownMenuItem(
                            text = { Text("${prod.name} (${prod.sku})") },
                            onClick = {
                                selectedProduct = prod
                                val defaultUnit = prod.effectiveTradeUnits().firstOrNull()
                                selectedUnit = defaultUnit
                                val initCost = prod.costPrice.toLong()
                                val initSale = prod.priceForUnit(defaultUnit?.unitName).toLong()
                                unitCostText = if (initCost > 0L) initCost.toString() else ""
                                newSalePriceText = if (initSale > 0L) initSale.toString() else ""
                                productDropdownExpanded = false
                            }
                        )
                    }

                    HorizontalDivider()

                    DropdownMenuItem(
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "افزودن کالای جدید...",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        },
                        onClick = {
                            productDropdownExpanded = false
                            onAddProductClick()
                        }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(RestoSpacing.xs)) {
                RestoTextField(
                    value = quantityText,
                    onValueChange = { quantityText = Quantity.normalizeDecimalInput(it) },
                    label = stringResource(R.string.purchase_quantity_label),
                    helperText = selectedUnit?.unitName ?: selectedProduct?.unit,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )

                if (availableUnits.size > 1) {
                    ExposedDropdownMenuBox(
                        expanded = unitDropdownExpanded,
                        onExpandedChange = { unitDropdownExpanded = it },
                        modifier = Modifier.weight(0.9f)
                    ) {
                        OutlinedTextField(
                            value = selectedUnit?.unitName ?: "",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("واحد خرید") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitDropdownExpanded) },
                            shape = RestoShapes.medium,
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = unitDropdownExpanded,
                            onDismissRequest = { unitDropdownExpanded = false }
                        ) {
                            availableUnits.forEach { u ->
                                DropdownMenuItem(
                                    text = { Text(u.unitName) },
                                    onClick = {
                                        selectedUnit = u
                                        unitDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            val activeUnitName = selectedUnit?.unitName ?: selectedProduct?.unit ?: "واحد"
            val activeFactor = selectedUnit?.conversionToBase?.takeIf { it > 0.0 } ?: 1.0

            Row(horizontalArrangement = Arrangement.spacedBy(RestoSpacing.xs)) {
                RestoTextField(
                    value = unitCostText,
                    onValueChange = {
                        unitCostText = it.filter { ch -> ch.isDigit() || ch in '۰'..'۹' }
                    },
                    visualTransformation = com.braveboy.resto.util.ThousandsSeparatorVisualTransformation(
                        true
                    ),
                    label = "قیمت خرید هر $activeUnitName ($currencyUnit)",
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )

                RestoTextField(
                    value = newSalePriceText,
                    onValueChange = {
                        newSalePriceText = it.filter { ch -> ch.isDigit() || ch in '۰'..'۹' }
                    },
                    visualTransformation = com.braveboy.resto.util.ThousandsSeparatorVisualTransformation(
                        true
                    ),
                    label = "قیمت فروش هر $activeUnitName ($currencyUnit)",
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            if (selectedProduct != null && (qty > 0.0 || cost > 0.0 || newSalePriceVal > 0.0)) {
                val baseUnitLabel = selectedProduct?.unit ?: activeUnitName
                val totalPurchase = qty * cost
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (activeFactor != 1.0 && qty > 0.0) {
                        Text(
                            text = "معادل انبار: ${PersianFormatter.formatQuantity(Quantity.multiply(qty, activeFactor))} $baseUnitLabel",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (totalPurchase > 0.0) {
                        Text(
                            text = "جمع خرید: ${PersianFormatter.formatTomans(totalPurchase)} $currencyUnit",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (activeFactor != 1.0 && cost > 0.0) {
                        val baseCost = cost / activeFactor
                        val baseSale = if (newSalePriceVal > 0.0) newSalePriceVal / activeFactor else 0.0
                        Text(
                            text = buildString {
                                append("معادل هر $baseUnitLabel: خرید ${PersianFormatter.formatTomans(baseCost)}")
                                if (baseSale > 0.0) append(" | فروش ${PersianFormatter.formatTomans(baseSale)}")
                                append(" $currencyUnit")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (cost > 0.0 && newSalePriceVal in 1.0..(cost - 0.001)) {
                Text(
                    text = "هشدار: قیمت فروش هر $activeUnitName از قیمت خرید کمتر است (زیان).",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "قیمت فروش کالا هم به‌روز شود",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Switch(
                    checked = updateSalePrice,
                    onCheckedChange = { updateSalePrice = it }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchaseDetailSheet(
    purchase: Purchase,
    currencyUnit: String,
    isSaving: Boolean = false,
    onReceive: () -> Unit,
    onRejectClick: () -> Unit = {},
    onDeleteClick: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val isReceived = purchase.status.equals("RECEIVED", ignoreCase = true)
    val isRejected = purchase.status.equals("REJECTED", ignoreCase = true) ||
        purchase.status.equals("CANCELLED", ignoreCase = true)
    val formattedAmount = "${PersianFormatter.formatTomans(purchase.totalAmount)} $currencyUnit"
    val supplierDisplayName =
        if (purchase.supplierName.isNotBlank() && purchase.supplierName != "Supplier") {
            purchase.supplierName
        } else {
            stringResource(R.string.unnamed_supplier)
        }

    RestoBottomSheet(
        onDismissRequest = onDismiss,
        title = purchase.purchaseNumber,
        subtitle = "فاکتور خرید از $supplierDisplayName"
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = RestoSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(RestoSpacing.md)
        ) {
            RestoCard(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.total_purchase_amount),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formattedAmount,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    RestoBadge(
                        text = when {
                            isReceived -> stringResource(R.string.received_in_warehouse)
                            isRejected -> stringResource(R.string.rejected_supply)
                            else -> stringResource(R.string.pending_delivery)
                        },
                        variant = when {
                            isReceived -> RestoBadgeVariant.Success
                            isRejected -> RestoBadgeVariant.Error
                            else -> RestoBadgeVariant.Warning
                        }
                    )
                }
            }

            Text(
                text = stringResource(R.string.purchased_items),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            purchase.items.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = item.productName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        val unitText = item.unit.ifBlank { "عدد" }
                        val qtyText = "${PersianFormatter.formatQuantity(item.quantity)} $unitText × ${
                            PersianFormatter.formatTomans(item.unitCost)
                        } $currencyUnit"
                        Text(
                            text = qtyText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    val totalText = "${PersianFormatter.formatTomans(item.totalCost)} $currencyUnit"

                    Text(
                        text = totalText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(RestoSpacing.sm))

            if (!isReceived && !isRejected) {
                Column(verticalArrangement = Arrangement.spacedBy(RestoSpacing.xs)) {
                    RestoButton(
                        text = stringResource(R.string.confirm_delivery),
                        onClick = onReceive,
                        isLoading = isSaving,
                        variant = RestoButtonVariant.Primary,
                        fullWidth = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(RestoSpacing.xs)
                    ) {
                        RestoButton(
                            text = stringResource(R.string.reject_supply),
                            onClick = onRejectClick,
                            enabled = !isSaving,
                            variant = RestoButtonVariant.Outlined,
                            modifier = Modifier.weight(1f)
                        )
                        RestoButton(
                            text = stringResource(R.string.delete_supply),
                            onClick = onDeleteClick,
                            enabled = !isSaving,
                            variant = RestoButtonVariant.Destructive,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else if (isRejected) {
                Column(verticalArrangement = Arrangement.spacedBy(RestoSpacing.xs)) {
                    RestoCard(containerColor = MaterialTheme.colorScheme.errorContainer) {
                        Text(
                            text = "این فاکتور تأمین رد شده و به موجودی انبار اضافه نشده است.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                    RestoButton(
                        text = stringResource(R.string.delete_supply),
                        onClick = onDeleteClick,
                        isLoading = isSaving,
                        variant = RestoButtonVariant.Destructive,
                        fullWidth = true
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 380)
@Composable
fun CreatePurchaseDialogPreview() {
    RestoTheme {
        CreatePurchaseDialog(
            suppliers = listOf(
                Supplier(
                    "s1",
                    "org1",
                    "پخش مواد غذایی علوی",
                    "09121111111",
                    "alavi@food.com",
                    "تهران"
                )
            ),
            products = listOf(
                Product(
                    "p1",
                    "org1",
                    "PRD-01",
                    "123",
                    "پیتزا پپرونی",
                    "",
                    280000.0,
                    180000.0,
                    "پیتزا",
                    "عدد"
                )
            ),
            currencyUnit = "تومان",
            onSubmit = { _, _, _ -> },
            onDismiss = {},
            onAddSupplierClick = {}
        )
    }
}
