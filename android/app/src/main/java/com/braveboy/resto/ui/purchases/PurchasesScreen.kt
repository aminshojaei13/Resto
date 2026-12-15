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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import com.braveboy.resto.data.model.Cheque
import com.braveboy.resto.data.model.CreditDebt
import com.braveboy.resto.data.model.FinancialAccountWithBalance
import com.braveboy.resto.data.model.Product
import com.braveboy.resto.data.model.Purchase
import com.braveboy.resto.data.model.PurchaseItem
import com.braveboy.resto.data.model.Supplier
import com.braveboy.resto.domain.money.MoneyAdapter
import com.braveboy.resto.domain.quantity.Quantity
import com.braveboy.resto.domain.treasury.ChequeDirection
import com.braveboy.resto.domain.treasury.PaymentSplitPlan
import com.braveboy.resto.domain.treasury.TreasuryMath
import com.braveboy.resto.ui.components.PaymentSplitEditor
import com.braveboy.resto.ui.components.PersianDatePickerDialog
import com.braveboy.resto.ui.components.SettlementMode
import com.braveboy.resto.ui.components.ShamsiDatePickerField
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
    val dialogErrorMessage by viewModel.dialogErrorMessage.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val cheques by viewModel.cheques.collectAsState()
    val creditDebts by viewModel.creditDebts.collectAsState()

    val currencyUnit = stringResource(R.string.currency_unit)
    val snackbarHostState = remember { SnackbarHostState() }
    var purchasePendingReject by remember { mutableStateOf<Purchase?>(null) }
    var purchasePendingDelete by remember { mutableStateOf<Purchase?>(null) }
    var purchasePendingSettle by remember { mutableStateOf<Purchase?>(null) }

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
            accounts = accounts,
            currencyUnit = currencyUnit,
            lastCreatedSupplier = lastCreatedSupplier,
            lastCreatedProduct = lastCreatedProduct,
            confirmLoading = isSaving,
            dialogError = dialogErrorMessage,
            onClearDialogError = { viewModel.clearDialogError() },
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
            onSubmitWithSettlement = { supplierId, supplierName, items, occurredAt, expectedDelivery, plan, notes ->
                viewModel.createPurchaseWithSettlement(
                    supplierId = supplierId,
                    supplierName = supplierName,
                    warehouseId = tenantState.activeWarehouseId,
                    items = items,
                    occurredAt = occurredAt,
                    expectedDeliveryDate = expectedDelivery,
                    plan = plan,
                    notes = notes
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
        val purchaseCheques = cheques.filter {
            (it.refType == "PURCHASE" && it.refId == purchase.id) || it.endorsedRefId == purchase.id
        }
        val purchaseDebts = creditDebts.filter { it.refType == "PURCHASE" && it.refId == purchase.id }
        PurchaseDetailSheet(
            purchase = purchase,
            purchaseCheques = purchaseCheques,
            purchaseDebts = purchaseDebts,
            currencyUnit = currencyUnit,
            isSaving = isSaving,
            onReceive = {
                viewModel.receiveGoods(purchase)
                viewModel.selectPurchaseDetail(null)
            },
            onSettleClick = { purchasePendingSettle = purchase },
            onRejectClick = { purchasePendingReject = purchase },
            onDeleteClick = { purchasePendingDelete = purchase },
            onDismiss = { viewModel.selectPurchaseDetail(null) }
        )
    }

    purchasePendingSettle?.let { purchase ->
        val endorsableCheques = cheques.filter {
            it.direction == ChequeDirection.RECEIVABLE && it.status.isActiveExposure()
        }
        SettlePurchaseDialog(
            purchase = purchase,
            accounts = accounts,
            endorsableCheques = endorsableCheques,
            currencyUnit = currencyUnit,
            confirmLoading = isSaving,
            onDismiss = { purchasePendingSettle = null },
            onSubmitPlan = { plan ->
                viewModel.settlePurchaseAddition(purchase.id, plan)
                purchasePendingSettle = null
            },
            onEndorseCheque = { chequeId ->
                viewModel.endorseChequeForPurchase(chequeId, purchase)
                purchasePendingSettle = null
            }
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
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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

                    val payText = when {
                        purchase.paymentStatus.equals("PAID", true) -> "تسویه کامل"
                        purchase.paymentStatus.equals("PARTIAL", true) -> "پرداخت جزئی"
                        else -> "نسیه / پرداخت‌نشده"
                    }
                    val payBg = when {
                        purchase.paymentStatus.equals("PAID", true) -> RestoTheme.colors.successContainer
                        purchase.paymentStatus.equals("PARTIAL", true) -> RestoTheme.colors.warningContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(payBg)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = payText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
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
    accounts: List<FinancialAccountWithBalance> = emptyList(),
    currencyUnit: String,
    lastCreatedSupplier: Supplier? = null,
    lastCreatedProduct: Product? = null,
    onSubmit: (supplierId: String, supplierName: String, items: List<PurchaseItem>) -> Unit,
    onSubmitWithSettlement: ((
        supplierId: String,
        supplierName: String,
        items: List<PurchaseItem>,
        occurredAt: Long,
        expectedDeliveryDate: Long?,
        plan: PaymentSplitPlan,
        notes: String
    ) -> Unit)? = null,
    onDismiss: () -> Unit,
    onAddSupplierClick: () -> Unit = {},
    onAddProductClick: () -> Unit = {},
    confirmLoading: Boolean = false,
    dialogError: String? = null,
    onClearDialogError: () -> Unit = {}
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
    var hasExpectedDelivery by remember { mutableStateOf(false) }
    var expectedDeliveryMillis by remember { mutableStateOf(System.currentTimeMillis() + TreasuryMath.DAY_MILLIS) }
    var purchaseNotes by remember { mutableStateOf("") }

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
    val totalPurchaseLong = MoneyAdapter.toLong(qty * cost)

    val useTreasurySplit = onSubmitWithSettlement != null
    var settlementMode by remember { mutableStateOf(SettlementMode.CREDIT) }
    var splitPlan by remember {
        val defaultDue = purchaseDateMillis + 30L * TreasuryMath.DAY_MILLIS
        mutableStateOf(
            if (totalPurchaseLong > 0L) {
                PaymentSplitPlan(
                    creditInstallments = TreasuryMath.generateMonthlyInstallments(
                        totalAmount = totalPurchaseLong,
                        count = 1,
                        firstDueDateMillis = defaultDue
                    )
                )
            } else PaymentSplitPlan()
        )
    }
    var localDialogError by remember { mutableStateOf<String?>(null) }

    val splitValidationError = if (useTreasurySplit && totalPurchaseLong > 0L) {
        TreasuryMath.validatePaymentSplit(totalPurchaseLong, splitPlan, isPayableCheque = true)
    } else null
    val formValidationError = when {
        selectedProduct == null -> "ابتدا کالای فاکتور خرید را انتخاب کنید."
        qty <= 0.0 -> "تعداد خرید باید بیشتر از صفر باشد."
        cost <= 0.0 -> "قیمت خرید هر واحد باید بیشتر از صفر باشد."
        totalPurchaseLong <= 0L -> "جمع کل فاکتور باید بیشتر از صفر باشد."
        splitValidationError != null -> splitValidationError
        else -> null
    }

    RestoDialog(
        modifier = Modifier
            .navigationBarsPadding()
            .statusBarsPadding(),
        title = stringResource(R.string.new_purchase_invoice),
        confirmText = stringResource(R.string.submit_purchase_order),
        confirmLoading = confirmLoading,
        errorMessage = localDialogError ?: dialogError,
        onConfirm = {
            if (formValidationError != null) {
                localDialogError = formValidationError
                return@RestoDialog
            }
            val prod = selectedProduct ?: return@RestoDialog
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
            if (useTreasurySplit && onSubmitWithSettlement != null) {
                onSubmitWithSettlement(
                    supId,
                    supName,
                    listOf(item),
                    purchaseDateMillis,
                    if (hasExpectedDelivery) expectedDeliveryMillis else null,
                    splitPlan,
                    purchaseNotes.trim()
                )
            } else {
                onSubmit(supId, supName, listOf(item))
            }
        },
        confirmEnabled = !confirmLoading,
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

            if (useTreasurySplit) {
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "ثبت موعد تحویل کالا",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Switch(
                        checked = hasExpectedDelivery,
                        onCheckedChange = { hasExpectedDelivery = it }
                    )
                }
                if (hasExpectedDelivery) {
                    ShamsiDatePickerField(
                        label = "تاریخ تحویل کالا به انبار (شمسی)",
                        selectedMillis = expectedDeliveryMillis,
                        onDateSelected = { expectedDeliveryMillis = it }
                    )
                }
                if (totalPurchaseLong > 0L) {
                    PaymentSplitEditor(
                        totalAmount = totalPurchaseLong,
                        accounts = accounts,
                        isPayable = true,
                        currencyUnit = currencyUnit,
                        mode = settlementMode,
                        onModeChange = {
                            settlementMode = it
                            localDialogError = null
                            onClearDialogError()
                        },
                        plan = splitPlan,
                        onPlanChange = {
                            splitPlan = it
                            localDialogError = null
                            onClearDialogError()
                        }
                    )
                }
                RestoTextField(
                    value = purchaseNotes,
                    onValueChange = { purchaseNotes = it },
                    label = "توضیحات فاکتور خرید (اختیاری)"
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchaseDetailSheet(
    purchase: Purchase,
    purchaseCheques: List<Cheque> = emptyList(),
    purchaseDebts: List<CreditDebt> = emptyList(),
    currencyUnit: String,
    isSaving: Boolean = false,
    onReceive: () -> Unit,
    onSettleClick: () -> Unit = {},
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

            // Financial & Schedule Summary
            RestoCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val remaining = (purchase.totalAmount - purchase.paidAmount).coerceAtLeast(0.0)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("وضعیت پرداخت:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = when {
                                purchase.paymentStatus.equals("PAID", true) -> "تسویه کامل"
                                purchase.paymentStatus.equals("PARTIAL", true) -> "پرداخت جزئی"
                                else -> "نسیه / پرداخت‌نشده"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (purchase.paymentStatus.equals("PAID", true)) RestoTheme.colors.success else MaterialTheme.colorScheme.primary
                        )
                    }
                    if (purchase.paidAmount > 0.0 || remaining > 0.0) {
                        Text(
                            text = "پرداخت‌شده: ${PersianFormatter.formatTomans(purchase.paidAmount)} $currencyUnit" +
                                if (remaining > 0.0) " · باقیمانده: ${PersianFormatter.formatTomans(remaining)} $currencyUnit" else "",
                            fontSize = 12.sp
                        )
                    }
                    if (purchase.expectedDeliveryDate != null || purchase.deliveredAt != null || purchase.paymentDueDate != null) {
                        val dates = listOfNotNull(
                            purchase.expectedDeliveryDate?.let { "موعد تحویل: ${PersianFormatter.formatShamsiDate(it)}" },
                            purchase.deliveredAt?.let { "تحویل انبار: ${PersianFormatter.formatShamsiDate(it)}" },
                            purchase.paymentDueDate?.let { "سررسید پرداخت: ${PersianFormatter.formatShamsiDate(it)}" }
                        ).joinToString(" · ")
                        Text(text = dates, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    purchaseCheques.forEach { c ->
                        Text(
                            text = "چک ${PersianFormatter.toPersianDigits(c.chequeNumber)}: ${PersianFormatter.formatTomans(c.amount.toDouble())} $currencyUnit (${c.status.titleFa} · سررسید ${PersianFormatter.formatShamsiDate(c.dueDate)})",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    purchaseDebts.forEach { d ->
                        Text(
                            text = "${d.installmentLabel}: مانده ${PersianFormatter.formatTomans(d.remainingAmount.toDouble())} $currencyUnit (سررسید ${PersianFormatter.formatShamsiDate(d.dueDate)})",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (!purchase.paymentStatus.equals("PAID", true) && !isRejected) {
                RestoButton(
                    text = "ثبت پرداخت / صدور یا خرج چک",
                    onClick = onSettleClick,
                    enabled = !isSaving,
                    variant = RestoButtonVariant.Outlined,
                    fullWidth = true
                )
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

@Composable
private fun SettlePurchaseDialog(
    purchase: Purchase,
    accounts: List<FinancialAccountWithBalance>,
    endorsableCheques: List<Cheque>,
    currencyUnit: String,
    confirmLoading: Boolean,
    onDismiss: () -> Unit,
    onSubmitPlan: (PaymentSplitPlan) -> Unit,
    onEndorseCheque: (chequeId: String) -> Unit
) {
    val remainingLong = MoneyAdapter.toLong((purchase.totalAmount - purchase.paidAmount).coerceAtLeast(0.0))
        .let { if (it <= 0L) MoneyAdapter.toLong(purchase.totalAmount) else it }
    var useEndorse by remember { mutableStateOf(false) }
    var selectedEndorseId by remember { mutableStateOf(endorsableCheques.firstOrNull()?.id) }
    var mode by remember { mutableStateOf(SettlementMode.IMMEDIATE) }
    var plan by remember { mutableStateOf(PaymentSplitPlan()) }

    val settleError = if (useEndorse) {
        if (selectedEndorseId.isNullOrBlank()) "یک چک مشتری را برای خرج کردن انتخاب کنید." else null
    } else {
        TreasuryMath.validatePaymentSplit(
            totalAmount = remainingLong,
            plan = plan,
            isPayableCheque = true,
            requireExactMatch = false
        )
    }

    RestoDialog(
        title = "ثبت پرداخت فاکتور ${purchase.purchaseNumber}",
        confirmText = if (useEndorse) "خرج کردن چک" else "ثبت پرداخت",
        confirmLoading = confirmLoading,
        confirmEnabled = settleError == null && !confirmLoading,
        errorMessage = settleError,
        onConfirm = {
            if (useEndorse && selectedEndorseId != null) {
                onEndorseCheque(selectedEndorseId!!)
            } else {
                onSubmitPlan(plan)
            }
        },
        onDismissRequest = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(RestoSpacing.sm)) {
            Text(
                text = "مانده فاکتور: ${PersianFormatter.formatTomans(remainingLong.toDouble())} $currencyUnit",
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            if (endorsableCheques.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RestoButton(
                        text = "نقد / چک جدید",
                        onClick = { useEndorse = false },
                        variant = if (!useEndorse) RestoButtonVariant.Primary else RestoButtonVariant.Outlined,
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                    RestoButton(
                        text = "خرج چک مشتری (${PersianFormatter.toPersianDigits(endorsableCheques.size)})",
                        onClick = { useEndorse = true },
                        variant = if (useEndorse) RestoButtonVariant.Primary else RestoButtonVariant.Outlined,
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (useEndorse) {
                endorsableCheques.forEach { chq ->
                    val isSelected = selectedEndorseId == chq.id
                    RestoCard(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        onClick = { selectedEndorseId = chq.id }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "چک ${PersianFormatter.toPersianDigits(chq.chequeNumber)} (${chq.partyName})",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = "سررسید: ${PersianFormatter.formatShamsiDate(chq.dueDate)}",
                                    fontSize = 11.sp
                                )
                            }
                            Text(
                                text = "${PersianFormatter.formatTomans(chq.amount.toDouble())} $currencyUnit",
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            } else {
                PaymentSplitEditor(
                    totalAmount = remainingLong,
                    accounts = accounts,
                    isPayable = true,
                    currencyUnit = currencyUnit,
                    mode = mode,
                    onModeChange = { mode = it },
                    plan = plan,
                    onPlanChange = { plan = it },
                    allowPartialAllocation = true
                )
            }
        }
    }
}
