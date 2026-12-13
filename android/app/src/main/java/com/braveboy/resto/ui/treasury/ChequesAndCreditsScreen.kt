package com.braveboy.resto.ui.treasury

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.braveboy.resto.data.model.Cheque
import com.braveboy.resto.data.model.CreditDebt
import com.braveboy.resto.data.model.Customer
import com.braveboy.resto.data.model.FinancialAccount
import com.braveboy.resto.data.model.FinancialAccountWithBalance
import com.braveboy.resto.data.model.Purchase
import com.braveboy.resto.data.model.Supplier
import com.braveboy.resto.data.model.TreasuryOverview
import com.braveboy.resto.domain.treasury.AccountType
import com.braveboy.resto.domain.treasury.ChequeDirection
import com.braveboy.resto.domain.treasury.ChequeInput
import com.braveboy.resto.domain.treasury.ChequeStatus
import com.braveboy.resto.domain.treasury.DebtDirection
import com.braveboy.resto.domain.treasury.DebtStatus
import com.braveboy.resto.domain.treasury.DueUrgency
import com.braveboy.resto.domain.treasury.PartyType
import com.braveboy.resto.domain.treasury.TransactionMethod
import com.braveboy.resto.domain.treasury.TreasuryMath
import com.braveboy.resto.ui.components.AccountPickerDropdown
import com.braveboy.resto.ui.components.ReceiptAttachmentRow
import com.braveboy.resto.ui.components.ReceiptImageViewerDialog
import com.braveboy.resto.ui.components.RestoBadge
import com.braveboy.resto.ui.components.RestoBadgeVariant
import com.braveboy.resto.ui.components.RestoButton
import com.braveboy.resto.ui.components.RestoButtonVariant
import com.braveboy.resto.ui.components.RestoCard
import com.braveboy.resto.ui.components.RestoDialog
import com.braveboy.resto.ui.components.RestoEmptyState
import com.braveboy.resto.ui.components.RestoSnackbarHost
import com.braveboy.resto.ui.components.RestoTextField
import com.braveboy.resto.ui.components.RestoTopBar
import com.braveboy.resto.ui.components.ShamsiDatePickerField
import com.braveboy.resto.ui.theme.RestoShapes
import com.braveboy.resto.ui.theme.RestoSpacing
import com.braveboy.resto.ui.theme.RestoTheme
import com.braveboy.resto.util.PersianFormatter
import com.braveboy.resto.util.ThousandsSeparatorVisualTransformation

private enum class TreasuryFilter(val titleFa: String) {
    ALL("همه"),
    ACTIVE("در جریان / باز"),
    DUE_SOON("نزدیک و سررسید گذشته"),
    COMPLETED("پاس / تسویه‌شده"),
    BOUNCED("برگشتی")
}

@Composable
fun ChequesAndCreditsScreen(
    modifier: Modifier = Modifier,
    viewModel: ChequesAndCreditsViewModel,
    currencyUnit: String = "تومان",
    onOpenPartyStatements: () -> Unit = {},
    onBackClick: () -> Unit = {}
) {
    val accounts by viewModel.accounts.collectAsState()
    val cheques by viewModel.cheques.collectAsState()
    val creditDebts by viewModel.creditDebts.collectAsState()
    val overview by viewModel.overview.collectAsState()
    val customers by viewModel.customers.collectAsState()
    val suppliers by viewModel.suppliers.collectAsState()
    val purchases by viewModel.purchases.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()
    val snackbarMessage by viewModel.snackbarMessage.collectAsState()

    ChequesAndCreditsScreenContent(
        modifier = modifier,
        accounts = accounts,
        cheques = cheques,
        creditDebts = creditDebts,
        overview = overview,
        customers = customers,
        suppliers = suppliers,
        purchases = purchases,
        isSaving = isSaving,
        snackbarMessage = snackbarMessage,
        currencyUnit = currencyUnit,
        onOpenPartyStatements = onOpenPartyStatements,
        onBackClick = onBackClick,
        onClearSnackbarMessage = { viewModel.clearSnackbarMessage() },
        onCreateStandaloneCheque = { dir, pType, pId, pName, input ->
            viewModel.createStandaloneCheque(dir, pType, pId, pName, input)
        },
        onClearCheque = { chequeId, bankAccountId, clearedAt ->
            viewModel.clearCheque(chequeId, bankAccountId, clearedAt)
        },
        onDepositCheque = { chequeId, bankAccountId ->
            viewModel.depositCheque(chequeId, bankAccountId)
        },
        onEndorseCheque = { chequeId, supplierId, supplierName, purchaseId, note ->
            viewModel.endorseCheque(chequeId, supplierId, supplierName, purchaseId, note)
        },
        onBounceCheque = { chequeId, reason ->
            viewModel.bounceCheque(chequeId, reason)
        },
        onCancelCheque = { chequeId, reason ->
            viewModel.cancelCheque(chequeId, reason)
        },
        onSettleDebt = { debtId, bankAccountId, method, amount, ref, img, occurredAt, note ->
            viewModel.settleDebt(debtId, bankAccountId, method, amount, ref, img, occurredAt, note)
        },
        onSettleDebtWithCheque = { debtId, chequeInput ->
            viewModel.settleDebtWithCheque(debtId, chequeInput)
        }
    )
}

