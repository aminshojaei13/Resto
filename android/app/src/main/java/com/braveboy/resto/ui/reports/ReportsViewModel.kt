package com.braveboy.resto.ui.reports

import com.braveboy.resto.domain.money.MoneyAdapter
import com.braveboy.resto.domain.report.CostLine
import com.braveboy.resto.domain.report.ProfitMath

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.braveboy.resto.data.model.ComprehensiveReportData
import com.braveboy.resto.data.model.Customer
import com.braveboy.resto.data.model.CustomersReportData
import com.braveboy.resto.data.model.Expense
import com.braveboy.resto.data.model.ExpensesReportData
import com.braveboy.resto.data.model.InventoryReportData
import com.braveboy.resto.data.model.KardexEntry
import com.braveboy.resto.data.model.KardexReportData
import com.braveboy.resto.data.model.KardexType
import com.braveboy.resto.data.local.datastore.TenantPreferences
import com.braveboy.resto.data.model.Product
import com.braveboy.resto.data.model.Purchase
import com.braveboy.resto.data.model.PurchasesReportData
import com.braveboy.resto.data.model.ReportTab
import com.braveboy.resto.data.model.ReportTimeFrame
import com.braveboy.resto.data.model.SalesChannel
import com.braveboy.resto.data.model.SalesOrder
import com.braveboy.resto.data.model.SalesReportData
import com.braveboy.resto.data.model.TenantState
import com.braveboy.resto.data.repository.AccountingReportRepository
import com.braveboy.resto.data.repository.CustomerRepository
import com.braveboy.resto.data.repository.ExpenseRepository
import com.braveboy.resto.data.repository.ProductRepository
import com.braveboy.resto.data.repository.PurchaseRepository
import com.braveboy.resto.data.repository.SalesOrderRepository
import com.braveboy.resto.data.repository.TenantRepository
import com.braveboy.resto.domain.report.ProductReportRow
import com.braveboy.resto.domain.report.ProfitReport
import com.braveboy.resto.domain.report.StockReportRow
import com.braveboy.resto.util.PersianFormatter
import com.braveboy.resto.util.ReportExportManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.Calendar

