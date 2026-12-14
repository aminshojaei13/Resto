package com.braveboy.resto.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Wallet
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.braveboy.resto.data.model.FinancialAccount
import com.braveboy.resto.data.model.FinancialAccountWithBalance
import com.braveboy.resto.domain.treasury.AccountType
import com.braveboy.resto.domain.treasury.ChequeInput
import com.braveboy.resto.domain.treasury.CreditGuaranteeType
import com.braveboy.resto.domain.treasury.CreditInstallmentInput
import com.braveboy.resto.domain.treasury.ImmediatePaymentInput
import com.braveboy.resto.domain.treasury.PaymentSplitPlan
import com.braveboy.resto.domain.treasury.TransactionMethod
import com.braveboy.resto.domain.treasury.TreasuryMath
import com.braveboy.resto.ui.theme.RestoShapes
import com.braveboy.resto.ui.theme.RestoSpacing
import com.braveboy.resto.ui.theme.RestoTheme
import com.braveboy.resto.util.ImageStorageManager
import com.braveboy.resto.util.PersianFormatter
import com.braveboy.resto.util.ThousandsSeparatorVisualTransformation
import java.io.File

enum class SettlementMode(val titleFa: String) {
    IMMEDIATE("نقد / کارت / واریز"),
    CHEQUE("چک"),
    CREDIT("نسیه / اقساط"),
    MIXED("پرداخت ترکیبی")
}

