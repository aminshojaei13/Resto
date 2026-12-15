package com.braveboy.resto.ui.pos

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Money
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.braveboy.resto.R
import com.braveboy.resto.data.model.CartItem
import com.braveboy.resto.data.model.Customer
import com.braveboy.resto.data.model.FinancialAccount
import com.braveboy.resto.data.model.FinancialAccountWithBalance
import com.braveboy.resto.data.model.PaymentMethod
import com.braveboy.resto.data.model.SalesChannel
import com.braveboy.resto.data.service.SalePreview
import com.braveboy.resto.domain.money.MoneyAdapter
import com.braveboy.resto.domain.treasury.AccountType
import com.braveboy.resto.domain.treasury.ImmediatePaymentInput
import com.braveboy.resto.domain.treasury.PaymentSplitPlan
import com.braveboy.resto.domain.treasury.TransactionMethod
import com.braveboy.resto.domain.treasury.TreasuryMath
import com.braveboy.resto.ui.components.PaymentSplitEditor
import com.braveboy.resto.ui.components.SettlementMode
import com.braveboy.resto.ui.components.ShamsiDatePickerField
import com.braveboy.resto.ui.components.scrollOnFocus
import com.braveboy.resto.ui.theme.RestoShapes
import com.braveboy.resto.ui.theme.RestoTheme
import com.braveboy.resto.util.PersianFormatter
import com.braveboy.resto.util.PersianFormatter.toPersianDigits
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutModal(
    cartItems: List<CartItem>,
    selectedCustomer: Customer?,
    selectedChannel: SalesChannel = SalesChannel.WALK_IN,
    customGuestName: String = "",
    invoiceNumber: String = "",
    currencyUnit: String = stringResource(R.string.currency_unit),
    isCheckingOut: Boolean = false,
    onDismiss: () -> Unit,
    onProcessCheckout: (PaymentMethod, String, SalesChannel) -> Unit,
    preview: SalePreview? = null,
    accounts: List<FinancialAccountWithBalance> = emptyList(),
    customers: List<Customer> = emptyList(),
    onSelectCustomer: (Customer?) -> Unit = {},
    onCustomGuestNameChange: (String) -> Unit = {},
    checkoutError: String? = null,
    blockedReason: String? = null,
    onClearCheckoutError: () -> Unit = {},
    onProcessCheckoutWithPlan: ((PaymentSplitPlan, PaymentMethod, String, SalesChannel, Long?) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        modifier = Modifier
            .navigationBarsPadding()
            .statusBarsPadding(),
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        CheckoutSheetContent(
            cartItems = cartItems,
            selectedCustomer = selectedCustomer,
            initialSelectedChannel = selectedChannel,
            customGuestName = customGuestName,
            invoiceNumber = invoiceNumber,
            currencyUnit = currencyUnit,
            isCheckingOut = isCheckingOut,
            onDismiss = onDismiss,
            onProcessCheckout = onProcessCheckout,
            preview = preview,
            accounts = accounts,
            customers = customers,
            onSelectCustomer = onSelectCustomer,
            onCustomGuestNameChange = onCustomGuestNameChange,
            checkoutError = checkoutError,
            blockedReason = blockedReason,
            onClearCheckoutError = onClearCheckoutError,
            onProcessCheckoutWithPlan = onProcessCheckoutWithPlan
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutSheetContent(
    cartItems: List<CartItem>,
    selectedCustomer: Customer?,
    initialSelectedChannel: SalesChannel = SalesChannel.WALK_IN,
    customGuestName: String = "",
    invoiceNumber: String = "",
    currencyUnit: String = stringResource(R.string.currency_unit),
    isCheckingOut: Boolean = false,
    onDismiss: () -> Unit,
    onProcessCheckout: (PaymentMethod, String, SalesChannel) -> Unit,
    preview: SalePreview? = null,
    accounts: List<FinancialAccountWithBalance> = emptyList(),
    customers: List<Customer> = emptyList(),
    onSelectCustomer: (Customer?) -> Unit = {},
    onCustomGuestNameChange: (String) -> Unit = {},
    checkoutError: String? = null,
    blockedReason: String? = null,
    onClearCheckoutError: () -> Unit = {},
    onProcessCheckoutWithPlan: ((PaymentSplitPlan, PaymentMethod, String, SalesChannel, Long?) -> Unit)? = null
) {
    var selectedChannel by remember { mutableStateOf(initialSelectedChannel) }
    var selectedPaymentMethod by remember { mutableStateOf(PaymentMethod.CARD) }
    var cashTenderedText by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("") }

    val isWalkIn = selectedChannel == SalesChannel.WALK_IN

    // سناریو: حضوری = فقط کارتخوان، کارت به کارت، نقدی | غیرحضوری = فقط کارت به کارت، حواله/نسیه
    val availableMethods = remember(isWalkIn) {
        if (isWalkIn) {
            listOf(
                PaymentMethod.CARD to Icons.Rounded.CreditCard,
                PaymentMethod.MOBILE_PAYMENT to Icons.Rounded.QrCodeScanner,
                PaymentMethod.CASH to Icons.Rounded.Money
            )
        } else {
            listOf(
                PaymentMethod.MOBILE_PAYMENT to Icons.Rounded.QrCodeScanner,
                PaymentMethod.STORE_CREDIT to Icons.AutoMirrored.Rounded.ReceiptLong
            )
        }
    }

    LaunchedEffect(isWalkIn) {
        if (selectedPaymentMethod !in availableMethods.map { it.first }) {
            selectedPaymentMethod = availableMethods.first().first
        }
    }

    val totalAmount = preview?.totals?.total?.toDouble() ?: cartItems.sumOf { it.total }
    val totalLong = preview?.totals?.total ?: MoneyAdapter.toLong(totalAmount)
    val cashTendered = PersianFormatter.parsePrice(cashTenderedText)
    val changeDue = (cashTendered - totalAmount).coerceAtLeast(0.0)

    val useTreasurySplit = onProcessCheckoutWithPlan != null
    val defaultAccount = remember(accounts) {
        accounts.firstOrNull { it.account.isDefault } ?: accounts.firstOrNull()
    }
    var settlementMode by remember { mutableStateOf(SettlementMode.IMMEDIATE) }
    var splitPlan by remember {
        val initList = if (totalLong > 0L && defaultAccount != null) {
            listOf(
                ImmediatePaymentInput(
                    accountId = defaultAccount.account.id,
                    method = TransactionMethod.CARD_TO_CARD,
                    amount = totalLong
                )
            )
        } else emptyList()
        mutableStateOf(PaymentSplitPlan(immediatePayments = initList))
    }
    var customerNameInput by remember(selectedCustomer?.id) {
        mutableStateOf(selectedCustomer?.name ?: customGuestName)
    }
    var customerDropdownExpanded by remember { mutableStateOf(false) }
    var localValidationError by remember { mutableStateOf<String?>(null) }
    var hasDeliverySchedule by remember { mutableStateOf(false) }
    var expectedDeliveryDate by remember {
        mutableStateOf(System.currentTimeMillis() + TreasuryMath.DAY_MILLIS)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .verticalScroll(rememberScrollState())
            .imePadding()
    ) {
        // Header Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.checkout_and_payment_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.close)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Grand Total Banner Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.primaryContainer)
                .padding(18.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.total_payable_amount),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${PersianFormatter.formatTomans(totalAmount)} $currencyUnit",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )

                val customerBannerText = when {
                    selectedCustomer != null -> "مشتری: ${selectedCustomer.name}"
                    customerNameInput.isNotBlank() -> "مشتری: ${customerNameInput.trim()}"
                    isWalkIn -> "مشتری: حضوری (بی نام)"
                    else -> "مشتری: غیرحضوری (${selectedChannel.titleFa})"
                }

                Spacer(modifier = Modifier.height(6.dp))
                if (invoiceNumber.isNotBlank()) {
                    Text(
                        text = "فاکتور: ${toPersianDigits(invoiceNumber)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = customerBannerText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (preview != null) {
            Spacer(modifier = Modifier.height(12.dp))

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TotalsLine(
                        label = "جمع اقلام",
                        amount = preview.totals.subtotal,
                        currencyUnit = currencyUnit
                    )
                    if (preview.totals.docDiscountAmount > 0) {
                        TotalsLine(
                            label = "تخفیف سند",
                            amount = preview.totals.docDiscountAmount,
                            currencyUnit = currencyUnit,
                            isDeduction = true
                        )
                    }
                    if (preview.totals.taxAmount > 0) {
                        TotalsLine(
                            label = "مالیات",
                            amount = preview.totals.taxAmount,
                            currencyUnit = currencyUnit
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    TotalsLine(
                        label = "قابل پرداخت",
                        amount = preview.totals.total,
                        currencyUnit = currencyUnit,
                        emphasize = true
                    )
                }
            }

            val isProfit = preview.profit >= 0L
            val netRevenue = preview.totals.subtotal - preview.totals.docDiscountAmount
            val margin = MoneyAdapter.marginPercent(preview.profit, netRevenue)
            val profitColor =
                if (isProfit) RestoTheme.colors.onSuccessContainer else MaterialTheme.colorScheme.onErrorContainer

            Spacer(modifier = Modifier.height(4.dp))

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isProfit) RestoTheme.colors.successContainer else MaterialTheme.colorScheme.errorContainer
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isProfit) "سود این فاکتور" else "زیان این فاکتور",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = profitColor
                        )
                        Text(
                            text = "${if (isProfit) "+" else "−"}${
                                PersianFormatter.formatTomans(
                                    kotlin.math.abs(preview.profit).toDouble()
                                )
                            } $currencyUnit",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = profitColor
                        )
                    }

                    Text(
                        text = "خرید تمام‌شده: ${PersianFormatter.formatTomans(preview.cogsTotal.toDouble())} $currencyUnit",
                        style = MaterialTheme.typography.bodySmall,
                        color = profitColor
                    )

                    if (margin != null) {
                        Text(
                            text = "حاشیهٔ سود: ${toPersianDigits((margin * 100).roundToInt())}٪",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = profitColor
                        )
                    }

                    if (preview.hasEstimatedCost) {
                        Text(
                            text = "خرید ${toPersianDigits(preview.estimatedLinesCount)} ردیف تخمینی است؛ سود دقیق نیست",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // انتخاب نوع مشتری و کانال فروش (حضوری vs غیرحضوری)
        Text(
            text = "نوع فروش و مشتری",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // مشتری حضوری
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (isWalkIn) MaterialTheme.colorScheme.primaryContainer
                        else Color.Transparent
                    )
                    .clickable { selectedChannel = SalesChannel.WALK_IN }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = if (isWalkIn) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "مشتری حضوری",
                        fontSize = 13.sp,
                        fontWeight = if (isWalkIn) FontWeight.Bold else FontWeight.Medium,
                        color = if (isWalkIn) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // مشتری غیرحضوری
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (!isWalkIn) MaterialTheme.colorScheme.primaryContainer
                        else Color.Transparent
                    )
                    .clickable {
                        if (isWalkIn) {
                            selectedChannel = SalesChannel.PHONE
                        }
                    }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        modifier = Modifier.size(18.dp),
                        imageVector = Icons.Rounded.Storefront,
                        contentDescription = null,
                        tint = if (!isWalkIn) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "مشتری غیرحضوری",
                        fontSize = 13.sp,
                        fontWeight = if (!isWalkIn) FontWeight.Bold else FontWeight.Medium,
                        color = if (!isWalkIn) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        val needsCustomerInsideModal = useTreasurySplit &&
                (settlementMode == SettlementMode.CREDIT ||
                        settlementMode == SettlementMode.CHEQUE ||
                        splitPlan.cheques.isNotEmpty() ||
                        splitPlan.creditInstallments.isNotEmpty())
        if (selectedCustomer == null || needsCustomerInsideModal) {
            if (selectedCustomer == null) {
                ExposedDropdownMenuBox(
                    expanded = customerDropdownExpanded && customers.isNotEmpty(),
                    onExpandedChange = {
                        if (customers.isNotEmpty()) customerDropdownExpanded = it
                    }
                ) {
                    OutlinedTextField(
                        value = customerNameInput,
                        onValueChange = { raw ->
                            customerNameInput = raw
                            onCustomGuestNameChange(raw)
                            localValidationError = null
                            onClearCheckoutError()
                        },
                        label = {
                            Text(
                                text = if (needsCustomerInsideModal) "نام مشتری (برای نسیه و چک الزامی است)"
                                else "نام مشتری (اختیاری)",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        },
                        placeholder = { Text("انتخاب از لیست یا تایپ نام مشتری") },
                        trailingIcon = {
                            if (customers.isNotEmpty()) {
                                ExposedDropdownMenuDefaults.TrailingIcon(
                                    expanded = customerDropdownExpanded
                                )
                            }
                        },
                        shape = RestoShapes.medium,
                        singleLine = true,
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                            .scrollOnFocus()
                    )
                    val matchingCustomers = customers.filter {
                        customerNameInput.isBlank() ||
                                it.name.contains(customerNameInput.trim(), ignoreCase = true) ||
                                it.phone.contains(customerNameInput.trim())
                    }.take(8)
                    if (matchingCustomers.isNotEmpty()) {
                        ExposedDropdownMenu(
                            expanded = customerDropdownExpanded,
                            onDismissRequest = { customerDropdownExpanded = false }
                        ) {
                            matchingCustomers.forEach { cust ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (cust.phone.isNotBlank()) "${cust.name} · ${
                                                toPersianDigits(
                                                    cust.phone
                                                )
                                            }"
                                            else cust.name
                                        )
                                    },
                                    onClick = {
                                        onSelectCustomer(cust)
                                        customerNameInput = cust.name
                                        localValidationError = null
                                        onClearCheckoutError()
                                        customerDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }

        // انتخاب روش پرداخت دینامیک بر اساس نوع مشتری یا ویرایشگر پیشرفتهٔ تسویه (نقد/کارت/چک/نسیه/ترکیبی)
        if (useTreasurySplit) {
            if (!isWalkIn) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "تعیین تاریخ تحویل کالا",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Switch(
                        checked = hasDeliverySchedule,
                        onCheckedChange = { hasDeliverySchedule = it },
                        colors = SwitchDefaults.colors().copy(
                            uncheckedBorderColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
                if (hasDeliverySchedule) {
                    Spacer(modifier = Modifier.height(6.dp))
                    ShamsiDatePickerField(
                        label = "تاریخ تحویل کالا به مشتری (شمسی)",
                        selectedMillis = expectedDeliveryDate,
                        onDateSelected = { expectedDeliveryDate = it }
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            PaymentSplitEditor(
                totalAmount = totalLong,
                accounts = accounts,
                isPayable = false,
                currencyUnit = currencyUnit,
                mode = settlementMode,
                onModeChange = {
                    settlementMode = it
                    localValidationError = null
                    onClearCheckoutError()
                },
                plan = splitPlan,
                onPlanChange = {
                    splitPlan = it
                    localValidationError = null
                    onClearCheckoutError()
                }
            )
        } else {
            Text(
                text = if (isWalkIn) "روش پرداخت (فقط روش‌های حضوری)" else "روش پرداخت (فقط روش‌های غیرحضوری)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                availableMethods.chunked(2).forEach { rowMethods ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowMethods.forEach { (method, icon) ->
                            val customTitle = when (method) {
                                PaymentMethod.CARD -> "کارتخوان"
                                PaymentMethod.MOBILE_PAYMENT -> "کارت به کارت"
                                PaymentMethod.CASH -> "نقدی"
                                PaymentMethod.STORE_CREDIT -> "حواله / غیرحضوری"
                                PaymentMethod.CHEQUE -> "چک"
                                PaymentMethod.MIXED -> "ترکیبی"
                            }
                            PaymentMethodGridCard(
                                method = method,
                                customTitle = customTitle,
                                icon = icon,
                                selected = selectedPaymentMethod == method,
                                onClick = { selectedPaymentMethod = method },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowMethods.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // محاسبه وجه نقد در صورت انتخاب پرداخت نقدی
            AnimatedVisibility(visible = selectedPaymentMethod == PaymentMethod.CASH) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = cashTenderedText,
                        onValueChange = {
                            cashTenderedText = it.filter { ch -> ch.isDigit() || ch in '۰'..'۹' }
                        },
                        visualTransformation = com.braveboy.resto.util.ThousandsSeparatorVisualTransformation(
                            true
                        ),
                        label = {
                            Text(
                                stringResource(
                                    R.string.cash_tendered_label,
                                    currencyUnit
                                )
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .scrollOnFocus(),
                        singleLine = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.change_due_label),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${PersianFormatter.formatTomans(changeDue)} $currencyUnit",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = notesText,
            onValueChange = { notesText = it },
            label = { Text(stringResource(R.string.invoice_notes_placeholder)) },
            modifier = Modifier
                .fillMaxWidth()
                .scrollOnFocus(),
            maxLines = 1
        )

        val splitError = if (useTreasurySplit && totalLong > 0L) {
            TreasuryMath.validatePaymentSplit(
                totalAmount = totalLong,
                plan = splitPlan,
                isPayableCheque = false
            )
        } else null
        val needsNamedCustomer = useTreasurySplit && (
                settlementMode == SettlementMode.CREDIT ||
                        settlementMode == SettlementMode.CHEQUE ||
                        splitPlan.cheques.isNotEmpty() ||
                        splitPlan.creditInstallments.isNotEmpty()
                )
        val effectiveNameCheck = selectedCustomer?.name ?: customerNameInput.trim()
        val missingCustomerError = if (needsNamedCustomer &&
            (effectiveNameCheck.isBlank() || effectiveNameCheck == selectedChannel.defaultCustomerNameFa)
        ) {
            "برای فروش نسیه یا چکی، نام مشتری را وارد یا انتخاب کنید."
        } else null

        val displayedError = localValidationError ?: blockedReason ?: checkoutError
        if (!displayedError.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = displayedError,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !isCheckingOut,
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.cancel))
            }

            Button(
                onClick = {
                    val preSubmitError = blockedReason ?: splitError ?: missingCustomerError
                    if (preSubmitError != null) {
                        localValidationError = preSubmitError
                        return@Button
                    }
                    if (useTreasurySplit) {
                        if (selectedCustomer == null && customerNameInput.trim().isNotBlank()) {
                            onCustomGuestNameChange(customerNameInput.trim())
                        }
                        val methodFromPlan = when {
                            splitPlan.cheques.isNotEmpty() && splitPlan.immediatePayments.isEmpty() && splitPlan.creditInstallments.isEmpty() -> PaymentMethod.CHEQUE
                            splitPlan.creditInstallments.isNotEmpty() && splitPlan.immediatePayments.isEmpty() && splitPlan.cheques.isEmpty() -> PaymentMethod.STORE_CREDIT
                            splitPlan.immediatePayments.size == 1 && splitPlan.cheques.isEmpty() && splitPlan.creditInstallments.isEmpty() -> {
                                when (splitPlan.immediatePayments.first().method) {
                                    TransactionMethod.CASH -> PaymentMethod.CASH
                                    TransactionMethod.POS -> PaymentMethod.CARD
                                    else -> PaymentMethod.MOBILE_PAYMENT
                                }
                            }

                            else -> PaymentMethod.MIXED
                        }
                        onProcessCheckoutWithPlan(
                            splitPlan,
                            methodFromPlan,
                            notesText,
                            selectedChannel,
                            if (!isWalkIn && hasDeliverySchedule) expectedDeliveryDate else null
                        )
                    } else {
                        onProcessCheckout(selectedPaymentMethod, notesText, selectedChannel)
                    }
                },
                enabled = !isCheckingOut,
                modifier = Modifier
                    .weight(2f)
                    .height(48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                if (isCheckingOut) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(imageVector = Icons.Rounded.CheckCircle, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.confirm_and_issue_invoice),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun TotalsLine(
    label: String,
    amount: Long,
    currencyUnit: String,
    isDeduction: Boolean = false,
    emphasize: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (emphasize) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (emphasize) FontWeight.Bold else FontWeight.Normal,
            color = if (emphasize) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        val prefix = if (isDeduction) "−" else ""
        Text(
            text = "$prefix${PersianFormatter.formatTomans(amount.toDouble())} $currencyUnit",
            style = if (emphasize) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (emphasize) FontWeight.Bold else FontWeight.SemiBold,
            color = if (isDeduction) MaterialTheme.colorScheme.error else if (emphasize) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun PaymentMethodGridCard(
    modifier: Modifier = Modifier,
    method: PaymentMethod,
    customTitle: String? = null,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val methodTitle = customTitle ?: when (method) {
        PaymentMethod.CASH -> stringResource(R.string.cash)
        PaymentMethod.CARD -> stringResource(R.string.card)
        PaymentMethod.MOBILE_PAYMENT -> stringResource(R.string.mobile_pay)
        PaymentMethod.STORE_CREDIT -> stringResource(R.string.store_credit)
        PaymentMethod.CHEQUE -> "چک"
        PaymentMethod.MIXED -> "پرداخت ترکیبی"
    }

    val containerColor =
        if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
    val contentColor =
        if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface

    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = methodTitle,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ============================================================================
// PREVIEWS
// ============================================================================

private val previewCartItems = listOf(
    CartItem(
        orgId = "org1",
        storeId = "store1",
        productId = "p1",
        productName = "قهوه اسپرسو دوبل",
        sku = "ESP-1",
        barcode = "626000000001",
        price = 120000.0,
        quantity = 2
    ),
    CartItem(
        orgId = "org1",
        storeId = "store1",
        productId = "p2",
        productName = "کیک شکلاتی مخصوص",
        sku = "CHK-1",
        barcode = "626000000002",
        price = 180000.0,
        quantity = 1
    )
)

private val previewCustomer = Customer(
    id = "c1",
    orgId = "org1",
    name = "مریم علوی",
    phone = "09123456789"
)

private val previewAccounts = listOf(
    FinancialAccountWithBalance(
        account = FinancialAccount(
            id = "acc-1",
            orgId = "org1",
            storeId = "store1",
            type = AccountType.BANK,
            title = "بانک ملی - جاری",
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

@Preview(
    name = "1. Checkout Sheet - Walk-In (In-Person)",
    showBackground = true,
    widthDp = 380,
    heightDp = 750
)
@Composable
fun CheckoutSheetWalkInPreview() {
    RestoTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            CheckoutSheetContent(
                cartItems = previewCartItems,
                selectedCustomer = null,
                initialSelectedChannel = SalesChannel.WALK_IN,
                onDismiss = {},
                onProcessCheckout = { _, _, _ -> }
            )
        }
    }
}

@Preview(
    name = "2. Checkout Sheet - Registered Customer",
    showBackground = true,
    widthDp = 380,
    heightDp = 750
)
@Composable
fun CheckoutSheetCustomerPreview() {
    RestoTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            CheckoutSheetContent(
                cartItems = previewCartItems,
                selectedCustomer = previewCustomer,
                initialSelectedChannel = SalesChannel.ONLINE,
                onDismiss = {},
                onProcessCheckout = { _, _, _ -> }
            )
        }
    }
}

@Preview(
    name = "3. Checkout Sheet - With Accounts",
    showBackground = true,
    widthDp = 380,
    heightDp = 750
)
@Composable
fun CheckoutSheetAccountsPreview() {
    RestoTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            CheckoutSheetContent(
                cartItems = previewCartItems,
                selectedCustomer = previewCustomer,
                initialSelectedChannel = SalesChannel.WALK_IN,
                accounts = previewAccounts,
                onDismiss = {},
                onProcessCheckout = { _, _, _ -> }
            )
        }
    }
}

@Preview(
    name = "4. Totals Line Rows",
    showBackground = true,
    widthDp = 360
)
@Composable
fun TotalsLinePreview() {
    RestoTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TotalsLine(
                    label = "جمع فاکتور",
                    amount = 420000L,
                    currencyUnit = "تومان"
                )
                TotalsLine(
                    label = "تخفیف ویژه",
                    amount = 20000L,
                    currencyUnit = "تومان",
                    isDeduction = true
                )
                TotalsLine(
                    label = "مالیات (۱۰٪)",
                    amount = 40000L,
                    currencyUnit = "تومان"
                )
                HorizontalDivider()
                TotalsLine(
                    label = "مبلغ قابل پرداخت",
                    amount = 440000L,
                    currencyUnit = "تومان",
                    emphasize = true
                )
            }
        }
    }
}

@Preview(
    name = "5. Payment Method Grid Cards",
    showBackground = true,
    widthDp = 360
)
@Composable
fun PaymentMethodGridCardPreview() {
    RestoTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaymentMethodGridCard(
                        modifier = Modifier.weight(1f),
                        method = PaymentMethod.CARD,
                        icon = Icons.Rounded.CreditCard,
                        selected = true,
                        onClick = {}
                    )
                    PaymentMethodGridCard(
                        modifier = Modifier.weight(1f),
                        method = PaymentMethod.CASH,
                        icon = Icons.Rounded.Money,
                        selected = false,
                        onClick = {}
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaymentMethodGridCard(
                        modifier = Modifier.weight(1f),
                        method = PaymentMethod.CHEQUE,
                        icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                        selected = false,
                        onClick = {}
                    )
                    PaymentMethodGridCard(
                        modifier = Modifier.weight(1f),
                        method = PaymentMethod.MIXED,
                        icon = Icons.Rounded.CreditCard,
                        selected = false,
                        onClick = {}
                    )
                }
            }
        }
    }
}

@Preview(
    name = "6. Full Checkout Modal Container",
    showBackground = true,
    widthDp = 380,
    heightDp = 750
)
@Composable
fun CheckoutModalPreview() {
    RestoTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            CheckoutModal(
                cartItems = previewCartItems,
                selectedCustomer = previewCustomer,
                accounts = previewAccounts,
                onDismiss = {},
                onProcessCheckout = { _, _, _ -> }
            )
        }
    }
}

