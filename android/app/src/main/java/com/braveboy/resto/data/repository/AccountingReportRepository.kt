package com.braveboy.resto.data.repository

import com.braveboy.resto.data.local.db.dao.ExpenseDao
import com.braveboy.resto.data.local.db.dao.PurchaseDao
import com.braveboy.resto.data.local.db.dao.PurchaseItemDao
import com.braveboy.resto.data.local.db.dao.SalesInvoiceDao
import com.braveboy.resto.data.local.db.dao.StockLayerDao
import com.braveboy.resto.domain.money.MoneyAdapter
import com.braveboy.resto.domain.report.ProductPurchaseAgg
import com.braveboy.resto.domain.report.ProductReportBuilder
import com.braveboy.resto.domain.report.ProductReportRow
import com.braveboy.resto.domain.report.ProductSalesAgg
import com.braveboy.resto.domain.report.ProfitInputs
import com.braveboy.resto.domain.report.ProfitReport
import com.braveboy.resto.domain.report.ProfitReportBuilder
import com.braveboy.resto.domain.report.StockAgg
import com.braveboy.resto.domain.report.StockReportBuilder
import com.braveboy.resto.domain.report.StockReportRow

/**
 * گزارش‌های حسابداری روی مدل جدید (بخش ۹ سند): منبع حقیقت، `sales_invoices`/`sales_lines`
 * و `expenses.occurredOn` است — نه `sales_orders` JSON.
 */
interface AccountingReportRepository {
    suspend fun profit(orgId: String, from: Long, to: Long): ProfitReport
    suspend fun products(from: Long, to: Long): List<ProductReportRow>
    suspend fun stock(now: Long, targetCoverDays: Int): List<StockReportRow>
}

class AccountingReportRepositoryImpl(
    private val salesInvoiceDao: SalesInvoiceDao,
    private val stockLayerDao: StockLayerDao,
    private val purchaseItemDao: PurchaseItemDao,
    private val purchaseDao: PurchaseDao,
    private val expenseDao: ExpenseDao
) : AccountingReportRepository {

    override suspend fun profit(orgId: String, from: Long, to: Long): ProfitReport {
        val totals = salesInvoiceDao.rangeTotals(from, to)
        val docDiscounts = salesInvoiceDao.docDiscountTotal(from, to)
        val expenses = MoneyAdapter.toLong(expenseDao.totalBetween(orgId, from, to))
        val inventoryLoss = stockLayerDao.lossBetween(from, to)
        val purchaseTotal = MoneyAdapter.toLong(purchaseDao.totalBetween(from, to))
        return ProfitReportBuilder.build(
            ProfitInputs(
                grossSales = totals.grossSales,
                lineDiscounts = totals.lineDiscounts,
                docDiscounts = docDiscounts,
                cogs = totals.cogs,
                expenses = expenses,
                inventoryLoss = inventoryLoss,
                purchaseTotal = purchaseTotal
            )
        )
    }

    override suspend fun products(from: Long, to: Long): List<ProductReportRow> =
        ProductReportBuilder.build(
            sales = salesInvoiceDao.productSalesTotals(from, to).map {
                ProductSalesAgg(
                    productId = it.productId,
                    qty = it.qty,
                    netRevenue = it.netRevenue,
                    discountTotal = it.discountTotal,
                    taxTotal = it.taxTotal,
                    cogs = it.cogs
                )
            },
            purchases = purchaseItemDao.productPurchaseTotals(from, to).map {
                ProductPurchaseAgg(
                    productId = it.productId,
                    qty = it.qty,
                    minCost = it.minCost,
                    maxCost = it.maxCost,
                    avgCost = it.avgCost
                )
            }
        )

    override suspend fun stock(now: Long, targetCoverDays: Int): List<StockReportRow> {
        val day = 24L * 60L * 60L * 1000L
        return StockReportBuilder.build(
            rows = stockLayerDao.stockReportRows(
                since30 = now - 30L * day,
                since60 = now - 60L * day
            ).map {
                StockAgg(
                    productId = it.productId,
                    stock = it.stock,
                    stockValue = it.stockValue,
                    qtySold30 = it.qtySold30,
                    qtySold60 = it.qtySold60
                )
            },
            targetCoverDays = targetCoverDays
        )
    }
}
