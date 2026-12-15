package com.braveboy.resto.domain

import com.braveboy.resto.data.model.AccountTransaction
import com.braveboy.resto.data.model.Cheque
import com.braveboy.resto.data.model.CreditDebt
import com.braveboy.resto.data.model.FulfillmentStatus
import com.braveboy.resto.data.model.PaymentMethod
import com.braveboy.resto.data.model.PaymentStatus
import com.braveboy.resto.data.model.Purchase
import com.braveboy.resto.data.model.SalesOrder
import com.braveboy.resto.domain.treasury.ChequeDirection
import com.braveboy.resto.domain.treasury.ChequeStatus
import com.braveboy.resto.domain.treasury.DebtDirection
import com.braveboy.resto.domain.treasury.DebtStatus
import com.braveboy.resto.domain.treasury.PartyAccountStatus
import com.braveboy.resto.domain.treasury.PartyStatementCalculator
import com.braveboy.resto.domain.treasury.PartyStatementTimeRange
import com.braveboy.resto.domain.treasury.PartyType
import com.braveboy.resto.domain.treasury.TransactionDirection
import com.braveboy.resto.domain.treasury.TransactionMethod
import com.braveboy.resto.domain.treasury.TransactionSourceType
import com.braveboy.resto.domain.treasury.TreasuryMath
import com.braveboy.resto.util.PersianFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PartyStatementCalculatorTest {

    private val day = TreasuryMath.DAY_MILLIS
    private val baseTime = 1_750_000_000_000L

    @Test
    fun `customer statement computes opening closing balances and avoids double counting cleared cheques`() {
        val custId = "cust_1"
        val ord1 = SalesOrder(
            id = "ord_1",
            orderNumber = "S-101",
            orgId = "org_1",
            storeId = "st_1",
            warehouseId = "wh_1",
            customerId = custId,
            customerName = "رستوران البرز",
            items = emptyList(),
            subtotal = 10_000_000.0,
            discountAmount = 0.0,
            taxAmount = 0.0,
            totalAmount = 10_000_000.0,
            paidAmount = 7_000_000.0,
            paymentMethod = PaymentMethod.MIXED,
            paymentStatus = PaymentStatus.PARTIAL,
            createdAt = baseTime
        )
        val ord2 = SalesOrder(
            id = "ord_2",
            orderNumber = "S-102",
            orgId = "org_1",
            storeId = "st_1",
            warehouseId = "wh_1",
            customerId = custId,
            customerName = "رستوران البرز",
            items = emptyList(),
            subtotal = 6_000_000.0,
            discountAmount = 0.0,
            taxAmount = 0.0,
            totalAmount = 6_000_000.0,
            paidAmount = 0.0,
            paymentMethod = PaymentMethod.CHEQUE,
            paymentStatus = PaymentStatus.PENDING,
            createdAt = baseTime + 10L * day
        )

        val txs = listOf(
            // پرداخت نقدی زمان ثبت سفارش ۱
            AccountTransaction(
                id = "tx_1",
                orgId = "org_1",
                storeId = "st_1",
                accountId = "acc_1",
                direction = TransactionDirection.IN,
                amount = 3_000_000L,
                method = TransactionMethod.CARD_TO_CARD,
                sourceType = TransactionSourceType.SALE,
                sourceId = "ord_1",
                partyType = PartyType.CUSTOMER,
                partyId = custId,
                occurredAt = baseTime + 1000L
            ),
            // تراکنش سیستمی ناشی از پاس شدن چک (نباید دوباره در تسویه شمرده شود)
            AccountTransaction(
                id = "tx_chq_clear",
                orgId = "org_1",
                storeId = "st_1",
                accountId = "acc_1",
                direction = TransactionDirection.IN,
                amount = 4_000_000L,
                method = TransactionMethod.CHEQUE_CLEAR,
                sourceType = TransactionSourceType.CHEQUE_CLEAR,
                sourceId = "chq_1",
                partyType = PartyType.CUSTOMER,
                partyId = custId,
                occurredAt = baseTime + 12L * day
            )
        )

        val cheques = listOf(
            Cheque(
                id = "chq_1",
                orgId = "org_1",
                storeId = "st_1",
                direction = ChequeDirection.RECEIVABLE,
                chequeNumber = "1001",
                partyType = PartyType.CUSTOMER,
                partyId = custId,
                partyName = "رستوران البرز",
                refType = "SALE_ORDER",
                refId = "ord_1",
                amount = 4_000_000L,
                issueDate = baseTime + 2000L,
                dueDate = baseTime + 12L * day,
                status = ChequeStatus.CLEARED,
                clearedAt = baseTime + 12L * day,
                clearedTransactionId = "tx_chq_clear"
            ),
            Cheque(
                id = "chq_2",
                orgId = "org_1",
                storeId = "st_1",
                direction = ChequeDirection.RECEIVABLE,
                chequeNumber = "1002",
                partyType = PartyType.CUSTOMER,
                partyId = custId,
                partyName = "رستوران البرز",
                refType = "SALE_ORDER",
                refId = "ord_2",
                amount = 4_000_000L,
                issueDate = baseTime + 10L * day + 2000L,
                dueDate = baseTime + 30L * day,
                status = ChequeStatus.PENDING
            ),
            Cheque(
                id = "chq_3",
                orgId = "org_1",
                storeId = "st_1",
                direction = ChequeDirection.RECEIVABLE,
                chequeNumber = "1003",
                partyType = PartyType.CUSTOMER,
                partyId = custId,
                partyName = "رستوران البرز",
                amount = 1_500_000L,
                issueDate = baseTime + 14L * day,
                dueDate = baseTime + 20L * day,
                status = ChequeStatus.BOUNCED
            )
        )

        val debts = listOf(
            CreditDebt(
                id = "debt_1",
                orgId = "org_1",
                storeId = "st_1",
                direction = DebtDirection.RECEIVABLE,
                partyType = PartyType.CUSTOMER,
                partyId = custId,
                partyName = "رستوران البرز",
                refType = "SALE_ORDER",
                refId = "ord_1",
                totalAmount = 3_000_000L,
                paidAmount = 0L,
                dueDate = baseTime + 40L * day,
                status = DebtStatus.OPEN,
                createdAt = baseTime
            )
        )

        // ۱. نمای کل زمان‌ها
        val full = PartyStatementCalculator.computePartyStatement(
            partyType = PartyType.CUSTOMER,
            partyId = custId,
            partyName = "رستوران البرز",
            fromMillis = 0L,
            toMillis = Long.MAX_VALUE,
            allTransactions = txs,
            allCheques = cheques,
            partyDebts = debts,
            allOrders = listOf(ord1, ord2),
            allPurchases = emptyList(),
            nowMillis = baseTime + 15L * day
        )

        assertEquals(0L, full.openingBalance)
        assertEquals(16_000_000L, full.overallSummary.totalInvoiced)
        assertEquals(3_000_000L, full.overallSummary.immediatePaid)
        assertEquals(4_000_000L, full.overallSummary.chequesCleared)
        // جمع تسویه‌شده قطعی = ۳ نقد + ۴ چک پاس‌شده = ۷ میلیون (بدون شمارش مضاعف CHEQUE_CLEAR)
        assertEquals(7_000_000L, full.overallSummary.actualSettled)
        assertEquals(9_000_000L, full.closingBalance)
        assertEquals(3, full.overallSummary.chequesTotalCount)
        assertEquals(1, full.overallSummary.chequesPendingCount)
        assertEquals(1, full.overallSummary.chequesClearedCount)
        assertEquals(1, full.overallSummary.chequesBouncedCount)
        assertEquals(PartyAccountStatus.BOUNCED_CHEQUE, full.overallSummary.statusType)

        // ۲. بازه زمانی بخش دوم (روز ۹ تا ۱۶):
        // قبل از روز ۹: فاکتور ۱ (۱۰M) ثبت شده و ۳M نقد دریافت شده => مانده ابتدای بازه = ۷M
        // داخل روز ۹..۱۶: فاکتور ۲ (۶M) + پاس شدن چک ۱ (۴M) => مانده پایان بازه = ۷M + ۶M - ۴M = ۹M
        val window = PartyStatementCalculator.computePartyStatement(
            partyType = PartyType.CUSTOMER,
            partyId = custId,
            partyName = "رستوران البرز",
            fromMillis = baseTime + 9L * day,
            toMillis = baseTime + 16L * day,
            allTransactions = txs,
            allCheques = cheques,
            partyDebts = debts,
            allOrders = listOf(ord1, ord2),
            allPurchases = emptyList(),
            nowMillis = baseTime + 15L * day
        )

        assertEquals(7_000_000L, window.openingBalance)
        assertEquals(6_000_000L, window.periodSummary.totalInvoiced)
        assertEquals(0L, window.periodSummary.immediatePaid)
        assertEquals(4_000_000L, window.periodSummary.chequesCleared)
        assertEquals(9_000_000L, window.closingBalance)
        assertEquals(2, window.periodSummary.chequesTotalCount) // chq_2 و chq_3 در این بازه صادر/دریافت شده‌اند
        assertEquals(window.closingBalance, window.timeline.last().runningBalanceAfter)
    }

    @Test
    fun `supplier statement includes endorsed customer cheques and excludes rejected purchases`() {
        val supId = "sup_1"
        val purchases = listOf(
            Purchase(
                id = "pur_1",
                purchaseNumber = "P-500",
                orgId = "org_1",
                storeId = "st_1",
                warehouseId = "wh_1",
                supplierId = supId,
                supplierName = "پخش بهار",
                items = emptyList(),
                totalAmount = 12_000_000.0,
                paidAmount = 7_000_000.0,
                status = "RECEIVED",
                createdAt = baseTime
            ),
            Purchase(
                id = "pur_rejected",
                purchaseNumber = "P-501",
                orgId = "org_1",
                storeId = "st_1",
                warehouseId = "wh_1",
                supplierId = supId,
                supplierName = "پخش بهار",
                items = emptyList(),
                totalAmount = 50_000_000.0,
                paidAmount = 0.0,
                status = "REJECTED",
                createdAt = baseTime + day
            )
        )
        val txs = listOf(
            AccountTransaction(
                id = "tx_sup_1",
                orgId = "org_1",
                storeId = "st_1",
                accountId = "acc_1",
                direction = TransactionDirection.OUT,
                amount = 2_000_000L,
                method = TransactionMethod.TRANSFER_SHABA,
                sourceType = TransactionSourceType.PURCHASE,
                sourceId = "pur_1",
                partyType = PartyType.SUPPLIER,
                partyId = supId,
                occurredAt = baseTime + 1000L
            )
        )
        // یک چک دریافتی از مشتری که به این تأمین‌کننده خرج شده است
        val cheques = listOf(
            Cheque(
                id = "chq_cust_endorsed",
                orgId = "org_1",
                storeId = "st_1",
                direction = ChequeDirection.RECEIVABLE,
                chequeNumber = "7788",
                partyType = PartyType.CUSTOMER,
                partyId = "cust_x",
                partyName = "آقای کریمی",
                amount = 5_000_000L,
                issueDate = baseTime + 2L * day,
                dueDate = baseTime + 20L * day,
                status = ChequeStatus.ENDORSED,
                endorsedToPartyId = supId,
                endorsedToPartyName = "پخش بهار",
                endorsedRefId = "pur_1"
            )
        )

        val stmt = PartyStatementCalculator.computePartyStatement(
            partyType = PartyType.SUPPLIER,
            partyId = supId,
            partyName = "پخش بهار",
            fromMillis = 0L,
            toMillis = Long.MAX_VALUE,
            allTransactions = txs,
            allCheques = cheques,
            partyDebts = emptyList(),
            allOrders = emptyList(),
            allPurchases = purchases,
            nowMillis = baseTime + 5L * day
        )

        assertEquals(12_000_000L, stmt.overallSummary.totalInvoiced)
        assertEquals(2_000_000L, stmt.overallSummary.immediatePaid)
        assertEquals(5_000_000L, stmt.overallSummary.chequesEndorsed)
        assertEquals(7_000_000L, stmt.overallSummary.actualSettled)
        assertEquals(5_000_000L, stmt.closingBalance)
        assertEquals(1, stmt.overallSummary.chequesTotalCount)
        assertEquals(1, stmt.overallSummary.chequesEndorsedCount)
        assertEquals(1, stmt.chequesInRange.size)
    }

    @Test
    fun `legacy paid orders without treasury transactions are preserved in settled totals`() {
        val custId = "cust_legacy"
        val ord = SalesOrder(
            id = "ord_legacy",
            orderNumber = "S-001",
            orgId = "org_1",
            storeId = "st_1",
            warehouseId = "wh_1",
            customerId = custId,
            items = emptyList(),
            subtotal = 4_000_000.0,
            discountAmount = 0.0,
            taxAmount = 0.0,
            totalAmount = 4_000_000.0,
            paidAmount = 4_000_000.0,
            paymentMethod = PaymentMethod.CASH,
            paymentStatus = PaymentStatus.PAID,
            fulfillmentStatus = FulfillmentStatus.COMPLETED,
            createdAt = baseTime
        )

        val summary = PartyStatementCalculator.computePartySummary(
            partyType = PartyType.CUSTOMER,
            partyId = custId,
            allTransactions = emptyList(),
            allCheques = emptyList(),
            partyDebts = emptyList(),
            allOrders = listOf(ord),
            allPurchases = emptyList(),
            nowMillis = baseTime
        )

        assertEquals(4_000_000L, summary.totalInvoiced)
        assertEquals(4_000_000L, summary.legacySettledAmount)
        assertEquals(4_000_000L, summary.actualSettled)
        assertEquals(0L, summary.netOutstanding)
        assertEquals(100, summary.settlementPercent)
        assertEquals(PartyAccountStatus.SETTLED, summary.statusType)
    }

    @Test
    fun `resolveBounds computes Jalali current month starting on day 1 of current Shamsi month`() {
        val now = PersianFormatter.jalaliToMillis(1405, 9, 22) + 12L * 3_600_000L
        val (start, end) = PartyStatementCalculator.resolveBounds(
            range = PartyStatementTimeRange.THIS_SHAMSI_MONTH,
            nowMillis = now
        )
        val (sy, sm, sd) = PersianFormatter.toJalaliParts(start)
        assertEquals(1405, sy)
        assertEquals(9, sm)
        assertEquals(1, sd)
        assertTrue(end >= start)
    }

    @Test
    fun `partially settled and converted cheques use remaining amount without double counting`() {
        val custId = "cust_conv"
        val ord = SalesOrder(
            id = "ord_c1",
            orderNumber = "S-901",
            orgId = "org_1",
            storeId = "st_1",
            warehouseId = "wh_1",
            customerId = custId,
            items = emptyList(),
            subtotal = 10_000_000.0,
            discountAmount = 0.0,
            taxAmount = 0.0,
            totalAmount = 10_000_000.0,
            paidAmount = 3_000_000.0,
            paymentMethod = PaymentMethod.CHEQUE,
            paymentStatus = PaymentStatus.PARTIAL,
            createdAt = baseTime
        )
        val partialTx = AccountTransaction(
            id = "tx_part_1",
            orgId = "org_1",
            storeId = "st_1",
            accountId = "acc_1",
            direction = TransactionDirection.IN,
            amount = 3_000_000L,
            method = TransactionMethod.CASH,
            sourceType = TransactionSourceType.CUSTOMER_SETTLEMENT,
            sourceId = "ord_c1",
            partyType = PartyType.CUSTOMER,
            partyId = custId,
            occurredAt = baseTime + day
        )
        val cheque = Cheque(
            id = "chq_part",
            orgId = "org_1",
            storeId = "st_1",
            direction = ChequeDirection.RECEIVABLE,
            chequeNumber = "5566",
            partyType = PartyType.CUSTOMER,
            partyId = custId,
            refType = "SALE_ORDER",
            refId = "ord_c1",
            amount = 10_000_000L,
            settledAmount = 3_000_000L,
            issueDate = baseTime,
            dueDate = baseTime + 20L * day,
            status = ChequeStatus.PENDING
        )

        val partialSummary = PartyStatementCalculator.computePartySummary(
            partyType = PartyType.CUSTOMER,
            partyId = custId,
            allTransactions = listOf(partialTx),
            allCheques = listOf(cheque),
            partyDebts = emptyList(),
            allOrders = listOf(ord),
            allPurchases = emptyList(),
            nowMillis = baseTime + 2L * day
        )
        assertEquals(3_000_000L, partialSummary.actualSettled)
        assertEquals(7_000_000L, partialSummary.chequesPending)
        assertEquals(7_000_000L, partialSummary.netOutstanding)

        val convertedCheque = cheque.copy(status = ChequeStatus.CONVERTED, settledAmount = 10_000_000L)
        val remainderDebt = CreditDebt(
            id = "debt_conv",
            orgId = "org_1",
            storeId = "st_1",
            direction = DebtDirection.RECEIVABLE,
            partyType = PartyType.CUSTOMER,
            partyId = custId,
            partyName = "مشتری",
            refType = "SALE_ORDER",
            refId = "ord_c1",
            totalAmount = 7_000_000L,
            paidAmount = 0L,
            dueDate = baseTime + 30L * day,
            status = DebtStatus.OPEN,
            createdAt = baseTime + 2L * day
        )
        val convertedSummary = PartyStatementCalculator.computePartySummary(
            partyType = PartyType.CUSTOMER,
            partyId = custId,
            allTransactions = listOf(partialTx),
            allCheques = listOf(convertedCheque),
            partyDebts = listOf(remainderDebt),
            allOrders = listOf(ord),
            allPurchases = emptyList(),
            nowMillis = baseTime + 3L * day
        )
        assertEquals(3_000_000L, convertedSummary.actualSettled)
        assertEquals(0L, convertedSummary.chequesPending)
        assertEquals(7_000_000L, convertedSummary.openCredit)
        assertEquals(7_000_000L, convertedSummary.netOutstanding)
    }
}
