package com.braveboy.resto.ui.treasury

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.braveboy.resto.data.model.BankSmsRecord
import com.braveboy.resto.data.model.Cheque
import com.braveboy.resto.data.model.CreditDebt
import com.braveboy.resto.data.model.Customer
import com.braveboy.resto.data.model.FinancialAccountWithBalance
import com.braveboy.resto.data.model.FulfillmentStatus
import com.braveboy.resto.data.model.PaymentStatus
import com.braveboy.resto.data.model.Purchase
import com.braveboy.resto.data.model.SalesOrder
import com.braveboy.resto.data.model.Supplier
import com.braveboy.resto.data.repository.BankSmsMatchSuggestions
import com.braveboy.resto.domain.money.MoneyAdapter
import com.braveboy.resto.domain.treasury.AccountType
import com.braveboy.resto.domain.treasury.BankSmsAppliedTarget
import com.braveboy.resto.domain.treasury.BankSmsStatus
import com.braveboy.resto.domain.treasury.ChequeDirection
import com.braveboy.resto.domain.treasury.DebtDirection
import com.braveboy.resto.domain.treasury.PartyType
import com.braveboy.resto.domain.treasury.TransactionDirection
import com.braveboy.resto.domain.treasury.TransactionMethod
import com.braveboy.resto.ui.components.AccountPickerDropdown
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
import com.braveboy.resto.ui.theme.RestoShapes
import com.braveboy.resto.ui.theme.RestoSpacing
import com.braveboy.resto.ui.theme.RestoTheme
import com.braveboy.resto.util.PersianFormatter

