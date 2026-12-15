package com.braveboy.resto.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Domain
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Inventory
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import com.braveboy.resto.R
import com.braveboy.resto.data.local.datastore.TenantPreferences
import com.braveboy.resto.data.local.db.AppDatabase
import com.braveboy.resto.data.model.TenantState
import com.braveboy.resto.data.repository.AuthRepository
import com.braveboy.resto.data.repository.LedgerRepository
import com.braveboy.resto.data.repository.ProductRepository
import com.braveboy.resto.data.repository.SalesOrderRepository
import com.braveboy.resto.data.repository.TenantRepository
import com.braveboy.resto.data.sync.SyncManager
import com.braveboy.resto.ui.MainDestination.valueOf
import com.braveboy.resto.ui.components.RestoBottomNav
import com.braveboy.resto.ui.components.RestoButtonVariant
import com.braveboy.resto.ui.components.RestoDialog
import com.braveboy.resto.ui.customer.CustomerScreen
import com.braveboy.resto.ui.customer.CustomerViewModel
import com.braveboy.resto.ui.dashboard.DashboardScreen
import com.braveboy.resto.ui.dashboard.DashboardViewModel
import com.braveboy.resto.ui.dashboard.components.DashboardQuickAction
import com.braveboy.resto.ui.dashboard.components.DashboardQuickActionGroup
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
import com.braveboy.resto.ui.settings.SettingsScreen
import com.braveboy.resto.ui.supplier.SupplierScreen
import com.braveboy.resto.ui.supplier.SupplierViewModel
import com.braveboy.resto.ui.tenant.TenantSwitcherModal
import com.braveboy.resto.ui.theme.RestoSpacing
import com.braveboy.resto.domain.treasury.PartyType
import com.braveboy.resto.ui.treasury.BankAccountsScreen
import com.braveboy.resto.ui.treasury.BankAccountsViewModel
import com.braveboy.resto.ui.treasury.BankSmsScreen
import com.braveboy.resto.ui.treasury.BankSmsViewModel
import com.braveboy.resto.ui.treasury.ChequesScreen
import com.braveboy.resto.ui.treasury.ChequesAndCreditsViewModel
import com.braveboy.resto.ui.treasury.CreditsScreen
import com.braveboy.resto.ui.treasury.PartyStatementScreen
import com.braveboy.resto.ui.treasury.PartyStatementViewModel
import com.braveboy.resto.util.ImageStorageManager
import com.braveboy.resto.util.DueReminderNotifier
import com.braveboy.resto.util.DueReminderScheduler
import com.braveboy.resto.util.LocalBackupManager
import com.braveboy.resto.util.PersianFormatter.toPersianDigits
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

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
    BANK_ACCOUNTS("Bank Accounts", "حساب‌ها و نقدینگی", Icons.Rounded.AccountBalance),
    CHEQUES("Cheques", "چک‌ها", Icons.Rounded.EventNote),
    CREDITS("Credits", "نسیه و اقساط", Icons.AutoMirrored.Rounded.ReceiptLong),
    PARTY_STATEMENTS("Party Statements", "صورت‌حساب اشخاص", Icons.Rounded.AccountBalanceWallet),
    BANK_SMS("Bank SMS", "پیامک بانکی", Icons.Rounded.Sms),
    SETTINGS("Settings", "تنظیمات", Icons.Rounded.Settings)
}

/** ترتیب بصری تب‌های نوار پایین از راست به چپ در چیدمان راست‌به‌چپ (RTL). */
private val bottomNavVisualOrder = listOf(
    MainDestination.ACCOUNTING,
    MainDestination.ORDERS,
    MainDestination.REPORTS,
    MainDestination.INVENTORY
)

private fun destinationVisualOrderIndex(destination: MainDestination): Int {
    val navIndex = bottomNavVisualOrder.indexOf(destination)
    return if (navIndex >= 0) navIndex else 100 + destination.ordinal
}

