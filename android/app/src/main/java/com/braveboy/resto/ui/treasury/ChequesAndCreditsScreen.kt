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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.SwapHoriz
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
import com.braveboy.resto.data.model.AccountTransaction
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
import com.braveboy.resto.domain.treasury.CreditGuaranteeType
import com.braveboy.resto.domain.treasury.DebtDirection
import com.braveboy.resto.domain.treasury.DebtStatus
import com.braveboy.resto.domain.treasury.DueUrgency
import com.braveboy.resto.domain.treasury.ImmediatePaymentInput
import com.braveboy.resto.domain.treasury.PartyType
import com.braveboy.resto.domain.treasury.PaymentSplitPlan
import com.braveboy.resto.domain.treasury.TransactionMethod
import com.braveboy.resto.domain.treasury.TransactionSourceType
import com.braveboy.resto.domain.treasury.TreasuryMath
import com.braveboy.resto.ui.components.AccountPickerDropdown
import com.braveboy.resto.ui.components.PaymentSplitEditor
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
import com.braveboy.resto.ui.components.SettlementMode
import com.braveboy.resto.ui.components.ShamsiDatePickerField
import com.braveboy.resto.ui.theme.RestoShapes
import com.braveboy.resto.ui.theme.RestoSpacing
import com.braveboy.resto.ui.theme.RestoTheme
import com.braveboy.resto.util.PersianFormatter
import com.braveboy.resto.util.ThousandsSeparatorVisualTransformation

private enum class TreasuryFilter(val titleFa: String) {
    ALL("همه"),
    ACTIVE("در جریان"),
    DUE_SOON("نزدیک و سررسید گذشته"),
    COMPLETED("تسویه‌شده"),
    BOUNCED("برگشتی")
}

enum class TreasurySectionFocus {
    CHEQUES_ONLY,
    CREDITS_ONLY,
    ALL
}

@Composable
fun ChequesScreen(
    modifier: Modifier = Modifier,
    viewModel: ChequesAndCreditsViewModel,
    currencyUnit: String = "تومان",
    onOpenCredits: () -> Unit = {},
    onOpenPartyStatements: () -> Unit = {},
    onOpenBankSms: () -> Unit = {},
    onBackClick: () -> Unit = {}
) {
    ChequesAndCreditsScreen(
        modifier = modifier,
        viewModel = viewModel,
        currencyUnit = currencyUnit,
        focusSection = TreasurySectionFocus.CHEQUES_ONLY,
        onOpenOtherSection = onOpenCredits,
        onOpenPartyStatements = onOpenPartyStatements,
        onOpenBankSms = onOpenBankSms,
        onBackClick = onBackClick
    )
}

@Composable
fun CreditsScreen(
    modifier: Modifier = Modifier,
    viewModel: ChequesAndCreditsViewModel,
    currencyUnit: String = "تومان",
    onOpenCheques: () -> Unit = {},
    onOpenPartyStatements: () -> Unit = {},
    onOpenBankSms: () -> Unit = {},
    onBackClick: () -> Unit = {}
) {
    ChequesAndCreditsScreen(
        modifier = modifier,
        viewModel = viewModel,
        currencyUnit = currencyUnit,
        focusSection = TreasurySectionFocus.CREDITS_ONLY,
        onOpenOtherSection = onOpenCheques,
        onOpenPartyStatements = onOpenPartyStatements,
        onOpenBankSms = onOpenBankSms,
        onBackClick = onBackClick
    )
}

@Composable
fun ChequesAndCreditsScreen(
    modifier: Modifier = Modifier,
    viewModel: ChequesAndCreditsViewModel,
    currencyUnit: String = "تومان",
    focusSection: TreasurySectionFocus = TreasurySectionFocus.ALL,
    onOpenOtherSection: (() -> Unit)? = null,
    onOpenPartyStatements: () -> Unit = {},
    onOpenBankSms: () -> Unit = {},
    onBackClick: () -> Unit = {}
) {
    val accounts by viewModel.accounts.collectAsState()
    val cheques by viewModel.cheques.collectAsState()
    val creditDebts by viewModel.creditDebts.collectAsState()
    val allTransactions by viewModel.allTransactions.collectAsState()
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
        allTransactions = allTransactions,
        overview = overview,
        customers = customers,
        suppliers = suppliers,
        purchases = purchases,
        isSaving = isSaving,
        snackbarMessage = snackbarMessage,
        currencyUnit = currencyUnit,
        focusSection = focusSection,
        onOpenOtherSection = onOpenOtherSection,
        onOpenPartyStatements = onOpenPartyStatements,
        onOpenBankSms = onOpenBankSms,
        onBackClick = onBackClick,
        onClearSnackbarMessage = { viewModel.clearSnackbarMessage() },
        onCreateStandaloneCredit = { dir, pType, pId, pName, amt, due, label, refNum, gType, gRef, gImg, note ->
            viewModel.createStandaloneCreditDebt(
                direction = dir,
                partyType = pType,
                partyId = pId,
                partyName = pName,
                amount = amt,
                dueDate = due,
                installmentLabel = label,
                refNumber = refNum,
                guaranteeType = gType,
                guaranteeRef = gRef,
                guaranteeImagePath = gImg,
                note = note
            )
        },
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
        },
        onSettlePartyDebtsGradually = { pType, pId, pName, plan, occurredAt, note ->
            viewModel.settlePartyDebtsGradually(pType, pId, pName, plan, occurredAt, note)
        },
        onSettleOrConvertCheque = { chequeId, plan, keepPartial, occurredAt, note ->
            viewModel.settleOrConvertCheque(chequeId, plan, keepPartial, occurredAt, note)
        }
    )
}