@Composable
fun ChequesAndCreditsScreenContent(
    modifier: Modifier = Modifier,
    accounts: List<FinancialAccountWithBalance>,
    cheques: List<Cheque>,
    creditDebts: List<CreditDebt>,
    overview: TreasuryOverview,
    customers: List<Customer>,
    suppliers: List<Supplier>,
    purchases: List<Purchase>,
    isSaving: Boolean,
    snackbarMessage: String?,
    currencyUnit: String = "تومان",
    onOpenPartyStatements: () -> Unit = {},
    onBackClick: () -> Unit = {},
    onClearSnackbarMessage: () -> Unit = {},
    onCreateStandaloneCheque: (ChequeDirection, PartyType, String, String, ChequeInput) -> Unit = { _, _, _, _, _ -> },
    onClearCheque: (String, String, Long) -> Unit = { _, _, _ -> },
    onDepositCheque: (String, String) -> Unit = { _, _ -> },
    onEndorseCheque: (String, String, String, String?, String) -> Unit = { _, _, _, _, _ -> },
    onBounceCheque: (String, String) -> Unit = { _, _ -> },
    onCancelCheque: (String, String) -> Unit = { _, _ -> },
    onSettleDebt: (String, String, TransactionMethod, Long, String, String?, Long, String) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onSettleDebtWithCheque: (String, ChequeInput) -> Unit = { _, _ -> }
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = recv cheques, 1 = pay cheques, 2 = credits
    var activeFilter by remember { mutableStateOf(TreasuryFilter.ACTIVE) }
    var filterAccountId by remember { mutableStateOf<String?>(null) }

    var isNewChequeOpen by remember { mutableStateOf(false) }
    var chequeToClear by remember { mutableStateOf<Cheque?>(null) }
    var chequeToDeposit by remember { mutableStateOf<Cheque?>(null) }
    var chequeToEndorse by remember { mutableStateOf<Cheque?>(null) }
    var chequeToBounce by remember { mutableStateOf<Cheque?>(null) }
    var debtToSettle by remember { mutableStateOf<CreditDebt?>(null) }
    var previewImagePath by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            onClearSnackbarMessage()
        }
    }

    val now = System.currentTimeMillis()
    val bankAccounts =
        remember(accounts) { accounts.filter { it.account.type == AccountType.BANK } }
    val defaultBankId = remember(bankAccounts) {
        bankAccounts.firstOrNull { it.account.isDefault }?.account?.id
            ?: bankAccounts.firstOrNull()?.account?.id
    }

    val filteredCheques = remember(cheques, selectedTab, activeFilter, filterAccountId, now) {
        val dir = if (selectedTab == 0) ChequeDirection.RECEIVABLE else ChequeDirection.PAYABLE
        cheques.filter { c ->
            if (c.direction != dir) return@filter false
            if (!filterAccountId.isNullOrBlank() && c.bankAccountId != filterAccountId) return@filter false
            when (activeFilter) {
                TreasuryFilter.ALL -> true
                TreasuryFilter.ACTIVE -> c.status.isActiveExposure()
                TreasuryFilter.DUE_SOON -> c.status.isActiveExposure() &&
                        TreasuryMath.classifyDueUrgency(c.dueDate, now, 3) != DueUrgency.UPCOMING

                TreasuryFilter.COMPLETED -> c.status == ChequeStatus.CLEARED || c.status == ChequeStatus.ENDORSED
                TreasuryFilter.BOUNCED -> c.status == ChequeStatus.BOUNCED
            }
        }
    }

    val filteredDebts = remember(creditDebts, activeFilter, now) {
        creditDebts.filter { d ->
            when (activeFilter) {
                TreasuryFilter.ALL -> true
                TreasuryFilter.ACTIVE -> d.status.isOpen()
                TreasuryFilter.DUE_SOON -> d.status.isOpen() &&
                        TreasuryMath.classifyDueUrgency(d.dueDate, now, 3) != DueUrgency.UPCOMING

                TreasuryFilter.COMPLETED -> d.status == DebtStatus.SETTLED
                TreasuryFilter.BOUNCED -> false
            }
        }
    }

    if (previewImagePath != null) {
        ReceiptImageViewerDialog(
            imagePath = previewImagePath!!,
            onDismiss = { previewImagePath = null }
        )
    }

    if (isNewChequeOpen) {
        StandaloneChequeDialog(
            initialDirection = if (selectedTab == 1) ChequeDirection.PAYABLE else ChequeDirection.RECEIVABLE,
            accounts = accounts,
            customers = customers,
            suppliers = suppliers,
            defaultBankId = defaultBankId,
            currencyUnit = currencyUnit,
            confirmLoading = isSaving,
            onDismiss = { isNewChequeOpen = false },
            onSubmit = { dir, pType, pId, pName, input ->
                onCreateStandaloneCheque(dir, pType, pId, pName, input)
                isNewChequeOpen = false
            }
        )
    }

    chequeToClear?.let { chq ->
        ClearChequeDialog(
            cheque = chq,
            accounts = accounts,
            defaultBankId = chq.bankAccountId ?: defaultBankId,
            currencyUnit = currencyUnit,
            confirmLoading = isSaving,
            onDismiss = { chequeToClear = null },
            onConfirm = { accId, clearedAt ->
                onClearCheque(chq.id, accId, clearedAt)
                chequeToClear = null
            }
        )
    }

    chequeToDeposit?.let { chq ->
        DepositChequeDialog(
            cheque = chq,
            accounts = accounts,
            defaultBankId = chq.bankAccountId ?: defaultBankId,
            confirmLoading = isSaving,
            onDismiss = { chequeToDeposit = null },
            onConfirm = { accId ->
                onDepositCheque(chq.id, accId)
                chequeToDeposit = null
            }
        )
    }

    chequeToEndorse?.let { chq ->
        EndorseChequeDialog(
            cheque = chq,
            suppliers = suppliers,
            purchases = purchases,
            currencyUnit = currencyUnit,
            confirmLoading = isSaving,
            onDismiss = { chequeToEndorse = null },
            onConfirm = { supId, supName, purchaseId, note ->
                onEndorseCheque(chq.id, supId, supName, purchaseId, note)
                chequeToEndorse = null
            }
        )
    }

    chequeToBounce?.let { chq ->
        var reason by remember { mutableStateOf("") }
        RestoDialog(
            title = "ثبت برگشت چک ${PersianFormatter.toPersianDigits(chq.chequeNumber)}",
            confirmText = "ثبت برگشتی",
            confirmVariant = RestoButtonVariant.Destructive,
            confirmLoading = isSaving,
            onConfirm = {
                onBounceCheque(chq.id, reason)
                chequeToBounce = null
            },
            onDismissRequest = { chequeToBounce = null }
        ) {
            RestoTextField(
                value = reason,
                onValueChange = { reason = it },
                label = "علت برگشت (مثلاً کسری موجودی - اختیاری)"
            )
        }
    }

    debtToSettle?.let { debt ->
        SettleDebtDialog(
            debt = debt,
            accounts = accounts,
            defaultBankId = defaultBankId,
            currencyUnit = currencyUnit,
            confirmLoading = isSaving,
            onDismiss = { debtToSettle = null },
            onConfirmCash = { accId, method, amt, ref, img, occurredAt, note ->
                onSettleDebt(debt.id, accId, method, amt, ref, img, occurredAt, note)
                debtToSettle = null
            },
            onConfirmCheque = { input ->
                onSettleDebtWithCheque(debt.id, input)
                debtToSettle = null
            }
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { RestoSnackbarHost(snackbarHostState) },
        topBar = {
            RestoTopBar(
                title = "سررسید مالی",
                onNavigationClick = onBackClick,
                actions = {
                    IconButton(onClick = onOpenPartyStatements) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = "صورت‌حساب اشخاص"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { isNewChequeOpen = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = "ثبت چک جدید")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(top = innerPadding.calculateTopPadding())
                .fillMaxSize()
        ) {
            // Summary Overview Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = RestoSpacing.md, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryStatChip(
                    title = "چک دریافتی در جریان",
                    value = "${PersianFormatter.formatTomans(overview.pendingReceivableChequesAmount.toDouble())} $currencyUnit",
                    modifier = Modifier.weight(1f)
                )
                SummaryStatChip(
                    title = "چک پرداختی پیشِ رو",
                    value = "${PersianFormatter.formatTomans(overview.pendingPayableChequesAmount.toDouble())} $currencyUnit",
                    isError = overview.pendingPayableChequesAmount > 0L,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = RestoSpacing.md),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryStatChip(
                    title = "طلب نسیه از مشتریان",
                    value = "${PersianFormatter.formatTomans(overview.openReceivableCreditAmount.toDouble())} $currencyUnit",
                    modifier = Modifier.weight(1f)
                )
                SummaryStatChip(
                    title = "بدهی نسیه به تأمین‌کننده",
                    value = "${PersianFormatter.formatTomans(overview.openPayableCreditAmount.toDouble())} $currencyUnit",
                    isError = overview.openPayableCreditAmount > 0L,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("چک دریافتی", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("چک پرداختی", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("نسیه و اقساط", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                )
            }

            // Filters
            LazyRow(
                contentPadding = PaddingValues(horizontal = RestoSpacing.md, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(TreasuryFilter.entries.size) { idx ->
                    val f = TreasuryFilter.entries[idx]
                    FilterChip(
                        selected = activeFilter == f,
                        onClick = { activeFilter = f },
                        label = { Text(f.titleFa, fontSize = 11.sp) }
                    )
                }
            }

            // Account filter for cheques
            if (selectedTab != 2 && bankAccounts.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = RestoSpacing.md),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item {
                        FilterChip(
                            selected = filterAccountId == null,
                            onClick = { filterAccountId = null },
                            label = { Text("همه حساب‌ها", fontSize = 11.sp) }
                        )
                    }
                    items(bankAccounts, key = { it.account.id }) { acct ->
                        FilterChip(
                            selected = filterAccountId == acct.account.id,
                            onClick = {
                                filterAccountId =
                                    if (filterAccountId == acct.account.id) null else acct.account.id
                            },
                            label = { Text(acct.account.title, fontSize = 11.sp) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = RestoSpacing.md),
                contentPadding = PaddingValues(top = 4.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selectedTab != 2) {
                    if (filteredCheques.isEmpty()) {
                        item {
                            RestoEmptyState(
                                title = "چکی در این بخش یافت نشد",
                                description = "چک‌های ثبت‌شده از فاکتورهای خرید و فروش یا دکمهٔ + اینجا نمایش داده می‌شوند.",
                                actionText = "ثبت چک جدید",
                                onActionClick = { isNewChequeOpen = true }
                            )
                        }
                    } else {
                        items(filteredCheques, key = { it.id }) { cheque ->
                            val bankTitle =
                                accounts.find { it.account.id == cheque.bankAccountId }?.account?.title
                            ChequeCardItem(
                                cheque = cheque,
                                bankAccountTitle = bankTitle,
                                currencyUnit = currencyUnit,
                                nowMillis = now,
                                onDeposit = { chequeToDeposit = cheque },
                                onClear = { chequeToClear = cheque },
                                onBounce = { chequeToBounce = cheque },
                                onEndorse = { chequeToEndorse = cheque },
                                onCancel = { onCancelCheque(cheque.id, "ابطال توسط کاربر") },
                                onPreviewImage = { previewImagePath = it }
                            )
                        }
                    }
                } else {
                    if (filteredDebts.isEmpty()) {
                        item {
                            RestoEmptyState(
                                title = "مورد نسیه یا قسطی یافت نشد",
                                description = "وقتی خرید یا فروشی به‌صورت نسیه، اقساطی یا ترکیبی ثبت شود، سررسیدها اینجا نمایش داده می‌شوند."
                            )
                        }
                    } else {
                        items(filteredDebts, key = { it.id }) { debt ->
                            CreditDebtCardItem(
                                debt = debt,
                                currencyUnit = currencyUnit,
                                nowMillis = now,
                                onSettleClick = { debtToSettle = debt }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStatChip(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    isError: Boolean = false
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            text = title,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ChequeCardItem(
    cheque: Cheque,
    bankAccountTitle: String?,
    currencyUnit: String,
    nowMillis: Long,
    onDeposit: () -> Unit,
    onClear: () -> Unit,
    onBounce: () -> Unit,
    onEndorse: () -> Unit,
    onCancel: () -> Unit,
    onPreviewImage: (String) -> Unit
) {
    val urgency = if (cheque.status.isActiveExposure()) {
        TreasuryMath.classifyDueUrgency(cheque.dueDate, nowMillis, leadDays = 3)
    } else null

    RestoCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "چک شماره ${PersianFormatter.toPersianDigits(cheque.chequeNumber)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (cheque.sayadId.isNotBlank()) {
                        Text(
                            text = "صیاد: ${PersianFormatter.toPersianDigits(cheque.sayadId)}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = "${PersianFormatter.formatTomans(cheque.amount.toDouble())} $currencyUnit",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (cheque.direction == ChequeDirection.RECEIVABLE) RestoTheme.colors.success else MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${if (cheque.direction == ChequeDirection.RECEIVABLE) "از" else "در وجه"}: ${cheque.partyName.ifBlank { "طرف حساب" }}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (urgency != null && urgency != DueUrgency.UPCOMING) {
                        RestoBadge(
                            text = urgency.titleFa,
                            variant = if (urgency == DueUrgency.OVERDUE) RestoBadgeVariant.Error else RestoBadgeVariant.Warning
                        )
                    }
                    RestoBadge(
                        text = cheque.status.titleFa,
                        variant = when (cheque.status) {
                            ChequeStatus.CLEARED -> RestoBadgeVariant.Success
                            ChequeStatus.BOUNCED -> RestoBadgeVariant.Error
                            ChequeStatus.PENDING, ChequeStatus.DEPOSITED -> RestoBadgeVariant.Warning
                            else -> RestoBadgeVariant.Neutral
                        }
                    )
                }
            }

            val detailsText = buildString {
                append("سررسید: ${PersianFormatter.formatShamsiDate(cheque.dueDate)}")
                append(" · صدور: ${PersianFormatter.formatShamsiDate(cheque.issueDate)}")
                if (!bankAccountTitle.isNullOrBlank()) append("\nحساب متصل: $bankAccountTitle")
                if (cheque.issuerBankName.isNotBlank()) append(" · بانک صادرکننده: ${cheque.issuerBankName}")
                if (cheque.refNumber.isNotBlank()) append(" · سند: ${cheque.refNumber}")
                if (!cheque.endorsedToPartyName.isNullOrBlank()) append("\nخرج‌شده برای: ${cheque.endorsedToPartyName}")
            }
            Text(
                text = detailsText,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!cheque.imagePath.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .clickable { onPreviewImage(cheque.imagePath) }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Image,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "مشاهده تصویر چک",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            if (cheque.status.isActiveExposure()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RestoButton(
                        text = "پاس شد",
                        onClick = onClear,
                        variant = RestoButtonVariant.Primary,
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                    if (cheque.direction == ChequeDirection.RECEIVABLE && cheque.status == ChequeStatus.PENDING) {
                        RestoButton(
                            text = "به بانک",
                            onClick = onDeposit,
                            variant = RestoButtonVariant.Outlined,
                            compact = true,
                            modifier = Modifier.weight(0.85f)
                        )
                        RestoButton(
                            text = "خرج چک",
                            onClick = onEndorse,
                            variant = RestoButtonVariant.Outlined,
                            compact = true,
                            modifier = Modifier.weight(0.85f)
                        )
                    }
                    RestoButton(
                        text = "برگشت",
                        onClick = onBounce,
                        variant = RestoButtonVariant.Destructive,
                        compact = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }
                if (cheque.direction == ChequeDirection.PAYABLE) {
                    RestoButton(
                        text = "ابطال / عودت چک",
                        onClick = onCancel,
                        variant = RestoButtonVariant.Outlined,
                        compact = true,
                        fullWidth = true
                    )
                }
            }
        }
    }
}

@Composable
private fun CreditDebtCardItem(
    debt: CreditDebt,
    currencyUnit: String,
    nowMillis: Long,
    onSettleClick: () -> Unit
) {
    val isReceivable = debt.direction == DebtDirection.RECEIVABLE
    val remaining = debt.remainingAmount
    val progress =
        if (debt.totalAmount > 0L) (debt.paidAmount.toFloat() / debt.totalAmount.toFloat()).coerceIn(
            0f,
            1f
        ) else 0f
    val urgency = if (debt.status.isOpen()) {
        TreasuryMath.classifyDueUrgency(debt.dueDate, nowMillis, leadDays = 3)
    } else null

    RestoCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${debt.direction.titleFa}: ${debt.partyName}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${debt.installmentLabel.ifBlank { "نسیه" }} · سند ${debt.refNumber.ifBlank { "-" }}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (urgency != null && urgency != DueUrgency.UPCOMING) {
                        RestoBadge(
                            text = urgency.titleFa,
                            variant = if (urgency == DueUrgency.OVERDUE) RestoBadgeVariant.Error else RestoBadgeVariant.Warning
                        )
                    }
                    RestoBadge(
                        text = debt.status.titleFa,
                        variant = when (debt.status) {
                            DebtStatus.SETTLED -> RestoBadgeVariant.Success
                            DebtStatus.PARTIAL -> RestoBadgeVariant.Warning
                            DebtStatus.OPEN -> RestoBadgeVariant.Info
                            DebtStatus.CANCELLED -> RestoBadgeVariant.Neutral
                        }
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "سررسید: ${PersianFormatter.formatShamsiDate(debt.dueDate)}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (remaining > 0L) {
                        "مانده: ${PersianFormatter.formatTomans(remaining.toDouble())} از ${
                            PersianFormatter.formatTomans(
                                debt.totalAmount.toDouble()
                            )
                        } $currencyUnit"
                    } else {
                        "تسویه کامل (${PersianFormatter.formatTomans(debt.totalAmount.toDouble())} $currencyUnit)"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (remaining > 0L) {
                        if (isReceivable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    } else RestoTheme.colors.success
                )
            }

            if (debt.status.isOpen() && remaining > 0L) {
                RestoButton(
                    text = if (isReceivable) "ثبت دریافت (نقد / کارت / چک)" else "ثبت پرداخت (نقد / کارت / چک)",
                    onClick = onSettleClick,
                    variant = RestoButtonVariant.Primary,
                    compact = true,
                    fullWidth = true
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StandaloneChequeDialog(
    initialDirection: ChequeDirection,
    accounts: List<FinancialAccountWithBalance>,
    customers: List<Customer>,
    suppliers: List<Supplier>,
    defaultBankId: String?,
    currencyUnit: String,
    confirmLoading: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (ChequeDirection, PartyType, String, String, ChequeInput) -> Unit
) {
    var direction by remember { mutableStateOf(initialDirection) }
    var partyName by remember { mutableStateOf("") }
    var partyId by remember { mutableStateOf("") }
    var partyDropdownExpanded by remember { mutableStateOf(false) }

    var chequeNumber by remember { mutableStateOf("") }
    var sayadId by remember { mutableStateOf("") }
    var issuerBankName by remember { mutableStateOf("") }
    var bankAccountId by remember { mutableStateOf(defaultBankId) }
    var amountText by remember { mutableStateOf("") }
    var issueDate by remember { mutableStateOf(System.currentTimeMillis()) }
    var dueDate by remember { mutableStateOf(System.currentTimeMillis() + 30L * TreasuryMath.DAY_MILLIS) }
    var imagePath by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf("") }

    val amountVal = PersianFormatter.parsePrice(amountText).toLong()
    val isPayable = direction == ChequeDirection.PAYABLE
    val canSubmit =
        chequeNumber.isNotBlank() && amountVal > 0L && (!isPayable || !bankAccountId.isNullOrBlank())

    RestoDialog(
        title = "ثبت چک جدید",
        confirmText = "ثبت چک",
        confirmLoading = confirmLoading,
        confirmEnabled = canSubmit,
        onConfirm = {
            val pType =
                if (direction == ChequeDirection.RECEIVABLE) PartyType.CUSTOMER else PartyType.SUPPLIER
            onSubmit(
                direction,
                pType,
                partyId,
                partyName.ifBlank { if (isPayable) "تأمین‌کننده" else "مشتری" },
                ChequeInput(
                    chequeNumber = chequeNumber.trim(),
                    sayadId = sayadId.trim(),
                    issuerBankName = issuerBankName.trim(),
                    bankAccountId = bankAccountId,
                    amount = amountVal,
                    issueDate = issueDate,
                    dueDate = dueDate,
                    imagePath = imagePath,
                    note = note.trim()
                )
            )
        },
        onDismissRequest = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(RestoSpacing.sm)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChequeDirection.entries.forEach { dir ->
                    FilterChip(
                        selected = direction == dir,
                        onClick = {
                            direction = dir
                            partyId = ""
                            partyName = ""
                        },
                        label = { Text(dir.titleFa) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Pick Customer or Supplier
            ExposedDropdownMenuBox(
                expanded = partyDropdownExpanded,
                onExpandedChange = { partyDropdownExpanded = it }
            ) {
                OutlinedTextField(
                    value = partyName,
                    onValueChange = {
                        partyName = it
                        partyId = ""
                    },
                    label = { Text(if (isPayable) "تأمین‌کننده / در وجه" else "مشتری / صادرکننده") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = partyDropdownExpanded) },
                    shape = RestoShapes.medium,
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = partyDropdownExpanded,
                    onDismissRequest = { partyDropdownExpanded = false }
                ) {
                    if (isPayable) {
                        suppliers.forEach { sup ->
                            DropdownMenuItem(
                                text = { Text(sup.name) },
                                onClick = {
                                    partyId = sup.id
                                    partyName = sup.name
                                    partyDropdownExpanded = false
                                }
                            )
                        }
                    } else {
                        customers.forEach { cust ->
                            DropdownMenuItem(
                                text = { Text(cust.name) },
                                onClick = {
                                    partyId = cust.id
                                    partyName = cust.name
                                    partyDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            RestoTextField(
                value = chequeNumber,
                onValueChange = { chequeNumber = it },
                label = "شماره چک *",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            RestoTextField(
                value = sayadId,
                onValueChange = {
                    sayadId = it.filter { ch -> ch.isDigit() || ch in '۰'..'۹' }.take(16)
                },
                label = "شناسه صیاد (اختیاری)",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            RestoTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch in '۰'..'۹' } },
                visualTransformation = ThousandsSeparatorVisualTransformation(true),
                label = "مبلغ چک ($currencyUnit) *",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            if (!isPayable) {
                RestoTextField(
                    value = issuerBankName,
                    onValueChange = { issuerBankName = it },
                    label = "نام بانک صادرکننده چک"
                )
            }
            AccountPickerDropdown(
                accounts = accounts,
                selectedAccountId = bankAccountId,
                onSelect = { bankAccountId = it.account.id },
                label = if (isPayable) "از حساب بانکی ما *" else "حساب مقصد وصول چک (اختیاری)",
                onlyBanks = true,
                allowUnassigned = !isPayable,
                onUnassignedClick = { bankAccountId = null }
            )
            ShamsiDatePickerField(
                label = "تاریخ صدور",
                selectedMillis = issueDate,
                onDateSelected = { issueDate = it })
            ShamsiDatePickerField(
                label = "تاریخ سررسید *",
                selectedMillis = dueDate,
                onDateSelected = { dueDate = it })
            ReceiptAttachmentRow(
                receiptRefNumber = note,
                onRefChange = { note = it },
                receiptImagePath = imagePath,
                onImageSaved = { imagePath = it },
                onClearImage = { imagePath = null },
                refLabel = "توضیحات (اختیاری)",
                imageFolder = "cheques"
            )
        }
    }
}

@Composable
private fun ClearChequeDialog(
    cheque: Cheque,
    accounts: List<FinancialAccountWithBalance>,
    defaultBankId: String?,
    currencyUnit: String,
    confirmLoading: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (bankAccountId: String, clearedAt: Long) -> Unit
) {
    var selectedBankId by remember { mutableStateOf(defaultBankId ?: "") }
    var clearedAt by remember { mutableStateOf(System.currentTimeMillis()) }

    RestoDialog(
        title = "وصول / پاس شدن چک ${PersianFormatter.toPersianDigits(cheque.chequeNumber)}",
        confirmText = "تایید پاس شدن چک",
        confirmLoading = confirmLoading,
        confirmEnabled = selectedBankId.isNotBlank(),
        onConfirm = { onConfirm(selectedBankId, clearedAt) },
        onDismissRequest = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(RestoSpacing.sm)) {
            Text(
                text = "مبلغ ${PersianFormatter.formatTomans(cheque.amount.toDouble())} $currencyUnit " +
                        if (cheque.direction == ChequeDirection.RECEIVABLE) "به موجودی حساب اضافه می‌شود." else "از موجودی حساب کسر می‌شود.",
                style = MaterialTheme.typography.bodyMedium
            )
            AccountPickerDropdown(
                accounts = accounts,
                selectedAccountId = selectedBankId,
                onSelect = { selectedBankId = it.account.id },
                label = "حساب بانکی *",
                onlyBanks = true
            )
            ShamsiDatePickerField(
                label = "تاریخ وصول / پاس شدن",
                selectedMillis = clearedAt,
                onDateSelected = { clearedAt = it }
            )
        }
    }
}

@Composable
private fun DepositChequeDialog(
    cheque: Cheque,
    accounts: List<FinancialAccountWithBalance>,
    defaultBankId: String?,
    confirmLoading: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (bankAccountId: String) -> Unit
) {
    var selectedBankId by remember { mutableStateOf(defaultBankId ?: "") }

    RestoDialog(
        title = "واگذاری چک به بانک",
        confirmText = "ثبت واگذاری به بانک",
        confirmLoading = confirmLoading,
        confirmEnabled = selectedBankId.isNotBlank(),
        onConfirm = { onConfirm(selectedBankId) },
        onDismissRequest = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(RestoSpacing.sm)) {
            Text(
                text = "چک شماره ${PersianFormatter.toPersianDigits(cheque.chequeNumber)} به چه حسابی خوابانده می‌شود؟",
                style = MaterialTheme.typography.bodyMedium
            )
            AccountPickerDropdown(
                accounts = accounts,
                selectedAccountId = selectedBankId,
                onSelect = { selectedBankId = it.account.id },
                label = "حساب بانکی مقصد *",
                onlyBanks = true
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EndorseChequeDialog(
    cheque: Cheque,
    suppliers: List<Supplier>,
    purchases: List<Purchase>,
    currencyUnit: String,
    confirmLoading: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (supplierId: String, supplierName: String, purchaseId: String?, note: String) -> Unit
) {
    var selectedSupplier by remember { mutableStateOf(suppliers.firstOrNull()) }
    var supExpanded by remember { mutableStateOf(false) }
    var selectedPurchase by remember { mutableStateOf<Purchase?>(null) }
    var purExpanded by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }

    val supplierPurchases = remember(selectedSupplier, purchases) {
        val supId = selectedSupplier?.id ?: return@remember emptyList()
        purchases.filter { it.supplierId == supId && !it.paymentStatus.equals("PAID", true) }
    }

    RestoDialog(
        title = "خرج کردن چک برای تأمین‌کننده",
        confirmText = "تایید خرج چک",
        confirmLoading = confirmLoading,
        confirmEnabled = selectedSupplier != null,
        onConfirm = {
            selectedSupplier?.let { sup ->
                onConfirm(sup.id, sup.name, selectedPurchase?.id, note)
            }
        },
        onDismissRequest = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(RestoSpacing.sm)) {
            Text(
                text = "مبلغ چک: ${PersianFormatter.formatTomans(cheque.amount.toDouble())} $currencyUnit",
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            ExposedDropdownMenuBox(
                expanded = supExpanded,
                onExpandedChange = { supExpanded = it }
            ) {
                OutlinedTextField(
                    value = selectedSupplier?.name ?: "انتخاب تأمین‌کننده...",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("تأمین‌کننده مقصد *") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = supExpanded) },
                    shape = RestoShapes.medium,
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = supExpanded,
                    onDismissRequest = { supExpanded = false }) {
                    suppliers.forEach { sup ->
                        DropdownMenuItem(
                            text = { Text(sup.name) },
                            onClick = {
                                selectedSupplier = sup
                                selectedPurchase = null
                                supExpanded = false
                            }
                        )
                    }
                }
            }

            if (supplierPurchases.isNotEmpty()) {
                ExposedDropdownMenuBox(
                    expanded = purExpanded,
                    onExpandedChange = { purExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedPurchase?.let {
                            "${it.purchaseNumber} (${
                                PersianFormatter.formatTomans(
                                    it.totalAmount
                                )
                            } $currencyUnit)"
                        }
                            ?: "بدون اتصال به فاکتور خاص",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("اتصال به فاکتور خرید (اختیاری)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = purExpanded) },
                        shape = RestoShapes.medium,
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = purExpanded,
                        onDismissRequest = { purExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text("بدون اتصال به فاکتور خاص") },
                            onClick = {
                                selectedPurchase = null
                                purExpanded = false
                            }
                        )
                        supplierPurchases.forEach { p ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "${p.purchaseNumber} · ${
                                            PersianFormatter.formatTomans(
                                                p.totalAmount
                                            )
                                        } $currencyUnit"
                                    )
                                },
                                onClick = {
                                    selectedPurchase = p
                                    purExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            RestoTextField(
                value = note,
                onValueChange = { note = it },
                label = "توضیحات (اختیاری)"
            )
        }
    }
}

@Composable
private fun SettleDebtDialog(
    debt: CreditDebt,
    accounts: List<FinancialAccountWithBalance>,
    defaultBankId: String?,
    currencyUnit: String,
    confirmLoading: Boolean,
    onDismiss: () -> Unit,
    onConfirmCash: (
        accountId: String,
        method: TransactionMethod,
        amount: Long,
        ref: String,
        imgPath: String?,
        occurredAt: Long,
        note: String
    ) -> Unit,
    onConfirmCheque: (ChequeInput) -> Unit
) {
    val remaining = debt.remainingAmount
    var useCheque by remember { mutableStateOf(false) }

    // Cash / Bank settlement state
    val defaultAccount = remember(accounts) {
        accounts.firstOrNull { it.account.isDefault } ?: accounts.firstOrNull()
    }
    var accountId by remember { mutableStateOf(defaultAccount?.account?.id.orEmpty()) }
    var method by remember { mutableStateOf(TransactionMethod.CARD_TO_CARD) }
    var amountText by remember { mutableStateOf(remaining.toString()) }
    var ref by remember { mutableStateOf("") }
    var imgPath by remember { mutableStateOf<String?>(null) }
    var occurredAt by remember { mutableStateOf(System.currentTimeMillis()) }
    var note by remember { mutableStateOf("") }

    // Cheque settlement state
    var chequeNumber by remember { mutableStateOf("") }
    var sayadId by remember { mutableStateOf("") }
    var issuerBankName by remember { mutableStateOf("") }
    var chequeBankId by remember { mutableStateOf(defaultBankId) }
    var chequeDue by remember { mutableStateOf(System.currentTimeMillis() + 30L * TreasuryMath.DAY_MILLIS) }

    val amountVal = PersianFormatter.parsePrice(amountText).toLong()
    val isPayable = debt.direction == DebtDirection.PAYABLE
    val canConfirm = if (useCheque) {
        chequeNumber.isNotBlank() && amountVal > 0L && (!isPayable || !chequeBankId.isNullOrBlank())
    } else {
        amountVal > 0L && accountId.isNotBlank()
    }

    RestoDialog(
        title = "تسویه ${debt.installmentLabel} (${debt.partyName})",
        confirmText = "ثبت تسویه",
        confirmLoading = confirmLoading,
        confirmEnabled = canConfirm,
        onConfirm = {
            if (useCheque) {
                onConfirmCheque(
                    ChequeInput(
                        chequeNumber = chequeNumber.trim(),
                        sayadId = sayadId.trim(),
                        issuerBankName = issuerBankName.trim(),
                        bankAccountId = chequeBankId,
                        amount = amountVal,
                        issueDate = System.currentTimeMillis(),
                        dueDate = chequeDue,
                        imagePath = imgPath,
                        note = note.trim()
                    )
                )
            } else {
                onConfirmCash(accountId, method, amountVal, ref, imgPath, occurredAt, note)
            }
        },
        onDismissRequest = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(RestoSpacing.sm)) {
            Text(
                text = "مانده فعلی: ${PersianFormatter.formatTomans(remaining.toDouble())} $currencyUnit",
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !useCheque,
                    onClick = { useCheque = false },
                    label = { Text("نقد / کارت / واریز") },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = useCheque,
                    onClick = { useCheque = true },
                    label = { Text("تسویه با چک") },
                    modifier = Modifier.weight(1f)
                )
            }

            RestoTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch in '۰'..'۹' } },
                visualTransformation = ThousandsSeparatorVisualTransformation(true),
                label = "مبلغ تسویه ($currencyUnit) *",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )

            if (!useCheque) {
                AccountPickerDropdown(
                    accounts = accounts,
                    selectedAccountId = accountId,
                    onSelect = { accountId = it.account.id },
                    label = if (isPayable) "پرداخت از حساب *" else "واریز به حساب *"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        TransactionMethod.CARD_TO_CARD to "کارت به کارت",
                        TransactionMethod.POS to "کارتخوان",
                        TransactionMethod.CASH to "نقدی"
                    ).forEach { (m, lbl) ->
                        FilterChip(
                            selected = method == m,
                            onClick = { method = m },
                            label = { Text(lbl, fontSize = 11.sp) }
                        )
                    }
                }
                ShamsiDatePickerField(
                    label = "تاریخ پرداخت / دریافت",
                    selectedMillis = occurredAt,
                    onDateSelected = { occurredAt = it }
                )
                ReceiptAttachmentRow(
                    receiptRefNumber = ref,
                    onRefChange = { ref = it },
                    receiptImagePath = imgPath,
                    onImageSaved = { imgPath = it },
                    onClearImage = { imgPath = null }
                )
            } else {
                RestoTextField(
                    value = chequeNumber,
                    onValueChange = { chequeNumber = it },
                    label = "شماره چک *",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                RestoTextField(
                    value = sayadId,
                    onValueChange = {
                        sayadId = it.filter { ch -> ch.isDigit() || ch in '۰'..'۹' }.take(16)
                    },
                    label = "شناسه صیاد (اختیاری)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                if (!isPayable) {
                    RestoTextField(
                        value = issuerBankName,
                        onValueChange = { issuerBankName = it },
                        label = "بانک صادرکننده چک"
                    )
                }
                AccountPickerDropdown(
                    accounts = accounts,
                    selectedAccountId = chequeBankId,
                    onSelect = { chequeBankId = it.account.id },
                    label = if (isPayable) "از حساب بانکی ما *" else "حساب مقصد وصول",
                    onlyBanks = true,
                    allowUnassigned = !isPayable,
                    onUnassignedClick = { chequeBankId = null }
                )
                ShamsiDatePickerField(
                    label = "تاریخ سررسید چک",
                    selectedMillis = chequeDue,
                    onDateSelected = { chequeDue = it }
                )
            }

            RestoTextField(
                value = note,
                onValueChange = { note = it },
                label = "توضیحات (اختیاری)"
            )
        }
    }
}

// ============================================================================
// PREVIEWS
// ============================================================================

private val previewAccounts = listOf(
    FinancialAccountWithBalance(
        account = FinancialAccount(
            id = "acc-1",
            orgId = "org1",
            storeId = "store1",
            type = AccountType.BANK,
            title = "حساب جاری بانک ملی",
            bankName = "بانک ملی",
            accountNumber = "0102030405",
            isDefault = true
        ),
        currentBalance = 150_000_000L,
        totalInflow = 200_000_000L,
        totalOutflow = 50_000_000L
    ),
    FinancialAccountWithBalance(
        account = FinancialAccount(
            id = "acc-2",
            orgId = "org1",
            storeId = "store1",
            type = AccountType.CASH_BOX,
            title = "صندوق اصلی",
            isDefault = false
        ),
        currentBalance = 25_000_000L,
        totalInflow = 40_000_000L,
        totalOutflow = 15_000_000L
    )
)

private val previewOverview = TreasuryOverview(
    totalLiquidity = 175_000_000L,
    pendingReceivableChequesAmount = 45_000_000L,
    pendingReceivableChequesCount = 2,
    pendingPayableChequesAmount = 20_000_000L,
    pendingPayableChequesCount = 1,
    openReceivableCreditAmount = 15_000_000L,
    openPayableCreditAmount = 8_000_000L
)

private val previewCheque = Cheque(
    id = "chq-1",
    orgId = "org1",
    storeId = "store1",
    direction = ChequeDirection.RECEIVABLE,
    chequeNumber = "458291",
    sayadId = "1234567890123456",
    issuerBankName = "بانک ملت",
    bankAccountId = "acc-1",
    partyType = PartyType.CUSTOMER,
    partyId = "cust-1",
    partyName = "رضا احمدی",
    amount = 25_000_000L,
    issueDate = System.currentTimeMillis() - 86400000L * 5,
    dueDate = System.currentTimeMillis() + 86400000L * 3,
    status = ChequeStatus.PENDING,
    note = "امانی فاکتور فروش شماره ۱۰۱۲"
)

private val previewCreditDebt = CreditDebt(
    id = "debt-1",
    orgId = "org1",
    storeId = "store1",
    direction = DebtDirection.RECEIVABLE,
    partyType = PartyType.CUSTOMER,
    partyId = "cust-1",
    partyName = "محمد حسینی",
    refType = "SALES_ORDER",
    refId = "ord-101",
    refNumber = "ORD-1001",
    installmentLabel = "قسط ۱ از ۳",
    totalAmount = 10_000_000L,
    paidAmount = 2_000_000L,
    dueDate = System.currentTimeMillis() + 86400000L * 2,
    status = DebtStatus.OPEN,
    note = "فروش اقساطی تجهیزات"
)

private val previewCustomers = listOf(
    Customer(id = "cust-1", orgId = "org1", name = "رضا احمدی", phone = "09121112233"),
    Customer(id = "cust-2", orgId = "org1", name = "محمد حسینی", phone = "09123334455")
)

private val previewSuppliers = listOf(
    Supplier(id = "sup-1", orgId = "org1", name = "شرکت پخش مواد اولیه پارس", phone = "02188889999")
)

@Preview(name = "Cheques & Credits Screen Preview", showBackground = true)
@Composable
fun ChequesAndCreditsScreenPreview() {
    RestoTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            ChequesAndCreditsScreenContent(
                accounts = previewAccounts,
                cheques = listOf(previewCheque),
                creditDebts = listOf(previewCreditDebt),
                overview = previewOverview,
                customers = previewCustomers,
                suppliers = previewSuppliers,
                purchases = emptyList(),
                isSaving = false,
                snackbarMessage = null
            )
        }
    }
}

@Preview(name = "Summary Stat Chip Preview", showBackground = true)
@Composable
fun SummaryStatChipPreview() {
    RestoTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryStatChip(
                    title = "چک دریافتی در جریان",
                    value = "۴۵٬۰۰۰٬۰۰۰ تومان",
                    modifier = Modifier.weight(1f)
                )
                SummaryStatChip(
                    title = "چک پرداختی پیشِ رو",
                    value = "۲۰٬۰۰۰٬۰۰۰ تومان",
                    isError = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Preview(name = "Cheque Card Item Preview", showBackground = true)
@Composable
fun ChequeCardItemPreview() {
    RestoTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(modifier = Modifier.padding(16.dp)) {
                ChequeCardItem(
                    cheque = previewCheque,
                    bankAccountTitle = "بانک ملی",
                    currencyUnit = "تومان",
                    nowMillis = System.currentTimeMillis(),
                    onDeposit = {},
                    onClear = {},
                    onBounce = {},
                    onEndorse = {},
                    onCancel = {},
                    onPreviewImage = {}
                )
            }
        }
    }
}

@Preview(name = "Credit Debt Card Item Preview", showBackground = true)
@Composable
fun CreditDebtCardItemPreview() {
    RestoTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(modifier = Modifier.padding(16.dp)) {
                CreditDebtCardItem(
                    debt = previewCreditDebt,
                    currencyUnit = "تومان",
                    nowMillis = System.currentTimeMillis(),
                    onSettleClick = {}
                )
            }
        }
    }
}

@Preview(name = "Standalone Cheque Dialog Preview", showBackground = true)
@Composable
fun StandaloneChequeDialogPreview() {
    RestoTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            StandaloneChequeDialog(
                initialDirection = ChequeDirection.RECEIVABLE,
                accounts = previewAccounts,
                customers = previewCustomers,
                suppliers = previewSuppliers,
                defaultBankId = "acc-1",
                currencyUnit = "تومان",
                confirmLoading = false,
                onDismiss = {},
                onSubmit = { _, _, _, _, _ -> }
            )
        }
    }
}

@Preview(name = "Clear Cheque Dialog Preview", showBackground = true)
@Composable
fun ClearChequeDialogPreview() {
    RestoTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            ClearChequeDialog(
                cheque = previewCheque,
                accounts = previewAccounts,
                defaultBankId = "acc-1",
                currencyUnit = "تومان",
                confirmLoading = false,
                onDismiss = {},
                onConfirm = { _, _ -> }
            )
        }
    }
}

@Preview(name = "Deposit Cheque Dialog Preview", showBackground = true)
@Composable
fun DepositChequeDialogPreview() {
    RestoTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            DepositChequeDialog(
                cheque = previewCheque,
                accounts = previewAccounts,
                defaultBankId = "acc-1",
                confirmLoading = false,
                onDismiss = {},
                onConfirm = {}
            )
        }
    }
}

@Preview(name = "Endorse Cheque Dialog Preview", showBackground = true)
@Composable
fun EndorseChequeDialogPreview() {
    RestoTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            EndorseChequeDialog(
                cheque = previewCheque,
                suppliers = previewSuppliers,
                purchases = emptyList(),
                currencyUnit = "تومان",
                confirmLoading = false,
                onDismiss = {},
                onConfirm = { _, _, _, _ -> }
            )
        }
    }
}

@Preview(name = "Settle Debt Dialog Preview", showBackground = true)
@Composable
fun SettleDebtDialogPreview() {
    RestoTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            SettleDebtDialog(
                debt = previewCreditDebt,
                accounts = previewAccounts,
                defaultBankId = "acc-1",
                currencyUnit = "تومان",
                confirmLoading = false,
                onDismiss = {},
                onConfirmCash = { _, _, _, _, _, _, _ -> },
                onConfirmCheque = {}
            )
        }
    }
}

