package com.braveboy.resto.ui.treasury

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Domain
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.braveboy.resto.data.model.Cheque
import com.braveboy.resto.data.model.CreditDebt
import com.braveboy.resto.domain.treasury.ChequeDirection
import com.braveboy.resto.domain.treasury.ChequeStatus
import com.braveboy.resto.domain.treasury.DebtStatus
import com.braveboy.resto.domain.treasury.PartyAccountStatus
import com.braveboy.resto.domain.treasury.PartyFinancialSummary
import com.braveboy.resto.domain.treasury.PartyInvoiceItem
import com.braveboy.resto.domain.treasury.PartyStatement
import com.braveboy.resto.domain.treasury.PartyStatementCalculator
import com.braveboy.resto.domain.treasury.PartyStatementEntry
import com.braveboy.resto.domain.treasury.PartyStatementTimeRange
import com.braveboy.resto.domain.treasury.PartyType
import com.braveboy.resto.domain.treasury.StatementEntryType
import com.braveboy.resto.domain.treasury.TreasuryMath
import com.braveboy.resto.ui.components.PersianDatePickerDialog
import com.braveboy.resto.ui.components.ReceiptImageViewerDialog
import com.braveboy.resto.ui.components.RestoBadge
import com.braveboy.resto.ui.components.RestoBadgeVariant
import com.braveboy.resto.ui.components.RestoButton
import com.braveboy.resto.ui.components.RestoButtonVariant
import com.braveboy.resto.ui.components.RestoCard
import com.braveboy.resto.ui.components.RestoEmptyState
import com.braveboy.resto.ui.components.RestoSearchField
import com.braveboy.resto.ui.components.RestoTopBar
import com.braveboy.resto.ui.theme.RestoSpacing
import com.braveboy.resto.ui.theme.RestoTheme
import com.braveboy.resto.util.PersianFormatter
import kotlin.math.abs

fun partyStatusBadgeVariant(status: PartyAccountStatus): RestoBadgeVariant = when (status) {
    PartyAccountStatus.BOUNCED_CHEQUE, PartyAccountStatus.OVERDUE -> RestoBadgeVariant.Error
    PartyAccountStatus.IN_FLOW_CHEQUE, PartyAccountStatus.OPEN_BALANCE -> RestoBadgeVariant.Warning
    PartyAccountStatus.SETTLED -> RestoBadgeVariant.Success
    PartyAccountStatus.PREPAID -> RestoBadgeVariant.Info
    PartyAccountStatus.NO_ACTIVITY -> RestoBadgeVariant.Neutral
}

fun chequeStatusBadgeVariant(status: ChequeStatus): RestoBadgeVariant = when (status) {
    ChequeStatus.CLEARED, ChequeStatus.ENDORSED, ChequeStatus.CONVERTED -> RestoBadgeVariant.Success
    ChequeStatus.PENDING, ChequeStatus.DEPOSITED -> RestoBadgeVariant.Info
    ChequeStatus.BOUNCED -> RestoBadgeVariant.Error
    ChequeStatus.CANCELLED -> RestoBadgeVariant.Neutral
}

@Composable
fun PartyStatementScreen(
    modifier: Modifier = Modifier,
    viewModel: PartyStatementViewModel,
    currencyUnit: String = "تومان",
    onNavigateToCheques: () -> Unit = {},
    onNavigateToCredits: () -> Unit = {},
    onBackClick: () -> Unit = {}
) {
    val selectedPartyType by viewModel.selectedPartyType.collectAsState()
    val selectedParty by viewModel.selectedParty.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val directoryFilter by viewModel.directoryFilter.collectAsState()
    val allDirectoryItems by viewModel.directoryItems.collectAsState()
    val filteredDirectoryItems by viewModel.filteredDirectoryItems.collectAsState()
    val selectedTimeRange by viewModel.selectedTimeRange.collectAsState()
    val customDateRange by viewModel.customDateRange.collectAsState()
    val statement by viewModel.statement.collectAsState()
    val accountNames by viewModel.accountNames.collectAsState()

    PartyStatementScreenContent(
        modifier = modifier,
        selectedPartyType = selectedPartyType,
        hasSelectedParty = selectedParty != null,
        searchQuery = searchQuery,
        directoryFilter = directoryFilter,
        allDirectoryItems = allDirectoryItems,
        filteredDirectoryItems = filteredDirectoryItems,
        selectedTimeRange = selectedTimeRange,
        customDateRange = customDateRange,
        statement = statement,
        accountNames = accountNames,
        currencyUnit = currencyUnit,
        onSelectPartyType = viewModel::selectPartyType,
        onSelectParty = { item -> viewModel.openParty(item.partyType, item.id) },
        onClearSelectedParty = viewModel::clearSelectedParty,
        onSearchQueryChange = viewModel::setSearchQuery,
        onSelectDirectoryFilter = viewModel::setDirectoryFilter,
        onSelectTimeRange = viewModel::selectTimeRange,
        onSetCustomDateRange = viewModel::setCustomDateRange,
        onNavigateToCheques = onNavigateToCheques,
        onNavigateToCredits = onNavigateToCredits,
        onBackClick = onBackClick
    )
}

