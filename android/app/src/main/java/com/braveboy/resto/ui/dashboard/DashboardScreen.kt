package com.braveboy.resto.ui.dashboard

import android.annotation.SuppressLint
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import com.braveboy.resto.ui.components.RestoChip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Warning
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.braveboy.resto.R
import com.braveboy.resto.data.local.datastore.TenantPreferences
import com.braveboy.resto.data.model.LedgerCategory
import com.braveboy.resto.data.model.LedgerEntry
import com.braveboy.resto.data.model.LedgerType
import com.braveboy.resto.data.model.MetricsSummary
import com.braveboy.resto.data.model.SalesOrder
import com.braveboy.resto.data.model.TenantState
import com.braveboy.resto.ui.MainDestination
import com.braveboy.resto.ui.components.RestoButton
import com.braveboy.resto.ui.components.RestoButtonVariant
import com.braveboy.resto.ui.components.RestoCard
import com.braveboy.resto.ui.components.RestoDialog
import com.braveboy.resto.ui.components.RestoTextField
import com.braveboy.resto.ui.dashboard.components.DashboardFinancialActivity
import com.braveboy.resto.ui.dashboard.components.DashboardHeader
import com.braveboy.resto.ui.dashboard.components.DashboardQuickActionGroup
import com.braveboy.resto.ui.dashboard.components.DashboardQuickSheet
import com.braveboy.resto.ui.dashboard.components.DashboardRecentOrders
import com.braveboy.resto.ui.dashboard.components.DashboardRevenueCard
import com.braveboy.resto.ui.dashboard.components.DashboardStatCardsRow
import com.braveboy.resto.ui.theme.RestoShapes
import com.braveboy.resto.ui.theme.RestoSpacing
import com.braveboy.resto.ui.theme.RestoTheme
import com.braveboy.resto.util.PersianFormatter
import kotlinx.coroutines.launch

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    modifier: Modifier = Modifier,
    tenantPreferences: TenantPreferences? = null,
    currencyUnit: String = "تومان",
    quickGroups: List<DashboardQuickActionGroup> = emptyList(),
    isQuickPanelExpanded: Boolean = false,
    onQuickPanelExpandedChange: (Boolean) -> Unit = {},
    onNavigateToDestination: (destination: MainDestination, openAddProduct: Boolean, openLowStockFilter: Boolean) -> Unit = { _, _, _ -> }
) {
    val tenantState by viewModel.tenantState.collectAsState()
    val metrics by viewModel.metricsSummary.collectAsState()
    val ledgerEntries by viewModel.ledgerEntries.collectAsState()
    val recentSalesOrders by viewModel.recentSalesOrders.collectAsState()
    val isRecordEntryDialogOpen by viewModel.isRecordEntryDialogOpen.collectAsState()
    val snackBarMessage by viewModel.snackbarMessage.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val inflowCategories by viewModel.inflowCategories.collectAsState()
    val outflowCategories by viewModel.outflowCategories.collectAsState()

    val isDarkModeState = tenantPreferences?.isDarkMode?.collectAsState(initial = null)
    val isDarkMode = isDarkModeState?.value ?: isSystemInDarkTheme()
    val scope = rememberCoroutineScope()

    DashboardScreenContent(
        tenantState = tenantState,
        metrics = metrics,
        ledgerEntries = ledgerEntries,
        recentSalesOrders = recentSalesOrders,
        isRecordEntryDialogOpen = isRecordEntryDialogOpen,
        snackBarMessage = snackBarMessage,
        isSaving = isSaving,
        isLoading = isLoading,
        currencyUnit = currencyUnit,
        isDarkMode = isDarkMode,
        inflowCategories = inflowCategories,
        outflowCategories = outflowCategories,
        onSaveCategory = { isCredit, cat -> viewModel.saveFinancialCategory(isCredit, cat) },
        onDeleteCategory = { isCredit, cat -> viewModel.deleteFinancialCategory(isCredit, cat) },
        quickGroups = quickGroups,
        isQuickPanelExpanded = isQuickPanelExpanded,
        onQuickPanelExpandedChange = onQuickPanelExpandedChange,
        onToggleTheme = {
            scope.launch {
                tenantPreferences?.setDarkMode(!isDarkMode)
            }
        },
        modifier = modifier,
        onNavigateToDestination = onNavigateToDestination,
        onClearSnackbarMessage = { viewModel.clearSnackbarMessage() },
        onOpenRecordEntryDialog = { viewModel.openRecordEntryDialog() },
        onCloseRecordEntryDialog = { viewModel.closeRecordEntryDialog() },
        onRecordLedgerEntry = { type, category, amount, description ->
            viewModel.recordLedgerEntry(type, category, amount, description)
        }
    )
}

