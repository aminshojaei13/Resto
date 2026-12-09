package com.braveboy.resto.data.repository

import com.braveboy.resto.data.local.db.dao.ExpenseDao
import com.braveboy.resto.data.local.db.dao.LedgerDao
import com.braveboy.resto.data.local.db.dao.ProductDao
import com.braveboy.resto.data.local.db.dao.SalesOrderDao
import com.braveboy.resto.data.local.db.entity.SalesOrderEntity
import com.braveboy.resto.data.local.db.entity.toEntity
import com.braveboy.resto.data.model.LedgerEntry
import com.braveboy.resto.data.model.MetricsSummary
import com.braveboy.resto.domain.money.MoneyAdapter
import com.braveboy.resto.domain.report.CostLine
import com.braveboy.resto.domain.report.ProfitMath
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.Calendar

interface LedgerRepository {
    fun getLedgerEntriesByStore(orgId: String, storeId: String): Flow<List<LedgerEntry>>
    fun getLedgerEntriesByOrg(orgId: String): Flow<List<LedgerEntry>>
    suspend fun recordEntry(entry: LedgerEntry)
    fun getMetricsSummary(orgId: String, storeId: String?): Flow<MetricsSummary>
}

class LedgerRepositoryImpl(
    private val ledgerDao: LedgerDao,
    private val salesOrderDao: SalesOrderDao,
    private val productDao: ProductDao,
    private val expenseDao: ExpenseDao
) : LedgerRepository {

    private fun deduplicateLedgerEntries(entries: List<LedgerEntry>): List<LedgerEntry> {
        val result = mutableListOf<LedgerEntry>()
        for (entry in entries) {
            val isDuplicate = result.any { existing ->
                existing.category == entry.category &&
                        existing.type == entry.type &&
                        kotlin.math.abs(existing.amount - entry.amount) < 0.01 &&
                        kotlin.math.abs(existing.createdAt - entry.createdAt) < 60_000L
            }
            if (!isDuplicate) {
                result.add(entry)
            }
        }
        return result
    }

    override fun getLedgerEntriesByStore(orgId: String, storeId: String): Flow<List<LedgerEntry>> {
        return ledgerDao.getLedgerEntriesByStore(orgId, storeId).map { entities ->
            val list = entities.map { it.toDomain() }
            deduplicateLedgerEntries(list)
        }
    }

    override fun getLedgerEntriesByOrg(orgId: String): Flow<List<LedgerEntry>> {
        return ledgerDao.getLedgerEntriesByOrg(orgId).map { entities ->
            val list = entities.map { it.toDomain() }
            deduplicateLedgerEntries(list)
        }
    }

    override suspend fun recordEntry(entry: LedgerEntry) {
        ledgerDao.insertLedgerEntry(entry.toEntity())
    }

    override fun getMetricsSummary(orgId: String, storeId: String?): Flow<MetricsSummary> {
        val ordersFlow = if (storeId != null) {
            salesOrderDao.getOrdersByStore(orgId, storeId)
        } else {
            salesOrderDao.getAllOrdersByOrg(orgId)
        }

        val productsFlow = productDao.getProductsByOrg(orgId)

        // منبع هزینه‌ها جدول هزینه‌هاست — همان منبعی که گزارش استفاده می‌کند.
        val expensesFlow = expenseDao.getExpensesByOrg(orgId).map { list ->
            if (storeId.isNullOrBlank()) list else list.filter { it.storeId == storeId }
        }

        return combine(ordersFlow, productsFlow, expensesFlow) { orders, products, expenses ->
            val cal = Calendar.getInstance()
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val startOfToday = cal.timeInMillis

            cal.set(Calendar.DAY_OF_MONTH, 1)
            val startOfThisMonth = cal.timeInMillis

            cal.add(Calendar.MONTH, -1)
            val startOfLastMonth = cal.timeInMillis

            val costByProductId = products.associate { it.id to MoneyAdapter.toLong(it.costPrice) }
            val cogsOf: (List<SalesOrderEntity>) -> Long = { list ->
                ProfitMath.cogs(
                    lines = list.flatMap { order ->
                        order.items.map {
                            CostLine(
                                productId = it.productId,
                                quantity = it.baseQuantity
                            )
                        }
                    },
                    costByProductId = costByProductId
                ).cogsToman
            }

            val totalRevenue = orders.sumOf { it.totalAmount }
            val todayOrders = orders.filter { it.createdAt >= startOfToday }
            val todayRevenue = todayOrders.sumOf { it.totalAmount }

            val thisMonthOrders = orders.filter { it.createdAt >= startOfThisMonth }
            val lastMonthOrders =
                orders.filter { it.createdAt >= startOfLastMonth && it.createdAt < startOfThisMonth }

            val thisMonthOrdersCount = thisMonthOrders.size
            val lastMonthOrdersCount = lastMonthOrders.size

            val ordersTrendPercent = if (lastMonthOrdersCount > 0) {
                ((thisMonthOrdersCount - lastMonthOrdersCount).toDouble() / lastMonthOrdersCount) * 100
            } else if (thisMonthOrdersCount > 0 || orders.isNotEmpty()) {
                100.0
            } else {
                0.0
            }

            val thisMonthRevenue = thisMonthOrders.sumOf { it.totalAmount }
            val lastMonthRevenue = lastMonthOrders.sumOf { it.totalAmount }

            val revenueTrendPercent = if (lastMonthRevenue > 0) {
                ((thisMonthRevenue - lastMonthRevenue) / lastMonthRevenue) * 100
            } else if (thisMonthRevenue > 0 || totalRevenue > 0) {
                100.0
            } else {
                0.0
            }

            val totalExpenses = expenses.sumOf { it.amount }

            // فرمول مشترک با گزارش: فروش − بهای تمام‌شده − هزینه‌های جاری
            val netProfit = MoneyAdapter.toDouble(
                ProfitMath.netProfit(
                    revenue = MoneyAdapter.toLong(totalRevenue),
                    cogs = cogsOf(orders),
                    operatingExpenses = MoneyAdapter.toLong(totalExpenses)
                )
            )

            val thisMonthExpenses =
                expenses.filter { it.createdAt >= startOfThisMonth }.sumOf { it.amount }
            val lastMonthExpenses = expenses
                .filter { it.createdAt >= startOfLastMonth && it.createdAt < startOfThisMonth }
                .sumOf { it.amount }

            val thisMonthNetProfit = MoneyAdapter.toDouble(
                ProfitMath.netProfit(
                    revenue = MoneyAdapter.toLong(thisMonthRevenue),
                    cogs = cogsOf(thisMonthOrders),
                    operatingExpenses = MoneyAdapter.toLong(thisMonthExpenses)
                )
            )
            val lastMonthNetProfit = MoneyAdapter.toDouble(
                ProfitMath.netProfit(
                    revenue = MoneyAdapter.toLong(lastMonthRevenue),
                    cogs = cogsOf(lastMonthOrders),
                    operatingExpenses = MoneyAdapter.toLong(lastMonthExpenses)
                )
            )

            val netProfitTrendPercent = if (lastMonthNetProfit > 0) {
                ((thisMonthNetProfit - lastMonthNetProfit) / lastMonthNetProfit) * 100
            } else if (thisMonthNetProfit > 0 || netProfit > 0) {
                100.0
            } else if (netProfit < 0) {
                -100.0
            } else {
                0.0
            }

            val totalInventoryItems = products.sumOf { it.toDomain().getTotalStock() }
            val totalInventoryValue =
                products.sumOf { it.toDomain().getTotalStock() * it.costPrice }
            val lowStockCount = products.count { it.toDomain().getTotalStock() < 10 }

            MetricsSummary(
                totalRevenue = totalRevenue,
                todayRevenue = todayRevenue,
                totalSalesCount = orders.size,
                todaySalesCount = todayOrders.size,
                totalExpenses = totalExpenses,
                netProfit = netProfit,
                totalInventoryItems = totalInventoryItems.toInt(),
                totalInventoryValue = totalInventoryValue,
                lowStockCount = lowStockCount,
                ordersTrendPercent = ordersTrendPercent,
                netProfitTrendPercent = netProfitTrendPercent,
                revenueTrendPercent = revenueTrendPercent
            )
        }
    }
}
