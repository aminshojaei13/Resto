package com.braveboy.resto.ui.orders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.braveboy.resto.R
import com.braveboy.resto.data.mock.MockDataArchive
import com.braveboy.resto.data.model.Cheque
import com.braveboy.resto.data.model.CreditDebt
import com.braveboy.resto.data.model.FinancialAccountWithBalance
import com.braveboy.resto.data.model.FulfillmentStatus
import com.braveboy.resto.data.model.OrderItem
import com.braveboy.resto.data.model.PaymentMethod
import com.braveboy.resto.data.model.PaymentStatus
import com.braveboy.resto.data.model.SalesOrder
import com.braveboy.resto.domain.money.MoneyAdapter
import com.braveboy.resto.domain.treasury.PaymentSplitPlan
import com.braveboy.resto.domain.treasury.TreasuryMath
import com.braveboy.resto.ui.components.PaymentSplitEditor
import com.braveboy.resto.ui.components.SettlementMode
import androidx.compose.material3.FilterChip
import com.braveboy.resto.ui.components.PersianDatePickerDialog
import com.braveboy.resto.ui.components.RestoBadge
import com.braveboy.resto.ui.components.RestoBadgeVariant
import com.braveboy.resto.ui.components.RestoBottomSheet
import com.braveboy.resto.ui.components.RestoButton
import com.braveboy.resto.ui.components.RestoButtonVariant
import com.braveboy.resto.ui.components.RestoCard
import com.braveboy.resto.ui.components.RestoChip
import com.braveboy.resto.ui.components.RestoDialog
import com.braveboy.resto.ui.components.RestoEmptyState
import com.braveboy.resto.ui.components.RestoLoadingState
import com.braveboy.resto.ui.components.RestoOrderCard
import com.braveboy.resto.ui.components.RestoSearchField
import com.braveboy.resto.ui.components.RestoTextField
import com.braveboy.resto.ui.components.RestoTopBar
import com.braveboy.resto.ui.theme.RestoSpacing
import com.braveboy.resto.ui.theme.RestoTheme
import com.braveboy.resto.util.PersianFormatter

@Composable
fun SalesOrdersScreen(
    viewModel: SalesOrdersViewModel,
    currencyUnit: String = "تومان",
    onNewOrderClick: () -> Unit = {},
    onBackClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedPaymentStatus by viewModel.selectedPaymentStatus.collectAsState()
    val selectedFulfillmentStatus by viewModel.selectedFulfillmentStatus.collectAsState()
    val selectedDateMillis by viewModel.selectedDateMillis.collectAsState()
    val orders by viewModel.orders.collectAsState()
    val selectedOrderForDetail by viewModel.selectedOrderForDetail.collectAsState()
    val snackbarMessage by viewModel.snackbarMessage.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val cheques by viewModel.cheques.collectAsState()
    val creditDebts by viewModel.creditDebts.collectAsState()

    var isDatePickerOpen by remember { mutableStateOf(false) }

    if (isDatePickerOpen) {
        PersianDatePickerDialog(
            initialMillis = selectedDateMillis ?: System.currentTimeMillis(),
            onDismiss = { isDatePickerOpen = false },
            onConfirm = { selected ->
                viewModel.setSelectedDateFilter(selected)
                isDatePickerOpen = false
            }
        )
    }

    SalesOrdersScreenContent(
        searchQuery = searchQuery,
        selectedPaymentStatus = selectedPaymentStatus,
        selectedFulfillmentStatus = selectedFulfillmentStatus,
        selectedDateMillis = selectedDateMillis,
        orders = orders,
        selectedOrderForDetail = selectedOrderForDetail,
        snackbarMessage = snackbarMessage,
        isLoading = isLoading,
        isSaving = isSaving,
        currencyUnit = currencyUnit,
        onSearchQueryChange = viewModel::setSearchQuery,
        onStatusFilterChange = viewModel::setStatusFilter,
        onPaymentStatusFilterChange = viewModel::filterPaymentStatus,
        onFulfillmentStatusFilterChange = viewModel::filterFulfillmentStatus,
        onOpenDatePicker = { isDatePickerOpen = true },
        onClearDateFilter = { viewModel.setSelectedDateFilter(null) },
        onSelectOrderForDetail = viewModel::selectOrderForDetail,
        onUpdateOrderStatus = viewModel::updateOrderStatus,
        onConfirmPaymentClick = viewModel::confirmOrderPayment,
        accounts = accounts,
        cheques = cheques,
        creditDebts = creditDebts,
        onConfirmSettlement = viewModel::confirmOrderSettlement,
        onClearSnackbarMessage = viewModel::clearSnackbarMessage,
        onNewOrderClick = onNewOrderClick,
        onBackClick = onBackClick,
        modifier = modifier
    )
}