private val navigationStackSaver = listSaver(
    save = { stack -> stack.map { it.name } },
    restore = { names ->
        names.mapNotNull { runCatching { valueOf(it) }.getOrNull() }
            .ifEmpty { listOf(MainDestination.ACCOUNTING) }
    }
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MainAppScreen(
    modifier: Modifier = Modifier,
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
    var isQuickPanelExpanded by rememberSaveable { mutableStateOf(false) }
    var showUnsyncedLogoutWarningDialog by remember { mutableStateOf(false) }
    var showLogoutConfirmDialog by remember { mutableStateOf(false) }

    fun navigateTo(destination: MainDestination) {
        isQuickPanelExpanded = false
        navigationStack = if (destination == MainDestination.ACCOUNTING) {
            listOf(MainDestination.ACCOUNTING)
        } else {
            navigationStack.filter { it != destination } + destination
        }
    }

    fun navigateBack() {
        if (isQuickPanelExpanded) {
            isQuickPanelExpanded = false
        } else if (isTenantSwitcherOpen) {
            isTenantSwitcherOpen = false
        } else if ((currentDestination == MainDestination.PARTY_STATEMENTS || currentDestination == MainDestination.BANK_SMS) && navigationStack.size > 1) {
            navigationStack = navigationStack.dropLast(1)
        } else if (currentDestination != MainDestination.ACCOUNTING) {
            // Back returns straight to Dashboard instead of walking visit history (P2-01).
            navigationStack = listOf(MainDestination.ACCOUNTING)
        }
    }

    val isBackHandlerEnabled =
        isQuickPanelExpanded || isTenantSwitcherOpen || currentDestination != MainDestination.ACCOUNTING

    BackHandler(enabled = isBackHandlerEnabled) {
        navigateBack()
    }

    val syncManager: SyncManager = koinInject()
    val tenantPreferences: TenantPreferences = koinInject()
    val tenantRepository: TenantRepository = koinInject()
    val authRepository: AuthRepository = koinInject()
    val productRepository: ProductRepository = koinInject()
    val ledgerRepository: LedgerRepository = koinInject()
    val salesOrderRepository: SalesOrderRepository = koinInject()
    val database: AppDatabase = koinInject()

    val coroutineScope = rememberCoroutineScope()
    val tenantState by tenantRepository.getTenantState()
        .collectAsState(initial = TenantState())
    val unsyncedCount by syncManager.unsyncedCount
        .collectAsState(initial = 0)
    val defaultTaxRate by tenantPreferences.defaultTaxRate
        .collectAsState(initial = 0.0)
    val currencyUnit by tenantPreferences.currencyUnit
        .collectAsState(initial = "تومان")
    val layoutDirection = LayoutDirection.Rtl

    LaunchedEffect(initialSharedText) {
        if (!initialSharedText.isNullOrBlank()) {
            navigateTo(MainDestination.MESSAGES)
        }
    }

    val posViewModel: PosViewModel = koinViewModel()
    val inventoryViewModel: InventoryViewModel = koinViewModel()
    val customerViewModel: CustomerViewModel = koinViewModel()
    val supplierViewModel: SupplierViewModel = koinViewModel()
    val purchasesViewModel: PurchasesViewModel = koinViewModel()
    val expensesViewModel: ExpensesViewModel = koinViewModel()
    val messagesViewModel: MessagesViewModel = koinViewModel()
    val salesOrdersViewModel: SalesOrdersViewModel = koinViewModel()
    val dashboardViewModel: DashboardViewModel = koinViewModel()
    val reportsViewModel: ReportsViewModel = koinViewModel()
    val bankAccountsViewModel: BankAccountsViewModel = koinViewModel()
    val chequesAndCreditsViewModel: ChequesAndCreditsViewModel = koinViewModel()
    val partyStatementViewModel: PartyStatementViewModel = koinViewModel()
    val bankSmsViewModel: BankSmsViewModel = koinViewModel()

    val dueRemindersEnabled by tenantPreferences.dueRemindersEnabled.collectAsState(initial = true)
    val dueReminderLeadDays by tenantPreferences.dueReminderLeadDays.collectAsState(initial = 1)
    val imageStorageTreeUri by tenantPreferences.imageStorageTreeUri.collectAsState(initial = null)
    val imageStorageDisplayPath by tenantPreferences.imageStorageDisplayPath.collectAsState(initial = "")
    val hasDismissedStorageBackupNotice by tenantPreferences.hasDismissedStorageBackupNotice.collectAsState(initial = false)
    val lastBackupTimestamp by tenantPreferences.lastBackupTimestamp.collectAsState(initial = 0L)

    val rootContext = LocalContext.current
    LaunchedEffect(imageStorageTreeUri) {
        val parsedUri = imageStorageTreeUri?.let { runCatching { Uri.parse(it) }.getOrNull() }
        ImageStorageManager.setCachedStorageTreeUri(rootContext, parsedUri)
    }

    val dashboardQuickGroups = listOf(
        DashboardQuickActionGroup(
            title = "فروش",
            actions = listOf(
                DashboardQuickAction(
                    stringResource(R.string.quick_import_dropshipping),
                    MainDestination.MESSAGES.icon
                ) { navigateTo(MainDestination.MESSAGES) },
                DashboardQuickAction(
                    MainDestination.CUSTOMERS.titleFa,
                    MainDestination.CUSTOMERS.icon
                ) { navigateTo(MainDestination.CUSTOMERS) }
            )
        ),
        DashboardQuickActionGroup(
            title = "کالا و خرید",
            actions = listOf(
                DashboardQuickAction(
                    stringResource(R.string.quick_add_product),
                    Icons.Rounded.Add
                ) {
                    inventoryViewModel.openAddProductDialog()
                    navigateTo(MainDestination.INVENTORY)
                },
                DashboardQuickAction(
                    MainDestination.PURCHASES.titleFa,
                    MainDestination.PURCHASES.icon
                ) { navigateTo(MainDestination.PURCHASES) },
                DashboardQuickAction(
                    MainDestination.SUPPLIERS.titleFa,
                    MainDestination.SUPPLIERS.icon
                ) { navigateTo(MainDestination.SUPPLIERS) }
            )
        ),
        DashboardQuickActionGroup(
            title = "مالی",
            actions = listOf(
                DashboardQuickAction(
                    MainDestination.BANK_ACCOUNTS.titleFa,
                    MainDestination.BANK_ACCOUNTS.icon
                ) { navigateTo(MainDestination.BANK_ACCOUNTS) },
                DashboardQuickAction(
                    MainDestination.CHEQUES.titleFa,
                    MainDestination.CHEQUES.icon
                ) { navigateTo(MainDestination.CHEQUES) },
                DashboardQuickAction(
                    MainDestination.CREDITS.titleFa,
                    MainDestination.CREDITS.icon
                ) { navigateTo(MainDestination.CREDITS) },
                DashboardQuickAction(
                    MainDestination.PARTY_STATEMENTS.titleFa,
                    MainDestination.PARTY_STATEMENTS.icon
                ) {
                    partyStatementViewModel.openOverview(PartyType.CUSTOMER)
                    navigateTo(MainDestination.PARTY_STATEMENTS)
                },
                DashboardQuickAction(
                    MainDestination.BANK_SMS.titleFa,
                    MainDestination.BANK_SMS.icon
                ) { navigateTo(MainDestination.BANK_SMS) },
                DashboardQuickAction(
                    stringResource(R.string.quick_record_financial_doc),
                    Icons.Rounded.Payments
                ) {
                    isQuickPanelExpanded = false
                    dashboardViewModel.openRecordEntryDialog()
                },
                DashboardQuickAction(
                    MainDestination.EXPENSES.titleFa,
                    MainDestination.EXPENSES.icon
                ) { navigateTo(MainDestination.EXPENSES) }
            )
        ),
    )

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        val isImeVisible = WindowInsets.isImeVisible
        Scaffold(
            modifier = modifier.fillMaxSize(),
            snackbarHost = { com.braveboy.resto.ui.components.RestoSnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!isImeVisible) {
                    RestoBottomNav(
                        currentDestination = currentDestination,
                        onDestinationSelected = { navigateTo(it) }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                AnimatedContent(
                    targetState = currentDestination,
                    transitionSpec = {
                        val isRightToLeft =
                            destinationVisualOrderIndex(targetState) >= destinationVisualOrderIndex(initialState)
                        val duration = 340
                        val easing = FastOutSlowInEasing
                        if (isRightToLeft) {
                            (fadeIn(tween(duration, easing = easing)) +
                                    scaleIn(
                                        initialScale = 0.96f,
                                        animationSpec = tween(duration, easing = easing)
                                    ) +
                                    slideInHorizontally(tween(duration, easing = easing)) { width -> -width / 5 })
                                .togetherWith(
                                    fadeOut(tween(duration, easing = easing)) +
                                            slideOutHorizontally(tween(duration, easing = easing)) { width -> width }
                                ).apply {
                                    targetContentZIndex = -1f
                                }
                        } else {
                            (fadeIn(tween(duration, easing = easing)) +
                                    slideInHorizontally(tween(duration, easing = easing)) { width -> width })
                                .togetherWith(
                                    fadeOut(tween(duration, easing = easing)) +
                                            scaleOut(
                                                targetScale = 0.96f,
                                                animationSpec = tween(duration, easing = easing)
                                            ) +
                                            slideOutHorizontally(tween(duration, easing = easing)) { width -> -width / 5 }
                                ).apply {
                                    targetContentZIndex = 1f
                                }
                        }
                    },
                    label = "ScreenTransition"
                ) { destination ->
                    when (destination) {
                        MainDestination.ACCOUNTING -> {
                            DashboardScreen(
                                viewModel = dashboardViewModel,
                                tenantPreferences = tenantPreferences,
                                currencyUnit = currencyUnit,
                                quickGroups = dashboardQuickGroups,
                                isQuickPanelExpanded = isQuickPanelExpanded,
                                onQuickPanelExpandedChange = { isQuickPanelExpanded = it },
                                onNavigateToDestination = { dest, openAddProduct, openLowStockFilter ->
                                    if (openAddProduct) {
                                        inventoryViewModel.openAddProductDialog()
                                    }
                                    if (openLowStockFilter) {
                                        inventoryViewModel.filterLowStock(true)
                                    }
                                    navigateTo(dest)
                                }
                            )
                        }

                        MainDestination.REPORTS -> {
                            ReportsScreen(
                                viewModel = reportsViewModel,
                                currencyUnit = currencyUnit,
                                onBackClick = { navigateBack() }
                            )
                        }

                        MainDestination.ORDERS -> {
                            SalesOrdersScreen(
                                salesOrdersViewModel,
                                currencyUnit,
                                { navigateTo(MainDestination.POS) },
                                { navigateBack() }
                            )
                        }

                        MainDestination.INVENTORY -> {
                            InventoryScreen(
                                viewModel = inventoryViewModel,
                                currencyUnit = currencyUnit,
                                onNavigateToPurchases = { navigateTo(MainDestination.PURCHASES) },
                                onBackClick = { navigateBack() }
                            )
                        }

                        MainDestination.POS -> {
                            PosScreen(
                                viewModel = posViewModel,
                                currencyUnit = currencyUnit,
                                onNavigateToTenantSwitch = { isTenantSwitcherOpen = true },
                                onBackClick = { navigateBack() }
                            )
                        }

                        MainDestination.MESSAGES -> {
                            MessagesScreen(
                                viewModel = messagesViewModel,
                                currencyUnit = currencyUnit,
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
                                currencyUnit = currencyUnit,
                                onOpenCheques = { navigateTo(MainDestination.CHEQUES) },
                                onOpenCredits = { navigateTo(MainDestination.CREDITS) },
                                onOpenPartyStatement = { customer ->
                                    partyStatementViewModel.openParty(PartyType.CUSTOMER, customer.id)
                                    navigateTo(MainDestination.PARTY_STATEMENTS)
                                },
                                onOpenAllCustomersStatus = {
                                    partyStatementViewModel.openOverview(PartyType.CUSTOMER)
                                    navigateTo(MainDestination.PARTY_STATEMENTS)
                                },
                                onBackClick = { navigateBack() }
                            )
                        }

                        MainDestination.SUPPLIERS -> {
                            SupplierScreen(
                                viewModel = supplierViewModel,
                                currencyUnit = currencyUnit,
                                onOpenCheques = { navigateTo(MainDestination.CHEQUES) },
                                onOpenCredits = { navigateTo(MainDestination.CREDITS) },
                                onOpenPartyStatement = { supplier ->
                                    partyStatementViewModel.openParty(PartyType.SUPPLIER, supplier.id)
                                    navigateTo(MainDestination.PARTY_STATEMENTS)
                                },
                                onOpenAllSuppliersStatus = {
                                    partyStatementViewModel.openOverview(PartyType.SUPPLIER)
                                    navigateTo(MainDestination.PARTY_STATEMENTS)
                                },
                                onBackClick = { navigateBack() }
                            )
                        }

                        MainDestination.EXPENSES -> {
                            ExpensesScreen(
                                viewModel = expensesViewModel,
                                currencyUnit = currencyUnit,
                                onBackClick = { navigateBack() }
                            )
                        }

                        MainDestination.BANK_ACCOUNTS -> {
                            BankAccountsScreen(
                                viewModel = bankAccountsViewModel,
                                currencyUnit = currencyUnit,
                                showStorageBackupNotice = !hasDismissedStorageBackupNotice && imageStorageTreeUri.isNullOrBlank(),
                                onDismissStorageBackupNotice = {
                                    coroutineScope.launch {
                                        tenantPreferences.setHasDismissedStorageBackupNotice(true)
                                    }
                                },
                                onOpenSettingsForBackup = { navigateTo(MainDestination.SETTINGS) },
                                onNavigateToCheques = { navigateTo(MainDestination.CHEQUES) },
                                onNavigateToCredits = { navigateTo(MainDestination.CREDITS) },
                                onNavigateToBankSms = { navigateTo(MainDestination.BANK_SMS) },
                                onBackClick = { navigateBack() }
                            )
                        }

                        MainDestination.CHEQUES -> {
                            ChequesScreen(
                                viewModel = chequesAndCreditsViewModel,
                                currencyUnit = currencyUnit,
                                onOpenCredits = { navigateTo(MainDestination.CREDITS) },
                                onOpenPartyStatements = {
                                    partyStatementViewModel.openOverview(PartyType.CUSTOMER)
                                    navigateTo(MainDestination.PARTY_STATEMENTS)
                                },
                                onOpenBankSms = { navigateTo(MainDestination.BANK_SMS) },
                                onBackClick = { navigateBack() }
                            )
                        }

                        MainDestination.CREDITS -> {
                            CreditsScreen(
                                viewModel = chequesAndCreditsViewModel,
                                currencyUnit = currencyUnit,
                                onOpenCheques = { navigateTo(MainDestination.CHEQUES) },
                                onOpenPartyStatements = {
                                    partyStatementViewModel.openOverview(PartyType.CUSTOMER)
                                    navigateTo(MainDestination.PARTY_STATEMENTS)
                                },
                                onOpenBankSms = { navigateTo(MainDestination.BANK_SMS) },
                                onBackClick = { navigateBack() }
                            )
                        }

                        MainDestination.PARTY_STATEMENTS -> {
                            PartyStatementScreen(
                                viewModel = partyStatementViewModel,
                                currencyUnit = currencyUnit,
                                onNavigateToCheques = { navigateTo(MainDestination.CHEQUES) },
                                onNavigateToCredits = { navigateTo(MainDestination.CREDITS) },
                                onBackClick = { navigateBack() }
                            )
                        }

                        MainDestination.BANK_SMS -> {
                            BankSmsScreen(
                                viewModel = bankSmsViewModel,
                                onBackClick = { navigateBack() }
                            )
                        }

                        MainDestination.SETTINGS -> {
                            var isBackupInProgress by remember { mutableStateOf(false) }
                            val context = LocalContext.current

                            val productsList by productRepository.getProducts(tenantState.activeOrgId).collectAsState(initial = emptyList())
                            val ledgerList by ledgerRepository.getLedgerEntriesByStore(tenantState.activeOrgId, tenantState.activeStoreId).collectAsState(initial = emptyList())
                            val ordersList by salesOrderRepository.getAllOrdersByOrg(tenantState.activeOrgId).collectAsState(initial = emptyList())

                            val totalRecordsCount = productsList.size + ledgerList.size + ordersList.size
                            val hasExistingData = totalRecordsCount > 0

                            val avatarPickerLauncher = rememberLauncherForActivityResult(
                                contract = ActivityResultContracts.GetContent()
                            ) { uri: Uri? ->
                                if (uri != null) {
                                    val savedPath = com.braveboy.resto.util.ImageStorageManager.saveImageLocally(
                                        context = context,
                                        uri = uri,
                                        folderName = "avatars",
                                        fileName = "avatar_${System.currentTimeMillis()}"
                                    )
                                    if (!savedPath.isNullOrBlank()) {
                                        coroutineScope.launch {
                                            tenantRepository.setUserAvatarUrl(savedPath)
                                        }
                                    }
                                }
                            }

                            val storageStats = remember(isBackupInProgress, tenantState.activeOrgId) {
                                ImageStorageManager.getStorageStats(context)
                            }

                            SettingsScreen(
                                tenantState = tenantState,
                                isBackupInProgress = isBackupInProgress,
                                currentTaxRate = defaultTaxRate,
                                currentCurrencyUnit = currencyUnit,
                                hasExistingData = hasExistingData,
                                totalRecordsCount = totalRecordsCount,
                                imageStorageDisplayPath = imageStorageDisplayPath,
                                hasCustomStorageFolder = !imageStorageTreeUri.isNullOrBlank(),
                                receiptImagesCount = storageStats.receiptsAndChequesCount,
                                receiptImagesSizeLabel = ImageStorageManager.formatReadableBytes(storageStats.totalBytes),
                                lastBackupTimestamp = lastBackupTimestamp,
                                onAvatarClick = { avatarPickerLauncher.launch("image/*") },
                                onSelectImageStorageFolder = { treeUri ->
                                    coroutineScope.launch {
                                        ImageStorageManager.setCachedStorageTreeUri(context, treeUri)
                                        val display = ImageStorageManager.getTreeDisplayName(context, treeUri)
                                        tenantPreferences.setImageStorageLocation(treeUri.toString(), display)
                                        tenantPreferences.setHasDismissedStorageBackupNotice(true)
                                        val copied = ImageStorageManager.syncInternalImagesToTreeUri(context, treeUri)
                                        val msg = if (copied > 0) {
                                            "پوشه ذخیره تصاویر انتخاب شد و $copied تصویر به آن منتقل گردید"
                                        } else {
                                            "پوشه ذخیره تصاویر فیش و چک انتخاب شد"
                                        }
                                        snackbarHostState.showSnackbar(msg)
                                    }
                                },
                                onClearImageStorageFolder = {
                                    coroutineScope.launch {
                                        ImageStorageManager.setCachedStorageTreeUri(context, null)
                                        tenantPreferences.setImageStorageLocation(null, "")
                                    }
                                },
                                onSyncImagesToFolder = {
                                    val raw = imageStorageTreeUri ?: return@SettingsScreen
                                    coroutineScope.launch {
                                        isBackupInProgress = true
                                        val treeUri = Uri.parse(raw)
                                        val copied = ImageStorageManager.syncInternalImagesToTreeUri(context, treeUri)
                                        isBackupInProgress = false
                                        snackbarHostState.showSnackbar("$copied تصویر فیش و چک در پوشه انتخابی همگام‌سازی شد")
                                    }
                                },
                                onUpdateTaxRate = { rate ->
                                    coroutineScope.launch {
                                        tenantPreferences.setDefaultTaxRate(rate)
                                    }
                                },
                                onUpdateStoreName = { name ->
                                    coroutineScope.launch {
                                        tenantPreferences.setStoreName(name)
                                    }
                                },
                                onUpdateCurrencyUnit = { unit ->
                                    coroutineScope.launch {
                                        tenantPreferences.setCurrencyUnit(unit)
                                    }
                                },
                                onConvertDataAndCurrency = { targetUnit, multiplier ->
                                    coroutineScope.launch {
                                        tenantPreferences.setCurrencyUnit(targetUnit)
                                        tenantPreferences.setCurrencyRate(multiplier)
                                        convertAllDatabaseFinancialAmounts(database, productRepository, tenantState.activeOrgId, multiplier)
                                    }
                                },
                                onExportBackupToUri = { uri ->
                                    coroutineScope.launch {
                                        isBackupInProgress = true
                                        val outcome = LocalBackupManager.exportBackupToUriDetailed(
                                            context = context,
                                            uri = uri,
                                            database = database,
                                            tenantPreferences = tenantPreferences
                                        )
                                        isBackupInProgress = false
                                        if (outcome.success) {
                                            val sizeLabel = ImageStorageManager.formatReadableBytes(outcome.fileSizeBytes)
                                            Toast.makeText(
                                                context,
                                                "فایل پشتیبان کامل با ${outcome.imagesCount} تصویر ($sizeLabel) ذخیره شد.",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        } else {
                                            Toast.makeText(
                                                context,
                                                "خطا در ایجاد و ذخیره فایل پشتیبان.",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    }
                                },
                                onShareBackupNow = {
                                    coroutineScope.launch {
                                        isBackupInProgress = true
                                        val outcome = LocalBackupManager.createShareableBackupFile(
                                            context = context,
                                            database = database,
                                            tenantPreferences = tenantPreferences
                                        )
                                        isBackupInProgress = false
                                        val file = outcome.shareFile
                                        if (outcome.success && file != null) {
                                            val fileUri = FileProvider.getUriForFile(
                                                context,
                                                "${context.packageName}.fileprovider",
                                                file
                                            )
                                            val sizeLabel = ImageStorageManager.formatReadableBytes(outcome.fileSizeBytes)
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "application/octet-stream"
                                                putExtra(Intent.EXTRA_STREAM, fileUri)
                                                putExtra(
                                                    Intent.EXTRA_SUBJECT,
                                                    "فایل پشتیبان کامل حسابداری Resto"
                                                )
                                                putExtra(
                                                    Intent.EXTRA_TEXT,
                                                    "فایل پشتیبان کامل دیتابیس و ${outcome.imagesCount} تصویر فیش و چک (حجم: $sizeLabel)"
                                                )
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(
                                                Intent.createChooser(shareIntent, "ارسال فایل پشتیبان (تلگرام، واتساپ...)")
                                            )
                                        } else {
                                            snackbarHostState.showSnackbar("خطا در آماده‌سازی فایل پشتیبان برای ارسال")
                                        }
                                    }
                                },
                                onRestoreBackupFromUri = { uri ->
                                    coroutineScope.launch {
                                        isBackupInProgress = true
                                        val result = LocalBackupManager.restoreBackupFromUri(
                                            context = context,
                                            uri = uri,
                                            database = database,
                                            tenantPreferences = tenantPreferences
                                        )
                                        isBackupInProgress = false
                                        result.fold(
                                            onSuccess = { summary ->
                                                val msg =
                                                    "بازگردانی با موفقیت انجام شد: " +
                                                            "کالاها ${summary.productsCount} · سفارش‌ها ${summary.salesOrdersCount} · حساب‌ها ${summary.financialAccountsCount} · چک‌ها ${summary.chequesCount} · تصاویر ${summary.imagesCount}"
                                                snackbarHostState.showSnackbar(msg)
                                            },
                                            onFailure = { error ->
                                                snackbarHostState.showSnackbar(
                                                    error.localizedMessage
                                                        ?: "خطا در بازگردانی فایل پشتیبان"
                                                )
                                            }
                                        )
                                    }
                                },
                                onOpenTenantSwitcher = { isTenantSwitcherOpen = true },
                                onBackClick = { navigateBack() },
                                dueRemindersEnabled = dueRemindersEnabled,
                                dueReminderLeadDays = dueReminderLeadDays,
                                onToggleDueReminders = { enabled ->
                                    coroutineScope.launch {
                                        tenantPreferences.setDueRemindersEnabled(enabled)
                                        if (enabled) {
                                            DueReminderScheduler.scheduleDaily(context, 9)
                                        } else {
                                            DueReminderScheduler.cancel(context)
                                        }
                                    }
                                },
                                onChangeReminderLeadDays = { days ->
                                    coroutineScope.launch {
                                        tenantPreferences.setDueReminderLeadDays(days)
                                    }
                                },
                                onTestReminderNow = {
                                    coroutineScope.launch {
                                        val count = DueReminderNotifier.checkAndNotify(context, forceNotifyEvenIfEmpty = true)
                                        Toast.makeText(
                                            context,
                                            if (count > 0) "یادآور برای $count مورد ارسال شد" else "یادآور آزمایشی ارسال شد",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                onLogout = {
                                    if (unsyncedCount > 0) {
                                        showUnsyncedLogoutWarningDialog = true
                                    } else {
                                        showLogoutConfirmDialog = true
                                    }
                                }
                            )
                        }
                    }
                }
            }

        }

        if (isTenantSwitcherOpen) {
            TenantSwitcherModal(
                tenantRepository = tenantRepository,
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
                        authRepository.logout()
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

private suspend fun convertAllDatabaseFinancialAmounts(
    database: AppDatabase,
    productRepository: ProductRepository,
    orgId: String,
    multiplier: Double
) {
    if (orgId.isBlank() || multiplier <= 0.0 || multiplier == 1.0) return

    // 1. Convert products
    productRepository.convertAllProductPrices(orgId, multiplier)

    // 2. Convert ledger entries
    val ledgerEntries = database.ledgerDao().getAllLedgerEntriesDirect().filter { it.orgId == orgId }
    if (ledgerEntries.isNotEmpty()) {
        val updatedLedger = ledgerEntries.map { entry ->
            entry.copy(amount = entry.amount * multiplier)
        }
        database.ledgerDao().insertLedgerEntries(updatedLedger)
    }

    // 3. Convert sales orders
    val salesOrders = database.salesOrderDao().getAllSalesOrdersDirect().filter { it.orgId == orgId }
    if (salesOrders.isNotEmpty()) {
        val updatedOrders = salesOrders.map { order ->
            val updatedItems = order.items.map { item ->
                item.copy(
                    unitPrice = item.unitPrice * multiplier,
                    totalPrice = item.totalPrice * multiplier
                )
            }
            order.copy(
                subtotal = order.subtotal * multiplier,
                discountAmount = order.discountAmount * multiplier,
                taxAmount = order.taxAmount * multiplier,
                totalAmount = order.totalAmount * multiplier,
                items = updatedItems
            )
        }
        database.salesOrderDao().insertSalesOrders(updatedOrders)
    }

    // 4. Convert expenses
    val expenses = database.expenseDao().getAllExpensesDirect().filter { it.orgId == orgId }
    if (expenses.isNotEmpty()) {
        val updatedExpenses = expenses.map { expense ->
            expense.copy(amount = expense.amount * multiplier)
        }
        database.expenseDao().insertExpenses(updatedExpenses)
    }

    // 5. Convert purchases
    val purchases = database.purchaseDao().getAllPurchasesDirect().filter { it.orgId == orgId }
    if (purchases.isNotEmpty()) {
        val updatedPurchases = purchases.map { purchase ->
            val updatedItems = purchase.items.map { item ->
                item.copy(
                    unitCost = item.unitCost * multiplier,
                    totalCost = item.totalCost * multiplier,
                    newSalePrice = item.newSalePrice?.let { it * multiplier }
                )
            }
            purchase.copy(
                totalAmount = purchase.totalAmount * multiplier,
                items = updatedItems
            )
        }
        database.purchaseDao().insertPurchases(updatedPurchases)
    }
}