private fun parseDigitsInt(raw: String): Int? {
    val ascii = buildString {
        for (ch in raw) {
            when (ch) {
                in '0'..'9' -> append(ch)
                in '۰'..'۹' -> append(('0' + (ch - '۰')))
                in '٠'..'٩' -> append(('0' + (ch - '٠')))
            }
        }
    }
    return ascii.toIntOrNull()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountPickerDropdown(
    accounts: List<FinancialAccountWithBalance>,
    selectedAccountId: String?,
    onSelect: (FinancialAccountWithBalance) -> Unit,
    label: String = "حساب بانکی / صندوق",
    onlyBanks: Boolean = false,
    allowUnassigned: Boolean = false,
    unassignedLabel: String = "انتخاب در زمان وصول",
    onUnassignedClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val filtered = remember(accounts, onlyBanks) {
        if (onlyBanks) accounts.filter { it.account.type == AccountType.BANK } else accounts
    }
    var expanded by remember { mutableStateOf(false) }
    val selected = filtered.find { it.account.id == selectedAccountId }

    val displayText = when {
        selected != null -> {
            val bal = PersianFormatter.formatTomans(selected.currentBalance.toDouble())
            "${selected.account.title} ($bal تومان)"
        }

        allowUnassigned -> unassignedLabel
        filtered.isEmpty() -> "حسابی تعریف نشده"
        else -> "انتخاب حساب..."
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = displayText,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            leadingIcon = {
                Icon(
                    imageVector = if (selected?.account?.type == AccountType.CASH_BOX) Icons.Rounded.Wallet else Icons.Rounded.AccountBalance,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = RestoShapes.medium,
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            if (allowUnassigned) {
                DropdownMenuItem(
                    text = { Text(unassignedLabel) },
                    onClick = {
                        onUnassignedClick()
                        expanded = false
                    }
                )
            }
            filtered.forEach { item ->
                val sub = buildString {
                    if (item.account.bankName.isNotBlank()) append("${item.account.bankName} · ")
                    append("موجودی: ${PersianFormatter.formatTomans(item.currentBalance.toDouble())} تومان")
                }
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(
                                text = item.account.title + if (item.account.isDefault) " (پیش‌فرض)" else "",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = sub,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    onClick = {
                        onSelect(item)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun ShamsiDatePickerField(
    label: String,
    selectedMillis: Long,
    onDateSelected: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var open by remember { mutableStateOf(false) }

    if (open) {
        PersianDatePickerDialog(
            initialMillis = selectedMillis,
            onDismiss = { open = false },
            onConfirm = { millis ->
                onDateSelected(millis)
                open = false
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RestoShapes.medium)
            .clickable { open = true }
    ) {
        OutlinedTextField(
            value = PersianFormatter.formatShamsiDate(selectedMillis),
            onValueChange = {},
            readOnly = true,
            enabled = false,
            label = { Text(label) },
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
}

@Composable
fun ReceiptAttachmentRow(
    receiptRefNumber: String,
    onRefChange: (String) -> Unit,
    receiptImagePath: String?,
    onImageSaved: (String) -> Unit,
    onClearImage: () -> Unit,
    refLabel: String = "شماره پیگیری / فیش (اختیاری)",
    imageFolder: String = "receipts"
) {
    val context = LocalContext.current
    var previewPath by remember { mutableStateOf<String?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val saved = ImageStorageManager.saveImageLocally(
                context = context,
                uri = uri,
                folderName = imageFolder,
                fileName = "receipt_${System.currentTimeMillis()}"
            )
            if (saved != null) onImageSaved(saved)
        }
    }

    if (previewPath != null) {
        ReceiptImageViewerDialog(
            imagePath = previewPath!!,
            onDismiss = { previewPath = null }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RestoTextField(
            value = receiptRefNumber,
            onValueChange = onRefChange,
            label = refLabel,
            placeholder = "مثلاً: ۱۲۳۴۵۶"
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(12.dp)
                    )
                    .clickable { imagePicker.launch("image/*") }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoCamera,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (receiptImagePath.isNullOrBlank()) "پیوست تصویر فیش / چک" else "تغییر تصویر پیوست",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (!receiptImagePath.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
                        .clickable { previewPath = receiptImagePath }
                ) {
                    AsyncImage(
                        model = File(receiptImagePath),
                        contentDescription = "تصویر فیش",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                }
                IconButton(
                    onClick = onClearImage,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "حذف تصویر",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ReceiptImageViewerDialog(
    imagePath: String,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "تصویر فیش / سند پیوست",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Rounded.Close, contentDescription = "بستن")
                    }
                }
                AsyncImage(
                    model = File(imagePath),
                    contentDescription = "فیش",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }
        }
    }
}

/**
 * ویرایشگر جامع پرداخت ترکیبی/اقساطی/چکی/نقدی برای فاکتور خرید و فروش.
 */
@Composable
fun PaymentSplitEditor(
    totalAmount: Long,
    accounts: List<FinancialAccountWithBalance>,
    isPayable: Boolean,
    currencyUnit: String,
    mode: SettlementMode,
    onModeChange: (SettlementMode) -> Unit,
    plan: PaymentSplitPlan,
    onPlanChange: (PaymentSplitPlan) -> Unit,
    allowPartialAllocation: Boolean = false
) {
    val defaultAccount = remember(accounts) {
        accounts.firstOrNull { it.account.isDefault } ?: accounts.firstOrNull()
    }
    val defaultBank = remember(accounts) {
        accounts.firstOrNull { it.account.type == AccountType.BANK && it.account.isDefault }
            ?: accounts.firstOrNull { it.account.type == AccountType.BANK }
    }

    var immediateAccountId by remember(defaultAccount?.account?.id) {
        mutableStateOf(
            plan.immediatePayments.firstOrNull()?.accountId
                ?: defaultAccount?.account?.id.orEmpty()
        )
    }
    var immediateMethod by remember {
        mutableStateOf(
            plan.immediatePayments.firstOrNull()?.method ?: TransactionMethod.CARD_TO_CARD
        )
    }
    var immediateAmountText by remember(mode, totalAmount) {
        val initAmt = when {
            plan.immediatePayments.isNotEmpty() -> plan.immediateTotal
            mode == SettlementMode.IMMEDIATE -> totalAmount
            else -> 0L
        }
        mutableStateOf(if (initAmt > 0L) initAmt.toString() else "")
    }
    var immediateRef by remember { mutableStateOf(plan.immediatePayments.firstOrNull()?.receiptRefNumber.orEmpty()) }
    var immediateImg by remember { mutableStateOf(plan.immediatePayments.firstOrNull()?.receiptImagePath) }

    var showAddChequeDialog by remember { mutableStateOf(false) }

    var installmentCountText by remember { mutableStateOf("1") }
    var firstDueMillis by remember {
        mutableStateOf(System.currentTimeMillis() + 30L * TreasuryMath.DAY_MILLIS)
    }
    var creditGuaranteeType by remember {
        mutableStateOf(
            plan.creditInstallments.firstOrNull()?.guaranteeType ?: CreditGuaranteeType.NONE
        )
    }
    var creditGuaranteeRef by remember {
        mutableStateOf(plan.creditInstallments.firstOrNull()?.guaranteeRef.orEmpty())
    }
    var creditGuaranteeImagePath by remember {
        mutableStateOf(plan.creditInstallments.firstOrNull()?.guaranteeImagePath)
    }

    fun List<CreditInstallmentInput>.withGuarantee(
        gType: CreditGuaranteeType = creditGuaranteeType,
        gRef: String = creditGuaranteeRef,
        gImg: String? = creditGuaranteeImagePath
    ): List<CreditInstallmentInput> = map {
        it.copy(
            guaranteeType = gType,
            guaranteeRef = if (gType == CreditGuaranteeType.NONE) "" else gRef.trim(),
            guaranteeImagePath = if (gType == CreditGuaranteeType.NONE) null else gImg
        )
    }

    fun syncImmediateIntoPlan(
        newAmount: Long = PersianFormatter.parsePrice(immediateAmountText).toLong(),
        newAccId: String = immediateAccountId,
        newMethod: TransactionMethod = immediateMethod,
        newRef: String = immediateRef,
        newImg: String? = immediateImg
    ) {
        val list = if (newAmount > 0L && newAccId.isNotBlank()) {
            listOf(
                ImmediatePaymentInput(
                    accountId = newAccId,
                    method = newMethod,
                    amount = newAmount,
                    receiptRefNumber = newRef,
                    receiptImagePath = newImg
                )
            )
        } else {
            emptyList()
        }
        onPlanChange(plan.copy(immediatePayments = list))
    }

    // وقتی جمع کل فاکتور یا حساب پیش‌فرض تغییر می‌کند، برنامه پرداخت با حالت فعال همگام بماند.
    LaunchedEffect(totalAmount, defaultAccount?.account?.id, mode) {
        if (totalAmount <= 0L) {
            if (!plan.isEmpty) onPlanChange(PaymentSplitPlan())
            return@LaunchedEffect
        }
        when (mode) {
            SettlementMode.IMMEDIATE -> {
                val accId = immediateAccountId.ifBlank { defaultAccount?.account?.id.orEmpty() }
                if (accId != immediateAccountId) immediateAccountId = accId
                val amtStr = totalAmount.toString()
                if (immediateAmountText != amtStr) immediateAmountText = amtStr
                if (accId.isNotBlank() &&
                    (plan.immediateTotal != totalAmount || plan.cheques.isNotEmpty() || plan.creditInstallments.isNotEmpty())
                ) {
                    onPlanChange(
                        PaymentSplitPlan(
                            immediatePayments = listOf(
                                ImmediatePaymentInput(
                                    accountId = accId,
                                    method = immediateMethod,
                                    amount = totalAmount,
                                    receiptRefNumber = immediateRef,
                                    receiptImagePath = immediateImg
                                )
                            )
                        )
                    )
                }
            }
            SettlementMode.CREDIT -> {
                if (plan.creditTotal != totalAmount || plan.immediatePayments.isNotEmpty() || plan.cheques.isNotEmpty()) {
                    val cnt = parseDigitsInt(installmentCountText)?.coerceIn(1, 24) ?: 1
                    val generated = TreasuryMath.generateMonthlyInstallments(
                        totalAmount = totalAmount,
                        count = cnt,
                        firstDueDateMillis = firstDueMillis
                    ).withGuarantee()
                    onPlanChange(PaymentSplitPlan(creditInstallments = generated))
                }
            }
            SettlementMode.CHEQUE, SettlementMode.MIXED -> Unit
        }
    }

    if (showAddChequeDialog) {
        val suggestedRemaining = (totalAmount - plan.grandAllocated).coerceAtLeast(0L)
        AddChequeMiniDialog(
            isPayable = isPayable,
            accounts = accounts,
            defaultBankId = defaultBank?.account?.id,
            suggestedAmount = suggestedRemaining,
            currencyUnit = currencyUnit,
            onDismiss = { showAddChequeDialog = false },
            onAdd = { cheque ->
                onPlanChange(plan.copy(cheques = plan.cheques + cheque))
                showAddChequeDialog = false
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "نحوه تسویه و پرداخت",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        // Mode chips (2x2 grid)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SettlementMode.entries.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    pair.forEach { item ->
                        val selected = mode == item
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    onModeChange(item)
                                    when (item) {
                                        SettlementMode.IMMEDIATE -> {
                                            immediateAmountText =
                                                if (totalAmount > 0L) totalAmount.toString() else ""
                                            val accId =
                                                immediateAccountId.ifBlank { defaultAccount?.account?.id.orEmpty() }
                                            immediateAccountId = accId
                                            val list = if (totalAmount > 0L && accId.isNotBlank()) {
                                                listOf(
                                                    ImmediatePaymentInput(
                                                        accountId = accId,
                                                        method = immediateMethod,
                                                        amount = totalAmount,
                                                        receiptRefNumber = immediateRef,
                                                        receiptImagePath = immediateImg
                                                    )
                                                )
                                            } else emptyList()
                                            onPlanChange(PaymentSplitPlan(immediatePayments = list))
                                        }

                                        SettlementMode.CHEQUE -> {
                                            immediateAmountText = ""
                                            onPlanChange(PaymentSplitPlan(cheques = plan.cheques))
                                        }

                                        SettlementMode.CREDIT -> {
                                            immediateAmountText = ""
                                            val debts = TreasuryMath.generateMonthlyInstallments(
                                                totalAmount = totalAmount,
                                                count = parseDigitsInt(installmentCountText)
                                                    ?.coerceIn(1, 24) ?: 1,
                                                firstDueDateMillis = firstDueMillis
                                            ).withGuarantee()
                                            onPlanChange(PaymentSplitPlan(creditInstallments = debts))
                                        }

                                        SettlementMode.MIXED -> {
                                            // Keep existing plan and allow adding parts
                                        }
                                    }
                                }
                                .padding(vertical = 9.dp, horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = item.titleFa,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Section 1: Immediate payment
        AnimatedVisibility(visible = mode == SettlementMode.IMMEDIATE || mode == SettlementMode.MIXED) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(12.dp)
                    )
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (mode == SettlementMode.MIXED) "۱. مبلغ پرداخت نقد / بانکی (پیش‌پرداخت)" else "جزئیات پرداخت فوری",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )

                if (accounts.isEmpty()) {
                    Text(
                        text = "هنوز حساب بانکی یا صندوقی تعریف نشده است. برای پرداخت فوری ابتدا از بخش «حساب‌ها و نقدینگی» یک حساب یا صندوق اضافه کنید، یا از حالت «نسیه / اقساط» استفاده نمایید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                AccountPickerDropdown(
                    accounts = accounts,
                    selectedAccountId = immediateAccountId,
                    onSelect = { acc ->
                        immediateAccountId = acc.account.id
                        if (acc.account.type == AccountType.CASH_BOX) {
                            immediateMethod = TransactionMethod.CASH
                        } else if (immediateMethod == TransactionMethod.CASH) {
                            immediateMethod = TransactionMethod.CARD_TO_CARD
                        }
                        syncImmediateIntoPlan(newAccId = acc.account.id)
                    },
                    label = if (isPayable) "پرداخت از حساب / صندوق" else "واریز به حساب / صندوق"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        TransactionMethod.CARD_TO_CARD to "کارت به کارت",
                        TransactionMethod.POS to "کارتخوان",
                        TransactionMethod.TRANSFER_SHABA to "حواله/شبا",
                        TransactionMethod.CASH to "نقدی"
                    ).forEach { (m, label) ->
                        FilterChip(
                            selected = immediateMethod == m,
                            onClick = {
                                immediateMethod = m
                                if (m == TransactionMethod.CASH) {
                                    accounts.firstOrNull { it.account.type == AccountType.CASH_BOX }
                                        ?.let {
                                            immediateAccountId = it.account.id
                                        }
                                }
                                syncImmediateIntoPlan(newMethod = m)
                            },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }

                if (mode == SettlementMode.MIXED) {
                    RestoTextField(
                        value = immediateAmountText,
                        onValueChange = { raw ->
                            val clean = raw.filter { it.isDigit() || it in '۰'..'۹' }
                            immediateAmountText = clean
                            val amt = PersianFormatter.parsePrice(clean).toLong()
                            syncImmediateIntoPlan(newAmount = amt)
                        },
                        visualTransformation = ThousandsSeparatorVisualTransformation(true),
                        label = "مبلغ پرداختی($currencyUnit)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        placeholder = "۰"
                    )
                }

                ReceiptAttachmentRow(
                    receiptRefNumber = immediateRef,
                    onRefChange = {
                        immediateRef = it
                        syncImmediateIntoPlan(newRef = it)
                    },
                    receiptImagePath = immediateImg,
                    onImageSaved = {
                        immediateImg = it
                        syncImmediateIntoPlan(newImg = it)
                    },
                    onClearImage = {
                        immediateImg = null
                        syncImmediateIntoPlan(newImg = null)
                    }
                )
            }
        }

        // Section 2: Cheques
        AnimatedVisibility(visible = mode == SettlementMode.CHEQUE || mode == SettlementMode.MIXED) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(12.dp)
                    )
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isPayable) "چک‌های پرداختی (کشیده‌شده)" else "چک‌های دریافتی",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    RestoButton(
                        text = "+ افزودن چک",
                        onClick = { showAddChequeDialog = true },
                        variant = RestoButtonVariant.Outlined,
                        compact = true
                    )
                }

                if (plan.cheques.isEmpty()) {
                    Text(
                        text = "هنوز چکی اضافه نشده است. روی «+ افزودن چک» بزنید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    plan.cheques.forEachIndexed { idx, c ->
                        val bankTitle =
                            accounts.find { it.account.id == c.bankAccountId }?.account?.title
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "چک ${PersianFormatter.toPersianDigits(c.chequeNumber)} · ${
                                        PersianFormatter.formatTomans(
                                            c.amount.toDouble()
                                        )
                                    } $currencyUnit",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = buildString {
                                        append("سررسید: ${PersianFormatter.formatShamsiDate(c.dueDate)}")
                                        if (!bankTitle.isNullOrBlank()) append(" · حساب: $bankTitle")
                                        else if (c.issuerBankName.isNotBlank()) append(" · بانک ${c.issuerBankName}")
                                    },
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    onPlanChange(plan.copy(cheques = plan.cheques.filterIndexed { i, _ -> i != idx }))
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "حذف چک",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section 3: Credit / Installments
        AnimatedVisibility(visible = mode == SettlementMode.CREDIT || mode == SettlementMode.MIXED) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(12.dp)
                    )
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "نسیه / اقساط",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )

                val remainingForCredit =
                    (totalAmount - plan.immediateTotal - plan.chequesTotal).coerceAtLeast(0L)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RestoTextField(
                        value = installmentCountText,
                        onValueChange = { raw ->
                            val clean = raw.filter { it.isDigit() || it in '۰'..'۹' || it in '٠'..'٩' }
                            installmentCountText = clean
                            val cnt = parseDigitsInt(clean)?.coerceIn(1, 24) ?: 1
                            if (remainingForCredit > 0L) {
                                val generated = TreasuryMath.generateMonthlyInstallments(
                                    totalAmount = remainingForCredit,
                                    count = cnt,
                                    firstDueDateMillis = firstDueMillis
                                ).withGuarantee()
                                onPlanChange(plan.copy(creditInstallments = generated))
                            }
                        },
                        label = "تعداد قسط",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.45f)
                    )
                    ShamsiDatePickerField(
                        label = "سررسید اول (شمسی)",
                        selectedMillis = firstDueMillis,
                        onDateSelected = { millis ->
                            firstDueMillis = millis
                            val cnt = parseDigitsInt(installmentCountText)?.coerceIn(1, 24) ?: 1
                            if (remainingForCredit > 0L) {
                                val generated = TreasuryMath.generateMonthlyInstallments(
                                    totalAmount = remainingForCredit,
                                    count = cnt,
                                    firstDueDateMillis = millis
                                ).withGuarantee()
                                onPlanChange(plan.copy(creditInstallments = generated))
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                // مدرک یا ضمانت اختیاری نسیه
                Text(
                    text = "مدرک یا ضمانت نسیه (اختیاری):",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        modifier = Modifier.size(14.dp),
                        imageVector = Icons.Rounded.Info,
                        contentDescription = "",
                        tint = RestoTheme.colors.warning
                    )
                    Text(
                        text = "ثبت رسید، سفته یا چک ضمانتی در نسیه کاملاً اختیاری است و بدون مدرک هم قابل ثبت است.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    CreditGuaranteeType.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            pair.forEach { gType ->
                                FilterChip(
                                    modifier = Modifier.weight(1f),
                                    selected = creditGuaranteeType == gType,
                                    onClick = {
                                        creditGuaranteeType = gType
                                        if (gType == CreditGuaranteeType.NONE) {
                                            creditGuaranteeRef = ""
                                            creditGuaranteeImagePath = null
                                        }
                                        if (plan.creditInstallments.isNotEmpty()) {
                                            onPlanChange(
                                                plan.copy(
                                                    creditInstallments = plan.creditInstallments.withGuarantee(
                                                        gType = gType,
                                                        gRef = creditGuaranteeRef,
                                                        gImg = creditGuaranteeImagePath
                                                    )
                                                )
                                            )
                                        }
                                    },
                                    label = {
                                        Text(
                                            modifier = Modifier.fillMaxWidth(),
                                            text = gType.titleFa,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
                if (creditGuaranteeType != CreditGuaranteeType.NONE) {
                    ReceiptAttachmentRow(
                        receiptRefNumber = creditGuaranteeRef,
                        onRefChange = { refVal ->
                            creditGuaranteeRef = refVal
                            if (plan.creditInstallments.isNotEmpty()) {
                                onPlanChange(
                                    plan.copy(
                                        creditInstallments = plan.creditInstallments.withGuarantee(
                                            gRef = refVal
                                        )
                                    )
                                )
                            }
                        },
                        receiptImagePath = creditGuaranteeImagePath,
                        onImageSaved = { img ->
                            creditGuaranteeImagePath = img
                            if (plan.creditInstallments.isNotEmpty()) {
                                onPlanChange(
                                    plan.copy(
                                        creditInstallments = plan.creditInstallments.withGuarantee(
                                            gImg = img
                                        )
                                    )
                                )
                            }
                        },
                        onClearImage = {
                            creditGuaranteeImagePath = null
                            if (plan.creditInstallments.isNotEmpty()) {
                                onPlanChange(
                                    plan.copy(
                                        creditInstallments = plan.creditInstallments.withGuarantee(
                                            gImg = null
                                        )
                                    )
                                )
                            }
                        },
                        refLabel = "شماره / توضیح ${creditGuaranteeType.titleFa} (اختیاری)",
                        imageFolder = "debts"
                    )
                }

                RestoButton(
                    text = if (remainingForCredit > 0L) {
                        "محاسبه اقساط برای مانده (${PersianFormatter.formatTomans(remainingForCredit.toDouble())} $currencyUnit)"
                    } else {
                        "تمام مبلغ با نقد/چک پوشش داده شد"
                    },
                    onClick = {
                        val cnt = parseDigitsInt(installmentCountText)?.coerceIn(1, 24) ?: 1
                        val generated = TreasuryMath.generateMonthlyInstallments(
                            totalAmount = remainingForCredit,
                            count = cnt,
                            firstDueDateMillis = firstDueMillis
                        ).withGuarantee()
                        onPlanChange(plan.copy(creditInstallments = generated))
                    },
                    enabled = remainingForCredit > 0L,
                    variant = RestoButtonVariant.Outlined,
                    fullWidth = true,
                    compact = true
                )

                plan.creditInstallments.forEachIndexed { idx, inst ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${inst.label} · ${PersianFormatter.formatTomans(inst.amount.toDouble())} $currencyUnit",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "سررسید: ${PersianFormatter.formatShamsiDate(inst.dueDate)}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = {
                                onPlanChange(
                                    plan.copy(
                                        creditInstallments = plan.creditInstallments.filterIndexed { i, _ -> i != idx }
                                    )
                                )
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "حذف قسط",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Allocation summary
        if (totalAmount > 0L) {
            val allocated = plan.grandAllocated
            val diff = totalAmount - allocated
            val validationError = TreasuryMath.validatePaymentSplit(
                totalAmount = totalAmount,
                plan = plan,
                isPayableCheque = isPayable,
                requireExactMatch = !allowPartialAllocation
            )
            val isBalanced = validationError == null && (diff == 0L || (allowPartialAllocation && allocated in 1L..totalAmount))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isBalanced) RestoTheme.colors.successContainer.copy(alpha = 0.55f)
                        else RestoTheme.colors.warningContainer.copy(alpha = 0.65f)
                    )
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("مبلغ سند:", fontSize = 12.sp)
                    Text(
                        "${PersianFormatter.formatTomans(totalAmount.toDouble())} $currencyUnit",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("جمع نقد + چک + نسیه:", fontSize = 12.sp)
                    Text(
                        "${PersianFormatter.formatTomans(allocated.toDouble())} $currencyUnit",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (diff != 0L) {
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (diff > 0L) "باقیمانده بدون تخصیص:" else "مبلغ اضافه:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = "${
                                PersianFormatter.formatTomans(
                                    kotlin.math.abs(diff).toDouble()
                                )
                            } $currencyUnit",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                if (validationError != null) {
                    Text(
                        text = validationError,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
fun AddChequeMiniDialog(
    isPayable: Boolean,
    accounts: List<FinancialAccountWithBalance>,
    defaultBankId: String?,
    suggestedAmount: Long,
    currencyUnit: String,
    onDismiss: () -> Unit,
    onAdd: (ChequeInput) -> Unit
) {
    var chequeNumber by remember { mutableStateOf("") }
    var sayadId by remember { mutableStateOf("") }
    var issuerBankName by remember { mutableStateOf("") }
    var selectedBankId by remember { mutableStateOf(if (isPayable) defaultBankId else defaultBankId) }
    var amountText by remember { mutableStateOf(if (suggestedAmount > 0L) suggestedAmount.toString() else "") }
    var issueDate by remember { mutableStateOf(System.currentTimeMillis()) }
    var dueDate by remember { mutableStateOf(System.currentTimeMillis() + 30L * TreasuryMath.DAY_MILLIS) }
    var imagePath by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf("") }

    val amountVal = PersianFormatter.parsePrice(amountText).toLong()
    val hasValidBank = !isPayable || !selectedBankId.isNullOrBlank()
    val canSubmit = chequeNumber.isNotBlank() && amountVal > 0L && hasValidBank
    val chequeValidationMsg = when {
        chequeNumber.isBlank() -> "شماره چک را وارد کنید."
        amountVal <= 0L -> "مبلغ چک باید بیشتر از صفر باشد."
        !hasValidBank -> "برای چک پرداختی، حساب بانکی صادرکننده را انتخاب کنید."
        else -> null
    }

    RestoDialog(
        title = if (isPayable) "ثبت چک پرداختی" else "ثبت چک دریافتی",
        confirmText = "افزودن چک",
        confirmEnabled = canSubmit,
        errorMessage = chequeValidationMsg,
        onConfirm = {
            onAdd(
                ChequeInput(
                    chequeNumber = chequeNumber.trim(),
                    sayadId = sayadId.trim(),
                    issuerBankName = issuerBankName.trim(),
                    bankAccountId = selectedBankId,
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
                label = "شناسه صیاد (۱۶ رقم - اختیاری)",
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
                    label = "بانک صادرکننده چک مشتری (مثلاً صادرات)"
                )
            }

            AccountPickerDropdown(
                accounts = accounts,
                selectedAccountId = selectedBankId,
                onSelect = { selectedBankId = it.account.id },
                label = if (isPayable) "حساب بانکی ما (صادرکننده چک) *" else "حساب مقصد وصول چک (اختیاری)",
                onlyBanks = true,
                allowUnassigned = !isPayable,
                unassignedLabel = "انتخاب هنگام خواباندن به بانک",
                onUnassignedClick = { selectedBankId = null }
            )

            ShamsiDatePickerField(
                label = "تاریخ صدور (شمسی)",
                selectedMillis = issueDate,
                onDateSelected = { issueDate = it }
            )

            ShamsiDatePickerField(
                label = "تاریخ سررسید چک (شمسی) *",
                selectedMillis = dueDate,
                onDateSelected = { dueDate = it }
            )

            ReceiptAttachmentRow(
                receiptRefNumber = note,
                onRefChange = { note = it },
                receiptImagePath = imagePath,
                onImageSaved = { imagePath = it },
                onClearImage = { imagePath = null },
                refLabel = "توضیحات چک (اختیاری)",
                imageFolder = "cheques"
            )
        }
    }
}

private val samplePreviewAccounts = listOf(
    FinancialAccountWithBalance(
        account = FinancialAccount(
            id = "acc_1",
            orgId = "org_1",
            storeId = "store_1",
            type = AccountType.BANK,
            title = "بانک ملت - حساب جاری",
            bankName = "ملت",
            isDefault = true
        ),
        currentBalance = 45000000L,
        totalInflow = 50000000L,
        totalOutflow = 5000000L
    ),
    FinancialAccountWithBalance(
        account = FinancialAccount(
            id = "acc_2",
            orgId = "org_1",
            storeId = "store_1",
            type = AccountType.CASH_BOX,
            title = "صندوق اصلی فروشگاه",
            bankName = "",
            isDefault = false
        ),
        currentBalance = 12500000L,
        totalInflow = 15000000L,
        totalOutflow = 2500000L
    )
)

@Preview(name = "Account Picker Dropdown Preview", showBackground = true)
@Composable
private fun AccountPickerDropdownPreview() {
    RestoTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            AccountPickerDropdown(
                accounts = samplePreviewAccounts,
                selectedAccountId = "acc_1",
                onSelect = {}
            )
        }
    }
}

@Preview(name = "Shamsi Date Picker Field Preview", showBackground = true)
@Composable
private fun ShamsiDatePickerFieldPreview() {
    RestoTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            ShamsiDatePickerField(
                label = "تاریخ سررسید (شمسی)",
                selectedMillis = System.currentTimeMillis(),
                onDateSelected = {}
            )
        }
    }
}

@Preview(name = "Receipt Attachment Row Preview", showBackground = true)
@Composable
private fun ReceiptAttachmentRowPreview() {
    RestoTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            ReceiptAttachmentRow(
                receiptRefNumber = "۱۲۳۴۵۶",
                onRefChange = {},
                receiptImagePath = null,
                onImageSaved = {},
                onClearImage = {}
            )
        }
    }
}

@Preview(name = "Receipt Image Viewer Dialog Preview", showBackground = true)
@Composable
private fun ReceiptImageViewerDialogPreview() {
    RestoTheme {
        ReceiptImageViewerDialog(
            imagePath = "",
            onDismiss = {}
        )
    }
}

@Preview(name = "Payment Split Editor Preview", showBackground = true)
@Composable
private fun PaymentSplitEditorPreview() {
    var mode by remember { mutableStateOf(SettlementMode.MIXED) }
    var plan by remember { mutableStateOf(PaymentSplitPlan()) }
    RestoTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            PaymentSplitEditor(
                totalAmount = 5000000L,
                accounts = samplePreviewAccounts,
                isPayable = true,
                currencyUnit = "تومان",
                mode = mode,
                onModeChange = { mode = it },
                plan = plan,
                onPlanChange = { plan = it }
            )
        }
    }
}

@Preview(name = "Add Cheque Mini Dialog Preview", showBackground = true)
@Composable
private fun AddChequeMiniDialogPreview() {
    RestoTheme {
        AddChequeMiniDialog(
            isPayable = true,
            accounts = samplePreviewAccounts,
            defaultBankId = "acc_1",
            suggestedAmount = 2500000L,
            currencyUnit = "تومان",
            onDismiss = {},
            onAdd = {}
        )
    }
}