@Composable
fun SalesOrdersScreenContent(
    modifier: Modifier = Modifier,
    searchQuery: String,
    selectedPaymentStatus: PaymentStatus?,
    selectedFulfillmentStatus: FulfillmentStatus?,
    selectedDateMillis: Long? = null,
    orders: List<SalesOrder>,
    selectedOrderForDetail: SalesOrder?,
    snackbarMessage: String?,
    isLoading: Boolean,
    isSaving: Boolean,
    currencyUnit: String = "تومان",
    onSearchQueryChange: (String) -> Unit,
    onStatusFilterChange: (PaymentStatus?, FulfillmentStatus?) -> Unit,
    onPaymentStatusFilterChange: (PaymentStatus) -> Unit,
    onFulfillmentStatusFilterChange: (FulfillmentStatus) -> Unit,
    onOpenDatePicker: () -> Unit = {},
    onClearDateFilter: () -> Unit = {},
    onSelectOrderForDetail: (SalesOrder?) -> Unit,
    onUpdateOrderStatus: (orderId: String, paymentStatus: PaymentStatus?, fulfillmentStatus: FulfillmentStatus?) -> Unit,
    onConfirmPaymentClick: (orderId: String, paymentMethod: PaymentMethod, refNumber: String, notes: String) -> Unit = { _, _, _, _ -> },
    accounts: List<FinancialAccountWithBalance> = emptyList(),
    cheques: List<Cheque> = emptyList(),
    creditDebts: List<CreditDebt> = emptyList(),
    onConfirmSettlement: ((orderId: String, plan: PaymentSplitPlan, notes: String) -> Unit)? = null,
    onClearSnackbarMessage: () -> Unit,
    onNewOrderClick: () -> Unit = {},
    onBackClick: () -> Unit = {}
) {
    val currencyUnit = stringResource(R.string.currency_unit)
    val snackbarHostState = remember { SnackbarHostState() }
    var orderToConfirmPayment by remember { mutableStateOf<SalesOrder?>(null) }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            onClearSnackbarMessage()
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { com.braveboy.resto.ui.components.RestoSnackbarHost(snackbarHostState) },
        topBar = {
            RestoTopBar(
                title = stringResource(R.string.orders_screen_title),
                onNavigationClick = onBackClick
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNewOrderClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = RestoSpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(RestoSpacing.xs)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.quick_new_manual_order)
                    )
                    Text(
                        text = "ثبت سفارش",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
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

            // SEARCH BAR
            RestoSearchField(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                placeholder = stringResource(R.string.search_orders_placeholder)
            )

            Spacer(modifier = Modifier.height(RestoSpacing.xs))

            // FILTER TABS (P3-05: حاشیهٔ کافی و اسکرول به چیپ انتخاب‌شده)
            val chipListState = rememberLazyListState()
            val selectedChipIndex = listOf(
                selectedPaymentStatus == null && selectedFulfillmentStatus == null,
                selectedFulfillmentStatus == FulfillmentStatus.PENDING,
                selectedFulfillmentStatus == FulfillmentStatus.PROCESSING,
                selectedFulfillmentStatus == FulfillmentStatus.COMPLETED,
                selectedPaymentStatus == PaymentStatus.PAID,
                selectedPaymentStatus == PaymentStatus.PENDING,
                selectedFulfillmentStatus == FulfillmentStatus.CANCELLED
            ).indexOfFirst { it }
            LaunchedEffect(selectedChipIndex) {
                if (selectedChipIndex >= 0) chipListState.animateScrollToItem(selectedChipIndex)
            }
            LazyRow(
                state = chipListState,
                horizontalArrangement = Arrangement.spacedBy(RestoSpacing.xs),
                contentPadding = PaddingValues(horizontal = 16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    RestoChip(
                        text = stringResource(R.string.all_orders_chip),
                        selected = selectedPaymentStatus == null && selectedFulfillmentStatus == null,
                        onClick = { onStatusFilterChange(null, null) }
                    )
                }

                item {
                    RestoChip(
                        text = stringResource(R.string.pending_fulfillment_chip),
                        selected = selectedFulfillmentStatus == FulfillmentStatus.PENDING,
                        onClick = { onFulfillmentStatusFilterChange(FulfillmentStatus.PENDING) }
                    )
                }

                item {
                    RestoChip(
                        text = stringResource(R.string.processing_chip),
                        selected = selectedFulfillmentStatus == FulfillmentStatus.PROCESSING,
                        onClick = { onFulfillmentStatusFilterChange(FulfillmentStatus.PROCESSING) }
                    )
                }

                item {
                    RestoChip(
                        text = stringResource(R.string.completed_chip),
                        selected = selectedFulfillmentStatus == FulfillmentStatus.COMPLETED,
                        onClick = { onFulfillmentStatusFilterChange(FulfillmentStatus.COMPLETED) }
                    )
                }

                item {
                    RestoChip(
                        text = stringResource(R.string.paid_chip),
                        selected = selectedPaymentStatus == PaymentStatus.PAID,
                        onClick = { onPaymentStatusFilterChange(PaymentStatus.PAID) }
                    )
                }

                item {
                    RestoChip(
                        text = stringResource(R.string.pending_payment_chip),
                        selected = selectedPaymentStatus == PaymentStatus.PENDING,
                        onClick = { onPaymentStatusFilterChange(PaymentStatus.PENDING) }
                    )
                }

                item {
                    RestoChip(
                        text = stringResource(R.string.fulfillment_cancelled),
                        selected = selectedFulfillmentStatus == FulfillmentStatus.CANCELLED,
                        onClick = { onFulfillmentStatusFilterChange(FulfillmentStatus.CANCELLED) }
                    )
                }

                item {
                    val dateChipText = if (selectedDateMillis != null) {
                        "تاریخ: ${PersianFormatter.formatShamsiDate(selectedDateMillis)}"
                    } else {
                        "فیلتر تاریخ"
                    }
                    RestoChip(
                        text = dateChipText,
                        selected = selectedDateMillis != null,
                        onClick = {
                            if (selectedDateMillis != null) {
                                onClearDateFilter()
                            } else {
                                onOpenDatePicker()
                            }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(RestoSpacing.sm))

            // ORDERS LIST
            if (isLoading && orders.isEmpty()) {
                RestoLoadingState(
                    modifier = Modifier.weight(1f),
                    message = stringResource(R.string.loading_orders)
                )
            } else if (orders.isEmpty()) {
                // اگر فیلتر یا جستجو فعال است، وضعیت واقعی را نشان بده نه «هیچ سفارشی ثبت نشده» (P3-06)
                val isFiltered = searchQuery.isNotBlank() ||
                        selectedPaymentStatus != null ||
                        selectedFulfillmentStatus != null ||
                        selectedDateMillis != null
                if (isFiltered) {
                    RestoEmptyState(
                        title = stringResource(R.string.no_filtered_orders_title),
                        description = stringResource(R.string.no_filtered_orders_desc),
                        modifier = Modifier.weight(1f),
                        actionText = stringResource(R.string.clear_filters),
                        onActionClick = {
                            onSearchQueryChange("")
                            onStatusFilterChange(null, null)
                            onClearDateFilter()
                        }
                    )
                } else {
                    RestoEmptyState(
                        title = stringResource(R.string.no_orders_title),
                        description = stringResource(R.string.no_orders_desc),
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(RestoSpacing.sm),
                    contentPadding = PaddingValues(bottom = 88.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(orders, key = { it.id }) { order ->
                        RestoOrderCard(
                            order = order,
                            currencySymbol = currencyUnit,
                            onClick = { onSelectOrderForDetail(order) }
                        )
                    }
                }
            }
        }
    }

    // ORDER DETAIL BOTTOM SHEET
    selectedOrderForDetail?.let { order ->
        val orderCheques = cheques.filter { it.refType == "SALE_ORDER" && it.refId == order.id }
        val orderDebts = creditDebts.filter { it.refType == "SALE_ORDER" && it.refId == order.id }
        OrderDetailSheet(
            order = order,
            orderCheques = orderCheques,
            orderDebts = orderDebts,
            currencyUnit = currencyUnit,
            isSaving = isSaving,
            onUpdateStatus = onUpdateOrderStatus,
            onConfirmPaymentClick = { orderToConfirmPayment = it },
            onDismiss = { onSelectOrderForDetail(null) }
        )
    }

    // CONFIRM PAYMENT DIALOG
    orderToConfirmPayment?.let { order ->
        ConfirmPaymentDialog(
            order = order,
            accounts = accounts,
            currencyUnit = currencyUnit,
            confirmLoading = isSaving,
            onSubmit = { method, refNum, notes ->
                onConfirmPaymentClick(order.id, method, refNum, notes)
                orderToConfirmPayment = null
            },
            onSubmitSettlement = if (onConfirmSettlement != null) { plan, notes ->
                onConfirmSettlement(order.id, plan, notes)
                orderToConfirmPayment = null
            } else null,
            onDismiss = { orderToConfirmPayment = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderDetailSheet(
    order: SalesOrder,
    orderCheques: List<Cheque> = emptyList(),
    orderDebts: List<CreditDebt> = emptyList(),
    currencyUnit: String,
    isSaving: Boolean = false,
    onUpdateStatus: (orderId: String, paymentStatus: PaymentStatus?, fulfillmentStatus: FulfillmentStatus?) -> Unit = { _, _, _ -> },
    onConfirmPaymentClick: (SalesOrder) -> Unit = {},
    onDismiss: () -> Unit
) {
    val dateStr = PersianFormatter.formatShamsiDateTime(order.createdAt)

    RestoBottomSheet(
        onDismissRequest = onDismiss,
        title = "${stringResource(R.string.order_details_title)} ${order.orderNumber}",
        subtitle = dateStr
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = RestoSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(RestoSpacing.md)
        ) {
            // Customer & Sales Channel Info Box
            RestoCard(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(RestoSpacing.sm))
                        Column {
                            Text(
                                text = "نام مشتری:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = order.customerName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    val channel = com.braveboy.resto.data.model.SalesChannel.fromCode(order.source)
                    RestoBadge(
                        text = channel.titleFa,
                        variant = RestoBadgeVariant.Neutral
                    )
                }
            }

            // Products list
            Text(
                text = stringResource(R.string.order_items),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            order.items.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.productName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        val unitText = item.unit.ifBlank { "عدد" }
                        val qtyText = "${PersianFormatter.formatQuantity(item.quantity)} $unitText × ${
                            PersianFormatter.formatTomans(item.unitPrice)
                        } $currencyUnit"

                        Text(
                            text = qtyText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    val itemTotalText =
                        "${PersianFormatter.formatTomans(item.totalPrice)} $currencyUnit"

                    Text(
                        text = itemTotalText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Financial Summary
            Column(verticalArrangement = Arrangement.spacedBy(RestoSpacing.xxs)) {
                FinancialRow(
                    label = stringResource(R.string.subtotal_label),
                    value = "${PersianFormatter.formatTomans(order.subtotal)} $currencyUnit"
                )
                if (order.discountAmount > 0) {
                    FinancialRow(
                        label = stringResource(R.string.discount_label),
                        value = "-${PersianFormatter.formatTomans(order.discountAmount)} $currencyUnit",
                        valueColor = MaterialTheme.colorScheme.error
                    )
                }
                if (order.taxAmount > 0) {
                    FinancialRow(
                        label = stringResource(R.string.tax_label),
                        value = "${PersianFormatter.formatTomans(order.taxAmount)} $currencyUnit"
                    )
                }
                Spacer(modifier = Modifier.height(RestoSpacing.xs))
                FinancialRow(
                    label = stringResource(R.string.total_amount_payable),
                    value = "${PersianFormatter.formatTomans(order.totalAmount)} $currencyUnit",
                    isBold = true,
                    valueColor = MaterialTheme.colorScheme.primary
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Payment Status & Confirmation Section
            Text(
                text = "وضعیت پرداخت و تسویه",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            RestoCard(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(RestoSpacing.xs)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val payBadgeVariant = when (order.paymentStatus) {
                            PaymentStatus.PAID -> RestoBadgeVariant.Success
                            PaymentStatus.PENDING -> RestoBadgeVariant.Warning
                            PaymentStatus.PARTIAL -> RestoBadgeVariant.Info
                            PaymentStatus.REFUNDED -> RestoBadgeVariant.Error
                        }
                        val payBadgeText = when (order.paymentStatus) {
                            PaymentStatus.PAID -> stringResource(R.string.payment_paid)
                            PaymentStatus.PENDING -> stringResource(R.string.payment_pending)
                            PaymentStatus.PARTIAL -> stringResource(R.string.payment_partial)
                            PaymentStatus.REFUNDED -> stringResource(R.string.payment_refunded)
                        }
                        RestoBadge(text = payBadgeText, variant = payBadgeVariant)
                        Text(
                            text = "روش: ${order.paymentMethod.displayNameFa}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (order.paidAmount > 0.0) {
                        val remaining = (order.totalAmount - order.paidAmount).coerceAtLeast(0.0)
                        Text(
                            text = "پرداخت‌شده: ${PersianFormatter.formatTomans(order.paidAmount)} $currencyUnit" +
                                if (remaining > 0.0) " · باقیمانده: ${PersianFormatter.formatTomans(remaining)} $currencyUnit" else "",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (order.expectedDeliveryDate != null || order.deliveredAt != null || order.paymentDueDate != null) {
                        val dateInfo = listOfNotNull(
                            order.expectedDeliveryDate?.let { "موعد تحویل: ${PersianFormatter.formatShamsiDate(it)}" },
                            order.deliveredAt?.let { "تحویل‌شده: ${PersianFormatter.formatShamsiDate(it)}" },
                            order.paymentDueDate?.let { "سررسید پرداخت: ${PersianFormatter.formatShamsiDate(it)}" }
                        ).joinToString(" · ")
                        Text(
                            text = dateInfo,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    orderCheques.forEach { c ->
                        Text(
                            text = "چک ${PersianFormatter.toPersianDigits(c.chequeNumber)}: ${PersianFormatter.formatTomans(c.amount.toDouble())} $currencyUnit (${c.status.titleFa} · سررسید ${PersianFormatter.formatShamsiDate(c.dueDate)})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    orderDebts.forEach { d ->
                        Text(
                            text = "${d.installmentLabel}: مانده ${PersianFormatter.formatTomans(d.remainingAmount.toDouble())} $currencyUnit (سررسید ${PersianFormatter.formatShamsiDate(d.dueDate)})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (order.notes.isNotBlank()) {
                        Text(
                            text = order.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (order.paymentStatus != PaymentStatus.PAID && order.fulfillmentStatus != FulfillmentStatus.CANCELLED) {
                RestoButton(
                    text = "تأیید پرداخت (ثبت شماره رسید / پیگیری)",
                    onClick = { onConfirmPaymentClick(order) },
                    isLoading = isSaving,
                    variant = RestoButtonVariant.Primary,
                    fullWidth = true
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Order Workflow Actions
            Text(
                text = stringResource(R.string.fulfillment_workflow),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Column(verticalArrangement = Arrangement.spacedBy(RestoSpacing.xs)) {
                when (order.fulfillmentStatus) {
                    FulfillmentStatus.PENDING -> {
                        RestoButton(
                            text = stringResource(R.string.start_processing),
                            onClick = {
                                onUpdateStatus(order.id, null, FulfillmentStatus.PROCESSING)
                            },
                            isLoading = isSaving,
                            variant = RestoButtonVariant.Outlined,
                            fullWidth = true
                        )
                    }
                    FulfillmentStatus.PROCESSING -> {
                        RestoButton(
                            text = stringResource(R.string.complete_and_ship),
                            onClick = {
                                onUpdateStatus(order.id, null, FulfillmentStatus.COMPLETED)
                            },
                            isLoading = isSaving,
                            variant = RestoButtonVariant.Outlined,
                            fullWidth = true
                        )
                    }
                    FulfillmentStatus.COMPLETED -> {
                        RestoCard(
                            containerColor = RestoTheme.colors.successContainer
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = RestoTheme.colors.success,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(RestoSpacing.xs))
                                Text(
                                    text = stringResource(R.string.order_completed_notice),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = RestoTheme.colors.onSuccessContainer
                                )
                            }
                        }
                    }
                    FulfillmentStatus.CANCELLED -> {
                        RestoBadge(
                            text = stringResource(R.string.fulfillment_cancelled),
                            variant = RestoBadgeVariant.Error
                        )
                    }
                }
            }

            // Close button
            Spacer(modifier = Modifier.height(RestoSpacing.sm))
            RestoButton(
                text = stringResource(R.string.close_details),
                onClick = onDismiss,
                variant = RestoButtonVariant.Secondary,
                fullWidth = true
            )
        }
    }
}

@Composable
fun ConfirmPaymentDialog(
    order: SalesOrder,
    accounts: List<FinancialAccountWithBalance> = emptyList(),
    currencyUnit: String,
    onSubmit: (paymentMethod: PaymentMethod, refNumber: String, notes: String) -> Unit,
    onSubmitSettlement: ((plan: PaymentSplitPlan, notes: String) -> Unit)? = null,
    onDismiss: () -> Unit,
    confirmLoading: Boolean = false
) {
    val remainingLong = MoneyAdapter.toLong((order.totalAmount - order.paidAmount).coerceAtLeast(0.0))
        .let { if (it <= 0L) MoneyAdapter.toLong(order.totalAmount) else it }

    if (accounts.isNotEmpty() && onSubmitSettlement != null) {
        var mode by remember { mutableStateOf(SettlementMode.IMMEDIATE) }
        var plan by remember { mutableStateOf(PaymentSplitPlan()) }
        var notesText by remember { mutableStateOf("") }
        val splitErr = TreasuryMath.validatePaymentSplit(
            totalAmount = remainingLong,
            plan = plan,
            isPayableCheque = false,
            requireExactMatch = false
        )

        RestoDialog(
            title = "ثبت دریافت / تسویه ${order.orderNumber}",
            confirmText = "ثبت دریافت",
            confirmLoading = confirmLoading,
            confirmEnabled = splitErr == null && !confirmLoading,
            errorMessage = splitErr,
            onConfirm = { onSubmitSettlement(plan, notesText.trim()) },
            onDismissRequest = onDismiss
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(RestoSpacing.sm)) {
                Text(
                    text = "مبلغ مانده قابل دریافت: ${PersianFormatter.formatTomans(remainingLong.toDouble())} $currencyUnit",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
                PaymentSplitEditor(
                    totalAmount = remainingLong,
                    accounts = accounts,
                    isPayable = false,
                    currencyUnit = currencyUnit,
                    mode = mode,
                    onModeChange = { mode = it },
                    plan = plan,
                    onPlanChange = { plan = it },
                    allowPartialAllocation = true
                )
                RestoTextField(
                    value = notesText,
                    onValueChange = { notesText = it },
                    label = "توضیحات تکمیلی (اختیاری)"
                )
            }
        }
        return
    }

    val methods = remember {
        listOf(
            PaymentMethod.CARD to "کارتخوان / کارت به کارت",
            PaymentMethod.MOBILE_PAYMENT to "حواله / موبایل / QR",
            PaymentMethod.CASH to "نقدی"
        )
    }
    var selectedMethod by remember {
        mutableStateOf(
            if (methods.any { it.first == order.paymentMethod }) order.paymentMethod else PaymentMethod.CARD
        )
    }
    var refNumberText by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("") }
    var showRefError by remember { mutableStateOf(false) }

    RestoDialog(
        title = "تأیید پرداخت سفارش ${order.orderNumber}",
        confirmText = "تأیید نهایی پرداخت",
        confirmLoading = confirmLoading,
        onConfirm = {
            if (refNumberText.trim().isBlank()) {
                showRefError = true
            } else {
                onSubmit(selectedMethod, refNumberText.trim(), notesText.trim())
            }
        },
        onDismissRequest = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(RestoSpacing.sm)) {
            Text(
                text = "مبلغ قابل پرداخت: ${PersianFormatter.formatTomans(order.totalAmount)} $currencyUnit",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )

            HorizontalDivider()

            Text(
                text = "روش پرداخت:",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(methods.size) { idx ->
                    val (method, label) = methods[idx]
                    FilterChip(
                        selected = selectedMethod == method,
                        onClick = { selectedMethod = method },
                        label = { Text(label, style = MaterialTheme.typography.bodySmall) }
                    )
                }
            }

            RestoTextField(
                value = refNumberText,
                onValueChange = {
                    refNumberText = it
                    if (showRefError && it.trim().isNotBlank()) {
                        showRefError = false
                    }
                },
                label = "شماره رسید / پیگیری (کارت به کارت / حواله) *",
                placeholder = "مثلاً: ۱۲۳۴۵۶۷۸۹۰",
                errorText = if (showRefError) "وارد کردن شماره رسید، کارت به کارت یا حواله الزامی است" else null
            )

            RestoTextField(
                value = notesText,
                onValueChange = { notesText = it },
                label = "توضیحات تکمیلی (اختیاری)",
                placeholder = "مثلاً: واریز به حساب ملی"
            )
        }
    }
}

@Composable
private fun FinancialRow(
    label: String,
    value: String,
    isBold: Boolean = false,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (isBold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (isBold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (isBold) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = valueColor
        )
    }
}

@Preview(name = "Financial Row Preview", showBackground = true)
@Composable
private fun FinancialRowPreview() {
    RestoTheme {
        Surface {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(RestoSpacing.md),
                verticalArrangement = Arrangement.spacedBy(RestoSpacing.xs)
            ) {
                FinancialRow(
                    label = "جمع کل",
                    value = "۲۵۰,۰۰۰ تومان"
                )
                FinancialRow(
                    label = "تخفیف",
                    value = "-۲۵,۰۰۰ تومان",
                    valueColor = MaterialTheme.colorScheme.error
                )
                FinancialRow(
                    label = "مالیات",
                    value = "۲۲,۵۰۰ تومان"
                )
                FinancialRow(
                    label = "مبلغ قابل پرداخت",
                    value = "۲۴۷,۵۰۰ تومان",
                    isBold = true,
                    valueColor = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Preview(name = "Sales Orders Screen Preview", showBackground = true)
@Composable
fun SalesOrdersScreenPreview() {
    RestoTheme {
        SalesOrdersScreenContent(
            searchQuery = "",
            selectedPaymentStatus = null,
            selectedFulfillmentStatus = null,
            orders = MockDataArchive.salesOrders,
            selectedOrderForDetail = null,
            snackbarMessage = null,
            isLoading = false,
            isSaving = false,
            onSearchQueryChange = {},
            onStatusFilterChange = { _, _ -> },
            onPaymentStatusFilterChange = {},
            onFulfillmentStatusFilterChange = {},
            onSelectOrderForDetail = {},
            onUpdateOrderStatus = { _, _, _ -> },
            onClearSnackbarMessage = {}
        )
    }
}

@Preview(name = "Order Detail Sheet Preview", showBackground = true)
@Composable
private fun OrderDetailSheetPreview() {
    RestoTheme {
        OrderDetailSheet(
            order = SalesOrder(
                id = "ord_1001",
                orderNumber = "ORD-2026-1001",
                orgId = "org_1",
                storeId = "store_1",
                warehouseId = "wh_1",
                customerId = "cust_1",
                customerName = "رضا احمدی",
                source = "POS",
                items = listOf(
                    OrderItem(
                        productId = "p1",
                        productName = "پیتزا مخصوص",
                        sku = "SKU-1",
                        unitPrice = 250000.0,
                        quantity = 2,
                        discountPercent = 0.0,
                        taxAmount = 0.0,
                        totalPrice = 500000.0
                    ),
                    OrderItem(
                        productId = "p2",
                        productName = "نوشابه قوطی",
                        sku = "SKU-2",
                        unitPrice = 30000.0,
                        quantity = 2,
                        discountPercent = 0.0,
                        taxAmount = 0.0,
                        totalPrice = 60000.0
                    )
                ),
                subtotal = 560000.0,
                discountAmount = 20000.0,
                taxAmount = 50000.0,
                totalAmount = 590000.0,
                paymentMethod = PaymentMethod.CARD,
                paymentStatus = PaymentStatus.PENDING,
                fulfillmentStatus = FulfillmentStatus.PROCESSING,
                notes = "تحویل حضوری",
                createdAt = System.currentTimeMillis()
            ),
            currencyUnit = "تومان",
            onDismiss = {}
        )
    }
}
