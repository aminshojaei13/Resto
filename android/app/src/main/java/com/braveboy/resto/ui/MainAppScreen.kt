package com.braveboy.resto.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Domain
import androidx.compose.material.icons.rounded.Inventory
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.viewmodel.compose.viewModel
import com.braveboy.resto.R
import com.braveboy.resto.data.model.TenantState
import com.braveboy.resto.di.AppContainer
import com.braveboy.resto.ui.components.RestoBottomNav
import com.braveboy.resto.ui.customer.CustomerScreen
import com.braveboy.resto.ui.customer.CustomerViewModel
import com.braveboy.resto.ui.dashboard.DashboardScreen
import com.braveboy.resto.ui.dashboard.DashboardViewModel
import com.braveboy.resto.ui.expenses.ExpensesScreen
import com.braveboy.resto.ui.expenses.ExpensesViewModel
import com.braveboy.resto.ui.inventory.InventoryScreen
import com.braveboy.resto.ui.inventory.InventoryViewModel
import com.braveboy.resto.ui.messages.MessagesScreen
import com.braveboy.resto.ui.messages.MessagesViewModel
import com.braveboy.resto.ui.orders.SalesOrdersScreen
import com.braveboy.resto.ui.orders.SalesOrdersViewModel
import com.braveboy.resto.ui.pos.PosScreen
import com.braveboy.resto.ui.pos.PosViewModel
import com.braveboy.resto.ui.purchases.PurchasesScreen
import com.braveboy.resto.ui.purchases.PurchasesViewModel
import com.braveboy.resto.ui.reports.ReportsScreen
import com.braveboy.resto.ui.reports.ReportsViewModel
import com.braveboy.resto.ui.components.RestoButtonVariant
import com.braveboy.resto.ui.components.RestoDialog
import com.braveboy.resto.ui.settings.SettingsScreen
import com.braveboy.resto.ui.supplier.SupplierScreen
import com.braveboy.resto.ui.supplier.SupplierViewModel
import com.braveboy.resto.ui.tenant.TenantSwitcherModal
import com.braveboy.resto.ui.theme.RestoShapes
import com.braveboy.resto.ui.theme.RestoSpacing
import com.braveboy.resto.util.LocalBackupManager
import com.braveboy.resto.util.PersianFormatter.toPersianDigits
import kotlinx.coroutines.launch

enum class MainDestination(
    val title: String,
    val titleFa: String,
    val icon: ImageVector
) {
    ACCOUNTING("Dashboard", "داشبورد", Icons.Rounded.Assessment),
    REPORTS("Reports", "گزارش‌ها", Icons.Rounded.Assessment),
    ORDERS("Orders", "سفارش‌ها", Icons.AutoMirrored.Rounded.ReceiptLong),
    INVENTORY("Inventory", "موجودی", Icons.Rounded.Inventory),
    POS("New Sale", "ثبت سفارش", Icons.Rounded.PointOfSale),
    MESSAGES("Social Orders", "سفارش پیامکی", Icons.AutoMirrored.Rounded.Message),
    PURCHASES("Purchases", "خرید و تأمین", Icons.Rounded.ShoppingBag),
    CUSTOMERS("Customers", "مشتریان", Icons.Rounded.People),
    SUPPLIERS("Suppliers", "تأمین‌کنندگان", Icons.Rounded.Domain),
    EXPENSES("Expenses", "هزینه‌های جاری", Icons.Rounded.Payments),
    SETTINGS("Settings", "تنظیمات", Icons.Rounded.Settings)
}

