package com.braveboy.resto.ui.treasury

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Wallet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.braveboy.resto.data.model.AccountTransaction
import com.braveboy.resto.data.model.Cheque
import com.braveboy.resto.data.model.FinancialAccount
import com.braveboy.resto.data.model.FinancialAccountWithBalance
import com.braveboy.resto.domain.treasury.AccountType
import com.braveboy.resto.domain.treasury.ChequeDirection
import com.braveboy.resto.domain.treasury.ChequeStatus
import com.braveboy.resto.domain.treasury.TransactionDirection
import com.braveboy.resto.domain.treasury.TransactionMethod
import com.braveboy.resto.domain.treasury.TransactionSourceType
import com.braveboy.resto.domain.treasury.TreasuryMath
import com.braveboy.resto.ui.components.AccountPickerDropdown
import com.braveboy.resto.ui.components.ReceiptAttachmentRow
import com.braveboy.resto.ui.components.ReceiptImageViewerDialog
import com.braveboy.resto.ui.components.RestoBadge
import com.braveboy.resto.ui.components.RestoBadgeVariant
import com.braveboy.resto.ui.components.RestoBottomSheet
import com.braveboy.resto.ui.components.RestoButton
import com.braveboy.resto.ui.components.RestoButtonVariant
import com.braveboy.resto.ui.components.RestoCard
import com.braveboy.resto.ui.components.RestoDialog
import com.braveboy.resto.ui.components.RestoEmptyState
import com.braveboy.resto.ui.components.RestoSnackbarHost
import com.braveboy.resto.ui.components.RestoTextField
import com.braveboy.resto.ui.components.RestoTopBar
import com.braveboy.resto.ui.components.ShamsiDatePickerField
import com.braveboy.resto.ui.theme.RestoSpacing
import com.braveboy.resto.ui.theme.RestoTheme
import com.braveboy.resto.util.PersianFormatter
import com.braveboy.resto.util.ThousandsSeparatorVisualTransformation

@Composable
fun BankAccountsScreen(
    modifier: Modifier = Modifier,
    viewModel: BankAccountsViewModel,
    currencyUnit: String = "تومان",
    showStorageBackupNotice: Boolean = false,
    onDismissStorageBackupNotice: () -> Unit = {},
    onOpenSettingsForBackup: () -> Unit = {},
    onNavigateToCheques: () -> Unit = {},
    onNavigateToCredits: () -> Unit = {},
    onNavigateToBankSms: () -> Unit = {},
    onBackClick: () -> Unit = {}
) {
    val accounts by viewModel.accounts.collectAsState()
    val allTransactions by viewModel.allTransactions.collectAsState()
    val allCheques by viewModel.allCheques.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()
    val snackbarMessage by viewModel.snackbarMessage.collectAsState()

    BankAccountsScreenContent(
        accounts = accounts,
        allTransactions = allTransactions,
        allCheques = allCheques,
        isSaving = isSaving,
        snackbarMessage = snackbarMessage,
        currencyUnit = currencyUnit,
        showStorageBackupNotice = showStorageBackupNotice,
        onDismissStorageBackupNotice = onDismissStorageBackupNotice,
        onOpenSettingsForBackup = onOpenSettingsForBackup,
        onNavigateToCheques = onNavigateToCheques,
        onNavigateToCredits = onNavigateToCredits,
        onNavigateToBankSms = onNavigateToBankSms,
        onBackClick = onBackClick,
        onClearSnackbarMessage = viewModel::clearSnackbarMessage,
        onShowMessage = viewModel::showMessage,
        onSaveAccount = viewModel::saveAccount,
        onDeleteAccount = viewModel::deleteAccount,
        onTransferBetweenAccounts = viewModel::transferBetweenAccounts,
        onRecordManualTransaction = viewModel::recordManualTransaction,
        modifier = modifier
    )
}

