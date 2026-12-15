package com.braveboy.resto.ui.reports

import android.annotation.SuppressLint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.braveboy.resto.R
import com.braveboy.resto.data.model.ComprehensiveReportData
import com.braveboy.resto.data.model.CustomersReportData
import com.braveboy.resto.data.model.ExpensesReportData
import com.braveboy.resto.data.model.InventoryReportData
import com.braveboy.resto.data.model.KardexEntry
import com.braveboy.resto.data.model.KardexReportData
import com.braveboy.resto.data.model.KardexType
import com.braveboy.resto.data.model.Product
import com.braveboy.resto.data.model.PurchasesReportData
import com.braveboy.resto.data.model.ReportTab
import com.braveboy.resto.data.model.ReportTimeFrame
import com.braveboy.resto.data.model.SalesChannel
import com.braveboy.resto.data.model.SalesReportData
import com.braveboy.resto.ui.components.PersianDatePickerDialog
import com.braveboy.resto.ui.components.RestoBadge
import com.braveboy.resto.ui.components.RestoBadgeVariant
import com.braveboy.resto.ui.components.RestoCard
import com.braveboy.resto.ui.components.RestoEmptyState
import com.braveboy.resto.ui.components.RestoTopBar
import com.braveboy.resto.ui.theme.RestoSpacing
import com.braveboy.resto.ui.theme.RestoTheme
import com.braveboy.resto.util.PersianFormatter
import com.braveboy.resto.util.ReportExportManager

@Composable
fun ReportsScreen(
    viewModel: ReportsViewModel,
    modifier: Modifier = Modifier,
    currencyUnit: String = "تومان",
    onBackClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val selectedTab by viewModel.selectedTab.collectAsState()
    val selectedTimeFrame by viewModel.selectedTimeFrame.collectAsState()
    val customDateRange by viewModel.customDateRange.collectAsState()
    val snackbarMessage by viewModel.snackbarMessage.collectAsState()

    var isDatePickerOpen by remember { mutableStateOf(false) }
    var isSelectingStartDate by remember { mutableStateOf(true) }
    var pendingStartDateMillis by remember { mutableStateOf(System.currentTimeMillis()) }

    if (isDatePickerOpen) {
        PersianDatePickerDialog(
            initialMillis = if (isSelectingStartDate) pendingStartDateMillis else (customDateRange?.second
                ?: System.currentTimeMillis()),
            onDismiss = { isDatePickerOpen = false },
            onConfirm = { selectedMillis ->
                if (isSelectingStartDate) {
                    pendingStartDateMillis = selectedMillis
                    isSelectingStartDate = false
                } else {
                    viewModel.setCustomDateRange(pendingStartDateMillis, selectedMillis)
                    isDatePickerOpen = false
                }
            }
        )
    }

    val comprehensiveData by viewModel.comprehensiveData.collectAsState()
    val salesData by viewModel.salesData.collectAsState()
    val kardexData by viewModel.kardexData.collectAsState()
    val selectedKardexProductId by viewModel.selectedKardexProductId.collectAsState()
    val productReport by viewModel.productReport.collectAsState()
    val stockReport by viewModel.stockReport.collectAsState()
    val products by viewModel.products.collectAsState()
    val inventoryData by viewModel.inventoryData.collectAsState()
    val expensesData by viewModel.expensesData.collectAsState()
    val purchasesData by viewModel.purchasesData.collectAsState()
    val customersData by viewModel.customersData.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbarMessage()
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
                title = "گزارش‌ها و تحلیل مالی",
                onNavigationClick = onBackClick
            )
        }
    ) { innerPadding ->
        ReportsScreenContent(
            modifier = Modifier.padding(top = innerPadding.calculateTopPadding()),
            selectedTab = selectedTab,
            selectedTimeFrame = selectedTimeFrame,
            customDateRange = customDateRange,
            comprehensiveData = comprehensiveData,
            salesData = salesData,
            kardexData = kardexData,
            selectedKardexProductId = selectedKardexProductId,
            products = products,
            onSelectKardexProduct = { viewModel.selectKardexProduct(it) },
            productReport = productReport,
            productNames = products.associate { it.id to it.name },
            stockReport = stockReport,
            inventoryData = inventoryData,
            expensesData = expensesData,
            purchasesData = purchasesData,
            customersData = customersData,
            currencyUnit = currencyUnit,
            onSelectTab = { viewModel.selectTab(it) },
            onSelectTimeFrame = { tf ->
                if (tf == ReportTimeFrame.CUSTOM) {
                    isSelectingStartDate = true
                    isDatePickerOpen = true
                } else {
                    viewModel.selectTimeFrame(tf)
                }
            },
            onOpenCustomDatePicker = {
                isSelectingStartDate = true
                isDatePickerOpen = true
            },
            onExportPdf = {
                viewModel.exportReportToPdf(context) { file ->
                    ReportExportManager.shareFile(context, file, "application/pdf")
                }
            },
            onExportCsv = {
                viewModel.exportReportToCsv(context) { file ->
                    ReportExportManager.shareFile(context, file, "text/csv")
                }
            }
        )
    }
}