@Composable
fun PartyStatementScreenContent(
    modifier: Modifier = Modifier,
    selectedPartyType: PartyType,
    hasSelectedParty: Boolean,
    searchQuery: String,
    directoryFilter: PartyDirectoryFilter,
    allDirectoryItems: List<PartyDirectoryItem>,
    filteredDirectoryItems: List<PartyDirectoryItem>,
    selectedTimeRange: PartyStatementTimeRange,
    customDateRange: Pair<Long, Long>?,
    statement: PartyStatement,
    accountNames: Map<String, String>,
    currencyUnit: String = "تومان",
    onSelectPartyType: (PartyType) -> Unit = {},
    onSelectParty: (PartyDirectoryItem) -> Unit = {},
    onClearSelectedParty: () -> Unit = {},
    onSearchQueryChange: (String) -> Unit = {},
    onSelectDirectoryFilter: (PartyDirectoryFilter) -> Unit = {},
    onSelectTimeRange: (PartyStatementTimeRange) -> Unit = {},
    onSetCustomDateRange: (Long, Long) -> Unit = { _, _ -> },
    onNavigateToCheques: () -> Unit = {},
    onNavigateToCredits: () -> Unit = {},
    onBackClick: () -> Unit = {}
) {
    val context = LocalContext.current
    var previewImagePath by remember { mutableStateOf<String?>(null) }
    var isPickingCustomRange by remember { mutableStateOf(false) }
    var isPickingStartDate by remember { mutableStateOf(true) }
    var pendingStartMillis by remember { mutableStateOf<Long?>(null) }

    if (previewImagePath != null) {
        ReceiptImageViewerDialog(
            imagePath = previewImagePath!!,
            onDismiss = { previewImagePath = null }
        )
    }

    if (isPickingCustomRange) {
        val now = System.currentTimeMillis()
        val initialMillis = if (isPickingStartDate) {
            customDateRange?.first ?: (now - 30L * TreasuryMath.DAY_MILLIS)
        } else {
            customDateRange?.second ?: now
        }
        PersianDatePickerDialog(
            initialMillis = initialMillis,
            onDismiss = { isPickingCustomRange = false },
            onConfirm = { picked ->
                if (isPickingStartDate) {
                    pendingStartMillis = picked
                    isPickingStartDate = false
                } else {
                    val start = pendingStartMillis ?: (customDateRange?.first ?: picked)
                    onSetCustomDateRange(minOf(start, picked), maxOf(start, picked))
                    isPickingCustomRange = false
                    pendingStartMillis = null
                }
            }
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            RestoTopBar(
                title = if (hasSelectedParty) {
                    "صورت‌حساب ${statement.partyName}"
                } else {
                    "وضعیت حساب مشتریان و تأمین‌کنندگان"
                },
                onNavigationClick = {
                    if (hasSelectedParty) onClearSelectedParty() else onBackClick()
                },
                actions = {
                    if (hasSelectedParty) {
                        IconButton(onClick = {
                            val text = PartyStatementCalculator.formatShareStatementText(
                                statement = statement,
                                currencyUnit = currencyUnit
                            )
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                putExtra(Intent.EXTRA_TEXT, text)
                                type = "text/plain"
                            }
                            context.startActivity(
                                Intent.createChooser(sendIntent, "ارسال خلاصه صورت‌حساب")
                            )
                        }) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "اشتراک‌گذاری صورت‌حساب"
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (!hasSelectedParty) {
            PartyDirectoryOverview(
                modifier = Modifier
                    .padding(top = innerPadding.calculateTopPadding())
                    .fillMaxSize(),
                selectedPartyType = selectedPartyType,
                searchQuery = searchQuery,
                directoryFilter = directoryFilter,
                allItems = allDirectoryItems,
                filteredItems = filteredDirectoryItems,
                currencyUnit = currencyUnit,
                onSelectPartyType = onSelectPartyType,
                onSearchQueryChange = onSearchQueryChange,
                onSelectDirectoryFilter = onSelectDirectoryFilter,
                onSelectParty = onSelectParty
            )
        } else {
            PartyDetailedStatementView(
                modifier = Modifier
                    .padding(top = innerPadding.calculateTopPadding())
                    .fillMaxSize(),
                statement = statement,
                selectedTimeRange = selectedTimeRange,
                customDateRange = customDateRange,
                accountNames = accountNames,
                currencyUnit = currencyUnit,
                onSelectTimeRange = { range ->
                    if (range == PartyStatementTimeRange.CUSTOM) {
                        isPickingStartDate = true
                        pendingStartMillis = null
                        isPickingCustomRange = true
                    } else {
                        onSelectTimeRange(range)
                    }
                },
                onEditCustomStart = {
                    isPickingStartDate = true
                    pendingStartMillis = null
                    isPickingCustomRange = true
                },
                onEditCustomEnd = {
                    isPickingStartDate = false
                    pendingStartMillis = customDateRange?.first
                    isPickingCustomRange = true
                },
                onSwitchPartyClick = onClearSelectedParty,
                onNavigateToCheques = onNavigateToCheques,
                onNavigateToCredits = onNavigateToCredits,
                onPreviewImage = { previewImagePath = it }
            )
        }
    }
}

@Composable
private fun PartyDirectoryOverview(
    modifier: Modifier,
    selectedPartyType: PartyType,
    searchQuery: String,
    directoryFilter: PartyDirectoryFilter,
    allItems: List<PartyDirectoryItem>,
    filteredItems: List<PartyDirectoryItem>,
    currencyUnit: String,
    onSelectPartyType: (PartyType) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectDirectoryFilter: (PartyDirectoryFilter) -> Unit,
    onSelectParty: (PartyDirectoryItem) -> Unit
) {
    val totalInvoiced = remember(allItems) { allItems.sumOf { it.summary.totalInvoiced } }
    val totalSettled = remember(allItems) { allItems.sumOf { it.summary.actualSettled } }
    val totalPendingChequesAmt = remember(allItems) { allItems.sumOf { it.summary.chequesPending } }
    val totalPendingChequesCnt = remember(allItems) { allItems.sumOf { it.summary.chequesPendingCount } }
    val totalOpenCredit = remember(allItems) { allItems.sumOf { it.summary.openCredit } }
    val alertsCount = remember(allItems) {
        allItems.count {
            it.summary.statusType == PartyAccountStatus.BOUNCED_CHEQUE ||
                it.summary.statusType == PartyAccountStatus.OVERDUE
        }
    }
    val settlePct = if (totalInvoiced > 0L) {
        ((totalSettled.coerceIn(0L, totalInvoiced).toDouble() / totalInvoiced.toDouble()) * 100.0)
            .toInt().coerceIn(0, 100)
    } else 0

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(RestoSpacing.md, RestoSpacing.sm, RestoSpacing.md, 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(PartyType.CUSTOMER to "مشتریان", PartyType.SUPPLIER to "تأمین‌کنندگان").forEach { (type, label) ->
                    FilterChip(
                        selected = selectedPartyType == type,
                        onClick = { onSelectPartyType(type) },
                        label = {
                            Text(
                                text = label,
                                fontWeight = if (selectedPartyType == type) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (type == PartyType.CUSTOMER) Icons.Rounded.Person else Icons.Rounded.Domain,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            val isCustomer = selectedPartyType == PartyType.CUSTOMER
            RestoCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (isCustomer) "جمع فروش و تسویه مشتریان" else "جمع خرید و پرداخت تأمین‌کنندگان",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                            Text(
                                text = "${PersianFormatter.formatTomans(totalInvoiced.toDouble())} $currencyUnit",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        RestoBadge(
                            text = "${PersianFormatter.toPersianDigits(allItems.size)} ${if (isCustomer) "مشتری" else "تأمین‌کننده"}",
                            variant = RestoBadgeVariant.Info
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DirectoryMiniMetric(
                            title = if (isCustomer) "تسویه‌شده (${PersianFormatter.toPersianDigits(settlePct)}٪)" else "پرداخت‌شده (${PersianFormatter.toPersianDigits(settlePct)}٪)",
                            value = "${PersianFormatter.formatTomans(totalSettled.toDouble())} $currencyUnit",
                            modifier = Modifier.weight(1f)
                        )
                        DirectoryMiniMetric(
                            title = "چک در جریان (${PersianFormatter.toPersianDigits(totalPendingChequesCnt)} فقره)",
                            value = "${PersianFormatter.formatTomans(totalPendingChequesAmt.toDouble())} $currencyUnit",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isCustomer) {
                                "نسیه باز مشتریان: ${PersianFormatter.formatTomans(totalOpenCredit.toDouble())} $currencyUnit"
                            } else {
                                "بدهی نسیه به تأمین‌کنندگان: ${PersianFormatter.formatTomans(totalOpenCredit.toDouble())} $currencyUnit"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        if (alertsCount > 0) {
                            RestoBadge(
                                text = "${PersianFormatter.toPersianDigits(alertsCount)} هشدار/معوق",
                                variant = RestoBadgeVariant.Error
                            )
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RestoSearchField(
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange,
                    placeholder = if (selectedPartyType == PartyType.CUSTOMER) {
                        "جستجوی مشتری با نام یا شماره تماس..."
                    } else {
                        "جستجوی تأمین‌کننده با نام یا شماره تماس..."
                    }
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PartyDirectoryFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = directoryFilter == filter,
                            onClick = { onSelectDirectoryFilter(filter) },
                            label = { Text(filter.labelFa, fontSize = 12.sp) }
                        )
                    }
                }
            }
        }

        if (filteredItems.isEmpty()) {
            item {
                RestoEmptyState(
                    title = "موردی یافت نشد",
                    description = "با فیلتر فعلی هیچ ${if (selectedPartyType == PartyType.CUSTOMER) "مشتری" else "تأمین‌کننده‌ای"} پیدا نشد."
                )
            }
        } else {
            items(filteredItems, key = { "${it.partyType.code}_${it.id}" }) { item ->
                PartyDirectoryItemCard(
                    item = item,
                    currencyUnit = currencyUnit,
                    onClick = { onSelectParty(item) }
                )
            }
        }
    }
}

@Composable
private fun DirectoryMiniMetric(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.1f))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.16f),
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PartyDirectoryItemCard(
    item: PartyDirectoryItem,
    currencyUnit: String,
    onClick: () -> Unit
) {
    val s = item.summary
    val isCustomer = item.partyType == PartyType.CUSTOMER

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
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isCustomer) Icons.Rounded.Person else Icons.Rounded.Domain,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (item.phone.isNotBlank()) {
                            Text(
                                text = PersianFormatter.toPersianDigits(item.phone),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                RestoBadge(
                    text = s.statusType.titleFa,
                    variant = partyStatusBadgeVariant(s.statusType)
                )
            }

            if (s.totalInvoiced > 0L) {
                LinearProgressIndicator(
                    progress = { s.settlementPercent / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = when {
                        s.chequesBounced > 0L -> MaterialTheme.colorScheme.error
                        s.settlementPercent >= 100 -> RestoTheme.colors.success
                        else -> MaterialTheme.colorScheme.primary
                    },
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isCustomer) "کل فاکتورها (${PersianFormatter.toPersianDigits(s.invoicesCount)})" else "کل خریدها (${PersianFormatter.toPersianDigits(s.invoicesCount)})",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${PersianFormatter.formatTomans(s.totalInvoiced.toDouble())} $currencyUnit",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "تسویه‌شده (${PersianFormatter.toPersianDigits(s.settlementPercent)}٪)",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${PersianFormatter.formatTomans(s.actualSettled.toDouble())} $currencyUnit",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = RestoTheme.colors.success
                    )
                }
                Column(
                    modifier = Modifier.weight(0.9f),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = if (isCustomer) "چک‌ها" else "چک‌ها",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (s.chequesTotalCount > 0) {
                            "${PersianFormatter.toPersianDigits(s.chequesTotalCount)} فقره (${PersianFormatter.toPersianDigits(s.chequesPendingCount)} باز)"
                        } else {
                            "بدون چک"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (s.chequesPendingCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val balanceLabel = when {
                    s.netOutstanding > 0L && isCustomer -> "مانده طلب: ${PersianFormatter.formatTomans(s.netOutstanding.toDouble())} $currencyUnit"
                    s.netOutstanding > 0L && !isCustomer -> "مانده بدهی: ${PersianFormatter.formatTomans(s.netOutstanding.toDouble())} $currencyUnit"
                    s.netOutstanding < 0L -> "بستانکار: ${PersianFormatter.formatTomans(abs(s.netOutstanding).toDouble())} $currencyUnit"
                    else -> "حساب تراز (۰ $currencyUnit)"
                }
                Text(
                    text = balanceLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        s.chequesBounced > 0L || s.overdueCredit > 0L -> MaterialTheme.colorScheme.error
                        s.netOutstanding > 0L -> MaterialTheme.colorScheme.primary
                        else -> RestoTheme.colors.success
                    }
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "صورت‌حساب بازه‌ای",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun PartyDetailedStatementView(
    modifier: Modifier,
    statement: PartyStatement,
    selectedTimeRange: PartyStatementTimeRange,
    customDateRange: Pair<Long, Long>?,
    accountNames: Map<String, String>,
    currencyUnit: String,
    onSelectTimeRange: (PartyStatementTimeRange) -> Unit,
    onEditCustomStart: () -> Unit,
    onEditCustomEnd: () -> Unit,
    onSwitchPartyClick: () -> Unit,
    onNavigateToCheques: () -> Unit,
    onNavigateToCredits: () -> Unit,
    onPreviewImage: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var timelineNewestFirst by remember { mutableStateOf(true) }

    val displayedTimeline = remember(statement.timeline, timelineNewestFirst) {
        if (timelineNewestFirst) statement.timeline.asReversed() else statement.timeline
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(RestoSpacing.md, RestoSpacing.sm, RestoSpacing.md, 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ردیف بازگشت به همه و بازه زمانی
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onSwitchPartyClick,
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "لیست همه ${if (statement.partyType == PartyType.CUSTOMER) "مشتریان" else "تأمین‌کنندگان"}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    RestoBadge(
                        text = statement.overallSummary.statusType.titleFa,
                        variant = partyStatusBadgeVariant(statement.overallSummary.statusType)
                    )
                }

                // فیلتر بازه‌های زمانی
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PartyStatementTimeRange.entries.forEach { range ->
                        FilterChip(
                            selected = selectedTimeRange == range,
                            onClick = { onSelectTimeRange(range) },
                            label = { Text(range.labelFa, fontSize = 12.sp) }
                        )
                    }
                }

                if (selectedTimeRange == PartyStatementTimeRange.CUSTOM) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val startLabel = customDateRange?.first?.let { PersianFormatter.formatShamsiDate(it) } ?: "انتخاب شروع"
                        val endLabel = customDateRange?.second?.let { PersianFormatter.formatShamsiDate(it) } ?: "انتخاب پایان"
                        DatePillButton(
                            label = "از: $startLabel",
                            onClick = onEditCustomStart,
                            modifier = Modifier.weight(1f)
                        )
                        DatePillButton(
                            label = "تا: $endLabel",
                            onClick = onEditCustomEnd,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // کارت خلاصه تراز و تسویه در بازه
        item {
            StatementPeriodSummaryCard(
                statement = statement,
                selectedTimeRange = selectedTimeRange,
                currencyUnit = currencyUnit
            )
        }

        // کارت وضعیت چک‌ها (تعداد + مبلغ به تفکیک وضعیت)
        item {
            StatementChequesBreakdownCard(
                statement = statement,
                selectedTimeRange = selectedTimeRange,
                currencyUnit = currencyUnit
            )
        }

        // کارت نسیه باز و هشدار سررسید
        if (statement.overallSummary.openCredit > 0L || statement.debtsForParty.isNotEmpty()) {
            item {
                val o = statement.overallSummary
                RestoCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "نسیه و اقساط فعلی",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (o.overdueCreditCount > 0) {
                                RestoBadge(
                                    text = "${PersianFormatter.toPersianDigits(o.overdueCreditCount)} قسط معوق",
                                    variant = RestoBadgeVariant.Error
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "مانده نسیه باز (${PersianFormatter.toPersianDigits(o.openCreditCount)} مورد):",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${PersianFormatter.formatTomans(o.openCredit.toDouble())} $currencyUnit",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (o.openCredit > 0L) MaterialTheme.colorScheme.primary else RestoTheme.colors.success
                            )
                        }
                        if (o.overdueCredit > 0L) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "مبلغ سررسید گذشته:",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = "${PersianFormatter.formatTomans(o.overdueCredit.toDouble())} $currencyUnit",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RestoButton(
                                text = "مدیریت چک‌ها",
                                onClick = onNavigateToCheques,
                                variant = RestoButtonVariant.Outlined,
                                compact = true,
                                modifier = Modifier.weight(1f)
                            )
                            RestoButton(
                                text = "مدیریت نسیه و اقساط",
                                onClick = onNavigateToCredits,
                                variant = RestoButtonVariant.Outlined,
                                compact = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // تب‌های جزئیات صورت‌حساب
        item {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(
                            text = "گردش حساب (${PersianFormatter.toPersianDigits(statement.timeline.size)})",
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            text = "چک‌ها (${PersianFormatter.toPersianDigits(statement.chequesInRange.size)})",
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = {
                        Text(
                            text = "فاکتور و نسیه (${PersianFormatter.toPersianDigits(statement.invoicesInRange.size)})",
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }

        when (selectedTab) {
            0 -> {
                if (displayedTimeline.isEmpty()) {
                    item {
                        RestoEmptyState(
                            title = "گردشی در این بازه ثبت نشده",
                            description = "برای مشاهده سوابق دوره‌های قبلی، بازه زمانی را روی «همه زمان‌ها» یا دوره دلخواه تنظیم کنید."
                        )
                    }
                } else {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ترتیب نمایش رویدادها",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                onClick = { timelineNewestFirst = !timelineNewestFirst },
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SwapVert,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = if (timelineNewestFirst) "جدیدترین به قدیمی‌ترین" else "قدیمی‌ترین به جدیدترین",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                    items(displayedTimeline, key = { it.id }) { entry ->
                        PartyStatementEntryCard(
                            entry = entry,
                            partyType = statement.partyType,
                            currencyUnit = currencyUnit,
                            onPreviewImage = onPreviewImage
                        )
                    }
                }
            }

            1 -> {
                val chequesToShow = statement.chequesInRange
                if (chequesToShow.isEmpty()) {
                    item {
                        val hint = if (statement.allPartyCheques.isNotEmpty() && statement.fromMillis > 0L) {
                            "در این بازه چکی ثبت نشده؛ اما در کل تاریخچه ${PersianFormatter.toPersianDigits(statement.allPartyCheques.size)} چک برای این طرف حساب ثبت شده است."
                        } else {
                            "هنوز هیچ چکی برای این طرف حساب در این بازه ثبت نشده است."
                        }
                        RestoEmptyState(
                            title = "چکی در این بازه نیست",
                            description = hint
                        )
                    }
                } else {
                    items(chequesToShow, key = { it.id }) { cheque ->
                        PartyChequeCard(
                            cheque = cheque,
                            partyType = statement.partyType,
                            accountTitle = cheque.bankAccountId?.let { accountNames[it] },
                            currencyUnit = currencyUnit,
                            onPreviewImage = onPreviewImage
                        )
                    }
                }
            }

            else -> {
                if (statement.invoicesInRange.isEmpty() && statement.debtsForParty.isEmpty()) {
                    item {
                        RestoEmptyState(
                            title = "فاکتوری در این بازه نیست",
                            description = "فاکتور یا سند نسیه‌ای برای این بازه زمانی یافت نشد."
                        )
                    }
                } else {
                    if (statement.invoicesInRange.isNotEmpty()) {
                        items(statement.invoicesInRange, key = { "inv_${it.id}" }) { inv ->
                            PartyInvoiceRowCard(
                                invoice = inv,
                                isCustomer = statement.partyType == PartyType.CUSTOMER,
                                currencyUnit = currencyUnit
                            )
                        }
                    }
                    if (statement.debtsForParty.isNotEmpty()) {
                        item {
                            Text(
                                text = "اقساط و بدهی‌های نسیه ثبت‌شده",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        items(statement.debtsForParty, key = { "debt_${it.id}" }) { debt ->
                            PartyDebtRowCard(debt = debt, currencyUnit = currencyUnit)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DatePillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StatementPeriodSummaryCard(
    statement: PartyStatement,
    selectedTimeRange: PartyStatementTimeRange,
    currencyUnit: String
) {
    val p = statement.periodSummary
    val isCustomer = statement.partyType == PartyType.CUSTOMER
    val chequesSettledInPeriod = p.chequesCleared + p.chequesEndorsed
    val totalCashAndLegacyInPeriod = p.immediatePaid + p.legacySettledAmount

    RestoCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "خلاصه حساب (${selectedTimeRange.labelFa})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                RestoBadge(
                    text = "${PersianFormatter.toPersianDigits(p.settlementPercent)}٪ تسویه",
                    variant = if (p.settlementPercent >= 100) RestoBadgeVariant.Success else RestoBadgeVariant.Info
                )
            }

            if (p.totalInvoiced > 0L || p.actualSettled > 0L) {
                LinearProgressIndicator(
                    progress = { p.settlementPercent / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (p.settlementPercent >= 100) RestoTheme.colors.success else MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.16f)
                )
            }

            if (statement.fromMillis > 0L) {
                SummaryKeyValueLine(
                    label = "مانده انتقال‌یافته از قبل از بازه:",
                    value = formatSignedBalance(statement.openingBalance, isCustomer, currencyUnit),
                    valueColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            SummaryKeyValueLine(
                label = "${if (isCustomer) "جمع فاکتورهای فروش" else "جمع فاکتورهای خرید"} (${PersianFormatter.toPersianDigits(p.invoicesCount)} مورد):",
                value = "${PersianFormatter.formatTomans(p.totalInvoiced.toDouble())} $currencyUnit",
                valueColor = MaterialTheme.colorScheme.onPrimaryContainer
            )

            SummaryKeyValueLine(
                label = if (isCustomer) "کل تسویه‌شده در بازه:" else "کل پرداخت‌شده به تأمین‌کننده:",
                value = "${PersianFormatter.formatTomans(p.actualSettled.toDouble())} $currencyUnit",
                valueColor = RestoTheme.colors.success
            )

            if (totalCashAndLegacyInPeriod > 0L || chequesSettledInPeriod > 0L) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.08f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "نقد/بانکی: ${PersianFormatter.formatTomans(totalCashAndLegacyInPeriod.toDouble())}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                    Text(
                        text = "چک پاس/خرج: ${PersianFormatter.formatTomans(chequesSettledInPeriod.toDouble())}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (selectedTimeRange == PartyStatementTimeRange.ALL_TIME) "مانده نهایی تا امروز:" else "مانده پایان بازه:",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = formatSignedBalance(statement.closingBalance, isCustomer, currencyUnit),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
private fun SummaryKeyValueLine(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
        )
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}

@Composable
private fun StatementChequesBreakdownCard(
    statement: PartyStatement,
    selectedTimeRange: PartyStatementTimeRange,
    currencyUnit: String
) {
    val p = statement.periodSummary
    val o = statement.overallSummary
    val isCustomer = statement.partyType == PartyType.CUSTOMER

    RestoCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CreditCard,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isCustomer) "وضعیت چک‌های دریافتی" else "وضعیت چک‌های پرداختی / خرج‌شده",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                RestoBadge(
                    text = "${PersianFormatter.toPersianDigits(p.chequesTotalCount)} فقره در بازه",
                    variant = if (p.chequesTotalCount > 0) RestoBadgeVariant.Info else RestoBadgeVariant.Neutral
                )
            }

            if (p.chequesTotalCount == 0 && o.chequesTotalCount == 0) {
                Text(
                    text = "تاکنون هیچ چکی با این طرف حساب ردوبدل نشده است.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChequeStatMiniBox(
                        title = "در جریان (${PersianFormatter.toPersianDigits(p.chequesPendingCount)} فقره)",
                        amount = p.chequesPending,
                        currencyUnit = currencyUnit,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    ChequeStatMiniBox(
                        title = "پاس‌شده (${PersianFormatter.toPersianDigits(p.chequesClearedCount)} فقره)",
                        amount = p.chequesCleared,
                        currencyUnit = currencyUnit,
                        tint = RestoTheme.colors.success,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChequeStatMiniBox(
                        title = if (isCustomer) {
                            "خرج‌شده به غیر (${PersianFormatter.toPersianDigits(p.chequesEndorsedCount)})"
                        } else {
                            "چک مشتری خرج‌شده (${PersianFormatter.toPersianDigits(p.chequesEndorsedCount)})"
                        },
                        amount = p.chequesEndorsed,
                        currencyUnit = currencyUnit,
                        tint = RestoTheme.colors.info,
                        modifier = Modifier.weight(1f)
                    )
                    ChequeStatMiniBox(
                        title = "برگشتی (${PersianFormatter.toPersianDigits(p.chequesBouncedCount)} فقره)",
                        amount = p.chequesBounced,
                        currencyUnit = currencyUnit,
                        tint = if (p.chequesBouncedCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (selectedTimeRange != PartyStatementTimeRange.ALL_TIME && o.chequesTotalCount != p.chequesTotalCount) {
                    Text(
                        text = "کل تاریخچه تا امروز: ${PersianFormatter.toPersianDigits(o.chequesTotalCount)} فقره چک (${PersianFormatter.toPersianDigits(o.chequesPendingCount)} در جریان · ${PersianFormatter.toPersianDigits(o.chequesClearedCount + o.chequesEndorsedCount)} پاس/خرج‌شده · ${PersianFormatter.toPersianDigits(o.chequesBouncedCount)} برگشتی)",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ChequeStatMiniBox(
    title: String,
    amount: Long,
    currencyUnit: String,
    tint: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${PersianFormatter.formatTomans(amount.toDouble())} $currencyUnit",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PartyStatementEntryCard(
    entry: PartyStatementEntry,
    partyType: PartyType,
    currencyUnit: String,
    onPreviewImage: (String) -> Unit
) {
    val isDebit = entry.debitAmount > 0L
    val isCredit = entry.creditAmount > 0L
    val displayAmount = when {
        isDebit -> entry.debitAmount
        isCredit -> entry.creditAmount
        else -> entry.chequeAmount
    }
    val tint = when (entry.entryType) {
        StatementEntryType.INVOICE -> MaterialTheme.colorScheme.primary
        StatementEntryType.PAYMENT, StatementEntryType.LEGACY_PAYMENT,
        StatementEntryType.CHEQUE_CLEARED, StatementEntryType.CHEQUE_ENDORSED -> RestoTheme.colors.success
        StatementEntryType.REFUND, StatementEntryType.CHEQUE_BOUNCED -> MaterialTheme.colorScheme.error
        StatementEntryType.CHEQUE_EVENT -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val icon = when (entry.entryType) {
        StatementEntryType.INVOICE -> Icons.AutoMirrored.Rounded.ReceiptLong
        StatementEntryType.PAYMENT, StatementEntryType.LEGACY_PAYMENT -> Icons.Rounded.ArrowDownward
        StatementEntryType.REFUND -> Icons.Rounded.ArrowUpward
        StatementEntryType.CHEQUE_CLEARED, StatementEntryType.CHEQUE_ENDORSED -> Icons.Rounded.CheckCircle
        StatementEntryType.CHEQUE_BOUNCED -> Icons.Rounded.ErrorOutline
        StatementEntryType.CHEQUE_EVENT -> Icons.Rounded.CreditCard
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
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(tint.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${PersianFormatter.formatShamsiDate(entry.timestamp)} · ${entry.subtitle}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    val prefix = when {
                        isDebit -> "+"
                        isCredit -> "−"
                        else -> ""
                    }
                    Text(
                        text = "$prefix${PersianFormatter.formatTomans(displayAmount.toDouble())} $currencyUnit",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = tint
                    )
                    entry.chequeStatus?.let { st ->
                        Spacer(modifier = Modifier.height(2.dp))
                        RestoBadge(
                            text = st.titleFa,
                            variant = chequeStatusBadgeVariant(st)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "مانده لحظه‌ای: ${formatSignedBalance(entry.runningBalanceAfter, partyType == PartyType.CUSTOMER, currencyUnit)}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (entry.refNumber.isNotBlank()) {
                        Text(
                            text = "سند: ${PersianFormatter.toPersianDigits(entry.refNumber)}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!entry.imagePath.isNullOrBlank()) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .clickable { onPreviewImage(entry.imagePath) }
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
                                text = "تصویر فیش",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PartyChequeCard(
    cheque: Cheque,
    partyType: PartyType,
    accountTitle: String?,
    currencyUnit: String,
    onPreviewImage: (String) -> Unit
) {
    val isEndorsedToThisSupplier = partyType == PartyType.SUPPLIER &&
        cheque.status == ChequeStatus.ENDORSED &&
        cheque.endorsedToPartyId != null

    RestoCard {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "چک #${PersianFormatter.toPersianDigits(cheque.chequeNumber)}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    val dirLabel = if (isEndorsedToThisSupplier) {
                        "چک مشتری (${cheque.partyName}) خرج‌شده به این تأمین‌کننده"
                    } else {
                        cheque.direction.titleFa
                    }
                    Text(
                        text = dirLabel,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                RestoBadge(
                    text = cheque.status.titleFa,
                    variant = chequeStatusBadgeVariant(cheque.status)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "مبلغ: ${PersianFormatter.formatTomans(cheque.amount.toDouble())} $currencyUnit",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "سررسید: ${PersianFormatter.formatShamsiDate(cheque.dueDate)}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val extra = listOfNotNull(
                    "صدور: ${PersianFormatter.formatShamsiDate(cheque.issueDate)}",
                    accountTitle?.let { "حساب: $it" } ?: cheque.issuerBankName.takeIf { it.isNotBlank() }?.let { "بانک $it" },
                    cheque.sayadId.takeIf { it.isNotBlank() }?.let { "صیاد: ${PersianFormatter.toPersianDigits(it)}" }
                ).joinToString(" · ")
                Text(
                    text = extra,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!cheque.imagePath.isNullOrBlank()) {
                    IconButton(
                        onClick = { onPreviewImage(cheque.imagePath) },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = "تصویر چک",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PartyInvoiceRowCard(
    invoice: PartyInvoiceItem,
    isCustomer: Boolean,
    currencyUnit: String
) {
    RestoCard {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${if (isCustomer) "فاکتور فروش" else "فاکتور خرید"} #${PersianFormatter.toPersianDigits(invoice.number)}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "تاریخ ثبت: ${PersianFormatter.formatShamsiDate(invoice.createdAt)}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                RestoBadge(
                    text = invoice.statusLabel,
                    variant = when {
                        invoice.isFullyPaid -> RestoBadgeVariant.Success
                        invoice.paidAmount > 0L -> RestoBadgeVariant.Warning
                        else -> RestoBadgeVariant.Error
                    }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "مبلغ کل: ${PersianFormatter.formatTomans(invoice.totalAmount.toDouble())} $currencyUnit",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "تسویه‌شده: ${PersianFormatter.formatTomans(invoice.paidAmount.toDouble())} $currencyUnit",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = RestoTheme.colors.success
                )
            }
            if (invoice.remainingAmount > 0L || invoice.deliveryDate != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    invoice.deliveryDate?.let { d ->
                        Text(
                            text = "تحویل: ${PersianFormatter.formatShamsiDate(d)}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } ?: Spacer(modifier = Modifier.width(1.dp))
                    if (invoice.remainingAmount > 0L) {
                        Text(
                            text = "مانده: ${PersianFormatter.formatTomans(invoice.remainingAmount.toDouble())} $currencyUnit",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PartyDebtRowCard(
    debt: CreditDebt,
    currencyUnit: String
) {
    val isOverdue = debt.status.isOpen() && debt.dueDate < TreasuryMath.startOfLocalDay(System.currentTimeMillis())
    RestoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${debt.installmentLabel.ifBlank { "سند نسیه" }} (${debt.refNumber})",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "سررسید: ${PersianFormatter.formatShamsiDate(debt.dueDate)} · کل: ${PersianFormatter.formatTomans(debt.totalAmount.toDouble())} $currencyUnit",
                    fontSize = 11.sp,
                    color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                RestoBadge(
                    text = if (isOverdue) "معوق" else debt.status.titleFa,
                    variant = when {
                        isOverdue -> RestoBadgeVariant.Error
                        debt.status == DebtStatus.SETTLED -> RestoBadgeVariant.Success
                        debt.status == DebtStatus.PARTIAL -> RestoBadgeVariant.Warning
                        else -> RestoBadgeVariant.Info
                    }
                )
                if (debt.remainingAmount > 0L) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "مانده: ${PersianFormatter.formatTomans(debt.remainingAmount.toDouble())} $currencyUnit",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

/**
 * کارت خلاصه وضعیت مالی طرف حساب برای نمایش در پروفایل مشتری یا تأمین‌کننده.
 */
@Composable
fun PartyQuickSummaryCard(
    summary: PartyFinancialSummary,
    isCustomer: Boolean,
    currencyUnit: String,
    onOpenFullStatement: () -> Unit,
    onOpenCheques: () -> Unit = {},
    onOpenCredits: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    RestoCard(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isCustomer) "وضعیت حساب و چک‌های مشتری" else "وضعیت حساب و چک‌های تأمین‌کننده",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                RestoBadge(
                    text = summary.statusType.titleFa,
                    variant = partyStatusBadgeVariant(summary.statusType)
                )
            }

            if (summary.totalInvoiced > 0L) {
                LinearProgressIndicator(
                    progress = { summary.settlementPercent / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = if (summary.chequesBounced > 0L) MaterialTheme.colorScheme.error else RestoTheme.colors.success,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = if (isCustomer) "جمع فاکتورها (${PersianFormatter.toPersianDigits(summary.invoicesCount)}):" else "کل خریدها (${PersianFormatter.toPersianDigits(summary.invoicesCount)}):",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${PersianFormatter.formatTomans(summary.totalInvoiced.toDouble())} $currencyUnit",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = "تسویه‌شده (${PersianFormatter.toPersianDigits(summary.settlementPercent)}٪):",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${PersianFormatter.formatTomans(summary.actualSettled.toDouble())} $currencyUnit",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = RestoTheme.colors.success
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = "چک‌ها (${PersianFormatter.toPersianDigits(summary.chequesTotalCount)} فقره · ${PersianFormatter.toPersianDigits(summary.chequesPendingCount)} در جریان):",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${PersianFormatter.formatTomans(summary.chequesPending.toDouble())} $currencyUnit",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (summary.chequesPending > 0L) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = if (isCustomer) "مانده نسیه باز:" else "بدهی نسیه باز:",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${PersianFormatter.formatTomans(summary.openCredit.toDouble())} $currencyUnit",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        summary.overdueCredit > 0L -> MaterialTheme.colorScheme.error
                        summary.openCredit > 0L -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
            }

            if (summary.chequesBounced > 0L) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = "چک برگشتی (${PersianFormatter.toPersianDigits(summary.chequesBouncedCount)} فقره):",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = "${PersianFormatter.formatTomans(summary.chequesBounced.toDouble())} $currencyUnit",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                RestoButton(
                    text = "صورت‌حساب بازه‌ای",
                    onClick = onOpenFullStatement,
                    variant = RestoButtonVariant.Primary,
                    compact = true,
                    fullWidth = true
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RestoButton(
                        text = "چک‌ها",
                        onClick = onOpenCheques,
                        variant = RestoButtonVariant.Outlined,
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                    RestoButton(
                        text = "نسیه‌ها",
                        onClick = onOpenCredits,
                        variant = RestoButtonVariant.Outlined,
                        compact = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

private fun formatSignedBalance(
    balance: Long,
    isCustomer: Boolean,
    currencyUnit: String
): String {
    val formatted = PersianFormatter.formatTomans(abs(balance).toDouble())
    return when {
        balance > 0L && isCustomer -> "$formatted $currencyUnit (بدهکار)"
        balance > 0L && !isCustomer -> "$formatted $currencyUnit (بدهی ما)"
        balance < 0L -> "$formatted $currencyUnit (بستانکار)"
        else -> "۰ $currencyUnit (تسویه)"
    }
}

@Preview(name = "Party Directory Overview Preview", showBackground = true)
@Composable
private fun PartyDirectoryPreview() {
    RestoTheme {
        PartyStatementScreenContent(
            selectedPartyType = PartyType.CUSTOMER,
            hasSelectedParty = false,
            searchQuery = "",
            directoryFilter = PartyDirectoryFilter.ALL,
            allDirectoryItems = listOf(
                PartyDirectoryItem(
                    partyType = PartyType.CUSTOMER,
                    id = "c1",
                    name = "رستوران شاندیز",
                    phone = "۰۹۱۲۳۴۵۶۷۸۹",
                    summary = PartyFinancialSummary(
                        totalInvoiced = 25_000_000L,
                        immediatePaid = 10_000_000L,
                        chequesPending = 8_000_000L,
                        chequesCleared = 5_000_000L,
                        openCredit = 2_000_000L,
                        chequesTotalCount = 3,
                        chequesPendingCount = 2,
                        chequesClearedCount = 1,
                        openCreditCount = 1,
                        invoicesCount = 4
                    )
                )
            ),
            filteredDirectoryItems = listOf(
                PartyDirectoryItem(
                    partyType = PartyType.CUSTOMER,
                    id = "c1",
                    name = "رستوران شاندیز",
                    phone = "۰۹۱۲۳۴۵۶۷۸۹",
                    summary = PartyFinancialSummary(
                        totalInvoiced = 25_000_000L,
                        immediatePaid = 10_000_000L,
                        chequesPending = 8_000_000L,
                        chequesCleared = 5_000_000L,
                        openCredit = 2_000_000L,
                        chequesTotalCount = 3,
                        chequesPendingCount = 2,
                        chequesClearedCount = 1,
                        openCreditCount = 1,
                        invoicesCount = 4
                    )
                )
            ),
            selectedTimeRange = PartyStatementTimeRange.ALL_TIME,
            customDateRange = null,
            statement = PartyStatement(),
            accountNames = emptyMap()
        )
    }
}