@Composable
fun BankAccountsScreenContent(
    modifier: Modifier = Modifier,
    accounts: List<FinancialAccountWithBalance>,
    allTransactions: List<AccountTransaction>,
    allCheques: List<Cheque>,
    isSaving: Boolean,
    snackbarMessage: String?,
    currencyUnit: String = "تومان",
    showStorageBackupNotice: Boolean = false,
    onDismissStorageBackupNotice: () -> Unit = {},
    onOpenSettingsForBackup: () -> Unit = {},
    onNavigateToCheques: () -> Unit = {},
    onNavigateToCredits: () -> Unit = {},
    onNavigateToBankSms: () -> Unit = {},
    onBackClick: () -> Unit = {},
    onClearSnackbarMessage: () -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    onSaveAccount: (
        editingId: String?,
        type: AccountType,
        title: String,
        bankName: String,
        ownerName: String,
        cardNumber: String,
        iban: String,
        accountNumber: String,
        initialBalance: Long,
        initialBalanceDate: Long,
        isDefault: Boolean,
        note: String
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _ -> },
    onDeleteAccount: (FinancialAccount) -> Unit = {},
    onTransferBetweenAccounts: (
        fromId: String,
        toId: String,
        amount: Long,
        ref: String,
        imgPath: String?,
        occurredAt: Long,
        note: String
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onRecordManualTransaction: (
        accountId: String,
        direction: TransactionDirection,
        amount: Long,
        method: TransactionMethod,
        partyName: String,
        receiptRefNumber: String,
        receiptImagePath: String?,
        occurredAt: Long,
        note: String
    ) -> Unit = { _, _, _, _, _, _, _, _, _ -> }
) {
    val context = LocalContext.current

    val snackbarHostState = remember { SnackbarHostState() }
    var editingAccount by remember { mutableStateOf<FinancialAccount?>(null) }
    var accountPendingDelete by remember { mutableStateOf<FinancialAccount?>(null) }
    var isAddDialogOpen by remember { mutableStateOf(false) }
    var selectedAccountForDetail by remember { mutableStateOf<FinancialAccountWithBalance?>(null) }
    var isTransferDialogOpen by remember { mutableStateOf(false) }
    var transferDefaultFromId by remember { mutableStateOf<String?>(null) }
    var manualTxAccountId by remember { mutableStateOf<String?>(null) }
    var previewImagePath by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            onClearSnackbarMessage()
        }
    }

    // Keep detail sheet reactive when balances/transactions update
    val liveSelectedDetail = selectedAccountForDetail?.let { sel ->
        accounts.find { it.account.id == sel.account.id } ?: sel
    }

    val totalBank =
        accounts.filter { it.account.type == AccountType.BANK }.sumOf { it.currentBalance }
    val totalCash =
        accounts.filter { it.account.type == AccountType.CASH_BOX }.sumOf { it.currentBalance }
    val totalLiquidity = totalBank + totalCash

    fun copyToClipboard(label: String, text: String) {
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cb?.setPrimaryClip(ClipData.newPlainText(label, text))
        onShowMessage("$label کپی شد")
    }

    fun shareAccountInfo(account: FinancialAccount) {
        val text = TreasuryMath.formatAccountShareText(
            accountTitle = account.title,
            bankName = account.bankName,
            ownerName = account.ownerName,
            cardNumber = account.cardNumber,
            iban = account.iban,
            accountNumber = account.accountNumber
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            putExtra(Intent.EXTRA_TEXT, text)
            type = "text/plain"
        }
        context.startActivity(Intent.createChooser(sendIntent, "ارسال مشخصات حساب بانکی"))
    }

    if (previewImagePath != null) {
        ReceiptImageViewerDialog(
            imagePath = previewImagePath!!,
            onDismiss = { previewImagePath = null }
        )
    }

    if (isAddDialogOpen || editingAccount != null) {
        AccountFormDialog(
            initialAccount = editingAccount,
            currencyUnit = currencyUnit,
            confirmLoading = isSaving,
            onDismiss = {
                isAddDialogOpen = false
                editingAccount = null
            },
            onSubmit = { type, title, bankName, ownerName, card, iban, acctNum, initBal, initDate, isDef, note ->
                onSaveAccount(
                    editingAccount?.id,
                    type,
                    title,
                    bankName,
                    ownerName,
                    card,
                    iban,
                    acctNum,
                    initBal,
                    initDate,
                    isDef,
                    note
                )
                isAddDialogOpen = false
                editingAccount = null
            }
        )
    }

    if (isTransferDialogOpen && accounts.size >= 2) {
        TransferBetweenAccountsDialog(
            accounts = accounts,
            initialFromId = transferDefaultFromId ?: accounts.first().account.id,
            currencyUnit = currencyUnit,
            confirmLoading = isSaving,
            onDismiss = { isTransferDialogOpen = false },
            onSubmit = { fromId, toId, amount, ref, img, occurredAt, note ->
                onTransferBetweenAccounts(fromId, toId, amount, ref, img, occurredAt, note)
                isTransferDialogOpen = false
            }
        )
    }

    manualTxAccountId?.let { accId ->
        val acct = accounts.find { it.account.id == accId }
        ManualAccountTxDialog(
            accountTitle = acct?.account?.title ?: "حساب",
            isCashBox = acct?.account?.type == AccountType.CASH_BOX,
            currencyUnit = currencyUnit,
            confirmLoading = isSaving,
            onDismiss = { manualTxAccountId = null },
            onSubmit = { dir, amt, method, party, ref, img, occurredAt, note ->
                onRecordManualTransaction(
                    accId,
                    dir,
                    amt,
                    method,
                    party,
                    ref,
                    img,
                    occurredAt,
                    note
                )
                manualTxAccountId = null
            }
        )
    }

    liveSelectedDetail?.let { detail ->
        val accountTxs = allTransactions.filter { it.accountId == detail.account.id }
        val accountCheques = allCheques.filter { it.bankAccountId == detail.account.id }
        AccountDetailSheet(
            accountWithBalance = detail,
            transactions = accountTxs,
            cheques = accountCheques,
            currencyUnit = currencyUnit,
            onDismiss = { selectedAccountForDetail = null },
            onNewTxClick = { manualTxAccountId = detail.account.id },
            onTransferClick = {
                transferDefaultFromId = detail.account.id
                isTransferDialogOpen = true
            },
            onEditClick = { editingAccount = detail.account },
            onDeleteClick = { accountPendingDelete = detail.account },
            onShareClick = { shareAccountInfo(detail.account) },
            onPreviewImage = { previewImagePath = it },
            onNavigateToCheques = onNavigateToCheques
        )
    }

    accountPendingDelete?.let { acct ->
        val isCashBox = acct.type == AccountType.CASH_BOX
        val typeLabel = if (isCashBox) "صندوق نقدی" else "حساب بانکی"
        val linkedTxCount = allTransactions.count {
            it.accountId == acct.id || it.relatedAccountId == acct.id
        }
        val linkedChequeCount = allCheques.count { it.bankAccountId == acct.id }
        val hasHistory = linkedTxCount > 0 || linkedChequeCount > 0

        RestoDialog(
            title = if (hasHistory) "حذف از لیست $typeLabel" else "حذف $typeLabel",
            confirmText = if (hasHistory) "حذف از لیست" else "حذف کامل",
            confirmVariant = RestoButtonVariant.Destructive,
            confirmLoading = isSaving,
            onConfirm = {
                onDeleteAccount(acct)
                if (selectedAccountForDetail?.account?.id == acct.id) {
                    selectedAccountForDetail = null
                }
                accountPendingDelete = null
            },
            onDismissRequest = { accountPendingDelete = null }
        ) {
            val message = if (hasHistory) {
                "«${acct.title}» دارای ${PersianFormatter.toPersianDigits(linkedTxCount)} تراکنش و ${
                    PersianFormatter.toPersianDigits(
                        linkedChequeCount
                    )
                } چک ثبت‌شده است. برای حفظ سوابق مالی و فیش‌ها، این $typeLabel بایگانی شده و از لیست حساب‌های فعال و محاسبه نقدینگی حذف می‌شود."
            } else {
                "آیا از حذف کامل «${acct.title}» مطمئن هستید؟ این عملیات قابل بازگشت نیست."
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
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
                title = "‌مدیریت حساب‌ها",
                onNavigationClick = onBackClick,
                actions = {
                    IconButton(onClick = onNavigateToBankSms) {
                        Icon(
                            imageVector = Icons.Rounded.Sms,
                            contentDescription = "پیامک‌های بانکی"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { isAddDialogOpen = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = "افزودن حساب")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .padding(top = innerPadding.calculateTopPadding())
                .fillMaxSize()
                .padding(horizontal = RestoSpacing.md),
            contentPadding = PaddingValues(top = RestoSpacing.sm, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (showStorageBackupNotice) {
                item {
                    RestoCard(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "ذخیره کم‌حجم فیش‌ها و بکاپ تلگرامی",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "تصاویر فیش‌ها و چک‌ها با حفظ خوانایی ارقام با حداقل حجم فشرده می‌شوند. از بخش تنظیمات می‌توانید پوشه دلخواه ذخیره تصاویر را انتخاب کنید و فایل پشتیبان را برای تلگرام بفرستید.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RestoButton(
                                    text = "تنظیم پوشه و بکاپ",
                                    onClick = onOpenSettingsForBackup,
                                    variant = RestoButtonVariant.Primary,
                                    compact = true,
                                    modifier = Modifier.weight(1f)
                                )
                                RestoButton(
                                    text = "متوجه شدم",
                                    onClick = onDismissStorageBackupNotice,
                                    variant = RestoButtonVariant.Text,
                                    compact = true
                                )
                            }
                        }
                    }
                }
            }

            // Total Liquidity Hero Card
            item {
                RestoCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "مجموع نقدینگی موجود (بانک + صندوق)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                        Text(
                            text = "${PersianFormatter.formatTomans(totalLiquidity.toDouble())} $currencyUnit",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(
                                                alpha = 0.2f
                                            )
                                        ),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .background(
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(
                                            alpha = 0.12f
                                        )
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "حساب‌های بانکی",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${PersianFormatter.formatTomans(totalBank.toDouble())} $currencyUnit",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(
                                                alpha = 0.2f
                                            )
                                        ),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .background(
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(
                                            alpha = 0.12f
                                        )
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "صندوق نقدی",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${PersianFormatter.formatTomans(totalCash.toDouble())} $currencyUnit",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (accounts.size >= 2) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RestoButton(
                                    modifier = Modifier.weight(1f),
                                    text = "انتقال بین حساب‌ها",
                                    onClick = {
                                        transferDefaultFromId = accounts.firstOrNull()?.account?.id
                                        isTransferDialogOpen = true
                                    },
                                    variant = RestoButtonVariant.Primary,
                                    compact = true
                                )
                                RestoButton(
                                    modifier = Modifier.weight(1f),
                                    text = "چک‌ها",
                                    onClick = onNavigateToCheques,
                                    variant = RestoButtonVariant.Outlined,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    compact = true
                                )
                                RestoButton(
                                    modifier = Modifier.weight(1f),
                                    text = "نسیه و اقساط",
                                    onClick = onNavigateToCredits,
                                    variant = RestoButtonVariant.Outlined,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    compact = true
                                )
                            }
                        }
                    }
                }
            }

            if (accounts.isEmpty()) {
                item {
                    RestoEmptyState(
                        title = "هنوز حسابی تعریف نشده است",
                        description = "حساب‌های بانکی و صندوق نقدی خود را برای مدیریت نقدینگی، اتصال فیش‌ها و ارسال شماره کارت اضافه کنید.",
                        actionText = "افزودن حساب بانکی",
                        onActionClick = { isAddDialogOpen = true }
                    )
                }
            } else {
                items(accounts, key = { it.account.id }) { item ->
                    FinancialAccountCard(
                        item = item,
                        currencyUnit = currencyUnit,
                        onClick = { selectedAccountForDetail = item },
                        onCopyCard = {
                            if (item.account.cardNumber.isNotBlank()) {
                                copyToClipboard("شماره کارت", item.account.cardNumber)
                            }
                        },
                        onCopyIban = {
                            if (item.account.iban.isNotBlank()) {
                                copyToClipboard("شماره شبا", item.account.iban)
                            }
                        },
                        onShareClick = { shareAccountInfo(item.account) },
                        onEditClick = { editingAccount = item.account },
                        onDeleteClick = { accountPendingDelete = item.account }
                    )
                }
            }

            if (allTransactions.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "آخرین گردش‌های نقدی و فیش‌ها",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(allTransactions.take(15), key = { it.id }) { tx ->
                    val acctTitle =
                        accounts.find { it.account.id == tx.accountId }?.account?.title ?: "حساب"
                    AccountTransactionRowCard(
                        tx = tx,
                        accountTitle = acctTitle,
                        currencyUnit = currencyUnit,
                        onPreviewImage = { previewImagePath = it }
                    )
                }
            }
        }
    }
}