@Composable
fun BankSmsScreen(
    modifier: Modifier = Modifier,
    viewModel: BankSmsViewModel,
    onBackClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val smsRecords by viewModel.smsRecords.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val cheques by viewModel.cheques.collectAsState()
    val creditDebts by viewModel.creditDebts.collectAsState()
    val customers by viewModel.customers.collectAsState()
    val suppliers by viewModel.suppliers.collectAsState()
    val orders by viewModel.orders.collectAsState()
    val purchases by viewModel.purchases.collectAsState()
    val autoCapture by viewModel.autoCaptureEnabled.collectAsState()
    val currencyUnit by viewModel.currencyUnit.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()
    val snackbarMessage by viewModel.snackbarMessage.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember { mutableIntStateOf(0) }
    var smsToApply by remember { mutableStateOf<BankSmsRecord?>(null) }
    var isPasteDialogOpen by remember { mutableStateOf(false) }

    var pendingScanAfterPerm by remember { mutableStateOf(false) }
    var pendingAutoEnableAfterPerm by remember { mutableStateOf(false) }

    val smsPermissions = remember {
        arrayOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS)
    }

    fun hasSmsPermissions(): Boolean = smsPermissions.all {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.READ_SMS] == true ||
            result[Manifest.permission.RECEIVE_SMS] == true ||
            hasSmsPermissions()
        if (granted) {
            if (pendingAutoEnableAfterPerm) viewModel.setAutoCaptureEnabled(true)
            if (pendingScanAfterPerm) viewModel.scanDeviceInbox(context, 30)
        }
        pendingAutoEnableAfterPerm = false
        pendingScanAfterPerm = false
    }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbarMessage()
        }
    }

    val pendingList = remember(smsRecords) { smsRecords.filter { it.status == BankSmsStatus.PENDING } }
    val appliedList = remember(smsRecords) { smsRecords.filter { it.status == BankSmsStatus.APPLIED } }
    val ignoredList = remember(smsRecords) { smsRecords.filter { it.status == BankSmsStatus.IGNORED } }

    if (isPasteDialogOpen) {
        var senderInput by remember { mutableStateOf("BankSMS") }
        var bodyInput by remember { mutableStateOf("") }
        RestoDialog(
            title = "ورود یا چسباندن پیامک بانکی",
            confirmText = "تجزیه و افزودن",
            confirmEnabled = bodyInput.isNotBlank(),
            confirmLoading = isSaving,
            errorMessage = if (bodyInput.isBlank()) "متن پیامک بانکی را وارد یا جای‌گذاری کنید." else null,
            onConfirm = {
                viewModel.ingestManualSms(senderInput, bodyInput)
                isPasteDialogOpen = false
            },
            onDismissRequest = { isPasteDialogOpen = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(RestoSpacing.sm)) {
                Text(
                    text = "متن یک یا چند پیامک بانکی را جای‌گذاری کنید تا مبلغ (تبدیل خودکار ریال به تومان)، جهت تراکنش و شماره حساب استخراج شود.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                RestoTextField(
                    value = senderInput,
                    onValueChange = { senderInput = it },
                    label = "نام/شماره فرستنده (اختیاری)"
                )
                RestoTextField(
                    value = bodyInput,
                    onValueChange = { bodyInput = it },
                    label = "متن پیامک بانکی *",
                    placeholder = "مثلاً: بانک ملت واریز مبلغ 25,000,000 ریال به حساب *1234",
                    singleLine = false,
                    maxLines = 5
                )
            }
        }
    }

    smsToApply?.let { sms ->
        val suggestions = remember(sms.id, cheques, creditDebts, orders, purchases) {
            viewModel.suggestionsFor(sms)
        }
        ApplyBankSmsDialog(
            sms = sms,
            suggestions = suggestions,
            accounts = accounts,
            openDebts = creditDebts.filter { it.status.isOpen() && it.remainingAmount > 0L },
            activeCheques = cheques.filter { it.status.isActiveExposure() },
            openOrders = orders.filter {
                it.fulfillmentStatus != FulfillmentStatus.CANCELLED &&
                    it.paymentStatus != PaymentStatus.PAID &&
                    it.paymentStatus != PaymentStatus.REFUNDED
            },
            openPurchases = purchases.filter {
                !it.status.equals("REJECTED", true) &&
                    !it.status.equals("CANCELLED", true) &&
                    !it.paymentStatus.equals("PAID", true)
            },
            customers = customers,
            suppliers = suppliers,
            currencyUnit = currencyUnit,
            confirmLoading = isSaving,
            onDismiss = { smsToApply = null },
            onApplyAccountTx = { accId, dir, method, pType, pId, pName, note ->
                viewModel.applyAsAccountTransaction(sms.id, accId, dir, sms.amountToman, method, pType, pId, pName, note)
                smsToApply = null
            },
            onApplyCreditDebt = { debtId, accId, method, note ->
                viewModel.applyAsCreditDebt(sms.id, debtId, accId, sms.amountToman, method, note)
                smsToApply = null
            },
            onApplyPartyGradual = { pType, pId, pName, accId, method, note ->
                viewModel.applyAsPartyGradual(sms.id, pType, pId, pName, accId, sms.amountToman, method, note)
                smsToApply = null
            },
            onApplyChequeClear = { chqId, bankAccId ->
                viewModel.applyAsChequeClear(sms.id, chqId, bankAccId)
                smsToApply = null
            },
            onApplyExpense = { category, accId, notes ->
                viewModel.applyAsExpense(sms.id, category, accId, sms.amountToman, notes)
                smsToApply = null
            },
            onApplyOrderOrPurchase = { isSale, docId, accId, method, note ->
                viewModel.applyAsOrderOrPurchase(sms.id, isSale, docId, accId, sms.amountToman, method, note)
                smsToApply = null
            },
            onApplyTransfer = { fromId, toId, note ->
                viewModel.applyAsInternalTransfer(sms.id, fromId, toId, sms.amountToman, note)
                smsToApply = null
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
                title = "خوانش و اتصال پیامک‌های بانکی",
                onNavigationClick = onBackClick
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(top = innerPadding.calculateTopPadding())
                .fillMaxSize()
        ) {
            RestoCard(
                modifier = Modifier.padding(horizontal = RestoSpacing.md, vertical = 8.dp),
                containerColor = MaterialTheme.colorScheme.primaryContainer
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "دریافت خودکار پیامک بانکی",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "پیامک‌های واریز، برداشت و چک را خودکار تشخیص داده و با حساب بانکی، نسیه یا چک تطبیق می‌دهد.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        Switch(
                            checked = autoCapture,
                            onCheckedChange = { enable ->
                                if (enable && !hasSmsPermissions()) {
                                    pendingAutoEnableAfterPerm = true
                                    permLauncher.launch(smsPermissions)
                                } else {
                                    viewModel.setAutoCaptureEnabled(enable)
                                }
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RestoButton(
                            text = if (isScanning) "در حال اسکن..." else "اسکن صندوق پیامک",
                            onClick = {
                                if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED) {
                                    viewModel.scanDeviceInbox(context, 30)
                                } else {
                                    pendingScanAfterPerm = true
                                    permLauncher.launch(smsPermissions)
                                }
                            },
                            isLoading = isScanning,
                            enabled = !isScanning,
                            leadingIcon = Icons.Rounded.Refresh,
                            variant = RestoButtonVariant.Primary,
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                        RestoButton(
                            text = "چسباندن متن",
                            onClick = { isPasteDialogOpen = true },
                            leadingIcon = Icons.Rounded.ContentPaste,
                            variant = RestoButtonVariant.Outlined,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            compact = true,
                            modifier = Modifier.weight(0.85f)
                        )
                    }
                }
            }

            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(
                            text = "در انتظار (${PersianFormatter.toPersianDigits(pendingList.size)})",
                            fontSize = 12.sp
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            text = "ثبت‌شده (${PersianFormatter.toPersianDigits(appliedList.size)})",
                            fontSize = 12.sp
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = {
                        Text(
                            text = "نادیده (${PersianFormatter.toPersianDigits(ignoredList.size)})",
                            fontSize = 12.sp
                        )
                    }
                )
            }

            val displayed = when (selectedTab) {
                0 -> pendingList
                1 -> appliedList
                else -> ignoredList
            }

            if (displayed.isEmpty()) {
                RestoEmptyState(
                    icon = Icons.Rounded.Sms,
                    title = "پیامک بانکی در این بخش نیست",
                    description = "با دکمه «اسکن صندوق پیامک» یا «چسباندن متن»، پیامک‌های بانکی را وارد و به حساب‌ها یا نسیه و چک متصل کنید."
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = RestoSpacing.md),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(displayed, key = { it.id }) { sms ->
                        val matchedAcctTitle = accounts.find { it.account.id == sms.matchedAccountId }?.account?.title
                        val suggestions = remember(sms.id, cheques, creditDebts, orders, purchases) {
                            if (sms.status == BankSmsStatus.PENDING) viewModel.suggestionsFor(sms) else null
                        }
                        BankSmsItemCard(
                            sms = sms,
                            matchedAccountTitle = matchedAcctTitle,
                            suggestions = suggestions,
                            currencyUnit = currencyUnit,
                            onApplyClick = { smsToApply = sms },
                            onIgnoreClick = { viewModel.ignoreSms(sms.id) },
                            onReopenClick = { viewModel.reopenSms(sms.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BankSmsItemCard(
    sms: BankSmsRecord,
    matchedAccountTitle: String?,
    suggestions: BankSmsMatchSuggestions?,
    currencyUnit: String,
    onApplyClick: () -> Unit,
    onIgnoreClick: () -> Unit,
    onReopenClick: () -> Unit
) {
    val isIn = sms.direction == TransactionDirection.IN
    var expandedBody by remember { mutableStateOf(false) }

    val smartHint: String? = remember(suggestions) {
        if (suggestions == null) null
        else when {
            suggestions.matchingCheques.isNotEmpty() -> {
                val c = suggestions.matchingCheques.first()
                "پیشنهاد هوشمند: وصول چک #${c.chequeNumber} (${c.partyName})"
            }
            suggestions.matchingDebts.any { it.remainingAmount == sms.amountToman } -> {
                val d = suggestions.matchingDebts.first { it.remainingAmount == sms.amountToman }
                "پیشنهاد هوشمند: تسویه کامل نسیه ${d.partyName}"
            }
            suggestions.matchingDebts.isNotEmpty() -> {
                val d = suggestions.matchingDebts.first()
                "پیشنهاد: تسویه تدریجی نسیه ${d.partyName}"
            }
            isIn && suggestions.matchingOrders.isNotEmpty() -> {
                val o = suggestions.matchingOrders.first()
                "پیشنهاد: واریزی سفارش ${o.orderNumber} (${o.customerName})"
            }
            !isIn && suggestions.matchingPurchases.isNotEmpty() -> {
                val p = suggestions.matchingPurchases.first()
                "پیشنهاد: پرداختی خرید ${p.purchaseNumber} (${p.supplierName})"
            }
            else -> null
        }
    }

    RestoCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (isIn) RestoTheme.colors.successContainer else MaterialTheme.colorScheme.errorContainer
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isIn) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                            contentDescription = null,
                            tint = if (isIn) RestoTheme.colors.success else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isIn) "واریز" else "برداشت",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            if (sms.bankName.isNotBlank()) {
                                RestoBadge(text = "بانک ${sms.bankName}", variant = RestoBadgeVariant.Info)
                            }
                        }
                        Text(
                            text = "${PersianFormatter.formatShamsiDate(sms.receivedAt)} · ${sms.method.titleFa}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${if (isIn) "+" else "−"}${PersianFormatter.formatTomans(sms.amountToman.toDouble())} $currencyUnit",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = if (isIn) RestoTheme.colors.success else MaterialTheme.colorScheme.error
                    )
                    if (sms.rawUnit == "RIAL") {
                        Text(
                            text = "(${PersianFormatter.formatTomans(sms.originalAmountRaw.toDouble())} ریال)",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            val metaParts = listOfNotNull(
                matchedAccountTitle?.let { "حساب متصل: $it" }
                    ?: sms.cardLast4.takeIf { it.isNotBlank() }?.let { "کارت *$it" },
                sms.refNumber.takeIf { it.isNotBlank() }?.let { "پیگیری: $it" },
                sms.balanceAfter?.let { "مانده: ${PersianFormatter.formatTomans(it.toDouble())}" }
            )
            if (metaParts.isNotEmpty()) {
                Text(
                    text = metaParts.joinToString(" · "),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = sms.rawBody,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (expandedBody) 10 else 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .clickable { expandedBody = !expandedBody }
                    .padding(8.dp)
            )

            if (smartHint != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = smartHint,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            when (sms.status) {
                BankSmsStatus.PENDING -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RestoButton(
                            text = "اتصال و ثبت در برنامه",
                            onClick = onApplyClick,
                            variant = RestoButtonVariant.Primary,
                            compact = true,
                            modifier = Modifier.weight(1f)
                        )
                        RestoButton(
                            text = "نادیده بگیر",
                            onClick = onIgnoreClick,
                            variant = RestoButtonVariant.Text,
                            compact = true
                        )
                    }
                }
                BankSmsStatus.APPLIED -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RestoBadge(
                            text = sms.appliedTargetType?.titleFa ?: "ثبت‌شده",
                            variant = RestoBadgeVariant.Success
                        )
                        RestoButton(
                            text = "بازگشت به انتظار",
                            onClick = onReopenClick,
                            variant = RestoButtonVariant.Text,
                            compact = true
                        )
                    }
                }
                BankSmsStatus.IGNORED -> {
                    RestoButton(
                        text = "بازگردانی به لیست انتظار",
                        onClick = onReopenClick,
                        variant = RestoButtonVariant.Outlined,
                        compact = true,
                        fullWidth = true
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ApplyBankSmsDialog(
    sms: BankSmsRecord,
    suggestions: BankSmsMatchSuggestions,
    accounts: List<FinancialAccountWithBalance>,
    openDebts: List<CreditDebt>,
    activeCheques: List<Cheque>,
    openOrders: List<SalesOrder>,
    openPurchases: List<Purchase>,
    customers: List<Customer>,
    suppliers: List<Supplier>,
    currencyUnit: String,
    confirmLoading: Boolean,
    onDismiss: () -> Unit,
    onApplyAccountTx: (String, TransactionDirection, TransactionMethod, PartyType?, String?, String, String) -> Unit,
    onApplyCreditDebt: (String, String, TransactionMethod, String) -> Unit,
    onApplyPartyGradual: (PartyType, String, String, String, TransactionMethod, String) -> Unit,
    onApplyChequeClear: (String, String) -> Unit,
    onApplyExpense: (String, String, String) -> Unit,
    onApplyOrderOrPurchase: (Boolean, String, String, TransactionMethod, String) -> Unit,
    onApplyTransfer: (String, String, String) -> Unit
) {
    val isIn = sms.direction == TransactionDirection.IN
    val defaultAccountId = sms.matchedAccountId
        ?: accounts.firstOrNull { it.account.isDefault }?.account?.id
        ?: accounts.firstOrNull()?.account?.id.orEmpty()

    val initialTarget = remember(sms.id, suggestions) {
        when {
            suggestions.matchingCheques.isNotEmpty() -> BankSmsAppliedTarget.CHEQUE_CLEAR
            suggestions.matchingDebts.isNotEmpty() -> BankSmsAppliedTarget.CREDIT_DEBT
            isIn && suggestions.matchingOrders.isNotEmpty() -> BankSmsAppliedTarget.SALE_ORDER
            !isIn && suggestions.matchingPurchases.isNotEmpty() -> BankSmsAppliedTarget.PURCHASE
            else -> BankSmsAppliedTarget.ACCOUNT_TX
        }
    }

    var target by remember { mutableStateOf(initialTarget) }
    var accountId by remember { mutableStateOf(defaultAccountId) }
    var secondAccountId by remember {
        mutableStateOf(accounts.firstOrNull { it.account.id != defaultAccountId }?.account?.id.orEmpty())
    }
    var selectedDebtId by remember {
        mutableStateOf(suggestions.matchingDebts.firstOrNull()?.id ?: openDebts.firstOrNull()?.id.orEmpty())
    }
    var selectedChequeId by remember {
        mutableStateOf(suggestions.matchingCheques.firstOrNull()?.id ?: activeCheques.firstOrNull()?.id.orEmpty())
    }
    var selectedOrderId by remember {
        mutableStateOf(suggestions.matchingOrders.firstOrNull()?.id ?: openOrders.firstOrNull()?.id.orEmpty())
    }
    var selectedPurchaseId by remember {
        mutableStateOf(suggestions.matchingPurchases.firstOrNull()?.id ?: openPurchases.firstOrNull()?.id.orEmpty())
    }

    var gradualPartyType by remember {
        mutableStateOf(if (isIn) PartyType.CUSTOMER else PartyType.SUPPLIER)
    }
    var gradualPartyId by remember {
        mutableStateOf(
            if (isIn) suggestions.hintedCustomer?.id ?: customers.firstOrNull()?.id.orEmpty()
            else suggestions.hintedSupplier?.id ?: suppliers.firstOrNull()?.id.orEmpty()
        )
    }
    var expenseCategory by remember { mutableStateOf("سایر هزینه‌ها") }
    var note by remember { mutableStateOf(sms.counterpartyHint) }

    val availableTargets = remember(isIn) {
        listOfNotNull(
            BankSmsAppliedTarget.ACCOUNT_TX,
            BankSmsAppliedTarget.CREDIT_DEBT,
            BankSmsAppliedTarget.PARTY_GRADUAL,
            BankSmsAppliedTarget.CHEQUE_CLEAR,
            if (isIn) BankSmsAppliedTarget.SALE_ORDER else BankSmsAppliedTarget.PURCHASE,
            if (!isIn) BankSmsAppliedTarget.EXPENSE else null,
            if (accounts.size >= 2) BankSmsAppliedTarget.TRANSFER else null
        )
    }

    val smsApplyError = when (target) {
        BankSmsAppliedTarget.ACCOUNT_TX -> if (accountId.isBlank()) "حساب بانکی یا صندوق را انتخاب کنید." else null
        BankSmsAppliedTarget.CREDIT_DEBT -> when {
            accountId.isBlank() -> "حساب بانکی یا صندوق را انتخاب کنید."
            selectedDebtId.isBlank() -> "مورد نسیه باز را انتخاب کنید."
            else -> null
        }
        BankSmsAppliedTarget.PARTY_GRADUAL -> when {
            accountId.isBlank() -> "حساب بانکی یا صندوق را انتخاب کنید."
            gradualPartyId.isBlank() -> "طرف حساب را انتخاب کنید."
            else -> null
        }
        BankSmsAppliedTarget.CHEQUE_CLEAR -> when {
            accountId.isBlank() -> "حساب بانکی را انتخاب کنید."
            selectedChequeId.isBlank() -> "چک در جریان را انتخاب کنید."
            else -> null
        }
        BankSmsAppliedTarget.EXPENSE -> when {
            accountId.isBlank() -> "حساب بانکی یا صندوق را انتخاب کنید."
            expenseCategory.isBlank() -> "دسته‌بندی هزینه را وارد کنید."
            else -> null
        }
        BankSmsAppliedTarget.SALE_ORDER -> when {
            accountId.isBlank() -> "حساب بانکی یا صندوق را انتخاب کنید."
            selectedOrderId.isBlank() -> "سفارش فروش را انتخاب کنید."
            else -> null
        }
        BankSmsAppliedTarget.PURCHASE -> when {
            accountId.isBlank() -> "حساب بانکی یا صندوق را انتخاب کنید."
            selectedPurchaseId.isBlank() -> "فاکتور خرید را انتخاب کنید."
            else -> null
        }
        BankSmsAppliedTarget.TRANSFER -> when {
            accountId.isBlank() || secondAccountId.isBlank() -> "هر دو حساب مبدأ و مقصد را انتخاب کنید."
            accountId == secondAccountId -> "حساب مبدأ و مقصد باید متفاوت باشند."
            else -> null
        }
    }
    val canConfirm = smsApplyError == null

    RestoDialog(
        title = "ثبت و اتصال پیامک (${PersianFormatter.formatTomans(sms.amountToman.toDouble())} $currencyUnit)",
        confirmText = "ثبت نهایی",
        confirmLoading = confirmLoading,
        confirmEnabled = canConfirm,
        errorMessage = smsApplyError,
        onConfirm = {
            when (target) {
                BankSmsAppliedTarget.ACCOUNT_TX -> {
                    val pType = if (isIn && suggestions.hintedCustomer != null) PartyType.CUSTOMER else if (!isIn && suggestions.hintedSupplier != null) PartyType.SUPPLIER else null
                    val pId = if (pType == PartyType.CUSTOMER) suggestions.hintedCustomer?.id else if (pType == PartyType.SUPPLIER) suggestions.hintedSupplier?.id else null
                    val pName = if (pType == PartyType.CUSTOMER) suggestions.hintedCustomer?.name.orEmpty() else if (pType == PartyType.SUPPLIER) suggestions.hintedSupplier?.name.orEmpty() else ""
                    onApplyAccountTx(accountId, sms.direction, sms.method, pType, pId, pName, note)
                }
                BankSmsAppliedTarget.CREDIT_DEBT -> {
                    onApplyCreditDebt(selectedDebtId, accountId, sms.method, note)
                }
                BankSmsAppliedTarget.PARTY_GRADUAL -> {
                    val pName = if (gradualPartyType == PartyType.CUSTOMER) {
                        customers.find { it.id == gradualPartyId }?.name.orEmpty()
                    } else {
                        suppliers.find { it.id == gradualPartyId }?.name.orEmpty()
                    }
                    onApplyPartyGradual(gradualPartyType, gradualPartyId, pName, accountId, sms.method, note)
                }
                BankSmsAppliedTarget.CHEQUE_CLEAR -> {
                    onApplyChequeClear(selectedChequeId, accountId)
                }
                BankSmsAppliedTarget.EXPENSE -> {
                    onApplyExpense(expenseCategory, accountId, note)
                }
                BankSmsAppliedTarget.SALE_ORDER -> {
                    onApplyOrderOrPurchase(true, selectedOrderId, accountId, sms.method, note)
                }
                BankSmsAppliedTarget.PURCHASE -> {
                    onApplyOrderOrPurchase(false, selectedPurchaseId, accountId, sms.method, note)
                }
                BankSmsAppliedTarget.TRANSFER -> {
                    val fromId = if (isIn) secondAccountId else accountId
                    val toId = if (isIn) accountId else secondAccountId
                    onApplyTransfer(fromId, toId, note)
                }
            }
        },
        onDismissRequest = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(RestoSpacing.sm)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                availableTargets.forEach { option ->
                    FilterChip(
                        selected = target == option,
                        onClick = { target = option },
                        label = { Text(option.titleFa, fontSize = 11.sp) }
                    )
                }
            }

            AccountPickerDropdown(
                accounts = accounts,
                selectedAccountId = accountId,
                onSelect = { accountId = it.account.id },
                onlyBanks = target == BankSmsAppliedTarget.CHEQUE_CLEAR,
                label = if (target == BankSmsAppliedTarget.TRANSFER) {
                    if (isIn) "حساب مقصد (واریز شده به) *" else "حساب مبدأ (برداشت از) *"
                } else {
                    "حساب بانکی / صندوق *"
                }
            )

            when (target) {
                BankSmsAppliedTarget.CREDIT_DEBT -> {
                    val relevantDebts = openDebts.filter {
                        (isIn && it.direction == DebtDirection.RECEIVABLE) ||
                            (!isIn && it.direction == DebtDirection.PAYABLE)
                    }
                    if (relevantDebts.isEmpty()) {
                        Text(
                            "نسیه باز متناسبی یافت نشد.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        var exp by remember { mutableStateOf(false) }
                        val sel = relevantDebts.find { it.id == selectedDebtId }
                        ExposedDropdownMenuBox(expanded = exp, onExpandedChange = { exp = it }) {
                            OutlinedTextField(
                                value = sel?.let { "${it.partyName} · مانده ${PersianFormatter.formatTomans(it.remainingAmount.toDouble())}" }
                                    ?: "انتخاب سند نسیه...",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("سند نسیه *") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = exp) },
                                shape = RestoShapes.medium,
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )
                            ExposedDropdownMenu(expanded = exp, onDismissRequest = { exp = false }) {
                                relevantDebts.forEach { d ->
                                    DropdownMenuItem(
                                        text = {
                                            Text("${d.partyName} (${d.installmentLabel.ifBlank { d.refNumber }}) · مانده ${PersianFormatter.formatTomans(d.remainingAmount.toDouble())} $currencyUnit")
                                        },
                                        onClick = {
                                            selectedDebtId = d.id
                                            exp = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                BankSmsAppliedTarget.PARTY_GRADUAL -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = gradualPartyType == PartyType.CUSTOMER,
                            onClick = {
                                gradualPartyType = PartyType.CUSTOMER
                                gradualPartyId = customers.firstOrNull()?.id.orEmpty()
                            },
                            label = { Text("مشتری") }
                        )
                        FilterChip(
                            selected = gradualPartyType == PartyType.SUPPLIER,
                            onClick = {
                                gradualPartyType = PartyType.SUPPLIER
                                gradualPartyId = suppliers.firstOrNull()?.id.orEmpty()
                            },
                            label = { Text("تأمین‌کننده") }
                        )
                    }
                    var exp by remember { mutableStateOf(false) }
                    val names = if (gradualPartyType == PartyType.CUSTOMER) {
                        customers.map { it.id to it.name }
                    } else {
                        suppliers.map { it.id to it.name }
                    }
                    val selName = names.find { it.first == gradualPartyId }?.second ?: "انتخاب طرف حساب..."
                    ExposedDropdownMenuBox(expanded = exp, onExpandedChange = { exp = it }) {
                        OutlinedTextField(
                            value = selName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("طرف حساب *") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = exp) },
                            shape = RestoShapes.medium,
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = exp, onDismissRequest = { exp = false }) {
                            names.forEach { (id, name) ->
                                DropdownMenuItem(
                                    text = { Text(name) },
                                    onClick = {
                                        gradualPartyId = id
                                        exp = false
                                    }
                                )
                            }
                        }
                    }
                }

                BankSmsAppliedTarget.CHEQUE_CLEAR -> {
                    val relevantCheques = activeCheques.filter {
                        (isIn && it.direction == ChequeDirection.RECEIVABLE) ||
                            (!isIn && it.direction == ChequeDirection.PAYABLE)
                    }
                    if (relevantCheques.isEmpty()) {
                        Text(
                            "چک در جریان متناسبی یافت نشد.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        var exp by remember { mutableStateOf(false) }
                        val sel = relevantCheques.find { it.id == selectedChequeId }
                        ExposedDropdownMenuBox(expanded = exp, onExpandedChange = { exp = it }) {
                            OutlinedTextField(
                                value = sel?.let { "چک #${it.chequeNumber} · ${it.partyName} (${PersianFormatter.formatTomans(it.remainingAmount.toDouble())})" }
                                    ?: "انتخاب چک...",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("چک مورد نظر *") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = exp) },
                                shape = RestoShapes.medium,
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )
                            ExposedDropdownMenu(expanded = exp, onDismissRequest = { exp = false }) {
                                relevantCheques.forEach { c ->
                                    DropdownMenuItem(
                                        text = {
                                            Text("چک #${c.chequeNumber} · ${c.partyName} · ${PersianFormatter.formatTomans(c.remainingAmount.toDouble())} $currencyUnit")
                                        },
                                        onClick = {
                                            selectedChequeId = c.id
                                            exp = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                BankSmsAppliedTarget.EXPENSE -> {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("خرید ملزومات", "قبوض و شارژ", "اجاره دفتر/مغازه", "حقوق و دستمزد", "کارمزد بانکی", "سایر هزینه‌ها").forEach { cat ->
                            FilterChip(
                                selected = expenseCategory == cat,
                                onClick = { expenseCategory = cat },
                                label = { Text(cat, fontSize = 11.sp) }
                            )
                        }
                    }
                    RestoTextField(
                        value = expenseCategory,
                        onValueChange = { expenseCategory = it },
                        label = "دسته‌بندی هزینه *"
                    )
                }

                BankSmsAppliedTarget.SALE_ORDER -> {
                    if (openOrders.isEmpty()) {
                        Text("سفارش باز وجود ندارد.", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                    } else {
                        var exp by remember { mutableStateOf(false) }
                        val sel = openOrders.find { it.id == selectedOrderId }
                        ExposedDropdownMenuBox(expanded = exp, onExpandedChange = { exp = it }) {
                            OutlinedTextField(
                                value = sel?.let { "سفارش ${it.orderNumber} · ${it.customerName}" } ?: "انتخاب سفارش...",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("سفارش فروش *") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = exp) },
                                shape = RestoShapes.medium,
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )
                            ExposedDropdownMenu(expanded = exp, onDismissRequest = { exp = false }) {
                                openOrders.forEach { o ->
                                    val rem = (MoneyAdapter.toLong(o.totalAmount) - MoneyAdapter.toLong(o.paidAmount)).coerceAtLeast(0L)
                                    DropdownMenuItem(
                                        text = {
                                            Text("${o.orderNumber} · ${o.customerName} (مانده ${PersianFormatter.formatTomans(rem.toDouble())})")
                                        },
                                        onClick = {
                                            selectedOrderId = o.id
                                            exp = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                BankSmsAppliedTarget.PURCHASE -> {
                    if (openPurchases.isEmpty()) {
                        Text("فاکتور خرید باز وجود ندارد.", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                    } else {
                        var exp by remember { mutableStateOf(false) }
                        val sel = openPurchases.find { it.id == selectedPurchaseId }
                        ExposedDropdownMenuBox(expanded = exp, onExpandedChange = { exp = it }) {
                            OutlinedTextField(
                                value = sel?.let { "خرید ${it.purchaseNumber} · ${it.supplierName}" } ?: "انتخاب خرید...",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("فاکتور خرید *") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = exp) },
                                shape = RestoShapes.medium,
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )
                            ExposedDropdownMenu(expanded = exp, onDismissRequest = { exp = false }) {
                                openPurchases.forEach { p ->
                                    val rem = (MoneyAdapter.toLong(p.totalAmount) - MoneyAdapter.toLong(p.paidAmount)).coerceAtLeast(0L)
                                    DropdownMenuItem(
                                        text = {
                                            Text("${p.purchaseNumber} · ${p.supplierName} (مانده ${PersianFormatter.formatTomans(rem.toDouble())})")
                                        },
                                        onClick = {
                                            selectedPurchaseId = p.id
                                            exp = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                BankSmsAppliedTarget.TRANSFER -> {
                    AccountPickerDropdown(
                        accounts = accounts,
                        selectedAccountId = secondAccountId,
                        onSelect = { secondAccountId = it.account.id },
                        label = if (isIn) "حساب مبدأ *" else "حساب مقصد *"
                    )
                }

                BankSmsAppliedTarget.ACCOUNT_TX -> Unit
            }

            RestoTextField(
                value = note,
                onValueChange = { note = it },
                label = "توضیحات ثبت (اختیاری)"
            )
        }
    }
}