@Composable
fun ChequesAndCreditsScreenContent(
    modifier: Modifier = Modifier,
    accounts: List<FinancialAccountWithBalance>,
    cheques: List<Cheque>,
    creditDebts: List<CreditDebt>,
    allTransactions: List<AccountTransaction> = emptyList(),
    overview: TreasuryOverview,
    customers: List<Customer>,
    suppliers: List<Supplier>,
    purchases: List<Purchase>,
    isSaving: Boolean,
    snackbarMessage: String?,
    currencyUnit: String = "تومان",
    focusSection: TreasurySectionFocus = TreasurySectionFocus.ALL,
    onOpenOtherSection: (() -> Unit)? = null,
    onOpenPartyStatements: () -> Unit = {},
    onOpenBankSms: () -> Unit = {},
    onBackClick: () -> Unit = {},
    onClearSnackbarMessage: () -> Unit = {},
    onCreateStandaloneCredit: (
        DebtDirection,
        PartyType,
        String,
        String,
        Long,
        Long,
        String,
        String,
        CreditGuaranteeType,
        String,
        String?,
        String
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _ -> },
    onCreateStandaloneCheque: (ChequeDirection, PartyType, String, String, ChequeInput) -> Unit = { _, _, _, _, _ -> },
    onClearCheque: (String, String, Long) -> Unit = { _, _, _ -> },
    onDepositCheque: (String, String) -> Unit = { _, _ -> },
    onEndorseCheque: (String, String, String, String?, String) -> Unit = { _, _, _, _, _ -> },
    onBounceCheque: (String, String) -> Unit = { _, _ -> },
    onCancelCheque: (String, String) -> Unit = { _, _ -> },
    onSettleDebt: (String, String, TransactionMethod, Long, String, String?, Long, String) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onSettleDebtWithCheque: (String, ChequeInput) -> Unit = { _, _ -> },
    onSettlePartyDebtsGradually: (PartyType, String, String, PaymentSplitPlan, Long, String) -> Unit = { _, _, _, _, _, _ -> },
    onSettleOrConvertCheque: (String, PaymentSplitPlan, Boolean, Long, String) -> Unit = { _, _, _, _, _ -> }
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember(focusSection) { mutableIntStateOf(0) }
    var activeFilter by remember { mutableStateOf(TreasuryFilter.ACTIVE) }
    var filterAccountId by remember { mutableStateOf<String?>(null) }

    var isNewChequeOpen by remember { mutableStateOf(false) }
    var isNewCreditOpen by remember { mutableStateOf(false) }
    var chequeToClear by remember { mutableStateOf<Cheque?>(null) }
    var chequeToDeposit by remember { mutableStateOf<Cheque?>(null) }
    var chequeToEndorse by remember { mutableStateOf<Cheque?>(null) }
    var chequeToBounce by remember { mutableStateOf<Cheque?>(null) }
    var chequeToConvert by remember { mutableStateOf<Cheque?>(null) }
    var debtToSettle by remember { mutableStateOf<CreditDebt?>(null) }
    var isGradualSettlementOpen by remember { mutableStateOf(false) }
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

                TreasuryFilter.COMPLETED ->
                    c.status == ChequeStatus.CLEARED || c.status == ChequeStatus.ENDORSED || c.status == ChequeStatus.CONVERTED

                TreasuryFilter.BOUNCED -> c.status == ChequeStatus.BOUNCED
            }
        }
    }

    val isCreditsView = focusSection == TreasurySectionFocus.CREDITS_ONLY ||
            (focusSection == TreasurySectionFocus.ALL && selectedTab == 2)

    val filteredDebts = remember(creditDebts, activeFilter, selectedTab, focusSection, now) {
        creditDebts.filter { d ->
            if (focusSection == TreasurySectionFocus.CREDITS_ONLY) {
                if (selectedTab == 1 && d.direction != DebtDirection.RECEIVABLE) return@filter false
                if (selectedTab == 2 && d.direction != DebtDirection.PAYABLE) return@filter false
            }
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

    if (isNewCreditOpen) {
        StandaloneCreditDialog(
            initialDirection = if (focusSection == TreasurySectionFocus.CREDITS_ONLY && selectedTab == 2) {
                DebtDirection.PAYABLE
            } else {
                DebtDirection.RECEIVABLE
            },
            customers = customers,
            suppliers = suppliers,
            currencyUnit = currencyUnit,
            confirmLoading = isSaving,
            onDismiss = { isNewCreditOpen = false },
            onSubmit = { dir, pType, pId, pName, amt, due, label, refNum, gType, gRef, gImg, note ->
                onCreateStandaloneCredit(
                    dir,
                    pType,
                    pId,
                    pName,
                    amt,
                    due,
                    label,
                    refNum,
                    gType,
                    gRef,
                    gImg,
                    note
                )
                isNewCreditOpen = false
            }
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
        val historyTxs = allTransactions.filter {
            it.sourceId == debt.refId &&
                    (it.sourceType == TransactionSourceType.CUSTOMER_SETTLEMENT ||
                            it.sourceType == TransactionSourceType.SUPPLIER_SETTLEMENT)
        }
        SettleDebtDialog(
            debt = debt,
            historyTransactions = historyTxs,
            accounts = accounts,
            defaultBankId = defaultBankId,
            currencyUnit = currencyUnit,
            confirmLoading = isSaving,
            onDismiss = { debtToSettle = null },
            onPreviewImage = { previewImagePath = it },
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

    chequeToConvert?.let { chq ->
        SettleOrConvertChequeDialog(
            cheque = chq,
            accounts = accounts,
            currencyUnit = currencyUnit,
            confirmLoading = isSaving,
            onDismiss = { chequeToConvert = null },
            onConfirm = { plan, keepPartial, occurredAt, note ->
                onSettleOrConvertCheque(chq.id, plan, keepPartial, occurredAt, note)
                chequeToConvert = null
            }
        )
    }

    if (isGradualSettlementOpen) {
        GradualPartySettlementDialog(
            openDebts = creditDebts.filter { it.status.isOpen() && it.remainingAmount > 0L },
            customers = customers,
            suppliers = suppliers,
            accounts = accounts,
            currencyUnit = currencyUnit,
            confirmLoading = isSaving,
            onDismiss = { isGradualSettlementOpen = false },
            onConfirm = { pType, pId, pName, plan, occurredAt, note ->
                onSettlePartyDebtsGradually(pType, pId, pName, plan, occurredAt, note)
                isGradualSettlementOpen = false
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
                title = when (focusSection) {
                    TreasurySectionFocus.CHEQUES_ONLY -> "مدیریت چک‌ها"
                    TreasurySectionFocus.CREDITS_ONLY -> "مدیریت نسیه و اقساط"
                    TreasurySectionFocus.ALL -> "سررسید مالی"
                },
                onNavigationClick = onBackClick,
                actions = {
                    if (onOpenOtherSection != null && focusSection != TreasurySectionFocus.ALL) {
                        IconButton(onClick = onOpenOtherSection) {
                            Icon(
                                imageVector = if (focusSection == TreasurySectionFocus.CHEQUES_ONLY) {
                                    Icons.AutoMirrored.Rounded.ReceiptLong
                                } else {
                                    Icons.Rounded.EventNote
                                },
                                contentDescription = if (focusSection == TreasurySectionFocus.CHEQUES_ONLY) {
                                    "رفتن به نسیه و اقساط"
                                } else {
                                    "رفتن به مدیریت چک‌ها"
                                }
                            )
                        }
                    }
                    IconButton(onClick = onOpenBankSms) {
                        Icon(
                            imageVector = Icons.Rounded.Sms,
                            contentDescription = "پیامک‌های بانکی"
                        )
                    }
                    IconButton(onClick = onOpenPartyStatements) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = "وضعیت حساب مشتریان و تأمین‌کنندگان"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (isCreditsView) isNewCreditOpen = true else isNewChequeOpen = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = if (isCreditsView) "ثبت نسیه جدید" else "ثبت چک جدید"
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(top = innerPadding.calculateTopPadding())
                .fillMaxSize()
        ) {
            if (focusSection != TreasurySectionFocus.CREDITS_ONLY) {
                // Cheque Summary Overview Row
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
            }
            if (focusSection != TreasurySectionFocus.CHEQUES_ONLY) {
                // Credit Summary Overview Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = RestoSpacing.md,
                            vertical = if (focusSection == TreasurySectionFocus.CREDITS_ONLY) 8.dp else 0.dp
                        ),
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
            }

            Spacer(modifier = Modifier.height(6.dp))

            when (focusSection) {
                TreasurySectionFocus.CHEQUES_ONLY -> {
                    TabRow(selectedTabIndex = selectedTab.coerceIn(0, 1)) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = {
                                Text(
                                    "چک دریافتی",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = {
                                Text(
                                    "چک پرداختی",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        )
                    }
                }

                TreasurySectionFocus.CREDITS_ONLY -> {
                    TabRow(selectedTabIndex = selectedTab.coerceIn(0, 2)) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = {
                                Text(
                                    "همه نسیه‌ها",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = {
                                Text(
                                    "طلب از مشتریان",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        )
                        Tab(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            text = {
                                Text(
                                    "بدهی به تأمین‌کننده",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        )
                    }
                }

                TreasurySectionFocus.ALL -> {
                    TabRow(selectedTabIndex = selectedTab) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = {
                                Text(
                                    "چک دریافتی",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = {
                                Text(
                                    "چک پرداختی",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        )
                        Tab(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            text = {
                                Text(
                                    "نسیه و اقساط",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        )
                    }
                }
            }

            // Filters (hide cheque-only BOUNCED filter when viewing credits)
            val availableFilters = remember(isCreditsView) {
                if (isCreditsView) TreasuryFilter.entries.filter { it != TreasuryFilter.BOUNCED }
                else TreasuryFilter.entries
            }
            if (isCreditsView && activeFilter == TreasuryFilter.BOUNCED) {
                activeFilter = TreasuryFilter.ACTIVE
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = RestoSpacing.md, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(availableFilters.size) { idx ->
                    val f = availableFilters[idx]
                    FilterChip(
                        selected = activeFilter == f,
                        onClick = { activeFilter = f },
                        label = { Text(f.titleFa, fontSize = 11.sp) }
                    )
                }
            }

            // Account filter for cheques
            if (!isCreditsView && bankAccounts.isNotEmpty()) {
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
                if (!isCreditsView) {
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
                                onConvertOrPartial = { chequeToConvert = cheque },
                                onBounce = { chequeToBounce = cheque },
                                onEndorse = { chequeToEndorse = cheque },
                                onCancel = { onCancelCheque(cheque.id, "ابطال توسط کاربر") },
                                onPreviewImage = { previewImagePath = it }
                            )
                        }
                    }
                } else {
                    item {
                        RestoButton(
                            text = "تسویه علی‌الحساب (تدریجی) طرف حساب",
                            onClick = { isGradualSettlementOpen = true },
                            variant = RestoButtonVariant.Outlined,
                            compact = true,
                            fullWidth = true
                        )
                    }
                    if (filteredDebts.isEmpty()) {
                        item {
                            RestoEmptyState(
                                title = "مورد نسیه یا قسطی یافت نشد",
                                description = "می‌توانید نسیه مستقیم (حتی بدون رسید، سفته یا چک) با دکمه زیر ثبت کنید یا هنگام ثبت فاکتور خرید و فروش حالت نسیه را بزنید.",
                                actionText = "ثبت نسیه جدید",
                                onActionClick = { isNewCreditOpen = true }
                            )
                        }
                    } else {
                        items(filteredDebts, key = { it.id }) { debt ->
                            val debtTxs = remember(allTransactions, debt) {
                                allTransactions.filter {
                                    (it.sourceId == debt.refId || it.sourceId == debt.id) &&
                                            (it.sourceType == TransactionSourceType.CUSTOMER_SETTLEMENT ||
                                                    it.sourceType == TransactionSourceType.SUPPLIER_SETTLEMENT)
                                }
                            }
                            CreditDebtCardItem(
                                debt = debt,
                                settlementTransactions = debtTxs,
                                currencyUnit = currencyUnit,
                                nowMillis = now,
                                onSettleClick = { debtToSettle = debt },
                                onPreviewImage = { previewImagePath = it }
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
    onConvertOrPartial: () -> Unit,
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
                            ChequeStatus.CLEARED, ChequeStatus.CONVERTED, ChequeStatus.ENDORSED -> RestoBadgeVariant.Success
                            ChequeStatus.BOUNCED -> RestoBadgeVariant.Error
                            ChequeStatus.PENDING, ChequeStatus.DEPOSITED -> RestoBadgeVariant.Warning
                            else -> RestoBadgeVariant.Neutral
                        }
                    )
                }
            }

            if (cheque.settledAmount > 0L && cheque.status != ChequeStatus.CONVERTED && cheque.status != ChequeStatus.CLEARED) {
                val progress =
                    (cheque.settledAmount.toFloat() / cheque.amount.toFloat()).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
                Text(
                    text = "پرداخت جزئی ثبت‌شده: ${PersianFormatter.formatTomans(cheque.settledAmount.toDouble())} · مانده چک: ${
                        PersianFormatter.formatTomans(
                            cheque.remainingAmount.toDouble()
                        )
                    } $currencyUnit",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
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
            if (cheque.status.canSettleAlternatively()) {
                RestoButton(
                    text = "تسویه نقدی / تدریجی یا تبدیل چک به روش دیگر",
                    onClick = onConvertOrPartial,
                    variant = RestoButtonVariant.Outlined,
                    leadingIcon = Icons.Rounded.SwapHoriz,
                    compact = true,
                    fullWidth = true
                )
            }
        }
    }
}

@Composable
private fun CreditDebtCardItem(
    debt: CreditDebt,
    settlementTransactions: List<AccountTransaction> = emptyList(),
    currencyUnit: String,
    nowMillis: Long,
    onSettleClick: () -> Unit,
    onPreviewImage: (String) -> Unit = {}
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

            if (debt.guaranteeType != CreditGuaranteeType.NONE || !debt.guaranteeImagePath.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val gText = if (debt.guaranteeType != CreditGuaranteeType.NONE) {
                        buildString {
                            append("ضمانت/مدرک: ${debt.guaranteeType.titleFa}")
                            if (debt.guaranteeRef.isNotBlank()) {
                                append(" (${PersianFormatter.toPersianDigits(debt.guaranteeRef)})")
                            }
                        }
                    } else {
                        "تصویر مدرک پیوست"
                    }
                    RestoBadge(
                        text = gText,
                        variant = RestoBadgeVariant.Info
                    )
                    if (!debt.guaranteeImagePath.isNullOrBlank()) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .clickable { onPreviewImage(debt.guaranteeImagePath) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Image,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "تصویر مدرک",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = "بدون سند و ضمانت",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            val receiptTxs = remember(settlementTransactions) {
                settlementTransactions.filter { !it.receiptImagePath.isNullOrBlank() }
            }
            if (receiptTxs.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "فیش‌های پرداختی:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(receiptTxs.size) { idx ->
                            val tx = receiptTxs[idx]
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer)
                                    .clickable { onPreviewImage(tx.receiptImagePath!!) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Image,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = if (receiptTxs.size == 1) "تصویر فیش تسویه" else "فیش ${PersianFormatter.toPersianDigits(idx + 1)} (${PersianFormatter.formatShamsiDate(tx.occurredAt)})",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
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
private fun StandaloneCreditDialog(
    initialDirection: DebtDirection,
    customers: List<Customer>,
    suppliers: List<Supplier>,
    currencyUnit: String,
    confirmLoading: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        direction: DebtDirection,
        partyType: PartyType,
        partyId: String,
        partyName: String,
        amount: Long,
        dueDate: Long,
        installmentLabel: String,
        refNumber: String,
        guaranteeType: CreditGuaranteeType,
        guaranteeRef: String,
        guaranteeImagePath: String?,
        note: String
    ) -> Unit
) {
    var direction by remember { mutableStateOf(initialDirection) }
    var partyId by remember { mutableStateOf("") }
    var partyName by remember { mutableStateOf("") }
    var partyDropdownExpanded by remember { mutableStateOf(false) }

    var amountText by remember { mutableStateOf("") }
    var installmentLabel by remember { mutableStateOf("نسیه مستقیم") }
    var refNumber by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf(System.currentTimeMillis() + 30L * TreasuryMath.DAY_MILLIS) }
    var guaranteeType by remember { mutableStateOf(CreditGuaranteeType.NONE) }
    var guaranteeRef by remember { mutableStateOf("") }
    var guaranteeImagePath by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf("") }

    val amountVal = PersianFormatter.parsePrice(amountText).toLong()
    val isPayable = direction == DebtDirection.PAYABLE
    val pType = if (isPayable) PartyType.SUPPLIER else PartyType.CUSTOMER
    val validationError = when {
        partyName.isBlank() -> "نام طرف حساب را وارد یا انتخاب کنید."
        amountVal <= 0L -> "مبلغ نسیه باید بیشتر از صفر باشد."
        else -> null
    }
    val canSave = validationError == null

    RestoDialog(
        modifier = Modifier
            .navigationBarsPadding()
            .statusBarsPadding(),
        title = "ثبت نسیه جدید",
        confirmText = "ثبت نسیه",
        confirmLoading = confirmLoading,
        confirmEnabled = canSave,
        errorMessage = validationError,
        onConfirm = {
            onSubmit(
                direction,
                pType,
                partyId.ifBlank { "MANUAL-${partyName.trim()}" },
                partyName.trim(),
                amountVal,
                dueDate,
                installmentLabel.trim().ifBlank { "نسیه مستقیم" },
                refNumber.trim(),
                guaranteeType,
                if (guaranteeType == CreditGuaranteeType.NONE) "" else guaranteeRef.trim(),
                if (guaranteeType == CreditGuaranteeType.NONE) null else guaranteeImagePath,
                note.trim()
            )
        },
        onDismissRequest = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(RestoSpacing.sm)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !isPayable,
                    onClick = {
                        direction = DebtDirection.RECEIVABLE
                        partyId = ""
                        partyName = ""
                    },
                    label = { Text("طلب از مشتری", fontSize = 11.sp) },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = isPayable,
                    onClick = {
                        direction = DebtDirection.PAYABLE
                        partyId = ""
                        partyName = ""
                    },
                    label = { Text("بدهی به تأمین‌کننده", fontSize = 11.sp) },
                    modifier = Modifier.weight(1f)
                )
            }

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
                    label = { Text(if (isPayable) "نام تأمین‌کننده / فروشنده *" else "نام مشتری / خریدار *") },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = partyDropdownExpanded)
                    },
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
                value = amountText,
                onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch in '۰'..'۹' } },
                visualTransformation = ThousandsSeparatorVisualTransformation(true),
                label = "مبلغ نسیه ($currencyUnit) *",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            ShamsiDatePickerField(
                label = "تاریخ سررسید بازپرداخت *",
                selectedMillis = dueDate,
                onDateSelected = { dueDate = it }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RestoTextField(
                    value = installmentLabel,
                    onValueChange = { installmentLabel = it },
                    label = "عنوان / قسط (اختیاری)",
                    modifier = Modifier.weight(1f)
                )
                RestoTextField(
                    value = refNumber,
                    onValueChange = { refNumber = it },
                    label = "شماره فاکتور/سند (اختیاری)",
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = "ضمانت یا مدرک نسیه (اختیاری):",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                CreditGuaranteeType.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        pair.forEach { gType ->
                            FilterChip(
                                selected = guaranteeType == gType,
                                onClick = {
                                    guaranteeType = gType
                                    if (gType == CreditGuaranteeType.NONE) {
                                        guaranteeRef = ""
                                        guaranteeImagePath = null
                                    }
                                },
                                label = {
                                    Text(
                                        text = gType.titleFa,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
            if (guaranteeType != CreditGuaranteeType.NONE) {
                ReceiptAttachmentRow(
                    receiptRefNumber = guaranteeRef,
                    onRefChange = { guaranteeRef = it },
                    receiptImagePath = guaranteeImagePath,
                    onImageSaved = { guaranteeImagePath = it },
                    onClearImage = { guaranteeImagePath = null },
                    refLabel = "شماره / توضیح ${guaranteeType.titleFa} (اختیاری)",
                    imageFolder = "debts"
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
    val chequeValidationError = when {
        chequeNumber.isBlank() -> "شماره چک را وارد کنید."
        amountVal <= 0L -> "مبلغ چک باید بیشتر از صفر باشد."
        isPayable && bankAccountId.isNullOrBlank() -> "حساب بانکی صادرکننده چک را انتخاب کنید."
        else -> null
    }
    val canSubmit = chequeValidationError == null

    RestoDialog(
        title = "ثبت چک جدید",
        confirmText = "ثبت چک",
        confirmLoading = confirmLoading,
        confirmEnabled = canSubmit,
        errorMessage = chequeValidationError,
        onConfirm = {
            val pType =
                if (direction == ChequeDirection.RECEIVABLE) PartyType.CUSTOMER else PartyType.SUPPLIER
            val resolvedName =
                partyName.trim().ifBlank { if (isPayable) "تأمین‌کننده" else "مشتری" }
            onSubmit(
                direction,
                pType,
                partyId.ifBlank { if (partyName.isNotBlank()) "MANUAL-$resolvedName" else "" },
                resolvedName,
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
        errorMessage = if (selectedBankId.isBlank()) "ابتدا یک حساب بانکی تعریف یا انتخاب کنید." else null,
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
        errorMessage = if (selectedBankId.isBlank()) "حساب بانکی مقصد را انتخاب کنید." else null,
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
        errorMessage = if (selectedSupplier == null) "ابتدا یک تأمین‌کننده ثبت یا انتخاب کنید." else null,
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
    historyTransactions: List<AccountTransaction> = emptyList(),
    accounts: List<FinancialAccountWithBalance>,
    defaultBankId: String?,
    currencyUnit: String,
    confirmLoading: Boolean,
    onDismiss: () -> Unit,
    onPreviewImage: (String) -> Unit = {},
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
    val settleValidationError = if (useCheque) {
        when {
            chequeNumber.isBlank() -> "شماره چک را وارد کنید."
            amountVal <= 0L -> "مبلغ چک باید بیشتر از صفر باشد."
            amountVal > remaining -> "مبلغ تسویه نمی‌تواند بیشتر از مانده (${
                PersianFormatter.formatTomans(
                    remaining.toDouble()
                )
            } $currencyUnit) باشد."

            isPayable && chequeBankId.isNullOrBlank() -> "حساب بانکی صادرکننده چک را انتخاب کنید."
            else -> null
        }
    } else {
        when {
            amountVal <= 0L -> "مبلغ تسویه باید بیشتر از صفر باشد."
            amountVal > remaining -> "مبلغ تسویه نمی‌تواند بیشتر از مانده (${
                PersianFormatter.formatTomans(
                    remaining.toDouble()
                )
            } $currencyUnit) باشد."

            accountId.isBlank() -> "حساب بانکی یا صندوق مقصد/مبدأ را انتخاب کنید."
            else -> null
        }
    }
    val canConfirm = settleValidationError == null

    RestoDialog(
        modifier = Modifier
            .statusBarsPadding()
            .navigationBarsPadding(),
        title = "تسویه ${debt.installmentLabel} (${debt.partyName})",
        confirmText = "ثبت تسویه",
        confirmLoading = confirmLoading,
        confirmEnabled = canConfirm,
        errorMessage = settleValidationError,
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
                text = "مانده فعلی: ${PersianFormatter.formatTomans(remaining.toDouble())} $currencyUnit از ${
                    PersianFormatter.formatTomans(
                        debt.totalAmount.toDouble()
                    )
                } $currencyUnit",
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            if (debt.paidAmount > 0L) {
                RestoCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "پرداخت‌های تدریجی قبلی (${PersianFormatter.formatTomans(debt.paidAmount.toDouble())} $currencyUnit):",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = RestoTheme.colors.success
                        )
                        historyTransactions.take(6).forEach { tx ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "• ${PersianFormatter.formatShamsiDate(tx.occurredAt)}: ${
                                        PersianFormatter.formatTomans(
                                            tx.amount.toDouble()
                                        )
                                    } $currencyUnit (${tx.method.titleFa})",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (!tx.receiptImagePath.isNullOrBlank()) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer)
                                            .clickable { onPreviewImage(tx.receiptImagePath) }
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Image,
                                            contentDescription = null,
                                            modifier = Modifier.size(12.dp),
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            text = "تصویر فیش",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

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

            // انتخاب سریع مبلغ تدریجی یا کامل
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "۲۵٪" to (remaining * 25L / 100L).coerceAtLeast(1L),
                    "۵۰٪" to (remaining / 2L).coerceAtLeast(1L),
                    "کل مانده" to remaining
                ).forEach { (label, presetVal) ->
                    FilterChip(
                        selected = amountVal == presetVal,
                        onClick = { amountText = presetVal.toString() },
                        label = { Text(label, fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            RestoTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch in '۰'..'۹' } },
                visualTransformation = ThousandsSeparatorVisualTransformation(true),
                label = "مبلغ تسویه ($currencyUnit) *",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )

            if (amountVal in 1 until remaining) {
                Text(
                    text = "تسویه تدریجی: پس از ثبت، مبلغ ${PersianFormatter.formatTomans((remaining - amountVal).toDouble())} $currencyUnit به عنوان مانده باز باقی می‌ماند.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }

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

@Composable
private fun SettleOrConvertChequeDialog(
    cheque: Cheque,
    accounts: List<FinancialAccountWithBalance>,
    currencyUnit: String,
    confirmLoading: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (
        plan: PaymentSplitPlan,
        keepChequeOpenIfPartial: Boolean,
        occurredAt: Long,
        note: String
    ) -> Unit
) {
    val remaining = cheque.remainingAmount
    val isReceivable = cheque.direction == ChequeDirection.RECEIVABLE
    val defaultAccount = remember(accounts) {
        accounts.firstOrNull { it.account.isDefault } ?: accounts.firstOrNull()
    }

    var isPartialInPlace by remember { mutableStateOf(false) }

    // حالت ۱: پرداخت تدریجی روی همین چک
    var partialAccountId by remember { mutableStateOf(defaultAccount?.account?.id.orEmpty()) }
    var partialMethod by remember { mutableStateOf(TransactionMethod.CARD_TO_CARD) }
    var partialAmountText by remember {
        mutableStateOf(
            (remaining / 2L).coerceAtLeast(1L).toString()
        )
    }
    var partialRef by remember { mutableStateOf("") }
    var partialImg by remember { mutableStateOf<String?>(null) }

    // حالت ۲: تسویه جایگزین / تبدیل کامل با روش‌های دیگر (نقد، کارت، ترکیبی، چک جدید، نسیه)
    var splitMode by remember { mutableStateOf(SettlementMode.IMMEDIATE) }
    var splitPlan by remember(cheque.id) {
        mutableStateOf(
            if (defaultAccount != null) {
                PaymentSplitPlan(
                    immediatePayments = listOf(
                        ImmediatePaymentInput(
                            accountId = defaultAccount.account.id,
                            method = TransactionMethod.CASH,
                            amount = remaining
                        )
                    )
                )
            } else {
                PaymentSplitPlan()
            }
        )
    }
    var occurredAt by remember { mutableStateOf(System.currentTimeMillis()) }
    var note by remember { mutableStateOf("") }

    val partialAmountVal = PersianFormatter.parsePrice(partialAmountText).toLong()
    val convertError = if (isPartialInPlace) {
        when {
            partialAccountId.isBlank() -> "حساب بانکی یا صندوق را انتخاب کنید."
            partialAmountVal <= 0L -> "مبلغ پرداخت جزئی باید بیشتر از صفر باشد."
            partialAmountVal >= remaining -> "مبلغ پرداخت جزئی باید کمتر از مانده چک (${
                PersianFormatter.formatTomans(
                    remaining.toDouble()
                )
            } $currencyUnit) باشد."

            else -> null
        }
    } else {
        TreasuryMath.validatePaymentSplit(
            totalAmount = remaining,
            plan = splitPlan,
            isPayableCheque = !isReceivable,
            requireExactMatch = true
        )
    }
    val canConfirm = convertError == null

    RestoDialog(
        modifier = Modifier
            .navigationBarsPadding()
            .statusBarsPadding(),
        title = "تبدیل پرداخت #${PersianFormatter.toPersianDigits(cheque.chequeNumber)}",
        confirmText = if (isPartialInPlace) "ثبت پرداخت جزئی" else "تبدیل / تسویه",
        confirmLoading = confirmLoading,
        confirmEnabled = canConfirm,
        errorMessage = convertError,
        onConfirm = {
            if (isPartialInPlace) {
                val plan = PaymentSplitPlan(
                    immediatePayments = listOf(
                        ImmediatePaymentInput(
                            accountId = partialAccountId,
                            method = partialMethod,
                            amount = partialAmountVal,
                            receiptRefNumber = partialRef,
                            receiptImagePath = partialImg,
                            note = note.trim()
                        )
                    )
                )
                onConfirm(plan, true, occurredAt, note.trim())
            } else {
                onConfirm(splitPlan, false, occurredAt, note.trim())
            }
        },
        onDismissRequest = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(RestoSpacing.sm)) {
            Text(
                text = "طرف حساب: ${cheque.partyName.ifBlank { "-" }} · مانده چک: ${
                    PersianFormatter.formatTomans(
                        remaining.toDouble()
                    )
                } $currencyUnit",
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = !isPartialInPlace,
                    onClick = { isPartialInPlace = false },
                    label = { Text("تبدیل / تسویه جایگزین", fontSize = 11.sp) },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = isPartialInPlace,
                    onClick = { isPartialInPlace = true },
                    label = { Text("پرداخت جزئی (چک بماند)", fontSize = 11.sp) },
                    modifier = Modifier.weight(1f)
                )
            }

            if (isPartialInPlace) {
                Text(
                    text = "بخش پرداخت‌شده ثبت و لاشه چک با مانده کاهش‌یافته باز می‌ماند.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AccountPickerDropdown(
                    accounts = accounts,
                    selectedAccountId = partialAccountId,
                    onSelect = { partialAccountId = it.account.id },
                    label = if (isReceivable) "واریز به حساب *" else "پرداخت از حساب *"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        TransactionMethod.CASH to "نقدی",
                        TransactionMethod.CARD_TO_CARD to "کارت‌به‌کارت",
                        TransactionMethod.POS to "کارتخوان"
                    ).forEach { (m, lbl) ->
                        FilterChip(
                            selected = partialMethod == m,
                            onClick = { partialMethod = m },
                            label = { Text(lbl, fontSize = 11.sp) }
                        )
                    }
                }
                RestoTextField(
                    value = partialAmountText,
                    onValueChange = {
                        partialAmountText = it.filter { ch -> ch.isDigit() || ch in '۰'..'۹' }
                    },
                    visualTransformation = ThousandsSeparatorVisualTransformation(true),
                    label = "مبلغ پرداختی فعلی (کمتر از مانده چک) *",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                if (partialAmountVal >= remaining && remaining > 0L) {
                    Text(
                        text = "برای تسویه ۱۰۰٪ چک، حالت «تبدیل / تسویه جایگزین» را انتخاب کنید.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                ReceiptAttachmentRow(
                    receiptRefNumber = partialRef,
                    onRefChange = { partialRef = it },
                    receiptImagePath = partialImg,
                    onImageSaved = { partialImg = it },
                    onClearImage = { partialImg = null }
                )
            } else {
                Text(
                    text = "چک قبلی به‌عنوان «تبدیل‌شده» بسته می‌شود و پرداخت نقدی/کارت + بخش نسیه یا چک جدید ثبت می‌گردد.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                PaymentSplitEditor(
                    totalAmount = remaining,
                    accounts = accounts,
                    isPayable = !isReceivable,
                    currencyUnit = currencyUnit,
                    mode = splitMode,
                    onModeChange = { splitMode = it },
                    plan = splitPlan,
                    onPlanChange = { splitPlan = it }
                )
            }

            ShamsiDatePickerField(
                label = "تاریخ تسویه / تبدیل",
                selectedMillis = occurredAt,
                onDateSelected = { occurredAt = it }
            )
            RestoTextField(
                value = note,
                onValueChange = { note = it },
                label = "توضیحات (مثلاً تعویض با نقدی و نسیه)"
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GradualPartySettlementDialog(
    openDebts: List<CreditDebt>,
    customers: List<Customer>,
    suppliers: List<Supplier>,
    accounts: List<FinancialAccountWithBalance>,
    currencyUnit: String,
    confirmLoading: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (
        partyType: PartyType,
        partyId: String,
        partyName: String,
        plan: PaymentSplitPlan,
        occurredAt: Long,
        note: String
    ) -> Unit
) {
    var partyType by remember { mutableStateOf(PartyType.CUSTOMER) }
    val partiesWithBalance = remember(partyType, openDebts, customers, suppliers) {
        val grouped = openDebts.filter { it.partyType == partyType }.groupBy { it.partyId }
        val known = when (partyType) {
            PartyType.CUSTOMER -> customers.map { c ->
                val rem = grouped[c.id]?.sumOf { it.remainingAmount } ?: 0L
                Triple(c.id, c.name, rem)
            }

            PartyType.SUPPLIER -> suppliers.map { s ->
                val rem = grouped[s.id]?.sumOf { it.remainingAmount } ?: 0L
                Triple(s.id, s.name, rem)
            }

            PartyType.OTHER -> emptyList()
        }
        val knownIds = known.map { it.first }.toSet()
        val extraFromDebts = grouped
            .filterKeys { it !in knownIds }
            .mapNotNull { (pId, list) ->
                val pName =
                    list.firstOrNull()?.partyName?.ifBlank { null } ?: return@mapNotNull null
                Triple(pId, pName, list.sumOf { it.remainingAmount })
            }
        (known + extraFromDebts).sortedByDescending { it.third }
    }

    var selectedPartyId by remember(partyType, partiesWithBalance) {
        mutableStateOf(
            partiesWithBalance.firstOrNull { it.third > 0L }?.first
                ?: partiesWithBalance.firstOrNull()?.first.orEmpty()
        )
    }
    var partyExpanded by remember { mutableStateOf(false) }

    val selectedParty = partiesWithBalance.find { it.first == selectedPartyId }
    val partyOpenDebts = remember(selectedPartyId, openDebts, partyType) {
        openDebts.filter { it.partyType == partyType && it.partyId == selectedPartyId }
            .sortedBy { it.dueDate }
    }
    val totalOpen = partyOpenDebts.sumOf { it.remainingAmount }

    val defaultAccount = remember(accounts) {
        accounts.firstOrNull { it.account.isDefault } ?: accounts.firstOrNull()
    }
    var accountId by remember { mutableStateOf(defaultAccount?.account?.id.orEmpty()) }
    var method by remember { mutableStateOf(TransactionMethod.CARD_TO_CARD) }
    var amountText by remember(selectedPartyId, totalOpen) {
        val suggested = if (totalOpen > 0L) (totalOpen / 2L).coerceAtLeast(1L).toString() else ""
        mutableStateOf(suggested)
    }
    var ref by remember { mutableStateOf("") }
    var imgPath by remember { mutableStateOf<String?>(null) }
    var occurredAt by remember { mutableStateOf(System.currentTimeMillis()) }
    var note by remember { mutableStateOf("") }

    val amountVal = PersianFormatter.parsePrice(amountText).toLong()
    val gradualError = when {
        selectedParty == null -> "طرف حساب را انتخاب کنید."
        accountId.isBlank() -> "حساب بانکی یا صندوق را انتخاب کنید."
        amountVal <= 0L -> "مبلغ پرداختی باید بیشتر از صفر باشد."
        else -> null
    }
    val canConfirm = gradualError == null

    RestoDialog(
        modifier = Modifier
            .statusBarsPadding()
            .navigationBarsPadding(),
        title = "علی‌الحساب (تسویه تدریجی)",
        confirmText = "ثبت پرداخت تدریجی",
        confirmLoading = confirmLoading,
        confirmEnabled = canConfirm,
        errorMessage = gradualError,
        onConfirm = {
            val sel = selectedParty ?: return@RestoDialog
            val plan = PaymentSplitPlan(
                immediatePayments = listOf(
                    ImmediatePaymentInput(
                        accountId = accountId,
                        method = method,
                        amount = amountVal,
                        receiptRefNumber = ref,
                        receiptImagePath = imgPath,
                        note = note.trim()
                    )
                )
            )
            onConfirm(partyType, sel.first, sel.second, plan, occurredAt, note.trim())
        },
        onDismissRequest = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(RestoSpacing.sm)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = partyType == PartyType.CUSTOMER,
                    onClick = { partyType = PartyType.CUSTOMER },
                    label = { Text("دریافت از مشتری") },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = partyType == PartyType.SUPPLIER,
                    onClick = { partyType = PartyType.SUPPLIER },
                    label = { Text("پرداخت به تأمین‌کننده") },
                    modifier = Modifier.weight(1f)
                )
            }

            ExposedDropdownMenuBox(
                expanded = partyExpanded,
                onExpandedChange = { partyExpanded = it }
            ) {
                val label = if (selectedParty != null) {
                    "${selectedParty.second} (بدهی باز: ${
                        PersianFormatter.formatTomans(
                            selectedParty.third.toDouble()
                        )
                    } $currencyUnit)"
                } else {
                    "انتخاب طرف حساب..."
                }
                OutlinedTextField(
                    value = label,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("طرف حساب *") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = partyExpanded) },
                    shape = RestoShapes.medium,
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = partyExpanded,
                    onDismissRequest = { partyExpanded = false }
                ) {
                    partiesWithBalance.forEach { (id, name, rem) ->
                        DropdownMenuItem(
                            text = {
                                Text("$name · مانده باز: ${PersianFormatter.formatTomans(rem.toDouble())} $currencyUnit")
                            },
                            onClick = {
                                selectedPartyId = id
                                partyExpanded = false
                            }
                        )
                    }
                }
            }

            if (partyOpenDebts.isNotEmpty()) {
                RestoCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "جمع بدهی باز: ${PersianFormatter.formatTomans(totalOpen.toDouble())} $currencyUnit (${
                                PersianFormatter.toPersianDigits(
                                    partyOpenDebts.size
                                )
                            } سند - کسر به ترتیب سررسید قدیمی‌تر)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        partyOpenDebts.take(3).forEach { d ->
                            Text(
                                text = "• ${d.installmentLabel.ifBlank { d.refNumber }}: ${
                                    PersianFormatter.formatTomans(
                                        d.remainingAmount.toDouble()
                                    )
                                } $currencyUnit (سررسید ${PersianFormatter.formatShamsiDate(d.dueDate)})",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "۲۵٪" to (totalOpen * 25L / 100L).coerceAtLeast(1L),
                        "۵۰٪" to (totalOpen / 2L).coerceAtLeast(1L),
                        "تسویه کل" to totalOpen
                    ).forEach { (lbl, preset) ->
                        FilterChip(
                            selected = amountVal == preset,
                            onClick = { amountText = preset.toString() },
                            label = { Text(lbl, fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            RestoTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch in '۰'..'۹' } },
                visualTransformation = ThousandsSeparatorVisualTransformation(true),
                label = "مبلغ پرداختی فعلی ($currencyUnit) *",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )

            AccountPickerDropdown(
                accounts = accounts,
                selectedAccountId = accountId,
                onSelect = { accountId = it.account.id },
                label = if (partyType == PartyType.SUPPLIER) "پرداخت از حساب *" else "واریز به حساب *"
            )

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    TransactionMethod.CARD_TO_CARD to "کارت‌به‌کارت",
                    TransactionMethod.CASH to "نقدی",
                    TransactionMethod.POS to "کارتخوان",
                    TransactionMethod.TRANSFER_SHABA to "شبا/پایا"
                ).forEach { (m, lbl) ->
                    FilterChip(
                        selected = method == m,
                        onClick = { method = m },
                        label = { Text(lbl, fontSize = 10.sp) }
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

            RestoTextField(
                value = note,
                onValueChange = { note = it },
                label = "توضیحات (مثلاً قسط اول تسویه بدهی)"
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
                    onConvertOrPartial = {},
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