@Composable
private fun FinancialAccountCard(
    item: FinancialAccountWithBalance,
    currencyUnit: String,
    onClick: () -> Unit,
    onCopyCard: () -> Unit,
    onCopyIban: () -> Unit,
    onShareClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit = {}
) {
    val acct = item.account
    val isBank = acct.type == AccountType.BANK

    RestoCard(onClick = onClick) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isBank) Icons.Rounded.AccountBalance else Icons.Rounded.Wallet,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = acct.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (acct.isDefault) {
                                RestoBadge(text = "پیش‌فرض", variant = RestoBadgeVariant.Info)
                            }
                        }
                        val sub = listOfNotNull(
                            acct.bankName.takeIf { it.isNotBlank() }?.let { "بانک $it" },
                            acct.ownerName.takeIf { it.isNotBlank() }
                        ).joinToString(" _ ").ifBlank { acct.type.titleFa }
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEditClick, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "ویرایش",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDeleteClick, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = if (isBank) "حذف حساب" else "حذف صندوق",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Current Balance
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "موجودی فعلی:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${PersianFormatter.formatTomans(item.currentBalance.toDouble())} $currencyUnit",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (item.currentBalance >= 0L) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
            }

            if (isBank && (acct.cardNumber.isNotBlank() || acct.iban.isNotBlank())) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (acct.cardNumber.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "کارت: ${TreasuryMath.formatCardNumber(acct.cardNumber)}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "کپی شماره کارت",
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { onCopyCard() },
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (acct.iban.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "شبا: ${acct.iban}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "کپی شبا",
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { onCopyIban() },
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Pending Cheques & Share Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (item.pendingReceivableCheques > 0L) {
                        RestoBadge(
                            text = "چک ورودی: ${PersianFormatter.formatTomans(item.pendingReceivableCheques.toDouble())}",
                            variant = RestoBadgeVariant.Success
                        )
                    }
                    if (item.pendingPayableCheques > 0L) {
                        RestoBadge(
                            text = "چک خروجی: ${PersianFormatter.formatTomans(item.pendingPayableCheques.toDouble())}",
                            variant = RestoBadgeVariant.Warning
                        )
                    }
                }

                if (isBank) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                            .clickable { onShareClick() }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "ارسال مشخصات",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "ارسال",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountTransactionRowCard(
    tx: AccountTransaction,
    accountTitle: String,
    currencyUnit: String,
    onPreviewImage: (String) -> Unit
) {
    val isIn = tx.direction == TransactionDirection.IN
    val amountColor = if (isIn) RestoTheme.colors.success else MaterialTheme.colorScheme.error

    RestoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        )
        {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (isIn) RestoTheme.colors.successContainer
                        else MaterialTheme.colorScheme.errorContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isIn) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                    contentDescription = null,
                    tint = amountColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Text(
                    text = tx.note.ifBlank { tx.sourceType.titleFa },
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = PersianFormatter.formatShamsiDateTime(tx.occurredAt),
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "${if (isIn) "+" else "−"}${PersianFormatter.formatTomans(tx.amount.toDouble())} $currencyUnit",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    color = amountColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!tx.receiptImagePath.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .clickable { onPreviewImage(tx.receiptImagePath) }
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "فیش",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }
        val meta = buildString {
            append(accountTitle)
            append(" · ${tx.method.titleFa}")
            if (tx.partyName.isNotBlank()) append(" · ${tx.partyName}")
            if (tx.receiptRefNumber.isNotBlank()) append(
                " · فیش: ${PersianFormatter.toPersianDigits(tx.receiptRefNumber)}"
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = meta,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountDetailSheet(
    accountWithBalance: FinancialAccountWithBalance,
    transactions: List<AccountTransaction>,
    cheques: List<Cheque>,
    currencyUnit: String,
    onDismiss: () -> Unit,
    onNewTxClick: () -> Unit,
    onTransferClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit = {},
    onShareClick: () -> Unit,
    onPreviewImage: (String) -> Unit,
    onNavigateToCheques: () -> Unit
) {
    val acct = accountWithBalance.account
    var selectedTab by remember { mutableIntStateOf(0) }

    RestoBottomSheet(
        onDismissRequest = onDismiss,
        title = acct.title,
        subtitle = acct.bankName.ifBlank { acct.type.titleFa }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = RestoSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RestoCard(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "موجودی اولیه:",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "${PersianFormatter.formatTomans(acct.initialBalance.toDouble())} $currencyUnit",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("جمع ورودی‌ها:", fontSize = 12.sp, color = RestoTheme.colors.success)
                        Text(
                            "+${PersianFormatter.formatTomans(accountWithBalance.totalInflow.toDouble())} $currencyUnit",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = RestoTheme.colors.success
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "جمع خروجی‌ها:",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            "−${PersianFormatter.formatTomans(accountWithBalance.totalOutflow.toDouble())} $currencyUnit",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("موجودی فعلی:", fontWeight = FontWeight.Bold)
                        Text(
                            "${PersianFormatter.formatTomans(accountWithBalance.currentBalance.toDouble())} $currencyUnit",
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RestoButton(
                        text = "واریز / برداشت",
                        onClick = onNewTxClick,
                        variant = RestoButtonVariant.Primary,
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                    RestoButton(
                        text = "انتقال",
                        onClick = onTransferClick,
                        variant = RestoButtonVariant.Outlined,
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (acct.type == AccountType.BANK) {
                        RestoButton(
                            text = "ارسال",
                            onClick = onShareClick,
                            variant = RestoButtonVariant.Outlined,
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    RestoButton(
                        text = "ویرایش",
                        onClick = onEditClick,
                        variant = RestoButtonVariant.Outlined,
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                    RestoButton(
                        text = if (acct.type == AccountType.CASH_BOX) "حذف صندوق" else "حذف حساب",
                        onClick = onDeleteClick,
                        variant = RestoButtonVariant.Destructive,
                        leadingIcon = Icons.Rounded.DeleteOutline,
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(
                            "گردش و فیش‌ها (${PersianFormatter.toPersianDigits(transactions.size)})",
                            fontSize = 12.sp
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            "چک‌های این حساب (${PersianFormatter.toPersianDigits(cheques.size)})",
                            fontSize = 12.sp
                        )
                    }
                )
            }

            if (selectedTab == 0) {
                if (transactions.isEmpty()) {
                    Text(
                        text = "هنوز تراکنشی روی این حساب ثبت نشده است.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    transactions.take(25).forEach { tx ->
                        AccountTransactionRowCard(
                            tx = tx,
                            accountTitle = acct.title,
                            currencyUnit = currencyUnit,
                            onPreviewImage = onPreviewImage
                        )
                    }
                }
            } else {
                if (cheques.isEmpty()) {
                    Text(
                        text = "هنوز چک ورودی یا خروجی به این حساب متصل نیست.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    cheques.forEach { c ->
                        val isRecv = c.direction == ChequeDirection.RECEIVABLE
                        RestoCard(onClick = onNavigateToCheques) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${c.direction.titleFa} · شماره ${
                                            PersianFormatter.toPersianDigits(
                                                c.chequeNumber
                                            )
                                        }",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = "${c.partyName.ifBlank { "طرف حساب" }} · سررسید: ${
                                            PersianFormatter.formatShamsiDate(
                                                c.dueDate
                                            )
                                        }",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${PersianFormatter.formatTomans(c.amount.toDouble())} $currencyUnit",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        color = if (isRecv) RestoTheme.colors.success else MaterialTheme.colorScheme.error
                                    )
                                    RestoBadge(
                                        text = c.status.titleFa,
                                        variant = when (c.status) {
                                            ChequeStatus.CLEARED -> RestoBadgeVariant.Success
                                            ChequeStatus.BOUNCED -> RestoBadgeVariant.Error
                                            ChequeStatus.PENDING, ChequeStatus.DEPOSITED -> RestoBadgeVariant.Warning
                                            else -> RestoBadgeVariant.Neutral
                                        }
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

@Composable
private fun AccountFormDialog(
    initialAccount: FinancialAccount?,
    currencyUnit: String,
    confirmLoading: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        type: AccountType,
        title: String,
        bankName: String,
        ownerName: String,
        cardNumber: String,
        iban: String,
        accountNumber: String,
        initialBalance: Long,
        initialBalanceDate: Long,
        isDefault: Boolean,
        note: String
    ) -> Unit
) {
    var type by remember { mutableStateOf(initialAccount?.type ?: AccountType.BANK) }
    var title by remember { mutableStateOf(initialAccount?.title ?: "") }
    var bankName by remember { mutableStateOf(initialAccount?.bankName ?: "") }
    var ownerName by remember { mutableStateOf(initialAccount?.ownerName ?: "") }
    var cardNumber by remember { mutableStateOf(initialAccount?.cardNumber ?: "") }
    var iban by remember { mutableStateOf(initialAccount?.iban ?: "") }
    var accountNumber by remember { mutableStateOf(initialAccount?.accountNumber ?: "") }
    var initialBalanceText by remember {
        mutableStateOf(
            if ((initialAccount?.initialBalance
                    ?: 0L) > 0L
            ) initialAccount!!.initialBalance.toString() else ""
        )
    }
    var initialDate by remember {
        mutableStateOf(initialAccount?.initialBalanceDate?.takeIf { it > 0L }
            ?: System.currentTimeMillis())
    }
    var isDefault by remember { mutableStateOf(initialAccount?.isDefault ?: false) }
    var note by remember { mutableStateOf(initialAccount?.note ?: "") }

    val canSaveAccount = title.isNotBlank() || bankName.isNotBlank() || type == AccountType.CASH_BOX
    RestoDialog(
        modifier = Modifier
            .navigationBarsPadding()
            .statusBarsPadding(),
        title = if (initialAccount == null) "تعریف حساب بانکی / صندوق" else "ویرایش حساب",
        confirmText = "ذخیره حساب",
        confirmLoading = confirmLoading,
        confirmEnabled = canSaveAccount,
        errorMessage = if (!canSaveAccount) "عنوان حساب یا نام بانک را وارد کنید." else null,
        onConfirm = {
            onSubmit(
                type,
                title,
                bankName,
                ownerName,
                cardNumber,
                iban,
                accountNumber,
                PersianFormatter.parsePrice(initialBalanceText).toLong(),
                initialDate,
                isDefault,
                note
            )
        },
        onDismissRequest = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(RestoSpacing.sm)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AccountType.entries.forEach { t ->
                    FilterChip(
                        selected = type == t,
                        onClick = { type = t },
                        label = { Text(t.titleFa) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            RestoTextField(
                value = title,
                onValueChange = { title = it },
                label = if (type == AccountType.BANK) "عنوان حساب (مثلاً حساب اصلی مغازه) *" else "عنوان صندوق *",
                placeholder = if (type == AccountType.BANK) "مثلاً: ملت جاری" else "صندوق مغازه"
            )

            if (type == AccountType.BANK) {
                RestoTextField(
                    value = bankName,
                    onValueChange = { bankName = it },
                    label = "نام بانک (مثلاً ملت، ملی، سامان)"
                )
                RestoTextField(
                    value = ownerName,
                    onValueChange = { ownerName = it },
                    label = "نام صاحب حساب (برای ارسال به مشتری)"
                )
                RestoTextField(
                    value = cardNumber,
                    onValueChange = {
                        cardNumber = it.filter { ch -> ch.isDigit() || ch in '۰'..'۹' }.take(16)
                    },
                    label = "شماره کارت ۱۶ رقمی (بدون رمز/CVV2)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                RestoTextField(
                    value = iban,
                    onValueChange = { iban = it.uppercase() },
                    label = "شماره شبا (IR...)"
                )
                RestoTextField(
                    value = accountNumber,
                    onValueChange = { accountNumber = it },
                    label = "شماره حساب (اختیاری)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }

            RestoTextField(
                value = initialBalanceText,
                onValueChange = {
                    initialBalanceText = it.filter { ch -> ch.isDigit() || ch in '۰'..'۹' }
                },
                visualTransformation = ThousandsSeparatorVisualTransformation(true),
                label = "موجودی اولیه ($currencyUnit)",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                placeholder = "۰"
            )

            ShamsiDatePickerField(
                label = "تاریخ موجودی اولیه",
                selectedMillis = initialDate,
                onDateSelected = { initialDate = it }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "حساب پیش‌فرض",
                    fontSize = 13.sp
                )
                Switch(
                    checked = isDefault,
                    onCheckedChange = { isDefault = it },
                    colors = SwitchDefaults.colors().copy(
                        uncheckedBorderColor = MaterialTheme.colorScheme.primary
                    )
                )
            }

            RestoTextField(
                value = note,
                onValueChange = { note = it },
                label = "یادداشت (اختیاری)"
            )
        }
    }
}

@Composable
private fun ManualAccountTxDialog(
    accountTitle: String,
    isCashBox: Boolean,
    currencyUnit: String,
    confirmLoading: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        direction: TransactionDirection,
        amount: Long,
        method: TransactionMethod,
        partyName: String,
        ref: String,
        imgPath: String?,
        occurredAt: Long,
        note: String
    ) -> Unit
) {
    var direction by remember { mutableStateOf(TransactionDirection.IN) }
    var amountText by remember { mutableStateOf("") }
    var method by remember { mutableStateOf(if (isCashBox) TransactionMethod.CASH else TransactionMethod.CARD_TO_CARD) }
    var partyName by remember { mutableStateOf("") }
    var ref by remember { mutableStateOf("") }
    var imgPath by remember { mutableStateOf<String?>(null) }
    var occurredAt by remember { mutableStateOf(System.currentTimeMillis()) }
    var note by remember { mutableStateOf("") }

    val amountVal = PersianFormatter.parsePrice(amountText).toLong()

    RestoDialog(
        title = "ثبت واریز / برداشت در $accountTitle",
        confirmText = "ثبت تراکنش",
        confirmLoading = confirmLoading,
        confirmEnabled = amountVal > 0L,
        errorMessage = if (amountVal <= 0L) "مبلغ تراکنش را وارد کنید." else null,
        onConfirm = {
            onSubmit(direction, amountVal, method, partyName, ref, imgPath, occurredAt, note)
        },
        onDismissRequest = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(RestoSpacing.sm)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RestoButton(
                    text = "+ واریز به حساب",
                    onClick = { direction = TransactionDirection.IN },
                    variant = if (direction == TransactionDirection.IN) RestoButtonVariant.Primary else RestoButtonVariant.Outlined,
                    modifier = Modifier.weight(1f)
                )
                RestoButton(
                    text = "− برداشت از حساب",
                    onClick = { direction = TransactionDirection.OUT },
                    variant = if (direction == TransactionDirection.OUT) RestoButtonVariant.Destructive else RestoButtonVariant.Outlined,
                    modifier = Modifier.weight(1f)
                )
            }

            RestoTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch in '۰'..'۹' } },
                visualTransformation = ThousandsSeparatorVisualTransformation(true),
                label = "مبلغ ($currencyUnit) *",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )

            RestoTextField(
                value = partyName,
                onValueChange = { partyName = it },
                label = if (direction == TransactionDirection.IN) "واریزکننده / منبع (اختیاری)" else "دریافت‌کننده / بابت (اختیاری)"
            )

            ShamsiDatePickerField(
                label = "تاریخ تراکنش (شمسی)",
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
                label = "توضیحات (اختیاری)"
            )
        }
    }
}

@Composable
private fun TransferBetweenAccountsDialog(
    accounts: List<FinancialAccountWithBalance>,
    initialFromId: String,
    currencyUnit: String,
    confirmLoading: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        fromId: String,
        toId: String,
        amount: Long,
        ref: String,
        imgPath: String?,
        occurredAt: Long,
        note: String
    ) -> Unit
) {
    var fromId by remember { mutableStateOf(initialFromId) }
    var toId by remember {
        mutableStateOf(
            accounts.firstOrNull { it.account.id != initialFromId }?.account?.id ?: initialFromId
        )
    }
    var amountText by remember { mutableStateOf("") }
    var ref by remember { mutableStateOf("") }
    var imgPath by remember { mutableStateOf<String?>(null) }
    var occurredAt by remember { mutableStateOf(System.currentTimeMillis()) }
    var note by remember { mutableStateOf("") }

    val amountVal = PersianFormatter.parsePrice(amountText).toLong()

    val transferErr = when {
        fromId == toId -> "حساب مبدأ و مقصد باید متفاوت باشند."
        amountVal <= 0L -> "مبلغ انتقال باید بیشتر از صفر باشد."
        else -> null
    }
    RestoDialog(
        title = "انتقال وجه بین حساب‌ها / صندوق",
        confirmText = "ثبت انتقال",
        confirmLoading = confirmLoading,
        confirmEnabled = transferErr == null,
        errorMessage = transferErr,
        onConfirm = { onSubmit(fromId, toId, amountVal, ref, imgPath, occurredAt, note) },
        onDismissRequest = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(RestoSpacing.sm)) {
            AccountPickerDropdown(
                accounts = accounts,
                selectedAccountId = fromId,
                onSelect = { fromId = it.account.id },
                label = "از حساب / صندوق (مبدأ)"
            )
            AccountPickerDropdown(
                accounts = accounts,
                selectedAccountId = toId,
                onSelect = { toId = it.account.id },
                label = "به حساب / صندوق (مقصد)"
            )
            if (fromId == toId) {
                Text(
                    text = "حساب مبدأ و مقصد باید متفاوت باشند.",
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 12.sp
                )
            }
            RestoTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch in '۰'..'۹' } },
                visualTransformation = ThousandsSeparatorVisualTransformation(true),
                label = "مبلغ انتقال ($currencyUnit) *",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            ShamsiDatePickerField(
                label = "تاریخ انتقال",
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
                label = "توضیحات (اختیاری)"
            )
        }
    }
}

private val samplePreviewAccount1 = FinancialAccount(
    id = "acc_1",
    orgId = "org_1",
    storeId = "store_1",
    type = AccountType.BANK,
    title = "حساب اصلی بانک ملت",
    bankName = "ملت",
    ownerName = "علی رضایی",
    cardNumber = "6104337890123456",
    iban = "IR120120000000001234567890",
    accountNumber = "12345678",
    initialBalance = 15000000L,
    isDefault = true
)

private val samplePreviewAccount2 = FinancialAccount(
    id = "acc_2",
    orgId = "org_1",
    storeId = "store_1",
    type = AccountType.CASH_BOX,
    title = "صندوق نقدی مغازه",
    initialBalance = 3000000L,
    isDefault = false
)

private val samplePreviewAccountWithBalance1 = FinancialAccountWithBalance(
    account = samplePreviewAccount1,
    currentBalance = 45000000L,
    totalInflow = 50000000L,
    totalOutflow = 20000000L,
    pendingReceivableCheques = 12000000L,
    pendingPayableCheques = 5000000L
)

private val samplePreviewAccountWithBalance2 = FinancialAccountWithBalance(
    account = samplePreviewAccount2,
    currentBalance = 8500000L,
    totalInflow = 10000000L,
    totalOutflow = 4500000L
)

private val samplePreviewTransaction1 = AccountTransaction(
    id = "tx_1",
    orgId = "org_1",
    storeId = "store_1",
    accountId = "acc_1",
    direction = TransactionDirection.IN,
    amount = 2500000L,
    method = TransactionMethod.CARD_TO_CARD,
    sourceType = TransactionSourceType.MANUAL,
    partyName = "محمد حسینی",
    receiptRefNumber = "987654",
    note = "تسویه فاکتور 104",
    receiptImagePath = "receipt_1.jpg"
)

private val samplePreviewTransaction2 = AccountTransaction(
    id = "tx_2",
    orgId = "org_1",
    storeId = "store_1",
    accountId = "acc_1",
    direction = TransactionDirection.OUT,
    amount = 1200000L,
    method = TransactionMethod.TRANSFER_SHABA,
    sourceType = TransactionSourceType.EXPENSE,
    partyName = "شرکت تامین",
    note = "خرید مواد اولیه"
)

private val samplePreviewCheque = Cheque(
    id = "chq_1",
    orgId = "org_1",
    storeId = "store_1",
    direction = ChequeDirection.RECEIVABLE,
    chequeNumber = "456123",
    sayadId = "1234567890123456",
    bankAccountId = "acc_1",
    partyName = "رضا کریمی",
    amount = 5000000L,
    dueDate = System.currentTimeMillis() + 86400000L * 7,
    status = ChequeStatus.PENDING
)

@Preview(name = "Bank Accounts Screen Preview", showBackground = true)
@Composable
private fun BankAccountsScreenPreview() {
    RestoTheme {
        BankAccountsScreenContent(
            accounts = listOf(samplePreviewAccountWithBalance1, samplePreviewAccountWithBalance2),
            allTransactions = listOf(samplePreviewTransaction1, samplePreviewTransaction2),
            allCheques = listOf(samplePreviewCheque),
            isSaving = false,
            snackbarMessage = null
        )
    }
}

@Preview(name = "Financial Account Card Preview", showBackground = true)
@Composable
private fun FinancialAccountCardPreview() {
    RestoTheme {
        Box(modifier = Modifier.padding(RestoSpacing.md)) {
            FinancialAccountCard(
                item = samplePreviewAccountWithBalance1,
                currencyUnit = "تومان",
                onClick = {},
                onCopyCard = {},
                onCopyIban = {},
                onShareClick = {},
                onEditClick = {}
            )
        }
    }
}

@Preview(name = "Account Transaction Row Card Preview", showBackground = true)
@Composable
private fun AccountTransactionRowCardPreview() {
    RestoTheme {
        Box(modifier = Modifier.padding(RestoSpacing.md)) {
            AccountTransactionRowCard(
                tx = samplePreviewTransaction1,
                accountTitle = "حساب اصلی بانک ملت",
                currencyUnit = "تومان",
                onPreviewImage = {}
            )
        }
    }
}

@Preview(name = "Account Detail Sheet Preview", showBackground = true)
@Composable
private fun AccountDetailSheetPreview() {
    RestoTheme {
        AccountDetailSheet(
            accountWithBalance = samplePreviewAccountWithBalance1,
            transactions = listOf(samplePreviewTransaction1, samplePreviewTransaction2),
            cheques = listOf(samplePreviewCheque),
            currencyUnit = "تومان",
            onDismiss = {},
            onNewTxClick = {},
            onTransferClick = {},
            onEditClick = {},
            onShareClick = {},
            onPreviewImage = {},
            onNavigateToCheques = {}
        )
    }
}

@Preview(name = "Account Form Dialog Preview", showBackground = true)
@Composable
private fun AccountFormDialogPreview() {
    RestoTheme {
        AccountFormDialog(
            initialAccount = null,
            currencyUnit = "تومان",
            confirmLoading = false,
            onDismiss = {},
            onSubmit = { _, _, _, _, _, _, _, _, _, _, _ -> }
        )
    }
}

@Preview(name = "Manual Account Tx Dialog Preview", showBackground = true)
@Composable
private fun ManualAccountTxDialogPreview() {
    RestoTheme {
        ManualAccountTxDialog(
            accountTitle = "حساب اصلی بانک ملت",
            isCashBox = false,
            currencyUnit = "تومان",
            confirmLoading = false,
            onDismiss = {},
            onSubmit = { _, _, _, _, _, _, _, _ -> }
        )
    }
}

@Preview(name = "Transfer Between Accounts Dialog Preview", showBackground = true)
@Composable
private fun TransferBetweenAccountsDialogPreview() {
    RestoTheme {
        TransferBetweenAccountsDialog(
            accounts = listOf(samplePreviewAccountWithBalance1, samplePreviewAccountWithBalance2),
            initialFromId = "acc_1",
            currencyUnit = "تومان",
            confirmLoading = false,
            onDismiss = {},
            onSubmit = { _, _, _, _, _, _, _ -> }
        )
    }
}