class ReportsViewModel(
    private val tenantRepository: TenantRepository,
    private val salesOrderRepository: SalesOrderRepository,
    private val productRepository: ProductRepository,
    private val expenseRepository: ExpenseRepository,
    private val purchaseRepository: PurchaseRepository,
    private val customerRepository: CustomerRepository,
    private val accountingReportRepository: AccountingReportRepository,
    private val tenantPreferences: TenantPreferences? = null
) : ViewModel() {

    val tenantState: StateFlow<TenantState> = tenantRepository.getTenantState().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TenantState()
    )

    private val _selectedTab = MutableStateFlow(ReportTab.COMPREHENSIVE)
    val selectedTab: StateFlow<ReportTab> = _selectedTab.asStateFlow()

    private val _selectedTimeFrame = MutableStateFlow(ReportTimeFrame.THIS_MONTH)
    val selectedTimeFrame: StateFlow<ReportTimeFrame> = _selectedTimeFrame.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val salesOrders: StateFlow<List<SalesOrder>> = combine(tenantState, _selectedTimeFrame) { state, timeFrame ->
        Pair(state.activeOrgId, timeFrame)
    }.flatMapLatest { (orgId, timeFrame) ->
        salesOrderRepository.getAllOrdersByOrg(orgId)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val products: StateFlow<List<Product>> = tenantState.flatMapLatest { state ->
        productRepository.getProducts(state.activeOrgId)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val expenses: StateFlow<List<Expense>> = tenantState.flatMapLatest { state ->
        expenseRepository.getExpenses(state.activeOrgId)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val purchases: StateFlow<List<Purchase>> = tenantState.flatMapLatest { state ->
        purchaseRepository.getPurchases(state.activeOrgId)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val customers: StateFlow<List<Customer>> = tenantState.flatMapLatest { state ->
        customerRepository.getCustomers(state.activeOrgId)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _customDateRange = MutableStateFlow<Pair<Long, Long>?>(null)
    val customDateRange: StateFlow<Pair<Long, Long>?> = _customDateRange.asStateFlow()

    private val _selectedKardexProductId = MutableStateFlow<String?>(null)
    val selectedKardexProductId: StateFlow<String?> = _selectedKardexProductId.asStateFlow()

    fun selectKardexProduct(productId: String?) {
        _selectedKardexProductId.value = productId
    }

    fun selectTab(tab: ReportTab) {
        _selectedTab.value = tab
    }

    fun selectTimeFrame(timeFrame: ReportTimeFrame) {
        _selectedTimeFrame.value = timeFrame
    }

    fun setCustomDateRange(startMillis: Long, endMillis: Long) {
        _customDateRange.value = Pair(startMillis, endMillis)
        _selectedTimeFrame.value = ReportTimeFrame.CUSTOM
    }

    fun clearSnackbarMessage() {
        _snackbarMessage.value = null
    }

    private fun isTimestampInTimeFrame(timestamp: Long, timeFrame: ReportTimeFrame): Boolean {
        if (timestamp <= 0) return true
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance()

        return when (timeFrame) {
            ReportTimeFrame.TODAY -> {
                val startOfToday = cal.apply {
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
                timestamp >= startOfToday
            }
            ReportTimeFrame.LAST_7_DAYS -> timestamp >= (now - 7L * 24 * 60 * 60 * 1000)
            ReportTimeFrame.THIS_MONTH -> {
                val startOfMonth = cal.apply {
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
                timestamp >= startOfMonth
            }
            ReportTimeFrame.LAST_3_MONTHS -> timestamp >= (now - 90L * 24 * 60 * 60 * 1000)
            ReportTimeFrame.ALL_TIME -> true
            ReportTimeFrame.CUSTOM -> {
                val range = _customDateRange.value
                if (range != null) {
                    val (start, end) = range
                    val endOfDay = end + 24L * 60 * 60 * 1000 - 1
                    timestamp in start..endOfDay
                } else true
            }
        }
    }

    /** بازهٔ میلادی [from, to] برای گزارش مدل جدید. */
    private fun rangeFor(timeFrame: ReportTimeFrame): Pair<Long, Long> {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance()
        val start = when (timeFrame) {
            ReportTimeFrame.TODAY -> cal.apply {
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            ReportTimeFrame.LAST_7_DAYS -> now - 7L * 24 * 60 * 60 * 1000
            ReportTimeFrame.THIS_MONTH -> cal.apply {
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            ReportTimeFrame.LAST_3_MONTHS -> now - 90L * 24 * 60 * 60 * 1000
            ReportTimeFrame.ALL_TIME -> 0L
            ReportTimeFrame.CUSTOM -> _customDateRange.value?.first ?: 0L
        }
        val end = if (timeFrame == ReportTimeFrame.CUSTOM) (_customDateRange.value?.second?.plus(24L * 60 * 60 * 1000 - 1) ?: now) else now
        return start to end
    }

    // Filtered Report Data
    val filteredOrders: StateFlow<List<SalesOrder>> = combine(salesOrders, _selectedTimeFrame, _customDateRange) { list, frame, _ ->
        list.filter { isTimestampInTimeFrame(it.createdAt, frame) }
    }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5000), initialValue = emptyList())

    val filteredExpenses: StateFlow<List<Expense>> = combine(expenses, _selectedTimeFrame) { list, frame ->
        list.filter { isTimestampInTimeFrame(if (it.occurredOn > 0L) it.occurredOn else it.createdAt, frame) }
    }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5000), initialValue = emptyList())

    /**
     * تنها خریدهایی که واقعاً وارد انبار شده‌اند (`RECEIVED`) در گزارش‌ها و محاسبات مالی لحاظ می‌شوند؛
     * خریدهای ردشده (`REJECTED`)، لغوشده (`CANCELLED`) یا در انتظار تایید (`ORDERED`) از گزارش کنار گذاشته می‌شوند.
     */
    val filteredPurchases: StateFlow<List<Purchase>> = combine(purchases, _selectedTimeFrame, _customDateRange) { list, frame, _ ->
        list.filter { purchase ->
            purchase.status.equals("RECEIVED", ignoreCase = true) &&
                isTimestampInTimeFrame(purchase.createdAt, frame)
        }
    }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5000), initialValue = emptyList())

    /** سود روی مدل جدید (`sales_invoices` + `expenses.occurredOn`) — منبع اصلی گزارش. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val liveProfitReport: StateFlow<ProfitReport?> = combine(tenantState, _selectedTimeFrame, _customDateRange) { state, frame, _ ->
        state.activeOrgId to rangeFor(frame)
    }.flatMapLatest { (orgId, range) ->
        flow {
            emit(
                if (orgId.isBlank()) null
                else accountingReportRepository.profit(orgId, range.first, range.second)
            )
        }
    }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5000), initialValue = null)

    val comprehensiveData: StateFlow<ComprehensiveReportData> = combine(
        filteredOrders,
        filteredExpenses,
        filteredPurchases,
        products,
        liveProfitReport
    ) { flows ->
        @Suppress("UNCHECKED_CAST")
        val ordersList = flows[0] as List<SalesOrder>
        @Suppress("UNCHECKED_CAST")
        val expensesList = flows[1] as List<Expense>
        @Suppress("UNCHECKED_CAST")
        val purchasesList = flows[2] as List<Purchase>
        @Suppress("UNCHECKED_CAST")
        val productList = flows[3] as List<Product>
        val live = flows[4] as ProfitReport?

        val totalRevenue = ordersList.sumOf { it.totalAmount }
        val costByProductId = productList.associate { it.id to MoneyAdapter.toLong(it.costPrice) }
        val soldLines = ordersList.flatMap { order ->
            order.items.map { CostLine(productId = it.productId, quantity = it.baseQuantity) }
        }
        val cogsResult = ProfitMath.cogs(soldLines, costByProductId)
        val totalCogs = MoneyAdapter.toDouble(cogsResult.cogsToman)

        val totalExpensesAmount = expensesList.sumOf { it.amount }
        val totalPurchasesAmount = purchasesList.sumOf { it.totalAmount }
        val revenueToman = MoneyAdapter.toLong(totalRevenue)
        val expensesToman = MoneyAdapter.toLong(totalExpensesAmount)

        val grossProfit = MoneyAdapter.toDouble(ProfitMath.grossProfit(revenueToman, cogsResult.cogsToman))
        val netProfit = MoneyAdapter.toDouble(
            ProfitMath.netProfit(revenueToman, cogsResult.cogsToman, expensesToman)
        )
        val ordersCount = ordersList.size

        val liveExpenseDbl = live?.expenses?.let { MoneyAdapter.toDouble(it) } ?: 0.0
        val effectiveExpenses = if (liveExpenseDbl > 0.0) liveExpenseDbl else totalExpensesAmount

        val totalRev = if (live != null && (live.grossSales > 0L || live.cogs > 0L || live.expenses > 0L)) MoneyAdapter.toDouble(live.grossSales) else totalRevenue
        val totalCost = if (live != null && (live.grossSales > 0L || live.cogs > 0L || live.expenses > 0L)) MoneyAdapter.toDouble(live.cogs) else totalCogs
        val grossProf = if (live != null && (live.grossSales > 0L || live.cogs > 0L || live.expenses > 0L)) MoneyAdapter.toDouble(live.grossProfit) else grossProfit
        val effExpenses = if (live != null && (live.grossSales > 0L || live.cogs > 0L || live.expenses > 0L)) effectiveExpenses else totalExpensesAmount

        ComprehensiveReportData(
            totalRevenue = totalRev,
            totalCogs = totalCost,
            grossProfit = grossProf,
            totalExpenses = effExpenses,
            totalPurchases = totalPurchasesAmount,
            cumulativeExpenses = effExpenses + totalPurchasesAmount,
            netProfit = grossProf - effExpenses,
            totalOrdersCount = ordersCount,
            averageOrderValue = if (ordersCount > 0) totalRev / ordersCount else 0.0,
            hasEstimatedCost = !cogsResult.isComplete,
            unpricedItemsCount = cogsResult.unpricedLines
        )
    }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5000), initialValue = ComprehensiveReportData())

    /** گزارش موجودی و سفارش (پوشش روز، پیشنهاد خرید، کالای راکد). */
    @OptIn(ExperimentalCoroutinesApi::class)
    val stockReport: StateFlow<List<StockReportRow>> = tenantState.flatMapLatest { state ->
        flow {
            emit(
                if (state.activeOrgId.isBlank()) emptyList()
                else accountingReportRepository.stock(System.currentTimeMillis(), 7)
            )
        }
    }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5000), initialValue = emptyList())

    /** سود هر کالا در بازهٔ انتخابی — روی مدل جدید. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val productReport: StateFlow<List<ProductReportRow>> =
        combine(tenantState, _selectedTimeFrame, _customDateRange) { state, frame, _ ->
            state.activeOrgId to rangeFor(frame)
        }.flatMapLatest { (orgId, range) ->
            flow {
                emit(
                    if (orgId.isBlank()) emptyList()
                    else accountingReportRepository.products(range.first, range.second)
                )
            }
        }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5000), initialValue = emptyList())

    val kardexData: StateFlow<KardexReportData> = combine(
        salesOrders,
        purchases,
        products,
        _selectedTimeFrame,
        _selectedKardexProductId
    ) { flows ->
        @Suppress("UNCHECKED_CAST")
        val orders = flows[0] as List<SalesOrder>
        @Suppress("UNCHECKED_CAST")
        val purchaseList = flows[1] as List<Purchase>
        @Suppress("UNCHECKED_CAST")
        val productList = flows[2] as List<Product>
        val frame = flows[3] as ReportTimeFrame
        val selectedProdId = flows[4] as String?

        val (fromTime, toTime) = rangeFor(frame)
        val productMap = productList.associateBy { it.id }

        val rawEntries = mutableListOf<KardexEntry>()

        // 1. Inward Entries from Received Purchases
        purchaseList.filter { it.status == "RECEIVED" && it.createdAt in fromTime..toTime }.forEach { purchase ->
            purchase.items.forEach { item ->
                if (selectedProdId == null || item.productId == selectedProdId) {
                    val prod = productMap[item.productId]
                    val pName = prod?.name ?: item.productName
                    val pSku = prod?.sku ?: ""
                    rawEntries.add(
                        KardexEntry(
                            id = "pur_${purchase.id}_${item.productId}",
                            timestamp = purchase.createdAt,
                            dateShamsi = PersianFormatter.formatShamsiDateTime(purchase.createdAt),
                            productId = item.productId,
                            productName = pName,
                            sku = pSku,
                            unit = item.unit.ifBlank { prod?.unit.orEmpty() },
                            type = KardexType.PURCHASE,
                            referenceNumber = purchase.purchaseNumber,
                            partyName = purchase.supplierName.ifBlank { "تامین‌کننده" },
                            inwardQty = item.baseQuantity,
                            inwardUnitCost = item.unitCost,
                            inwardTotalCost = item.totalCost
                        )
                    )
                }
            }
        }

        // 2. Outward Entries from Sales Orders
        orders.filter { it.fulfillmentStatus != com.braveboy.resto.data.model.FulfillmentStatus.CANCELLED && it.createdAt in fromTime..toTime }.forEach { order ->
            order.items.forEach { item ->
                if (selectedProdId == null || item.productId == selectedProdId) {
                    val prod = productMap[item.productId]
                    val pName = prod?.name ?: item.productName
                    val pSku = prod?.sku ?: ""
                    rawEntries.add(
                        KardexEntry(
                            id = "ord_${order.id}_${item.productId}",
                            timestamp = order.createdAt,
                            dateShamsi = PersianFormatter.formatShamsiDateTime(order.createdAt),
                            productId = item.productId,
                            productName = pName,
                            sku = pSku,
                            unit = item.unit.ifBlank { prod?.unit.orEmpty() },
                            type = KardexType.SALE,
                            referenceNumber = order.orderNumber,
                            partyName = order.customerName.ifBlank { "مشتری حضوری" },
                            outwardQty = item.baseQuantity,
                            outwardUnitPrice = item.unitPrice,
                            outwardTotalRevenue = item.totalPrice
                        )
                    )
                }
            }
        }

        val sortedEntries = rawEntries.sortedBy { it.timestamp }

        val entriesWithBalance = if (selectedProdId != null) {
            var runningStock = 0.0
            sortedEntries.map { entry ->
                runningStock += entry.inwardQty - entry.outwardQty
                entry.copy(balanceAfter = runningStock)
            }
        } else {
            sortedEntries
        }

        val totalInQty = sortedEntries.sumOf { it.inwardQty }
        val totalInValue = sortedEntries.sumOf { it.inwardTotalCost }
        val avgInCost = if (totalInQty > 0.0) totalInValue / totalInQty else 0.0

        val totalOutQty = sortedEntries.sumOf { it.outwardQty }
        val totalOutValue = sortedEntries.sumOf { it.outwardTotalRevenue }
        val avgOutPrice = if (totalOutQty > 0.0) totalOutValue / totalOutQty else 0.0

        KardexReportData(
            selectedProductId = selectedProdId,
            totalInwardQty = totalInQty,
            totalInwardValue = totalInValue,
            avgInwardUnitCost = avgInCost,
            totalOutwardQty = totalOutQty,
            totalOutwardValue = totalOutValue,
            avgOutwardUnitPrice = avgOutPrice,
            netQtyChange = totalInQty - totalOutQty,
            entries = entriesWithBalance
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = KardexReportData()
    )

    val salesData: StateFlow<SalesReportData> = combine(filteredOrders, _selectedTimeFrame) { ordersList, _ ->
        val totalRevenue = ordersList.sumOf { it.totalAmount }
        val count = ordersList.size
        val avg = if (count > 0) totalRevenue / count else 0.0

        val channelMap = mutableMapOf<String, Double>()
        val paymentMap = mutableMapOf<String, Double>()

        for (order in ordersList) {
            val chTitle = SalesChannel.fromCode(order.source).titleFa
            channelMap[chTitle] = (channelMap[chTitle] ?: 0.0) + order.totalAmount

            val payTitle = order.paymentMethod.displayName
            paymentMap[payTitle] = (paymentMap[payTitle] ?: 0.0) + order.totalAmount
        }

        SalesReportData(
            totalRevenue = totalRevenue,
            totalOrdersCount = count,
            averageOrderValue = avg,
            channelBreakdown = channelMap,
            paymentMethodBreakdown = paymentMap,
            orders = ordersList
        )
    }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5000), initialValue = SalesReportData())

    val inventoryData: StateFlow<InventoryReportData> = combine(products, tenantState) { productList, state ->
        val productTypes = productList.size
        var physicalUnits = 0.0
        var totalValue = 0.0
        var lowStock = 0

        for (p in productList) {
            val stock = if (state.activeWarehouseId.isNotBlank()) p.getStockForWarehouse(state.activeWarehouseId) else p.getTotalStock()
            physicalUnits += stock
            totalValue += (stock * p.costPrice)
            if (stock in 0.0..5.0) lowStock++
        }

        InventoryReportData(
            totalProductTypesCount = productTypes,
            totalPhysicalStockUnits = physicalUnits,
            totalInventoryValue = totalValue,
            lowStockCount = lowStock,
            products = productList
        )
    }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5000), initialValue = InventoryReportData())

    val expensesData: StateFlow<ExpensesReportData> = combine(filteredExpenses, _selectedTimeFrame) { list, _ ->
        val total = list.sumOf { it.amount }
        val catMap = mutableMapOf<String, Double>()
        for (e in list) {
            catMap[e.category] = (catMap[e.category] ?: 0.0) + e.amount
        }
        ExpensesReportData(
            totalExpenses = total,
            categoryBreakdown = catMap,
            expenses = list
        )
    }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5000), initialValue = ExpensesReportData())

    val purchasesData: StateFlow<PurchasesReportData> = combine(filteredPurchases, _selectedTimeFrame) { list, _ ->
        val total = list.sumOf { it.totalAmount }
        val suppMap = mutableMapOf<String, Double>()
        for (p in list) {
            suppMap[p.supplierName] = (suppMap[p.supplierName] ?: 0.0) + p.totalAmount
        }
        PurchasesReportData(
            totalPurchasesValue = total,
            totalPurchaseOrdersCount = list.size,
            supplierBreakdown = suppMap,
            purchases = list
        )
    }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5000), initialValue = PurchasesReportData())

    val customersData: StateFlow<CustomersReportData> = combine(customers, _selectedTimeFrame) { list, _ ->
        val totalSpent = list.sumOf { it.totalPurchases }
        val totalPoints = list.sumOf { it.loyaltyPoints }
        CustomersReportData(
            totalCustomersCount = list.size,
            totalCustomerSpentValue = totalSpent,
            totalLoyaltyPoints = totalPoints,
            customers = list
        )
    }.stateIn(scope = viewModelScope, started = SharingStarted.WhileSubscribed(5000), initialValue = CustomersReportData())

    // EXPORT HANDLERS
    fun exportReportToPdf(context: Context, onFileReady: (File) -> Unit) {
        viewModelScope.launch {
            val tab = _selectedTab.value
            val tf = _selectedTimeFrame.value
            val timeFrameStr = tf.labelFa
            val cUnit = tenantPreferences?.currencyUnit?.firstOrNull() ?: "تومان"

            val file = when (tab) {
                ReportTab.COMPREHENSIVE -> {
                    val comp = comprehensiveData.value
                    ReportExportManager.exportToPdf(
                        context = context,
                        fileName = "Resto_Profit_Loss_Report_${System.currentTimeMillis()}",
                        title = "گزارش جامع سود و زیان (P&L)",
                        subtitle = "بازه زمانی: $timeFrameStr | تاریخ صدور: ${PersianFormatter.toPersianDigits(System.currentTimeMillis().toString().takeLast(6))}",
                        metricsSummary = listOf(
                            "فروش کل" to "${PersianFormatter.formatTomans(comp.totalRevenue)} $cUnit",
                            "سود ناخالص" to "${PersianFormatter.formatTomans(comp.grossProfit)} $cUnit",
                            "کل هزینه‌ها" to "${PersianFormatter.formatTomans(comp.totalExpenses)} $cUnit",
                            "سود خالص" to "${PersianFormatter.formatTomans(comp.netProfit)} $cUnit"
                        ),
                        tableHeaders = listOf("عنوان شاخص مالی", "مبلغ ($cUnit)"),
                        tableRows = listOf(
                            listOf("درآمد کل فروش (Revenue)", PersianFormatter.formatTomans(comp.totalRevenue)),
                            listOf("قیمت تمام‌شده کالاهای فروخته‌شده (COGS)", PersianFormatter.formatTomans(comp.totalCogs)),
                            listOf("سود ناخالص (Gross Profit)", PersianFormatter.formatTomans(comp.grossProfit)),
                            listOf("هزینه‌های جاری و عملیاتی (Expenses)", PersianFormatter.formatTomans(comp.totalExpenses)),
                            listOf("خرید و تامین کالا از تامین‌کنندگان (Purchases)", PersianFormatter.formatTomans(comp.totalPurchases)),
                            listOf("هزینه تجمعی کل (جاری + خرید کالا)", PersianFormatter.formatTomans(comp.cumulativeExpenses)),
                            listOf("سود خالص عملیاتی (Net Profit)", PersianFormatter.formatTomans(comp.netProfit)),
                            listOf("تعداد کل سفارش‌های ثبت‌شده", PersianFormatter.toPersianDigits(comp.totalOrdersCount)),
                            listOf("میانگین درآمد هر سفارش", PersianFormatter.formatTomans(comp.averageOrderValue))
                        )
                    )
                }
                ReportTab.SALES -> {
                    val sales = salesData.value
                    ReportExportManager.exportToPdf(
                        context = context,
                        fileName = "Resto_Sales_Report_${System.currentTimeMillis()}",
                        title = "گزارش فروش و سفارشات",
                        subtitle = "بازه زمانی: $timeFrameStr | تعداد کل سفارش‌ها: ${PersianFormatter.toPersianDigits(sales.totalOrdersCount)}",
                        metricsSummary = listOf(
                            "مجموع فروش" to "${PersianFormatter.formatTomans(sales.totalRevenue)} $cUnit",
                            "تعداد سفارش" to PersianFormatter.toPersianDigits(sales.totalOrdersCount),
                            "میانگین هر فاکتور" to "${PersianFormatter.formatTomans(sales.averageOrderValue)} $cUnit"
                        ),
                        tableHeaders = listOf("شماره سفارش", "نام مشتری", "کانال فروش", "پرداخت", "مبلغ کل"),
                        tableRows = sales.orders.map { o ->
                            listOf(
                                o.orderNumber,
                                o.customerName,
                                SalesChannel.fromCode(o.source).titleFa,
                                o.paymentMethod.displayName,
                                PersianFormatter.formatTomans(o.totalAmount)
                            )
                        }
                    )
                }
                ReportTab.KARDEX -> {
                    val kar = kardexData.value
                    ReportExportManager.exportToPdf(
                        context = context,
                        fileName = "Resto_Stock_Kardex_Report_${System.currentTimeMillis()}",
                        title = "گزارش کاردکس کالا و انبار",
                        subtitle = "بازه زمانی: $timeFrameStr | تعداد تراکنش‌ها: ${PersianFormatter.toPersianDigits(kar.entries.size)}",
                        metricsSummary = listOf(
                            "مجموع ورود (تامین)" to "${PersianFormatter.toPersianDigits(kar.totalInwardQty)} عدد (${PersianFormatter.formatTomans(kar.totalInwardValue)} $cUnit)",
                            "مجموع خروج (فروش)" to "${PersianFormatter.toPersianDigits(kar.totalOutwardQty)} عدد (${PersianFormatter.formatTomans(kar.totalOutwardValue)} $cUnit)",
                            "خالص تغییرات" to "${PersianFormatter.toPersianDigits(kar.netQtyChange)} عدد"
                        ),
                        tableHeaders = listOf("نوع تراکنش", "شماره سند", "نام کالا", "طرف حساب", "ورودی", "خروجی", "تاریخ"),
                        tableRows = kar.entries.map { e ->
                            listOf(
                                e.type.labelFa,
                                e.referenceNumber,
                                e.productName,
                                e.partyName,
                                if (e.type.isInward) "${PersianFormatter.toPersianDigits(e.inwardQty)} عدد" else "-",
                                if (!e.type.isInward) "${PersianFormatter.toPersianDigits(e.outwardQty)} عدد" else "-",
                                e.dateShamsi
                            )
                        }
                    )
                }
                ReportTab.INVENTORY -> {
                    val inv = inventoryData.value
                    ReportExportManager.exportToPdf(
                        context = context,
                        fileName = "Resto_Inventory_Assets_Report_${System.currentTimeMillis()}",
                        title = "گزارش موجودی و دارایی انبار",
                        subtitle = "بازه زمانی: $timeFrameStr | تعداد کل عناوین کالا: ${PersianFormatter.toPersianDigits(inv.totalProductTypesCount)}",
                        metricsSummary = listOf(
                            "ارزش کل دارایی انبار" to "${PersianFormatter.formatTomans(inv.totalInventoryValue)} $cUnit",
                            "مجموع فیزیکی کالا" to "${PersianFormatter.toPersianDigits(inv.totalPhysicalStockUnits)} عدد",
                            "کالاهای رو به اتمام" to PersianFormatter.toPersianDigits(inv.lowStockCount)
                        ),
                        tableHeaders = listOf("کد SKU", "نام محصول", "دسته‌بندی", "موجودی کل", "قیمت خرید", "ارزش موجودی"),
                        tableRows = inv.products.map { p ->
                            val totalStock = p.getTotalStock()
                            listOf(
                                p.sku,
                                p.name,
                                p.category,
                                PersianFormatter.toPersianDigits(totalStock),
                                PersianFormatter.formatTomans(p.costPrice),
                                PersianFormatter.formatTomans(totalStock * p.costPrice)
                            )
                        }
                    )
                }
                ReportTab.EXPENSES -> {
                    val exp = expensesData.value
                    ReportExportManager.exportToPdf(
                        context = context,
                        fileName = "Resto_Expenses_Report_${System.currentTimeMillis()}",
                        title = "گزارش هزینه‌های جاری و عملیاتی",
                        subtitle = "بازه زمانی: $timeFrameStr | کل هزینه‌ها: ${PersianFormatter.formatTomans(exp.totalExpenses)} $cUnit",
                        metricsSummary = listOf(
                            "مجموع هزینه‌ها" to "${PersianFormatter.formatTomans(exp.totalExpenses)} $cUnit",
                            "تعداد ثبت هزینه" to PersianFormatter.toPersianDigits(exp.expenses.size)
                        ),
                        tableHeaders = listOf("دسته‌بندی", "توضیحات", "روش پرداخت", "مبلغ ($cUnit)"),
                        tableRows = exp.expenses.map { e ->
                            listOf(
                                e.category,
                                e.notes.ifBlank { "-" },
                                e.paymentMethod,
                                PersianFormatter.formatTomans(e.amount)
                            )
                        }
                    )
                }
                ReportTab.PURCHASES -> {
                    val pur = purchasesData.value
                    ReportExportManager.exportToPdf(
                        context = context,
                        fileName = "Resto_Purchases_Report_${System.currentTimeMillis()}",
                        title = "گزارش خریدهای انبار و تامین‌کنندگان",
                        subtitle = "بازه زمانی: $timeFrameStr | کل فاکتورها: ${PersianFormatter.toPersianDigits(pur.totalPurchaseOrdersCount)}",
                        metricsSummary = listOf(
                            "مجموع خریدهای انبار" to "${PersianFormatter.formatTomans(pur.totalPurchasesValue)} $cUnit",
                            "تعداد سفارش خرید" to PersianFormatter.toPersianDigits(pur.totalPurchaseOrdersCount)
                        ),
                        tableHeaders = listOf("شماره خرید", "نام تامین‌کننده", "وضعیت سفارش", "پرداخت", "مبلغ کل"),
                        tableRows = pur.purchases.map { p ->
                            listOf(
                                p.purchaseNumber,
                                p.supplierName,
                                p.status,
                                p.paymentStatus,
                                PersianFormatter.formatTomans(p.totalAmount)
                            )
                        }
                    )
                }
                ReportTab.CUSTOMERS -> {
                    val cust = customersData.value
                    ReportExportManager.exportToPdf(
                        context = context,
                        fileName = "Resto_Customers_CRM_Report_${System.currentTimeMillis()}",
                        title = "گزارش مشتریان و باشگاه مشتریان",
                        subtitle = "تعداد کل مشتریان: ${PersianFormatter.toPersianDigits(cust.totalCustomersCount)}",
                        metricsSummary = listOf(
                            "حجم خرید مشتریان" to "${PersianFormatter.formatTomans(cust.totalCustomerSpentValue)} $cUnit",
                            "تعداد کل مشتریان" to PersianFormatter.toPersianDigits(cust.totalCustomersCount),
                            "مجموع امتیازات" to PersianFormatter.toPersianDigits(cust.totalLoyaltyPoints)
                        ),
                        tableHeaders = listOf("نام مشتری", "شماره تماس", "مجموع خریدهای مشتری", "امتیاز باشگاه"),
                        tableRows = cust.customers.map { c ->
                            listOf(
                                c.name,
                                c.phone.ifBlank { "-" },
                                PersianFormatter.formatTomans(c.totalPurchases),
                                PersianFormatter.toPersianDigits(c.loyaltyPoints)
                            )
                        }
                    )
                }
            }

            if (file != null) {
                _snackbarMessage.value = "فایل PDF با موفقیت ذخیره شد: ${file.name}"
                onFileReady(file)
            } else {
                _snackbarMessage.value = "خطا در ایجاد فایل PDF"
            }
        }
    }

    fun exportReportToCsv(context: Context, onFileReady: (File) -> Unit) {
        viewModelScope.launch {
            val tab = _selectedTab.value
            val tf = _selectedTimeFrame.value
            val cUnit = tenantPreferences?.currencyUnit?.firstOrNull() ?: "تومان"

            val (fileName, csvContent) = when (tab) {
                ReportTab.COMPREHENSIVE -> {
                    val comp = comprehensiveData.value
                    val sb = StringBuilder()
                    sb.append("عنوان شاخص,مبلغ به $cUnit\n")
                    sb.append("درآمد کل فروش,${comp.totalRevenue}\n")
                    sb.append("قیمت تمام‌شده کالاهای فروخته‌شده (COGS),${comp.totalCogs}\n")
                    sb.append("سود ناخالص,${comp.grossProfit}\n")
                    sb.append("هزینه‌های جاری,${comp.totalExpenses}\n")
                    sb.append("سود خالص عملیاتی,${comp.netProfit}\n")
                    sb.append("تعداد سفارشات,${comp.totalOrdersCount}\n")
                    sb.append("میانگین هر سفارش,${comp.averageOrderValue}\n")
                    Pair("Resto_P_and_L_${tf.name}", sb.toString())
                }
                ReportTab.SALES -> {
                    val sales = salesData.value
                    val sb = StringBuilder()
                    sb.append("شماره سفارش,نام مشتری,کانال فروش,روش پرداخت,مبلغ کل $cUnit\n")
                    sales.orders.forEach { o ->
                        sb.append("${o.orderNumber},${o.customerName},${SalesChannel.fromCode(o.source).titleFa},${o.paymentMethod.displayName},${o.totalAmount}\n")
                    }
                    Pair("Resto_Sales_Report_${tf.name}", sb.toString())
                }
                ReportTab.KARDEX -> {
                    val kar = kardexData.value
                    val sb = StringBuilder()
                    sb.append("نوع تراکنش,شماره سند,نام کالا,طرف حساب,ورودی,قیمت ورودی,خروجی,قیمت خروجی,تاریخ\n")
                    kar.entries.forEach { e ->
                        sb.append("${e.type.labelFa},${e.referenceNumber},${e.productName},${e.partyName},${e.inwardQty},${e.inwardUnitCost},${e.outwardQty},${e.outwardUnitPrice},${e.dateShamsi}\n")
                    }
                    Pair("Resto_Kardex_${tf.name}", sb.toString())
                }
                ReportTab.INVENTORY -> {
                    val inv = inventoryData.value
                    val sb = StringBuilder()
                    sb.append("کد SKU,نام کالا,دسته‌بندی,موجودی کل,قیمت خرید $cUnit,ارزش کل $cUnit\n")
                    inv.products.forEach { p ->
                        val stock = p.getTotalStock()
                        sb.append("${p.sku},${p.name},${p.category},$stock,${p.costPrice},${stock * p.costPrice}\n")
                    }
                    Pair("Resto_Inventory_Assets_${tf.name}", sb.toString())
                }
                ReportTab.EXPENSES -> {
                    val exp = expensesData.value
                    val sb = StringBuilder()
                    sb.append("دسته‌بندی,توضیحات,روش پرداخت,مبلغ $cUnit\n")
                    exp.expenses.forEach { e ->
                        sb.append("${e.category},${e.notes},${e.paymentMethod},${e.amount}\n")
                    }
                    Pair("Resto_Expenses_Report_${tf.name}", sb.toString())
                }
                ReportTab.PURCHASES -> {
                    val pur = purchasesData.value
                    val sb = StringBuilder()
                    sb.append("شماره فاکتور خرید,نام تامین‌کننده,وضعیت سفارش,وضعیت پرداخت,مبلغ کل $cUnit\n")
                    pur.purchases.forEach { p ->
                        sb.append("${p.purchaseNumber},${p.supplierName},${p.status},${p.paymentStatus},${p.totalAmount}\n")
                    }
                    Pair("Resto_Purchases_Report_${tf.name}", sb.toString())
                }
                ReportTab.CUSTOMERS -> {
                    val cust = customersData.value
                    val sb = StringBuilder()
                    sb.append("نام مشتری,شماره تماس,آدرس,مجموع خریدها $cUnit,امتیاز باشگاه\n")
                    cust.customers.forEach { c ->
                        sb.append("${c.name},${c.phone},${c.address},${c.totalPurchases},${c.loyaltyPoints}\n")
                    }
                    Pair("Resto_Customers_CRM_${tf.name}", sb.toString())
                }
            }

            val file = ReportExportManager.exportToCsv(context, fileName, csvContent)
            if (file != null) {
                _snackbarMessage.value = "فایل CSV/اکسل با موفقیت ذخیره شد: ${file.name}"
                onFileReady(file)
            } else {
                _snackbarMessage.value = "خطا در ایجاد فایل CSV"
            }
        }
    }

    class Factory(
        private val tenantRepository: TenantRepository,
        private val salesOrderRepository: SalesOrderRepository,
        private val productRepository: ProductRepository,
        private val expenseRepository: ExpenseRepository,
        private val purchaseRepository: PurchaseRepository,
        private val customerRepository: CustomerRepository,
        private val accountingReportRepository: AccountingReportRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ReportsViewModel(
                tenantRepository,
                salesOrderRepository,
                productRepository,
                expenseRepository,
                purchaseRepository,
                customerRepository,
                accountingReportRepository
            ) as T
        }
    }
}