@SuppressLint("DefaultLocale")
@Composable
fun DashboardScreenContent(
    modifier: Modifier = Modifier,
    tenantState: TenantState,
    metrics: MetricsSummary,
    ledgerEntries: List<LedgerEntry>,
    recentSalesOrders: List<SalesOrder> = emptyList(),
    isRecordEntryDialogOpen: Boolean,
    snackBarMessage: String?,
    isSaving: Boolean = false,
    isLoading: Boolean = false,
    currencyUnit: String = "تومان",
    isDarkMode: Boolean = true,
    inflowCategories: List<String> = emptyList(),
    outflowCategories: List<String> = emptyList(),
    onSaveCategory: (isCredit: Boolean, categoryName: String) -> Unit = { _, _ -> },
    onDeleteCategory: (isCredit: Boolean, categoryName: String) -> Unit = { _, _ -> },
    quickGroups: List<DashboardQuickActionGroup> = emptyList(),
    isQuickPanelExpanded: Boolean = false,
    onQuickPanelExpandedChange: (Boolean) -> Unit = {},
    onToggleTheme: () -> Unit = {},
    onNavigateToDestination: (destination: MainDestination, openAddProduct: Boolean, openLowStockFilter: Boolean) -> Unit = { _, _, _ -> },
    onClearSnackbarMessage: () -> Unit = {},
    onOpenRecordEntryDialog: () -> Unit = {},
    onCloseRecordEntryDialog: () -> Unit = {},
    onRecordLedgerEntry: (type: LedgerType, category: LedgerCategory, amount: Double, description: String) -> Unit = { _, _, _, _ -> }
) {
    val snackBarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackBarMessage) {
        snackBarMessage?.let { msg ->
            snackBarHostState.showSnackbar(msg)
            onClearSnackbarMessage()
        }
    }

    @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { com.braveboy.resto.ui.components.RestoSnackbarHost(snackBarHostState) },
        topBar = {
            DashboardHeader(
                userName = tenantState.userName,
                userAvatarUrl = tenantState.userAvatarUrl,
                isDarkMode = isDarkMode,
                onToggleTheme = onToggleTheme,
                onProfileClick = {
                    onNavigateToDestination(MainDestination.SETTINGS, false, false)
                }
            )
        },
        floatingActionButton = {
            // if (quickGroups.isNotEmpty()) {
            FloatingActionButton(
                onClick = { onQuickPanelExpandedChange(true) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.List,
                        contentDescription = "میانبرها",
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = "منو",
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center
                    )
                }
            }
            //}
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                if (metrics.lowStockCount > 0) {
                    RestoCard(
                        containerColor = RestoTheme.colors.warningContainer,
                        onClick = {
                            onNavigateToDestination(MainDestination.INVENTORY, false, true)
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = RestoTheme.colors.warning,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(RestoSpacing.sm))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.low_stock_warning_banner),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = RestoTheme.colors.warning
                                )
                                Text(
                                    text = "${PersianFormatter.toPersianDigits(metrics.lowStockCount)} کالا رو به اتمام است؛ نیاز به شارژ موجودی دارید.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            item {
                val formattedNetProfit =
                    "${PersianFormatter.formatTomans(metrics.netProfit)} $currencyUnit"
                val displayOrdersCount = metrics.totalSalesCount
                val formattedOrdersCount = PersianFormatter.toPersianDigits(displayOrdersCount)

                val isNetProfitPositive = metrics.netProfitTrendPercent >= 0
                val isTotalOrdersPositive = metrics.ordersTrendPercent >= 0

                val ordersTrendStr = formatTrendPercentage(metrics.ordersTrendPercent)
                val netProfitTrendStr = formatTrendPercentage(metrics.netProfitTrendPercent)

                DashboardStatCardsRow(
                    netProfitValue = formattedNetProfit,
                    netProfitTrend = netProfitTrendStr,
                    isNetProfitPositive = isNetProfitPositive,
                    totalOrdersValue = formattedOrdersCount,
                    totalOrdersTrend = ordersTrendStr,
                    isTotalOrdersPositive = isTotalOrdersPositive
                )
            }

            item {
                val displayRevenue =
                    if (metrics.totalRevenue > 0) metrics.totalRevenue else metrics.todayRevenue
                val formattedRevenue =
                    "${PersianFormatter.formatTomans(displayRevenue)} $currencyUnit"
                val revenueTrendStr = formatTrendPercentage(metrics.revenueTrendPercent)

                Box(
                    modifier = Modifier.clickable {
                        onNavigateToDestination(
                            MainDestination.REPORTS,
                            false,
                            false
                        )
                    },
                ) {
                    DashboardRevenueCard(
                        revenueValue = formattedRevenue,
                        trendText = revenueTrendStr,
                        isPositiveTrend = metrics.revenueTrendPercent >= 0
                    )
                }
            }

            item {
                DashboardRecentOrders(
                    orders = recentSalesOrders.take(5),
                    currencySymbol = currencyUnit,
                    isLoading = isLoading,
                    onSeeAllClick = {
                        onNavigateToDestination(MainDestination.ORDERS, false, false)
                    },
                    onOrderClick = {
                        onNavigateToDestination(MainDestination.ORDERS, false, false)
                    }
                )
            }

            item {
                DashboardFinancialActivity(
                    ledgerEntries = ledgerEntries,
                    currencyUnit = currencyUnit,
                    isLoading = isLoading,
                    onNewEntryClick = onOpenRecordEntryDialog
                )
            }
        }

        if (quickGroups.isNotEmpty()) {
            DashboardQuickSheet(
                isOpen = isQuickPanelExpanded,
                onDismiss = { onQuickPanelExpandedChange(false) },
                primaryLabel = stringResource(R.string.quick_new_manual_order),
                onPrimaryClick = { onNavigateToDestination(MainDestination.POS, false, false) },
                groups = quickGroups
            )
        }
    }

    if (isRecordEntryDialogOpen) {
        ModernRecordEntryDialog(
            inflowCategories = inflowCategories,
            outflowCategories = outflowCategories,
            onSaveCategory = onSaveCategory,
            onDeleteCategory = onDeleteCategory,
            onSubmit = onRecordLedgerEntry,
            onDismiss = onCloseRecordEntryDialog,
            currencyUnit = currencyUnit,
            confirmLoading = isSaving
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModernRecordEntryDialog(
    inflowCategories: List<String> = emptyList(),
    outflowCategories: List<String> = emptyList(),
    onSaveCategory: (isCredit: Boolean, categoryName: String) -> Unit = { _, _ -> },
    onDeleteCategory: (isCredit: Boolean, categoryName: String) -> Unit = { _, _ -> },
    onSubmit: (type: LedgerType, category: LedgerCategory, amount: Double, description: String) -> Unit,
    onDismiss: () -> Unit,
    currencyUnit: String,
    confirmLoading: Boolean = false
) {
    var selectedType by remember { mutableStateOf(LedgerType.CREDIT) }
    var selectedCategoryText by remember { mutableStateOf("") }
    var newCategoryInputText by remember { mutableStateOf("") }
    var isAddingNewCategory by remember { mutableStateOf(false) }
    var dropdownExpanded by remember { mutableStateOf(false) }

    var amountText by remember { mutableStateOf("") }
    var descriptionText by remember { mutableStateOf("") }

    val isCredit = selectedType == LedgerType.CREDIT
    val currentCategoryList = if (isCredit) inflowCategories else outflowCategories

    LaunchedEffect(selectedType, currentCategoryList) {
        if (selectedCategoryText.isBlank() && currentCategoryList.isNotEmpty()) {
            selectedCategoryText = currentCategoryList.first()
        }
    }

    RestoDialog(
        title = stringResource(R.string.record_transaction_title),
        confirmText = stringResource(R.string.record_final_btn),
        confirmLoading = confirmLoading,
        onConfirm = {
            val amt = PersianFormatter.parsePrice(amountText)
            val categoryName = if (isAddingNewCategory) {
                newCategoryInputText.trim()
            } else {
                selectedCategoryText.trim()
            }.ifBlank { if (isCredit) "ورود نقدینگی" else "خروج نقدینگی" }

            // ذخیره همیشگی دسته‌بندی جدید در DataStore برای استفاده‌های بعدی
            if (categoryName.isNotBlank()) {
                onSaveCategory(isCredit, categoryName)
            }

            val finalDesc = if (descriptionText.isNotBlank()) {
                "$categoryName - ${descriptionText.trim()}"
            } else {
                categoryName
            }
            val ledgerCategory = if (isCredit) LedgerCategory.CASH_IN else LedgerCategory.EXPENSE

            if (amt > 0) {
                onSubmit(selectedType, ledgerCategory, amt, finalDesc)
            }
        },
        confirmEnabled = PersianFormatter.parsePrice(amountText) > 0,
        onDismissRequest = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(RestoSpacing.md)) {
            // 1. انتخاب نوع سند (+ ورود نقدینگی / - خروج نقدینگی)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(RestoSpacing.sm)
            ) {
                RestoButton(
                    text = stringResource(R.string.income_inflow),
                    onClick = {
                        selectedType = LedgerType.CREDIT
                        isAddingNewCategory = false
                    },
                    variant = if (selectedType == LedgerType.CREDIT) RestoButtonVariant.Primary else RestoButtonVariant.Outlined,
                    modifier = Modifier.weight(1f)
                )

                RestoButton(
                    text = stringResource(R.string.expense_outflow),
                    onClick = {
                        selectedType = LedgerType.DEBIT
                        isAddingNewCategory = false
                    },
                    variant = if (selectedType == LedgerType.DEBIT) RestoButtonVariant.Destructive else RestoButtonVariant.Outlined,
                    modifier = Modifier.weight(1f)
                )
            }

            // 2. Dropdown منوی کشویی انتخاب دسته‌بندی با امکان حذف هر آیتم
            if (!isAddingNewCategory) {
                ExposedDropdownMenuBox(
                    expanded = dropdownExpanded,
                    onExpandedChange = { dropdownExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedCategoryText.ifBlank { "انتخاب دسته‌بندی..." },
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("دسته‌بندی (انتخاب یا حذف)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                        shape = RestoShapes.medium,
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )

                    ExposedDropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { dropdownExpanded = false }
                    ) {
                        currentCategoryList.forEach { cat ->
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = cat,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (selectedCategoryText == cat) FontWeight.Bold else FontWeight.Normal,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = {
                                                onDeleteCategory(isCredit, cat)
                                                if (selectedCategoryText == cat) {
                                                    selectedCategoryText = ""
                                                }
                                            },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "حذف دسته‌بندی",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    selectedCategoryText = cat
                                    dropdownExpanded = false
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
                                        text = "تعریف دسته‌بندی جدید",
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            },
                            onClick = {
                                dropdownExpanded = false
                                isAddingNewCategory = true
                                newCategoryInputText = ""
                            }
                        )
                    }
                }
            } else {
                // فیلد اختصاصی تعریف دسته‌بندی جدید
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RestoTextField(
                        value = newCategoryInputText,
                        onValueChange = { newCategoryInputText = it },
                        label = "نام دسته‌بندی جدید",
                        placeholder = "مثلاً: تزریق سرمایه، وام، اجاره...",
                        modifier = Modifier.weight(1f)
                    )

                    RestoButton(
                        text = "لیست",
                        onClick = { isAddingNewCategory = false },
                        variant = RestoButtonVariant.Outlined,
                        compact = true
                    )
                }
            }

            // مبلغ تراکنش
            RestoTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch in '۰'..'۹' } },
                visualTransformation = com.braveboy.resto.util.ThousandsSeparatorVisualTransformation(
                    true
                ),
                label = "${stringResource(R.string.expense_amount_label)} ($currencyUnit)",
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                placeholder = "0"
            )

            // توضیحات اختیاری
            RestoTextField(
                value = descriptionText,
                onValueChange = { descriptionText = it },
                label = stringResource(R.string.notes_description_label),
                placeholder = "توضیحات اختیاری...",
                singleLine = false,
                maxLines = 2
            )
        }
    }
}

private fun formatTrendPercentage(percent: Double): String {
    val rounded = Math.round(percent)
    val absVal = PersianFormatter.toPersianDigits(Math.abs(rounded).toInt())
    return if (rounded > 0) "$absVal٪" else if (rounded < 0) "$absVal٪" else "۰٪"
}

@Preview(showBackground = true)
@Composable
fun DashboardScreenPreview() {
    RestoTheme {
        DashboardScreenContent(
            tenantState = TenantState(
                userName = "ایران علوی",
                language = "fa"
            ),
            metrics = MetricsSummary(
                todayRevenue = 0.0,
                todaySalesCount = 0,
                netProfit = 0.0,
                lowStockCount = 0
            ),
            ledgerEntries = emptyList(),
            isRecordEntryDialogOpen = false,
            snackBarMessage = null
        )
    }
}