private val navigationStackSaver = listSaver<List<MainDestination>, String>(
    save = { stack -> stack.map { it.name } },
    restore = { names -> names.map { MainDestination.valueOf(it) } }
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MainAppScreen(
    modifier: Modifier = Modifier,
    appContainer: AppContainer,
    initialSharedText: String? = null
) {
    // Navigation stack state (defaults to Dashboard)
    // rememberSaveable keeps the current tab across rotation (P2-01).
    var navigationStack by rememberSaveable(stateSaver = navigationStackSaver) {
        mutableStateOf(listOf(MainDestination.ACCOUNTING))
    }
    val currentDestination = navigationStack.lastOrNull() ?: MainDestination.ACCOUNTING

    val snackbarHostState = remember { SnackbarHostState() }
    var isTenantSwitcherOpen by remember { mutableStateOf(false) }
    var isMoreMenuOpen by remember { mutableStateOf(false) }
    var showUnsyncedLogoutWarningDialog by remember { mutableStateOf(false) }
    var showLogoutConfirmDialog by remember { mutableStateOf(false) }

    fun navigateTo(destination: MainDestination) {
        navigationStack = if (destination == MainDestination.ACCOUNTING) {
            listOf(MainDestination.ACCOUNTING)
        } else {
            navigationStack.filter { it != destination } + destination
        }
    }

    fun navigateBack() {
        if (isMoreMenuOpen) {
            isMoreMenuOpen = false
        } else if (isTenantSwitcherOpen) {
            isTenantSwitcherOpen = false
        } else if (currentDestination != MainDestination.ACCOUNTING) {
            // Back returns straight to Dashboard instead of walking visit history (P2-01).
            navigationStack = listOf(MainDestination.ACCOUNTING)
        }
    }

    val isBackHandlerEnabled =
        isMoreMenuOpen || isTenantSwitcherOpen || currentDestination != MainDestination.ACCOUNTING

    BackHandler(enabled = isBackHandlerEnabled) {
        navigateBack()
    }

    val coroutineScope = rememberCoroutineScope()
    val tenantState by appContainer.tenantRepository.getTenantState()
        .collectAsState(initial = TenantState())
    val syncStatus by appContainer.syncManager.syncState
        .collectAsState()
    val unsyncedCount by appContainer.syncManager.unsyncedCount
        .collectAsState(initial = 0)
    val isDarkMode by appContainer.tenantPreferences.isDarkMode
        .collectAsState(initial = true)
    val defaultTaxRate by appContainer.tenantPreferences.defaultTaxRate
        .collectAsState(initial = 0.0)
    val layoutDirection = LayoutDirection.Rtl

    LaunchedEffect(initialSharedText) {
        if (!initialSharedText.isNullOrBlank()) {
            navigateTo(MainDestination.MESSAGES)
        }
    }

    val posViewModel: PosViewModel = viewModel(
        factory = PosViewModel.Factory(
            appContainer.tenantRepository,
            appContainer.productRepository,
            appContainer.cartRepository,
            appContainer.salesOrderRepository,
            appContainer.customerRepository,
            appContainer.saleService,
            appContainer.tenantPreferences
        )
    )

    val inventoryViewModel: InventoryViewModel = viewModel(
        factory = InventoryViewModel.Factory(
            appContainer.tenantRepository,
            appContainer.productRepository,
            appContainer.stockInService
        )
    )

    val customerViewModel: CustomerViewModel = viewModel(
        factory = CustomerViewModel.Factory(
            appContainer.tenantRepository,
            appContainer.customerRepository
        )
    )

    val supplierViewModel: SupplierViewModel = viewModel(
        factory = SupplierViewModel.Factory(
            appContainer.tenantRepository,
            appContainer.supplierRepository
        )
    )

    val purchasesViewModel: PurchasesViewModel = viewModel(
        factory = PurchasesViewModel.Factory(
            appContainer.tenantRepository,
            appContainer.purchaseRepository,
            appContainer.supplierRepository,
            appContainer.productRepository,
            appContainer.purchaseService
        )
    )

    val expensesViewModel: ExpensesViewModel = viewModel(
        factory = ExpensesViewModel.Factory(
            appContainer.tenantRepository,
            appContainer.expenseRepository
        )
    )

    val messagesViewModel: MessagesViewModel = viewModel(
        factory = MessagesViewModel.Factory(
            appContainer.tenantRepository,
            appContainer.messageRepository,
            appContainer.salesOrderRepository,
            appContainer.customerRepository,
            appContainer.productRepository,
            appContainer.tenantPreferences
        )
    )

    val salesOrdersViewModel: SalesOrdersViewModel = viewModel(
        factory = SalesOrdersViewModel.Factory(
            appContainer.tenantRepository,
            appContainer.salesOrderRepository
        )
    )

    val dashboardViewModel: DashboardViewModel = viewModel(
        factory = DashboardViewModel.Factory(
            appContainer.tenantRepository,
            appContainer.ledgerRepository,
            appContainer.productRepository,
            appContainer.supplierRepository,
            appContainer.salesOrderRepository,
            appContainer.accountingReportRepository
        )
    )

    val reportsViewModel: ReportsViewModel = viewModel(
        factory = ReportsViewModel.Factory(
            appContainer.tenantRepository,
            appContainer.salesOrderRepository,
            appContainer.productRepository,
            appContainer.expenseRepository,
            appContainer.purchaseRepository,
            appContainer.customerRepository,
            appContainer.accountingReportRepository
        )
    )

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        // وقتی کیبورد باز است نوار پایین مخفی می‌شود تا روی فرم‌ها نیفتد؛ کیبورد فقط یک‌بار (روی محتوا) padding می‌گیرد
        val isImeVisible = WindowInsets.isImeVisible
        Scaffold(
            modifier = modifier.fillMaxSize(),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!isImeVisible) {
                    RestoBottomNav(
                        currentDestination = currentDestination,
                        onDestinationSelected = { navigateTo(it) },
                        onMoreClick = { isMoreMenuOpen = true }
                    )
                }
            }
        ) { innerPadding ->
            // در تبلت محتوا عرض حداکثر 720dp دارد و وسط‌چین می‌شود (P2-09)
            Box(
                modifier = Modifier
                    .padding(bottom = innerPadding.calculateBottomPadding())
                    .fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxSize()
                        .imePadding()
                ) {
                    AnimatedContent(
                        targetState = currentDestination,
                        transitionSpec = {
                            val isForward = targetState.ordinal >= initialState.ordinal
                            (fadeIn(tween(300)) + slideInHorizontally(tween(300)) { width -> if (isForward) width / 4 else -width / 4 })
                                .togetherWith(fadeOut(tween(300)) + slideOutHorizontally(tween(300)) { width -> if (isForward) -width / 4 else width / 4 })
                        },
                        label = "ScreenTransition"
                    ) { destination ->
                        when (destination) {
                            MainDestination.ACCOUNTING -> {
                                DashboardScreen(
                                    viewModel = dashboardViewModel,
                                    tenantPreferences = appContainer.tenantPreferences,
                                    onNavigateToDestination = { dest, openAddProduct ->
                                        if (openAddProduct) {
                                            inventoryViewModel.openAddProductDialog()
                                        }
                                        navigateTo(dest)
                                    }
                                )
                            }

                            MainDestination.REPORTS -> {
                                ReportsScreen(
                                    viewModel = reportsViewModel,
                                    onBackClick = { navigateBack() }
                                )
                            }

                            MainDestination.ORDERS -> {
                                SalesOrdersScreen(
                                    viewModel = salesOrdersViewModel,
                                    onBackClick = { navigateBack() }
                                )
                            }

                            MainDestination.INVENTORY -> {
                                InventoryScreen(
                                    viewModel = inventoryViewModel,
                                    onBackClick = { navigateBack() }
                                )
                            }

                            MainDestination.POS -> {
                                PosScreen(
                                    viewModel = posViewModel,
                                    onNavigateToTenantSwitch = { isTenantSwitcherOpen = true },
                                    onBackClick = { navigateBack() }
                                )
                            }

                            MainDestination.MESSAGES -> {
                                MessagesScreen(
                                    viewModel = messagesViewModel,
                                    initialSharedText = initialSharedText,
                                    onBackClick = { navigateBack() }
                                )
                            }

                            MainDestination.PURCHASES -> {
                                PurchasesScreen(
                                    viewModel = purchasesViewModel,
                                    onBackClick = { navigateBack() }
                                )
                            }

                            MainDestination.CUSTOMERS -> {
                                CustomerScreen(
                                    viewModel = customerViewModel,
                                    onBackClick = { navigateBack() }
                                )
                            }

                            MainDestination.SUPPLIERS -> {
                                SupplierScreen(
                                    viewModel = supplierViewModel,
                                    onBackClick = { navigateBack() }
                                )
                            }

                            MainDestination.EXPENSES -> {
                                ExpensesScreen(
                                    viewModel = expensesViewModel,
                                    onBackClick = { navigateBack() }
                                )
                            }

                            MainDestination.SETTINGS -> {
                                var isBackupInProgress by remember { mutableStateOf(false) }
                                val context = LocalContext.current

                                SettingsScreen(
                                    tenantState = tenantState,
                                    syncStatus = syncStatus,
                                    unsyncedCount = unsyncedCount,
                                    isDarkMode = isDarkMode,
                                    isBackupInProgress = isBackupInProgress,
                                    currentTaxRate = defaultTaxRate,
                                    onUpdateTaxRate = { rate ->
                                        coroutineScope.launch {
                                            appContainer.tenantPreferences.setDefaultTaxRate(rate)
                                        }
                                    },
                                    onToggleTheme = {
                                        coroutineScope.launch {
                                            appContainer.tenantPreferences.setDarkMode(!isDarkMode)
                                        }
                                    },
                                    onExportBackupToUri = { uri ->
                                        coroutineScope.launch {
                                            isBackupInProgress = true
                                            val success = LocalBackupManager.writeBackupToUri(
                                                context = context,
                                                uri = uri,
                                                database = appContainer.database,
                                                tenantPreferences = appContainer.tenantPreferences
                                            )
                                            isBackupInProgress = false
                                            if (success) {
                                                Toast.makeText(context, "فایل پشتیبان با موفقیت ذخیره شد.", Toast.LENGTH_LONG).show()
                                            } else {
                                                Toast.makeText(context, "خطا در ایجاد و ذخیره فایل پشتیبان.", Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    },
                                    onRestoreBackupFromUri = { uri ->
                                        coroutineScope.launch {
                                            isBackupInProgress = true
                                            val result = LocalBackupManager.restoreBackupFromUri(
                                                context = context,
                                                uri = uri,
                                                database = appContainer.database
                                            )
                                            isBackupInProgress = false
                                            result.fold(
                                                // پیام در اسنک‌بار داخل برنامه (بالای نوار پایین) نمایش داده می‌شود (P3-08)
                                                onSuccess = { summary ->
                                                    val msg = "بازگردانی اطلاعات با موفقیت انجام شد:\n" +
                                                            "کالاها: ${summary.productsCount} | سفارش‌ها: ${summary.salesOrdersCount} | مشتریان: ${summary.customersCount} | تأمین‌کنندگان: ${summary.suppliersCount} | خریدها: ${summary.purchasesCount} | هزینه‌ها: ${summary.expensesCount}"
                                                    snackbarHostState.showSnackbar(msg)
                                                },
                                                onFailure = { error ->
                                                    snackbarHostState.showSnackbar(error.localizedMessage ?: "خطا در بازگردانی فایل پشتیبان")
                                                }
                                            )
                                        }
                                    },
                                    onOpenTenantSwitcher = { isTenantSwitcherOpen = true },
                                    onBackClick = { navigateBack() },
                                    onLogout = {
                                        if (unsyncedCount > 0) {
                                            showUnsyncedLogoutWarningDialog = true
                                        } else {
                                            showLogoutConfirmDialog = true
                                        }
                                    },
                                    onTriggerSync = {
                                        coroutineScope.launch {
                                            appContainer.syncManager.triggerSync(tenantState.activeOrgId)
                                        }
                                    }
                                )
                            }
                        }
                    }
            
                }
            }

        }

        // Secondary Modules Bottom Sheet
        if (isMoreMenuOpen) {
            ModalBottomSheet(
                onDismissRequest = { isMoreMenuOpen = false },
                shape = RestoShapes.extraLarge,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentWindowInsets = { BottomSheetDefaults.windowInsets }
            ) {
                Column(
                    modifier = Modifier
                        .padding(RestoSpacing.lg)
                        .fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.business_operations_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.business_operations_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(RestoSpacing.md))

                    val secondaryDestinations = listOf(
                        MainDestination.REPORTS,
                        MainDestination.PURCHASES,
                        MainDestination.CUSTOMERS,
                        MainDestination.SUPPLIERS,
                        MainDestination.EXPENSES,
                        MainDestination.MESSAGES,
                        MainDestination.SETTINGS
                    )

                    // محدود به درصدی از ارتفاع صفحه تا در لندسکیپ هم بخش‌های پایین قابل اسکرول باشند (P2-06)
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(RestoSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(RestoSpacing.sm),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = LocalConfiguration.current.screenHeightDp.dp * 0.7f)
                    ) {
                        items(secondaryDestinations) { dest ->
                            val isSelected = currentDestination == dest
                            Card(
                                onClick = {
                                    navigateTo(dest)
                                    isMoreMenuOpen = false
                                },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer
                                ),
                                shape = RestoShapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(RestoSpacing.md),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = dest.icon,
                                        contentDescription = null,
                                        tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(RestoSpacing.sm))
                                    Text(
                                        text = dest.titleFa,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(2) }) {
                            Card(
                                onClick = {
                                    isMoreMenuOpen = false
                                    isTenantSwitcherOpen = true
                                },
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                                ),
                                shape = RestoShapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(RestoSpacing.md),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Storefront,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Spacer(modifier = Modifier.width(RestoSpacing.sm))
                                    Text(
                                        text = stringResource(R.string.switch_tenant),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(RestoSpacing.xl))
                }
            }
        }

        if (isTenantSwitcherOpen) {
            TenantSwitcherModal(
                tenantRepository = appContainer.tenantRepository,
                onDismiss = { isTenantSwitcherOpen = false }
            )
        }

        // Dialog 1: Unsynced Local Data Warning Dialog
        if (showUnsyncedLogoutWarningDialog) {
            RestoDialog(
                title = "هشدار داده‌های همگام‌سازی‌نشده",
                confirmText = "تأیید و ادامه به خروج",
                confirmVariant = RestoButtonVariant.Destructive,
                dismissText = "انصراف",
                onConfirm = {
                    showUnsyncedLogoutWarningDialog = false
                    showLogoutConfirmDialog = true
                },
                onDismissRequest = { showUnsyncedLogoutWarningDialog = false }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(RestoSpacing.xs)) {
                    Text(
                        text = "تعداد ${toPersianDigits(unsyncedCount)} مورد سفارش/فاکتور همگام‌سازی‌نشده در این دستگاه ثبت شده است.",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(RestoSpacing.xxs))
                    Text(
                        text = "در صورت خروج از حساب کاربری، اطلاعات ذخیره‌نشده و همگام‌سازی‌نشده پاک خواهند شد. آیا از خروج اطمینان دارید؟",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Dialog 2: Final Logout Confirmation Dialog
        if (showLogoutConfirmDialog) {
            RestoDialog(
                title = "خروج از حساب کاربری",
                confirmText = "خروج از حساب",
                confirmVariant = RestoButtonVariant.Destructive,
                dismissText = "انصراف",
                onConfirm = {
                    showLogoutConfirmDialog = false
                    coroutineScope.launch {
                        appContainer.authRepository.logout()
                    }
                },
                onDismissRequest = { showLogoutConfirmDialog = false }
            ) {
                Text(
                    text = "آیا از خروج از حساب کاربری مطمئن هستید؟",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