@Composable
fun ReportsScreenContent(
    modifier: Modifier = Modifier,
    selectedTab: ReportTab,
    selectedTimeFrame: ReportTimeFrame,
    customDateRange: Pair<Long, Long>? = null,
    comprehensiveData: ComprehensiveReportData,
    salesData: SalesReportData,
    kardexData: KardexReportData = KardexReportData(),
    selectedKardexProductId: String? = null,
    products: List<Product> = emptyList(),
    onSelectKardexProduct: (String?) -> Unit = {},
    inventoryData: InventoryReportData,
    expensesData: ExpensesReportData,
    purchasesData: PurchasesReportData,
    customersData: CustomersReportData,
    currencyUnit: String,
    productReport: List<com.braveboy.resto.domain.report.ProductReportRow> = emptyList(),
    productNames: Map<String, String> = emptyMap(),
    stockReport: List<com.braveboy.resto.domain.report.StockReportRow> = emptyList(),
    onSelectTab: (ReportTab) -> Unit = {},
    onSelectTimeFrame: (ReportTimeFrame) -> Unit = {},
    onOpenCustomDatePicker: () -> Unit = {},
    onExportPdf: () -> Unit = {},
    onExportCsv: () -> Unit = {}
) {
    var timeFrameDropdownExpanded by remember { mutableStateOf(false) }

    val timeFrameLabel =
        if (selectedTimeFrame == ReportTimeFrame.CUSTOM && customDateRange != null) {
            "${PersianFormatter.formatShamsiDate(customDateRange.first)} تا ${
                PersianFormatter.formatShamsiDate(
                    customDateRange.second
                )
            }"
        } else {
            selectedTimeFrame.labelFa
        }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = RestoSpacing.md)
    ) {
        Spacer(modifier = Modifier.height(RestoSpacing.xs))

        // TimeFrame & Export Actions Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // TimeFrame Dropdown Pill
            Box {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { timeFrameDropdownExpanded = true }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = timeFrameLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = timeFrameDropdownExpanded,
                    onDismissRequest = { timeFrameDropdownExpanded = false }
                ) {
                    ReportTimeFrame.entries.forEach { tf ->
                        DropdownMenuItem(
                            text = { Text(tf.labelFa) },
                            onClick = {
                                if (tf == ReportTimeFrame.CUSTOM) {
                                    onOpenCustomDatePicker()
                                } else {
                                    onSelectTimeFrame(tf)
                                }
                                timeFrameDropdownExpanded = false
                            }
                        )
                    }
                }
            }

            // Compact Action Buttons
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .clickable { onExportPdf() }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.FileDownload,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "PDF",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { onExportCsv() }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.TableChart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "CSV",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // UNCLUTTERED SINGLE SEGMENTED TABS BAR
        // P3-04: حاشیهٔ کافی و اسکرول به تب انتخاب‌شده
        val tabsListState = rememberLazyListState()
        LaunchedEffect(selectedTab) {
            tabsListState.animateScrollToItem(
                ReportTab.entries.indexOf(selectedTab).coerceAtLeast(0)
            )
        }
        LazyRow(
            state = tabsListState,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(ReportTab.entries.size) { idx ->
                val tab = ReportTab.entries[idx]
                val isSelected = selectedTab == tab
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer
                        )
                        .border(
                            1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelectTab(tab) }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = tab.labelFa,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // CONTENT TAB VIEW
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 90.dp),
            modifier = Modifier.weight(1f)
        ) {
            when (selectedTab) {
                ReportTab.COMPREHENSIVE -> {
                    item {
                        ComprehensiveReportView(
                            data = comprehensiveData,
                            salesData = salesData,
                            currencyUnit = currencyUnit,
                            productReport = productReport,
                            productNames = productNames
                        )
                    }
                }

                ReportTab.SALES -> {
                    item {
                        SalesReportView(
                            data = salesData,
                            currencyUnit = currencyUnit
                        )
                    }
                }

                ReportTab.KARDEX -> {
                    item {
                        KardexReportView(
                            kardexData = kardexData,
                            products = products,
                            selectedProductId = selectedKardexProductId,
                            currencyUnit = currencyUnit,
                            onSelectProduct = onSelectKardexProduct
                        )
                    }
                }

                ReportTab.INVENTORY -> {
                    item {
                        InventoryReportView(
                            data = inventoryData,
                            currencyUnit = currencyUnit
                        )
                    }
                    if (stockReport.isNotEmpty()) {
                        item {
                            StockCoverView(
                                rows = stockReport,
                                productNames = productNames,
                                currencyUnit = currencyUnit
                            )
                        }
                    }
                }

                ReportTab.EXPENSES -> {
                    item {
                        ExpensesReportView(
                            data = expensesData,
                            purchasesData = purchasesData,
                            currencyUnit = currencyUnit
                        )
                    }
                }

                ReportTab.PURCHASES -> {
                    item {
                        PurchasesReportView(
                            data = purchasesData,
                            currencyUnit = currencyUnit
                        )
                    }
                }

                ReportTab.CUSTOMERS -> {
                    item {
                        CustomersReportView(
                            data = customersData,
                            currencyUnit = currencyUnit
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ComprehensiveReportView(
    data: ComprehensiveReportData,
    salesData: SalesReportData = SalesReportData(),
    currencyUnit: String,
    productReport: List<com.braveboy.resto.domain.report.ProductReportRow> = emptyList(),
    productNames: Map<String, String> = emptyMap()
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        val isProfit = data.netProfit >= 0

        // Compact Hero Net Profit Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.primaryContainer)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Assessment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "سود خالص عملیاتی",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (isProfit) RestoTheme.colors.successContainer
                                else MaterialTheme.colorScheme.errorContainer
                            )
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                                contentDescription = null,
                                tint = if (isProfit) RestoTheme.colors.success else MaterialTheme.colorScheme.error,
                                modifier = Modifier
                                    .size(12.dp)
                                    .rotate(if (isProfit) 0f else 180f)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isProfit) "سوددهی مثبت" else "زیان",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isProfit) RestoTheme.colors.onSuccessContainer
                                else MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                Text(
                    text = "${PersianFormatter.formatTomans(data.netProfit)} $currencyUnit",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    // P2-11: مقدار در عرض‌های باریک خط می‌شود و قطع نمی‌شود
                    maxLines = 2,
                    softWrap = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "تعداد سفارشات: ${PersianFormatter.toPersianDigits(data.totalOrdersCount)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                    Text(
                        text = "میانگین: ${PersianFormatter.formatTomans(data.averageOrderValue)} $currencyUnit",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
                    )
                }
            }
        }

        // Trend Chart Below Hero Card
        val samplePoints = listOf(
            TrendPoint("شنبه", salesData.totalRevenue * 0.12, data.netProfit * 0.10),
            TrendPoint("۱شنبه", salesData.totalRevenue * 0.18, data.netProfit * 0.16),
            TrendPoint("۲شنبه", salesData.totalRevenue * 0.15, data.netProfit * 0.14),
            TrendPoint("۳شنبه", salesData.totalRevenue * 0.22, data.netProfit * 0.24),
            TrendPoint("۴شنبه", salesData.totalRevenue * 0.19, data.netProfit * 0.18),
            TrendPoint("۵شنبه", salesData.totalRevenue * 0.28, data.netProfit * 0.30)
        )
        ProfitTrendChart(
            points = samplePoints,
            currencyUnit = currencyUnit
        )

        // Metrics Grid Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricCard(
                title = "فروش کل",
                value = "${PersianFormatter.formatTomans(data.totalRevenue)} $currencyUnit",
                icon = Icons.Rounded.ArrowUpward,
                iconBgColor = RestoTheme.colors.successContainer,
                iconTint = RestoTheme.colors.success,
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                title = "سود ناخالص",
                value = "${PersianFormatter.formatTomans(data.grossProfit)} $currencyUnit",
                icon = Icons.Rounded.PieChart,
                iconBgColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
                iconTint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricCard(
                title = "قیمت تمام‌شده",
                value = "${PersianFormatter.formatTomans(data.totalCogs)} $currencyUnit",
                icon = Icons.Rounded.Inventory2,
                iconBgColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                title = "هزینه‌های جاری",
                value = "${PersianFormatter.formatTomans(data.totalExpenses)} $currencyUnit",
                icon = Icons.Rounded.ArrowDownward,
                iconBgColor = MaterialTheme.colorScheme.errorContainer,
                iconTint = MaterialTheme.colorScheme.error,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricCard(
                title = "خرید و تامین کالا",
                value = "${PersianFormatter.formatTomans(data.totalPurchases)} $currencyUnit",
                icon = Icons.Rounded.ShoppingBag,
                iconBgColor = MaterialTheme.colorScheme.tertiaryContainer,
                iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                title = "هزینه تجمعی کل",
                value = "${PersianFormatter.formatTomans(data.cumulativeExpenses)} $currencyUnit",
                icon = Icons.Rounded.AccountBalanceWallet,
                iconBgColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                iconTint = MaterialTheme.colorScheme.error,
                modifier = Modifier.weight(1f)
            )
        }

        // VISUAL DISTRIBUTION BARS FOR SALES CHANNELS
        if (salesData.channelBreakdown.isNotEmpty()) {
            Text(
                "سهم کانال‌های فروش (توزیع بصری درصدی)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            RestoCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val totalRevenue = salesData.totalRevenue.coerceAtLeast(1.0)
                    salesData.channelBreakdown.forEach { (ch, amt) ->
                        val ratio = (amt / totalRevenue).toFloat().coerceIn(0f, 1f)
                        val percentInt = (ratio * 100).toInt()

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$ch (${PersianFormatter.toPersianDigits(percentInt)}٪)",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${PersianFormatter.formatTomans(amt)} $currencyUnit",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                        }
                    }
                }
            }
        }

        if (data.hasEstimatedCost) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "قیمت خرید ${PersianFormatter.toPersianDigits(data.unpricedItemsCount)} قلم نامشخص است؛ سود فقط با قیمت خرید ثبت‌شده محاسبه شده و ممکن است بیشتر باشد.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }

        // سود هر کالا — از مدل جدید (sales_invoices/sales_lines)
        if (productReport.isNotEmpty()) {
            Text(
                text = "سود هر کالا در این بازه",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            RestoCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    productReport.take(10).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = productNames[row.productId] ?: row.productId,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                                maxLines = 1
                            )
                            Text(
                                text = "${PersianFormatter.formatQuantity(row.qtySold)} ",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${PersianFormatter.formatTomans(row.profit.toDouble())} $currencyUnit",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = if (row.profit >= 0) RestoTheme.colors.success else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("DefaultLocale")
@Composable
private fun SalesReportView(
    data: SalesReportData,
    currencyUnit: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(RestoSpacing.md)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricCard(
                title = "فروش کل",
                value = "${PersianFormatter.formatTomans(data.totalRevenue)} $currencyUnit",
                icon = Icons.Rounded.ArrowUpward,
                iconBgColor = RestoTheme.colors.successContainer,
                iconTint = RestoTheme.colors.success,
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                title = "تعداد فاکتورها",
                value = PersianFormatter.toPersianDigits(data.totalOrdersCount),
                icon = Icons.Rounded.AccountBalanceWallet,
                iconBgColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2F),
                iconTint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
        }

        // VISUAL DISTRIBUTION BARS FOR SALES CHANNELS
        if (data.channelBreakdown.isNotEmpty()) {
            Text(
                "سهم کانال‌های فروش (توزیع درصدی)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            RestoCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val totalRevenue = data.totalRevenue.coerceAtLeast(1.0)
                    data.channelBreakdown.forEach { (ch, amt) ->
                        val ratio = (amt / totalRevenue).toFloat().coerceIn(0f, 1f)
                        val percentInt = (ratio * 100).toInt()

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$ch (${PersianFormatter.toPersianDigits(percentInt)}٪)",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${PersianFormatter.formatTomans(amt)} $currencyUnit",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                        }
                    }
                }
            }
        }

        // Table List
        Text(
            "لیست فاکتورهای اخیر فروش",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        if (data.orders.isEmpty()) {
            Text(
                "سفارشی در این بازه یافت نشد",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                data.orders.take(10).forEach { o ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(14.dp)
                            )
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    o.orderNumber,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    "${o.customerName} • ${SalesChannel.fromCode(o.source).titleFa}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                "${PersianFormatter.formatTomans(o.totalAmount)} $currencyUnit",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("DefaultLocale")
@Composable
private fun InventoryReportView(
    data: InventoryReportData,
    currencyUnit: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricCard(
                title = "ارزش دارایی انبار",
                value = "${PersianFormatter.formatTomans(data.totalInventoryValue)} $currencyUnit",
                icon = Icons.Rounded.Inventory2,
                iconBgColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2F),
                iconTint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                title = "مجموع مقادیر موجودی",
                value = PersianFormatter.formatQuantity(data.totalPhysicalStockUnits),
                icon = Icons.Rounded.PieChart,
                iconBgColor = RestoTheme.colors.successContainer,
                iconTint = RestoTheme.colors.success,
                modifier = Modifier.weight(1f)
            )
        }

        Text(
            "ارزش ریالی موجودی کالاها",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            data.products.take(10).forEach { p ->
                val stock = p.getTotalStock()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(14.dp)
                        )
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                p.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "کد: ${p.sku} | موجودی: ${PersianFormatter.toPersianDigits(stock)} ${p.unit}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            "${PersianFormatter.formatTomans(stock * p.costPrice)} $currencyUnit",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@SuppressLint("DefaultLocale")
@Composable
private fun ExpensesReportView(
    data: ExpensesReportData,
    purchasesData: PurchasesReportData = PurchasesReportData(),
    currencyUnit: String
) {
    val cumulativeOutflow = data.totalExpenses + purchasesData.totalPurchasesValue

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricCard(
                title = "مجموع هزینه‌های جاری",
                value = "${PersianFormatter.formatTomans(data.totalExpenses)} $currencyUnit",
                icon = Icons.Rounded.ArrowDownward,
                iconBgColor = MaterialTheme.colorScheme.errorContainer,
                iconTint = MaterialTheme.colorScheme.error,
                modifier = Modifier.weight(1f)
            )

            MetricCard(
                title = "هزینه تجمعی کل (با خرید)",
                value = "${PersianFormatter.formatTomans(cumulativeOutflow)} $currencyUnit",
                icon = Icons.Rounded.AccountBalanceWallet,
                iconBgColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
                iconTint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
        }

        Text(
            "لیست هزینه‌ها",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            data.expenses.take(10).forEach { e ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(14.dp)
                        )
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                e.category,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                e.notes.ifBlank { "-" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            "${PersianFormatter.formatTomans(e.amount)} $currencyUnit",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@SuppressLint("DefaultLocale")
@Composable
private fun PurchasesReportView(
    data: PurchasesReportData,
    currencyUnit: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        MetricCard(
            title = "مجموع خریدهای انبار",
            value = "${PersianFormatter.formatTomans(data.totalPurchasesValue)} $currencyUnit",
            icon = Icons.Rounded.Inventory2,
            iconBgColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2F),
            iconTint = MaterialTheme.colorScheme.primary
        )

        Text(
            "فاکتورهای خرید",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        if (data.purchases.isEmpty()) {
            Text(
                "در این بازه خریدی ثبت نشده است. بازه زمانی را تغییر دهید.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            data.purchases.take(10).forEach { p ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(14.dp)
                        )
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                p.purchaseNumber,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "تامین‌کننده: ${p.supplierName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            "${PersianFormatter.formatTomans(p.totalAmount)} $currencyUnit",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@SuppressLint("DefaultLocale")
@Composable
private fun CustomersReportView(
    data: CustomersReportData,
    currencyUnit: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricCard(
                title = "حجم خرید مشتریان",
                value = "${PersianFormatter.formatTomans(data.totalCustomerSpentValue)} $currencyUnit",
                icon = Icons.Rounded.AccountBalanceWallet,
                iconBgColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2F),
                iconTint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                title = "تعداد کل مشتریان",
                value = PersianFormatter.toPersianDigits(data.totalCustomersCount),
                icon = Icons.Rounded.PieChart,
                iconBgColor = RestoTheme.colors.infoContainer,
                iconTint = RestoTheme.colors.info,
                modifier = Modifier.weight(1f)
            )
        }

        Text(
            "پرفروش‌ترین مشتریان",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            data.customers.sortedByDescending { it.totalPurchases }.take(10).forEach { c ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(14.dp)
                        )
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                c.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                c.phone.ifBlank { "-" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            "${PersianFormatter.formatTomans(c.totalPurchases)} $currencyUnit",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconBgColor: Color,
    iconTint: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(iconBgColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

data class TrendPoint(
    val label: String,
    val revenue: Double,
    val profit: Double
)

@Composable
private fun ProfitTrendChart(
    points: List<TrendPoint>,
    currencyUnit: String,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return

    RestoCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ShowChart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "روند فروش و سود خالص",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "فروش",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(RestoTheme.colors.success)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "سود",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            val primaryColor = MaterialTheme.colorScheme.primary
            val successColor = RestoTheme.colors.success
            val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

            val textMeasurer = rememberTextMeasurer()
            val textStyle = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                color = labelColor
            )

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
            ) {
                val width = size.width
                val height = size.height
                val paddingLeft = 46.dp.toPx()
                val paddingBottom = 22.dp.toPx()
                val paddingTop = 12.dp.toPx()

                val chartWidth = width - paddingLeft
                val chartHeight = height - paddingBottom - paddingTop

                val maxVal = points.maxOf { maxOf(it.revenue, it.profit) }.coerceAtLeast(1.0)

                // Grid lines (3 steps)
                val gridSteps = 3
                for (i in 0..gridSteps) {
                    val y = paddingTop + chartHeight * (1f - i.toFloat() / gridSteps)
                    drawLine(
                        color = gridColor,
                        start = Offset(paddingLeft, y),
                        end = Offset(width, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                    )

                    val valAtGrid = (maxVal * i / gridSteps)
                    val labelText = formatCompactTomans(valAtGrid)
                    val textLayout = textMeasurer.measure(labelText, textStyle)
                    drawText(
                        textLayoutResult = textLayout,
                        topLeft = Offset(
                            paddingLeft - textLayout.size.width - 6.dp.toPx(),
                            y - textLayout.size.height / 2f
                        )
                    )
                }

                val count = points.size
                val stepX = if (count > 1) chartWidth / (count - 1) else chartWidth

                // Revenue Path
                val revPoints = points.mapIndexed { idx, pt ->
                    val x = paddingLeft + idx * stepX
                    val y = paddingTop + chartHeight * (1f - (pt.revenue / maxVal).toFloat())
                    Offset(x, y)
                }

                if (revPoints.isNotEmpty()) {
                    val revPath = Path().apply {
                        moveTo(revPoints.first().x, revPoints.first().y)
                        for (i in 0 until revPoints.size - 1) {
                            val p1 = revPoints[i]
                            val p2 = revPoints[i + 1]
                            val c1 = Offset(p1.x + (p2.x - p1.x) / 2f, p1.y)
                            val c2 = Offset(p1.x + (p2.x - p1.x) / 2f, p2.y)
                            cubicTo(c1.x, c1.y, c2.x, c2.y, p2.x, p2.y)
                        }
                    }

                    val revAreaPath = Path().apply {
                        addPath(revPath)
                        lineTo(revPoints.last().x, paddingTop + chartHeight)
                        lineTo(revPoints.first().x, paddingTop + chartHeight)
                        close()
                    }
                    drawPath(
                        path = revAreaPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(primaryColor.copy(alpha = 0.22f), Color.Transparent),
                            startY = paddingTop,
                            endY = paddingTop + chartHeight
                        )
                    )

                    drawPath(
                        path = revPath,
                        color = primaryColor,
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Profit Path
                val profitPoints = points.mapIndexed { idx, pt ->
                    val x = paddingLeft + idx * stepX
                    val y = paddingTop + chartHeight * (1f - (pt.profit / maxVal).toFloat())
                    Offset(x, y)
                }

                if (profitPoints.isNotEmpty()) {
                    val profitPath = Path().apply {
                        moveTo(profitPoints.first().x, profitPoints.first().y)
                        for (i in 0 until profitPoints.size - 1) {
                            val p1 = profitPoints[i]
                            val p2 = profitPoints[i + 1]
                            val c1 = Offset(p1.x + (p2.x - p1.x) / 2f, p1.y)
                            val c2 = Offset(p1.x + (p2.x - p1.x) / 2f, p2.y)
                            cubicTo(c1.x, c1.y, c2.x, c2.y, p2.x, p2.y)
                        }
                    }

                    val profitAreaPath = Path().apply {
                        addPath(profitPath)
                        lineTo(profitPoints.last().x, paddingTop + chartHeight)
                        lineTo(profitPoints.first().x, paddingTop + chartHeight)
                        close()
                    }
                    drawPath(
                        path = profitAreaPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(successColor.copy(alpha = 0.18f), Color.Transparent),
                            startY = paddingTop,
                            endY = paddingTop + chartHeight
                        )
                    )

                    drawPath(
                        path = profitPath,
                        color = successColor,
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                    )

                    profitPoints.forEach { pt ->
                        drawCircle(color = successColor, radius = 4.dp.toPx(), center = pt)
                        drawCircle(color = Color.White, radius = 2.dp.toPx(), center = pt)
                    }
                }

                // X Labels
                points.forEachIndexed { idx, pt ->
                    val x = paddingLeft + idx * stepX
                    val textLayout = textMeasurer.measure(pt.label, textStyle)
                    drawText(
                        textLayoutResult = textLayout,
                        topLeft = Offset(
                            x - textLayout.size.width / 2f,
                            height - textLayout.size.height
                        )
                    )
                }
            }
        }
    }
}

private fun formatCompactTomans(amount: Double): String {
    val absVal = kotlin.math.abs(amount)
    return when {
        absVal >= 1_000_000_000 -> PersianFormatter.toPersianDigits(
            String.format(
                java.util.Locale.US,
                "%.1fM",
                amount / 1_000_000_000
            )
        )

        absVal >= 1_000_000 -> PersianFormatter.toPersianDigits(
            String.format(
                java.util.Locale.US,
                "%.0fM",
                amount / 1_000_000
            )
        )

        absVal >= 1_000 -> PersianFormatter.toPersianDigits(
            String.format(
                java.util.Locale.US,
                "%.0fK",
                amount / 1_000
            )
        )

        else -> PersianFormatter.toPersianDigits(amount.toLong())
    }
}

@Preview(name = "Combined Perfect Preview", showBackground = true, widthDp = 380, heightDp = 950)
@Composable
fun ReportsCombinedPreview() {
    RestoTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            ReportsScreenContent(
                selectedTab = ReportTab.COMPREHENSIVE,
                selectedTimeFrame = ReportTimeFrame.THIS_MONTH,
                comprehensiveData = ComprehensiveReportData(
                    totalRevenue = 325000000.0,
                    totalCogs = 180000000.0,
                    grossProfit = 145000000.0,
                    totalExpenses = 25000000.0,
                    netProfit = 120000000.0,
                    totalOrdersCount = 142,
                    averageOrderValue = 2288732.0
                ),
                salesData = SalesReportData(
                    totalRevenue = 325000000.0,
                    totalOrdersCount = 142,
                    averageOrderValue = 2288732.0,
                    channelBreakdown = mapOf(
                        "حضوری (صندوق)" to 180000000.0,
                        "اینستاگرام" to 95000000.0,
                        "سفارش تلفنی" to 50000000.0
                    )
                ),
                inventoryData = InventoryReportData(),
                expensesData = ExpensesReportData(),
                purchasesData = PurchasesReportData(),
                customersData = CustomersReportData(),
                currencyUnit = "تومان"
            )
        }
    }
}

@Composable
private fun StockCoverView(
    rows: List<com.braveboy.resto.domain.report.StockReportRow>,
    productNames: Map<String, String>,
    currencyUnit: String
) {
    val low = rows.filter { it.coverDays != null && it.coverDays < 4.0 }.take(5)
    val dead = rows.filter { it.isDead }.take(3)
    if (low.isEmpty() && dead.isEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "برنامه‌ریزی خرید",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        RestoCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                low.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = productNames[row.productId] ?: row.productId,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "موجودی ${PersianFormatter.formatQuantity(row.stock)} · " +
                                    "پیشنهاد خرید ${PersianFormatter.formatQuantity(row.suggestedQty)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = RestoTheme.colors.warning
                        )
                    }
                }
                dead.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = productNames[row.productId] ?: row.productId,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "۶۰ روز بدون فروش · ${PersianFormatter.formatTomans(row.stockValue.toDouble())} $currencyUnit",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KardexReportView(
    kardexData: KardexReportData,
    products: List<Product>,
    selectedProductId: String?,
    currencyUnit: String,
    onSelectProduct: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var productDropdownExpanded by remember { mutableStateOf(false) }

    val selectedProduct = remember(products, selectedProductId) {
        products.find { it.id == selectedProductId }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Slim Product Selector Pill
        ExposedDropdownMenuBox(
            expanded = productDropdownExpanded,
            onExpandedChange = { productDropdownExpanded = it }
        ) {
            Surface(
                onClick = { productDropdownExpanded = true },
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Inventory2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "فیلتر کالا برای کاردکس",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = selectedProduct?.let { "${it.name} (${it.sku})" }
                                    ?: "📋 کاردکس کلی انبار (همه کالاها)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            ExposedDropdownMenu(
                expanded = productDropdownExpanded,
                onDismissRequest = { productDropdownExpanded = false }
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            "📋 کاردکس کلی انبار (همه کالاها)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    },
                    onClick = {
                        onSelectProduct(null)
                        productDropdownExpanded = false
                    }
                )
                HorizontalDivider()
                products.forEach { prod ->
                    DropdownMenuItem(
                        text = { Text("${prod.name} (${prod.sku})", fontSize = 13.sp) },
                        onClick = {
                            onSelectProduct(prod.id)
                            productDropdownExpanded = false
                        }
                    )
                }
            }
        }

        // 2. Compact 3-Column Summary Stats Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Stat 1: ورودی (تامین/خرید)
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowDownward,
                            contentDescription = null,
                            tint = RestoTheme.colors.success,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "ورودی (خرید)",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${PersianFormatter.formatQuantity(kardexData.totalInwardQty)} ${selectedProduct?.unit ?: "واحد"}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = RestoTheme.colors.success
                    )
                    Text(
                        text = "${PersianFormatter.formatTomans(kardexData.totalInwardValue)} $currencyUnit",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(24.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                )

                // Stat 2: خروجی (فروش)
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "خروجی (فروش)",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "${PersianFormatter.formatQuantity(kardexData.totalOutwardQty)} ${selectedProduct?.unit ?: "واحد"}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${PersianFormatter.formatTomans(kardexData.totalOutwardValue)} $currencyUnit",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(24.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                )

                // Stat 3: مانده انبار / خالص
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (selectedProduct != null) "مانده موجودی" else "خالص تغییرات",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val displayQty = selectedProduct?.getTotalStock() ?: kardexData.netQtyChange
                    val sign =
                        if (selectedProduct == null && kardexData.netQtyChange > 0.0) "+" else ""
                    Text(
                        text = "$sign${PersianFormatter.formatQuantity(displayQty)} ${selectedProduct?.unit ?: "واحد"}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${PersianFormatter.toPersianDigits(kardexData.entries.size)} تراکنش",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 3. Transactions List Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ریز گردش تراکنش‌ها",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${PersianFormatter.toPersianDigits(kardexData.entries.size)} مورد ثبت‌شده",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 4. Kardex Entries List (Modern Compact Ledger Cards)
        if (kardexData.entries.isEmpty()) {
            RestoEmptyState(
                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                title = "تراکنشی یافت نشد",
                description = "در این بازه زمانی هیچ فاکتور خرید یا فروشی ثبت نشده است."
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                kardexData.entries.forEach { entry ->
                    KardexEntryCardItem(
                        entry = entry,
                        showProductName = selectedProductId == null,
                        currencyUnit = currencyUnit
                    )
                }
            }
        }
    }
}

@Composable
private fun KardexEntryCardItem(
    entry: KardexEntry,
    showProductName: Boolean,
    currencyUnit: String,
    modifier: Modifier = Modifier
) {
    val isInward = entry.type.isInward
    val containerColor =
        if (isInward) RestoTheme.colors.successContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceContainerLow
    val badgeVariant = if (isInward) RestoBadgeVariant.Success else RestoBadgeVariant.Info

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Line 1: Type Badge + Ref No + Date + Balance Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RestoBadge(
                        text = entry.type.labelFa,
                        variant = badgeVariant
                    )
                    Text(
                        text = entry.referenceNumber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (entry.balanceAfter > 0.0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "مانده: ${PersianFormatter.formatQuantity(entry.balanceAfter)}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Text(
                        text = entry.dateShamsi,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Line 2: Product Name (if overall) + Party Name (Right) vs Qty x Price = Total (Left)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (showProductName) {
                        Text(
                            text = entry.productName,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = entry.partyName,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                val qty = if (isInward) entry.inwardQty else entry.outwardQty
                val unitPrice = if (isInward) entry.inwardUnitCost else entry.outwardUnitPrice
                val totalAmount = if (isInward) entry.inwardTotalCost else entry.outwardTotalRevenue

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${PersianFormatter.formatTomans(totalAmount)} $currencyUnit",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isInward) RestoTheme.colors.success else MaterialTheme.colorScheme.primary
                    )
                    val unitText = entry.unit.ifBlank { "واحد" }
                    Text(
                        text = "${PersianFormatter.formatQuantity(qty)} $unitText × ${
                            PersianFormatter.formatTomans(
                                unitPrice
                            )
                        }",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 380)
@Composable
fun KardexReportViewPreview() {
    RestoTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            KardexReportView(
                kardexData = KardexReportData(
                    selectedProductId = "p1",
                    totalInwardQty = 50.0,
                    totalInwardValue = 9000000.0,
                    avgInwardUnitCost = 180000.0,
                    totalOutwardQty = 32.0,
                    totalOutwardValue = 8960000.0,
                    avgOutwardUnitPrice = 280000.0,
                    netQtyChange = 18.0,
                    entries = listOf(
                        KardexEntry(
                            id = "e1",
                            timestamp = System.currentTimeMillis() - 86400000L * 2,
                            dateShamsi = "۱۴۰۳/۱۲/۰۵",
                            productId = "p1",
                            productName = "پیتزا پپرونی",
                            sku = "PRD-01",
                            type = KardexType.PURCHASE,
                            referenceNumber = "PUR-00104",
                            partyName = "پخش مواد غذایی علوی",
                            inwardQty = 50.0,
                            inwardUnitCost = 180000.0,
                            inwardTotalCost = 9000000.0,
                            balanceAfter = 50.0
                        ),
                        KardexEntry(
                            id = "e2",
                            timestamp = System.currentTimeMillis() - 86400000L,
                            dateShamsi = "۱۴۰۳/۱۲/۰۶",
                            productId = "p1",
                            productName = "پیتزا پپرونی",
                            sku = "PRD-01",
                            type = KardexType.SALE,
                            referenceNumber = "ORD-00215",
                            partyName = "مشتری حضوری",
                            outwardQty = 32.0,
                            outwardUnitPrice = 280000.0,
                            outwardTotalRevenue = 8960000.0,
                            balanceAfter = 18.0
                        )
                    )
                ),
                products = listOf(
                    Product(
                        "p1",
                        "org1",
                        "PRD-01",
                        "123",
                        "پیتزا پپرونی",
                        "",
                        280000.0,
                        180000.0,
                        "پیتزا",
                        "عدد"
                    )
                ),
                selectedProductId = "p1",
                currencyUnit = "تومان",
                onSelectProduct = {}
            )
        }
    }
}
