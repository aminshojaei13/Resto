package com.braveboy.resto.domain.treasury

import com.braveboy.resto.data.model.AccountTransaction
import com.braveboy.resto.data.model.Cheque
import com.braveboy.resto.data.model.CreditDebt
import com.braveboy.resto.data.model.FulfillmentStatus
import com.braveboy.resto.data.model.PaymentStatus
import com.braveboy.resto.data.model.Purchase
import com.braveboy.resto.data.model.SalesOrder
import com.braveboy.resto.domain.money.MoneyAdapter
import com.braveboy.resto.util.PersianFormatter

enum class PartyStatementTimeRange(val labelFa: String) {
    ALL_TIME("همه زمان‌ها"),
    TODAY("امروز"),
    LAST_7_DAYS("۷ روز اخیر"),
    THIS_SHAMSI_MONTH("این ماه (شمسی)"),
    LAST_30_DAYS("۳۰ روز اخیر"),
    LAST_90_DAYS("۳ ماه اخیر"),
    CUSTOM("بازه دلخواه")
}

enum class StatementEntryType(val labelFa: String) {
    INVOICE("فاکتور"),
    PAYMENT("پرداخت / دریافت نقد و بانکی"),
    LEGACY_PAYMENT("تسویه ثبت‌شده روی فاکتور"),
    REFUND("عودت / برگشت وجه"),
    CHEQUE_EVENT("ثبت چک"),
    CHEQUE_CLEARED("پاس شدن چک"),
    CHEQUE_ENDORSED("خرج شدن چک"),
    CHEQUE_BOUNCED("برگشت چک")
}

data class PartyStatementEntry(
    val id: String,
    val timestamp: Long,
    val entryType: StatementEntryType,
    val title: String,
    val subtitle: String,
    val refNumber: String,
    val debitAmount: Long = 0L,
    val creditAmount: Long = 0L,
    val chequeAmount: Long = 0L,
    val chequeStatus: ChequeStatus? = null,
    val runningBalanceAfter: Long = 0L,
    val imagePath: String? = null,
    val accountId: String? = null
)

data class PartyInvoiceItem(
    val id: String,
    val number: String,
    val totalAmount: Long,
    val paidAmount: Long,
    val createdAt: Long,
    val dueDate: Long?,
    val deliveryDate: Long?,
    val statusLabel: String,
    val isFullyPaid: Boolean
) {
    val remainingAmount: Long get() = (totalAmount - paidAmount).coerceAtLeast(0L)
}

data class PartyStatement(
    val partyType: PartyType = PartyType.CUSTOMER,
    val partyId: String = "",
    val partyName: String = "",
    val fromMillis: Long = 0L,
    val toMillis: Long = Long.MAX_VALUE,
    val openingBalance: Long = 0L,
    val periodSummary: PartyFinancialSummary = PartyFinancialSummary(),
    val overallSummary: PartyFinancialSummary = PartyFinancialSummary(),
    val closingBalance: Long = 0L,
    val timeline: List<PartyStatementEntry> = emptyList(),
    val chequesInRange: List<Cheque> = emptyList(),
    val allPartyCheques: List<Cheque> = emptyList(),
    val debtsForParty: List<CreditDebt> = emptyList(),
    val invoicesInRange: List<PartyInvoiceItem> = emptyList()
)

object PartyStatementCalculator {

    private const val DAY_MILLIS = TreasuryMath.DAY_MILLIS

    /**
     * تبدیل بازه انتخابی کاربر (شامل ماه شمسی جاری و بازه دلخواه) به بازهٔ زمانی `[fromMillis, toMillis]`.
     */
    fun resolveBounds(
        range: PartyStatementTimeRange,
        customRange: Pair<Long, Long>? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<Long, Long> {
        val todayStart = TreasuryMath.startOfLocalDay(nowMillis)
        val endOfToday = todayStart + DAY_MILLIS - 1L
        return when (range) {
            PartyStatementTimeRange.ALL_TIME -> 0L to Long.MAX_VALUE
            PartyStatementTimeRange.TODAY -> todayStart to endOfToday
            PartyStatementTimeRange.LAST_7_DAYS -> (todayStart - 6L * DAY_MILLIS) to endOfToday
            PartyStatementTimeRange.THIS_SHAMSI_MONTH -> {
                val (jy, jm, _) = PersianFormatter.toJalaliParts(nowMillis)
                val monthStart = PersianFormatter.jalaliToMillis(jy, jm, 1)
                monthStart to endOfToday
            }
            PartyStatementTimeRange.LAST_30_DAYS -> (todayStart - 29L * DAY_MILLIS) to endOfToday
            PartyStatementTimeRange.LAST_90_DAYS -> (todayStart - 89L * DAY_MILLIS) to endOfToday
            PartyStatementTimeRange.CUSTOM -> {
                val start = customRange?.first?.let { TreasuryMath.startOfLocalDay(it) } ?: 0L
                val end = customRange?.second?.let { TreasuryMath.startOfLocalDay(it) + DAY_MILLIS - 1L }
                    ?: endOfToday
                if (start <= end) start to end else end to start
            }
        }
    }

    /** محاسبه خلاصه وضعیت فعلی برای یک طرف حساب (مشتری یا تأمین‌کننده). */
    fun computePartySummary(
        partyType: PartyType,
        partyId: String,
        allTransactions: List<AccountTransaction>,
        allCheques: List<Cheque>,
        partyDebts: List<CreditDebt>,
        allOrders: List<SalesOrder>,
        allPurchases: List<Purchase>,
        nowMillis: Long = System.currentTimeMillis()
    ): PartyFinancialSummary {
        return computeRangeSummary(
            partyType = partyType,
            partyId = partyId,
            fromMillis = 0L,
            toMillis = Long.MAX_VALUE,
            allTransactions = allTransactions,
            allCheques = allCheques,
            partyDebts = partyDebts,
            allOrders = allOrders,
            allPurchases = allPurchases,
            nowMillis = nowMillis,
            inputsPreFilteredByParty = false
        )
    }

    /** محاسبه خلاصه مالی تمام مشتریان یا تمام تأمین‌کنندگان در یک پیمایش تکی (بدون کوئری مکرر). */
    fun computeAllPartySummaries(
        partyType: PartyType,
        partyIds: Set<String>,
        allTransactions: List<AccountTransaction>,
        allCheques: List<Cheque>,
        allDebts: List<CreditDebt>,
        allOrders: List<SalesOrder>,
        allPurchases: List<Purchase>,
        nowMillis: Long = System.currentTimeMillis()
    ): Map<String, PartyFinancialSummary> {
        val txByParty = allTransactions
            .filter { it.partyType == partyType && !it.partyId.isNullOrBlank() }
            .groupBy { it.partyId!! }

        val debtsByParty = allDebts
            .filter { it.partyType == partyType }
            .groupBy { it.partyId }

        val chequesByParty = mutableMapOf<String, MutableList<Cheque>>()
        for (c in allCheques) {
            if (c.partyType == partyType && c.partyId.isNotBlank()) {
                chequesByParty.getOrPut(c.partyId) { mutableListOf() }.add(c)
            }
            if (partyType == PartyType.SUPPLIER &&
                c.status == ChequeStatus.ENDORSED &&
                !c.endorsedToPartyId.isNullOrBlank() &&
                c.endorsedToPartyId != c.partyId
            ) {
                chequesByParty.getOrPut(c.endorsedToPartyId) { mutableListOf() }.add(c)
            }
        }

        val ordersByParty = if (partyType == PartyType.CUSTOMER) {
            allOrders.filter { !it.customerId.isNullOrBlank() }.groupBy { it.customerId!! }
        } else emptyMap()

        val purchasesByParty = if (partyType == PartyType.SUPPLIER) {
            allPurchases.groupBy { it.supplierId }
        } else emptyMap()

        val allKnownIds = buildSet {
            addAll(partyIds)
            addAll(txByParty.keys)
            addAll(chequesByParty.keys)
            addAll(debtsByParty.keys)
            addAll(ordersByParty.keys)
            addAll(purchasesByParty.keys)
        }

        val result = LinkedHashMap<String, PartyFinancialSummary>(allKnownIds.size)
        for (id in allKnownIds) {
            result[id] = computeRangeSummary(
                partyType = partyType,
                partyId = id,
                fromMillis = 0L,
                toMillis = Long.MAX_VALUE,
                allTransactions = txByParty[id].orEmpty(),
                allCheques = chequesByParty[id].orEmpty(),
                partyDebts = debtsByParty[id].orEmpty(),
                allOrders = ordersByParty[id].orEmpty(),
                allPurchases = purchasesByParty[id].orEmpty(),
                nowMillis = nowMillis,
                inputsPreFilteredByParty = true
            )
        }
        return result
    }

    /** ساخت صورت‌حساب کامل یک طرف حساب در بازه زمانی `[fromMillis, toMillis]`. */
    fun computePartyStatement(
        partyType: PartyType,
        partyId: String,
        partyName: String,
        fromMillis: Long,
        toMillis: Long,
        allTransactions: List<AccountTransaction>,
        allCheques: List<Cheque>,
        partyDebts: List<CreditDebt>,
        allOrders: List<SalesOrder>,
        allPurchases: List<Purchase>,
        accountNames: Map<String, String> = emptyMap(),
        nowMillis: Long = System.currentTimeMillis()
    ): PartyStatement {
        val partyTxs = filterPartyTransactions(partyType, partyId, allTransactions)
        val partyCheques = filterPartyCheques(partyType, partyId, allCheques)
        val activeInvoices = extractPartyInvoices(
            partyType = partyType,
            partyId = partyId,
            partyTxs = partyTxs,
            partyCheques = partyCheques,
            allOrders = allOrders,
            allPurchases = allPurchases
        )

        val overallSummary = computeRangeSummary(
            partyType = partyType,
            partyId = partyId,
            fromMillis = 0L,
            toMillis = Long.MAX_VALUE,
            allTransactions = partyTxs,
            allCheques = partyCheques,
            partyDebts = partyDebts,
            allOrders = allOrders,
            allPurchases = allPurchases,
            nowMillis = nowMillis,
            inputsPreFilteredByParty = true
        )

        val periodSummary = computeRangeSummary(
            partyType = partyType,
            partyId = partyId,
            fromMillis = fromMillis,
            toMillis = toMillis,
            allTransactions = partyTxs,
            allCheques = partyCheques,
            partyDebts = partyDebts,
            allOrders = allOrders,
            allPurchases = allPurchases,
            nowMillis = nowMillis,
            inputsPreFilteredByParty = true
        )

        // رویدادهای مالی اثرگذار بر مانده قبل از بازه و داخل بازه
        val openingBalance = if (fromMillis <= 0L) {
            0L
        } else {
            val preSummary = computeRangeSummary(
                partyType = partyType,
                partyId = partyId,
                fromMillis = 0L,
                toMillis = fromMillis - 1L,
                allTransactions = partyTxs,
                allCheques = partyCheques,
                partyDebts = partyDebts,
                allOrders = allOrders,
                allPurchases = allPurchases,
                nowMillis = nowMillis,
                inputsPreFilteredByParty = true
            )
            preSummary.netOutstanding
        }

        val rawTimeline = mutableListOf<PartyStatementEntry>()

        // ۱. فاکتورهای فروش یا خرید داخل بازه
        for (inv in activeInvoices) {
            if (inv.item.createdAt in fromMillis..toMillis) {
                val labelPrefix = if (partyType == PartyType.CUSTOMER) "فاکتور فروش" else "فاکتور خرید"
                rawTimeline += PartyStatementEntry(
                    id = "inv_${inv.item.id}",
                    timestamp = inv.item.createdAt,
                    entryType = StatementEntryType.INVOICE,
                    title = "$labelPrefix ${inv.item.number}",
                    subtitle = inv.item.statusLabel,
                    refNumber = inv.item.number,
                    debitAmount = inv.item.totalAmount
                )
            }
            if (inv.legacyPaidDelta > 0L && inv.item.createdAt in fromMillis..toMillis) {
                rawTimeline += PartyStatementEntry(
                    id = "leg_${inv.item.id}",
                    timestamp = inv.item.createdAt + 1L,
                    entryType = StatementEntryType.LEGACY_PAYMENT,
                    title = "تسویه ثبت‌شده روی فاکتور ${inv.item.number}",
                    subtitle = "پرداخت مستقیم فاکتور",
                    refNumber = inv.item.number,
                    creditAmount = inv.legacyPaidDelta
                )
            }
        }

        // ۲. تراکنش‌های نقدی/کارت/حواله داخل بازه (به‌جز CHEQUE_CLEAR که از طریق رویداد پاس چک ثبت می‌شود)
        for (tx in partyTxs) {
            if (tx.sourceType == TransactionSourceType.CHEQUE_CLEAR) continue
            if (tx.occurredAt !in fromMillis..toMillis) continue
            val isSettlement = isSettlementTx(partyType, tx.direction)
            val acctTitle = accountNames[tx.accountId]?.let { " · $it" } ?: ""
            val title = if (isSettlement) {
                if (partyType == PartyType.CUSTOMER) "دریافت وجه (${tx.method.titleFa})" else "پرداخت وجه (${tx.method.titleFa})"
            } else {
                if (partyType == PartyType.CUSTOMER) "عودت / پرداخت به مشتری (${tx.method.titleFa})" else "دریافت برگشتی از تأمین‌کننده (${tx.method.titleFa})"
            }
            rawTimeline += PartyStatementEntry(
                id = "tx_${tx.id}",
                timestamp = tx.occurredAt,
                entryType = if (isSettlement) StatementEntryType.PAYMENT else StatementEntryType.REFUND,
                title = title,
                subtitle = (tx.note.ifBlank { tx.sourceType.titleFa }) + acctTitle,
                refNumber = tx.receiptRefNumber,
                debitAmount = if (!isSettlement) tx.amount else 0L,
                creditAmount = if (isSettlement) tx.amount else 0L,
                imagePath = tx.receiptImagePath,
                accountId = tx.accountId
            )
        }

        // ۳. رویدادهای چک داخل بازه
        for (cheque in partyCheques) {
            val isEndorsedToSupplier = partyType == PartyType.SUPPLIER &&
                cheque.status == ChequeStatus.ENDORSED &&
                cheque.endorsedToPartyId == partyId
            val acctLabel = cheque.bankAccountId?.let { accountNames[it] }
                ?: cheque.issuerBankName.ifBlank { "" }
            val bankSuffix = if (acctLabel.isNotBlank()) " · $acctLabel" else ""

            if (isEndorsedToSupplier) {
                val endorsedTs = cheque.clearedAt ?: cheque.issueDate
                if (endorsedTs in fromMillis..toMillis) {
                    rawTimeline += PartyStatementEntry(
                        id = "chq_end_${cheque.id}",
                        timestamp = endorsedTs,
                        entryType = StatementEntryType.CHEQUE_ENDORSED,
                        title = "خرج چک #${cheque.chequeNumber} به تأمین‌کننده",
                        subtitle = "چک مشتری (${cheque.partyName})$bankSuffix",
                        refNumber = cheque.chequeNumber,
                        creditAmount = cheque.amount,
                        chequeAmount = cheque.amount,
                        chequeStatus = ChequeStatus.ENDORSED,
                        imagePath = cheque.imagePath
                    )
                }
                continue
            }

            if (cheque.issueDate in fromMillis..toMillis) {
                val dirTitle = if (cheque.direction == ChequeDirection.RECEIVABLE) {
                    "دریافت چک #${cheque.chequeNumber}"
                } else {
                    "صدور چک #${cheque.chequeNumber}"
                }
                rawTimeline += PartyStatementEntry(
                    id = "chq_iss_${cheque.id}",
                    timestamp = cheque.issueDate,
                    entryType = StatementEntryType.CHEQUE_EVENT,
                    title = dirTitle,
                    subtitle = "سررسید ${PersianFormatter.formatShamsiDate(cheque.dueDate)}$bankSuffix",
                    refNumber = cheque.chequeNumber,
                    chequeAmount = cheque.amount,
                    chequeStatus = cheque.status,
                    imagePath = cheque.imagePath
                )
            }

            when (cheque.status) {
                ChequeStatus.CLEARED -> {
                    val clearTs = cheque.clearedAt ?: cheque.dueDate
                    val remainingClear = cheque.remainingAmount
                    if (clearTs in fromMillis..toMillis && remainingClear > 0L) {
                        rawTimeline += PartyStatementEntry(
                            id = "chq_clr_${cheque.id}",
                            timestamp = clearTs,
                            entryType = StatementEntryType.CHEQUE_CLEARED,
                            title = "پاس شدن چک #${cheque.chequeNumber}",
                            subtitle = "تسویه قطعی چک$bankSuffix",
                            refNumber = cheque.chequeNumber,
                            creditAmount = remainingClear,
                            chequeAmount = remainingClear,
                            chequeStatus = ChequeStatus.CLEARED,
                            imagePath = cheque.imagePath
                        )
                    }
                }
                ChequeStatus.ENDORSED -> {
                    val endorsedTs = cheque.clearedAt ?: cheque.issueDate
                    if (endorsedTs in fromMillis..toMillis) {
                        rawTimeline += PartyStatementEntry(
                            id = "chq_end_${cheque.id}",
                            timestamp = endorsedTs,
                            entryType = StatementEntryType.CHEQUE_ENDORSED,
                            title = "خرج شدن چک #${cheque.chequeNumber}",
                            subtitle = "واگذارشده به ${cheque.endorsedToPartyName ?: "تأمین‌کننده"}",
                            refNumber = cheque.chequeNumber,
                            creditAmount = cheque.amount,
                            chequeAmount = cheque.amount,
                            chequeStatus = ChequeStatus.ENDORSED,
                            imagePath = cheque.imagePath
                        )
                    }
                }
                ChequeStatus.BOUNCED -> {
                    val bounceTs = cheque.dueDate
                    if (bounceTs in fromMillis..toMillis) {
                        rawTimeline += PartyStatementEntry(
                            id = "chq_bnc_${cheque.id}",
                            timestamp = bounceTs,
                            entryType = StatementEntryType.CHEQUE_BOUNCED,
                            title = "برگشت خوردن چک #${cheque.chequeNumber}",
                            subtitle = cheque.note.ifBlank { "چک پاس نشد" },
                            refNumber = cheque.chequeNumber,
                            chequeAmount = cheque.amount,
                            chequeStatus = ChequeStatus.BOUNCED,
                            imagePath = cheque.imagePath
                        )
                    }
                }
                else -> Unit
            }
        }

        // مرتب‌سازی زمانی و محاسبه مانده لحظه‌ای از مانده ابتدای بازه
        val sortedAsc = rawTimeline.sortedWith(
            compareBy<PartyStatementEntry> { it.timestamp }.thenBy { it.id }
        )
        var running = openingBalance
        val timelineWithBalance = sortedAsc.map { entry ->
            running += entry.debitAmount - entry.creditAmount
            entry.copy(runningBalanceAfter = running)
        }

        val chequesInRange = partyCheques
            .filter { chq ->
                val isEndorsedToSupplier = partyType == PartyType.SUPPLIER &&
                    chq.status == ChequeStatus.ENDORSED &&
                    chq.endorsedToPartyId == partyId
                val refTs = if (isEndorsedToSupplier) (chq.clearedAt ?: chq.issueDate) else chq.issueDate
                refTs in fromMillis..toMillis
            }
            .sortedByDescending { it.dueDate }

        val invoicesInRange = activeInvoices
            .filter { it.item.createdAt in fromMillis..toMillis }
            .map { it.item }
            .sortedByDescending { it.createdAt }

        val debtsSorted = partyDebts.sortedWith(
            compareBy<CreditDebt> { !it.status.isOpen() }.thenBy { it.dueDate }
        )

        return PartyStatement(
            partyType = partyType,
            partyId = partyId,
            partyName = partyName,
            fromMillis = fromMillis,
            toMillis = toMillis,
            openingBalance = openingBalance,
            periodSummary = periodSummary,
            overallSummary = overallSummary,
            closingBalance = openingBalance + periodSummary.netOutstanding,
            timeline = timelineWithBalance,
            chequesInRange = chequesInRange,
            allPartyCheques = partyCheques.sortedByDescending { it.dueDate },
            debtsForParty = debtsSorted,
            invoicesInRange = invoicesInRange
        )
    }

    /** قالب‌بندی متن خلاصه صورت‌حساب برای ارسال در واتساپ یا پیامک. */
    fun formatShareStatementText(
        statement: PartyStatement,
        currencyUnit: String = "تومان"
    ): String {
        val roleTitle = if (statement.partyType == PartyType.CUSTOMER) "مشتری گرامی" else "تأمین‌کننده محترم"
        val rangeLabel = if (statement.fromMillis <= 0L) {
            "کل دوره تا امروز"
        } else {
            "${PersianFormatter.formatShamsiDate(statement.fromMillis)} تا ${PersianFormatter.formatShamsiDate(statement.toMillis)}"
        }
        val s = statement.periodSummary
        val lines = mutableListOf(
            "📊 صورت‌حساب $roleTitle: ${statement.partyName}",
            "بازه زمانی: $rangeLabel",
            "────────────────────"
        )
        if (statement.fromMillis > 0L && statement.openingBalance != 0L) {
            lines += "مانده قبل از بازه: ${PersianFormatter.formatTomans(statement.openingBalance.toDouble())} $currencyUnit"
        }
        lines += "جمع فاکتورها (${PersianFormatter.toPersianDigits(s.invoicesCount)} مورد): ${PersianFormatter.formatTomans(s.totalInvoiced.toDouble())} $currencyUnit"
        lines += "کل تسویه‌شده: ${PersianFormatter.formatTomans(s.actualSettled.toDouble())} $currencyUnit (${PersianFormatter.toPersianDigits(s.settlementPercent)}٪)"
        if (s.chequesTotalCount > 0) {
            lines += "چک‌های ثبت‌شده (${PersianFormatter.toPersianDigits(s.chequesTotalCount)} فقره): در جریان ${PersianFormatter.toPersianDigits(s.chequesPendingCount)} | پاس/خرج‌شده ${PersianFormatter.toPersianDigits(s.chequesClearedCount + s.chequesEndorsedCount)} | برگشتی ${PersianFormatter.toPersianDigits(s.chequesBouncedCount)}"
        }
        if (statement.overallSummary.chequesPending > 0L) {
            lines += "مبلغ چک‌های در جریان فعلی: ${PersianFormatter.formatTomans(statement.overallSummary.chequesPending.toDouble())} $currencyUnit"
        }
        if (statement.overallSummary.openCredit > 0L) {
            lines += "مانده نسیه باز فعلی: ${PersianFormatter.formatTomans(statement.overallSummary.openCredit.toDouble())} $currencyUnit"
        }
        val balanceLabel = when {
            statement.closingBalance > 0L && statement.partyType == PartyType.CUSTOMER -> "مانده بدهی پایان بازه"
            statement.closingBalance > 0L && statement.partyType == PartyType.SUPPLIER -> "مانده بدهی ما در پایان بازه"
            statement.closingBalance < 0L -> "مانده بستانکاری پایان بازه"
            else -> "مانده پایان بازه (تسویه)"
        }
        val absBalance = kotlin.math.abs(statement.closingBalance)
        lines += "$balanceLabel: ${PersianFormatter.formatTomans(absBalance.toDouble())} $currencyUnit"
        return lines.joinToString("\n")
    }

    private fun computeRangeSummary(
        partyType: PartyType,
        partyId: String,
        fromMillis: Long,
        toMillis: Long,
        allTransactions: List<AccountTransaction>,
        allCheques: List<Cheque>,
        partyDebts: List<CreditDebt>,
        allOrders: List<SalesOrder>,
        allPurchases: List<Purchase>,
        nowMillis: Long,
        inputsPreFilteredByParty: Boolean
    ): PartyFinancialSummary {
        val partyTxs = if (inputsPreFilteredByParty) allTransactions else filterPartyTransactions(partyType, partyId, allTransactions)
        val partyCheques = if (inputsPreFilteredByParty) allCheques else filterPartyCheques(partyType, partyId, allCheques)
        val invoices = extractPartyInvoices(
            partyType = partyType,
            partyId = partyId,
            partyTxs = partyTxs,
            partyCheques = partyCheques,
            allOrders = allOrders,
            allPurchases = allPurchases
        )

        val todayStart = TreasuryMath.startOfLocalDay(nowMillis)

        var totalInvoiced = 0L
        var invoicesCount = 0
        var legacySettled = 0L
        for (inv in invoices) {
            if (inv.item.createdAt in fromMillis..toMillis) {
                totalInvoiced += inv.item.totalAmount
                invoicesCount++
                legacySettled += inv.legacyPaidDelta
            }
        }

        // پرداخت‌های نقدی/بانکی/حواله (بدون CHEQUE_CLEAR برای جلوگیری از شمارش مضاعف با پاس شدن چک)
        var immediateNetSettled = 0L
        var settlementsCount = 0
        for (tx in partyTxs) {
            if (tx.sourceType == TransactionSourceType.CHEQUE_CLEAR) continue
            if (tx.occurredAt !in fromMillis..toMillis) continue
            if (isSettlementTx(partyType, tx.direction)) {
                immediateNetSettled += tx.amount
                settlementsCount++
            } else {
                immediateNetSettled -= tx.amount
            }
        }

        var chequesPending = 0L
        var chequesCleared = 0L
        var chequesEndorsed = 0L
        var chequesBounced = 0L
        var chequesCancelled = 0L

        var chequesTotalCount = 0
        var chequesPendingCount = 0
        var chequesClearedCount = 0
        var chequesEndorsedCount = 0
        var chequesBouncedCount = 0
        var chequesCancelledCount = 0
        var overdueChequesCount = 0

        for (chq in partyCheques) {
            val isEndorsedToSupplier = partyType == PartyType.SUPPLIER &&
                chq.status == ChequeStatus.ENDORSED &&
                chq.endorsedToPartyId == partyId

            val issueTs = if (isEndorsedToSupplier) (chq.clearedAt ?: chq.issueDate) else chq.issueDate
            val inIssueWindow = issueTs in fromMillis..toMillis

            if (inIssueWindow) {
                chequesTotalCount++
                when (chq.status) {
                    ChequeStatus.PENDING, ChequeStatus.DEPOSITED -> {
                        chequesPending += chq.remainingAmount
                        chequesPendingCount++
                        if (chq.dueDate < todayStart) overdueChequesCount++
                    }
                    ChequeStatus.BOUNCED -> {
                        chequesBounced += chq.remainingAmount
                        chequesBouncedCount++
                    }
                    ChequeStatus.CANCELLED, ChequeStatus.CONVERTED -> {
                        chequesCancelled += chq.remainingAmount
                        chequesCancelledCount++
                    }
                    ChequeStatus.CLEARED -> chequesClearedCount++
                    ChequeStatus.ENDORSED -> chequesEndorsedCount++
                }
            }

            if (chq.status == ChequeStatus.CLEARED) {
                val clearTs = chq.clearedAt ?: chq.dueDate
                if (clearTs in fromMillis..toMillis) {
                    chequesCleared += chq.remainingAmount
                }
            } else if (chq.status == ChequeStatus.ENDORSED) {
                val endorseTs = chq.clearedAt ?: chq.issueDate
                if (endorseTs in fromMillis..toMillis) {
                    chequesEndorsed += chq.remainingAmount
                }
            }
        }

        val openDebts = partyDebts.filter { debt ->
            debt.status.isOpen() && (
                (fromMillis == 0L && toMillis == Long.MAX_VALUE) ||
                    debt.createdAt <= toMillis
                )
        }

        val openCredit = openDebts.sumOf { it.remainingAmount }
        val openCreditCount = openDebts.size
        val overdueOpenDebts = openDebts.filter { it.dueDate < todayStart }
        val overdueCredit = overdueOpenDebts.sumOf { it.remainingAmount }
        val overdueCreditCount = overdueOpenDebts.size

        return PartyFinancialSummary(
            totalInvoiced = totalInvoiced,
            immediatePaid = immediateNetSettled,
            chequesPending = chequesPending,
            chequesCleared = chequesCleared,
            chequesBounced = chequesBounced,
            openCredit = openCredit,
            overdueCredit = overdueCredit,
            chequesEndorsed = chequesEndorsed,
            chequesCancelled = chequesCancelled,
            chequesTotalCount = chequesTotalCount,
            chequesPendingCount = chequesPendingCount,
            chequesClearedCount = chequesClearedCount,
            chequesEndorsedCount = chequesEndorsedCount,
            chequesBouncedCount = chequesBouncedCount,
            chequesCancelledCount = chequesCancelledCount,
            overdueChequesCount = overdueChequesCount,
            openCreditCount = openCreditCount,
            overdueCreditCount = overdueCreditCount,
            invoicesCount = invoicesCount,
            settlementsCount = settlementsCount,
            legacySettledAmount = legacySettled
        )
    }

    private fun filterPartyTransactions(
        partyType: PartyType,
        partyId: String,
        allTransactions: List<AccountTransaction>
    ): List<AccountTransaction> = allTransactions.filter {
        it.partyType == partyType && it.partyId == partyId
    }

    private fun filterPartyCheques(
        partyType: PartyType,
        partyId: String,
        allCheques: List<Cheque>
    ): List<Cheque> = allCheques.filter { chq ->
        (chq.partyType == partyType && chq.partyId == partyId) ||
            (partyType == PartyType.SUPPLIER &&
                chq.status == ChequeStatus.ENDORSED &&
                chq.endorsedToPartyId == partyId)
    }

    private fun isSettlementTx(partyType: PartyType, direction: TransactionDirection): Boolean =
        when (partyType) {
            PartyType.CUSTOMER -> direction == TransactionDirection.IN
            PartyType.SUPPLIER -> direction == TransactionDirection.OUT
            PartyType.OTHER -> direction == TransactionDirection.IN
        }

    private data class ComputedInvoice(
        val item: PartyInvoiceItem,
        val legacyPaidDelta: Long
    )

    private fun extractPartyInvoices(
        partyType: PartyType,
        partyId: String,
        partyTxs: List<AccountTransaction>,
        partyCheques: List<Cheque>,
        allOrders: List<SalesOrder>,
        allPurchases: List<Purchase>
    ): List<ComputedInvoice> {
        return when (partyType) {
            PartyType.CUSTOMER -> {
                allOrders
                    .filter {
                        it.customerId == partyId &&
                            it.fulfillmentStatus != FulfillmentStatus.CANCELLED &&
                            it.paymentStatus != PaymentStatus.REFUNDED
                    }
                    .map { order ->
                        val total = MoneyAdapter.toLong(order.totalAmount)
                        val recordedPaid = MoneyAdapter.toLong(order.paidAmount).coerceAtLeast(0L)
                        val treasuryImmediate = partyTxs
                            .filter { it.sourceType != TransactionSourceType.CHEQUE_CLEAR && it.sourceId == order.id && it.direction == TransactionDirection.IN }
                            .sumOf { it.amount }
                        val treasuryCheques = partyCheques
                            .filter { it.refType == "SALE_ORDER" && it.refId == order.id && (it.status == ChequeStatus.CLEARED || it.status == ChequeStatus.ENDORSED) }
                            .sumOf { it.amount }
                        val treasuryPaid = treasuryImmediate + treasuryCheques
                        val legacyDelta = (recordedPaid - treasuryPaid).coerceAtLeast(0L)
                        val displayPaid = maxOf(recordedPaid, treasuryPaid)
                        val statusLabel = when {
                            total > 0L && displayPaid >= total -> "تسویه کامل"
                            displayPaid > 0L -> "تسویه جزئی"
                            else -> "تسویه‌نشده / نسیه"
                        }
                        ComputedInvoice(
                            item = PartyInvoiceItem(
                                id = order.id,
                                number = order.orderNumber,
                                totalAmount = total,
                                paidAmount = displayPaid,
                                createdAt = order.createdAt,
                                dueDate = order.paymentDueDate,
                                deliveryDate = order.deliveredAt ?: order.expectedDeliveryDate,
                                statusLabel = statusLabel,
                                isFullyPaid = total > 0L && displayPaid >= total
                            ),
                            legacyPaidDelta = legacyDelta
                        )
                    }
            }
            PartyType.SUPPLIER -> {
                allPurchases
                    .filter {
                        it.supplierId == partyId &&
                            !it.status.equals("REJECTED", ignoreCase = true) &&
                            !it.status.equals("CANCELLED", ignoreCase = true)
                    }
                    .map { purchase ->
                        val total = MoneyAdapter.toLong(purchase.totalAmount)
                        val recordedPaid = MoneyAdapter.toLong(purchase.paidAmount).coerceAtLeast(0L)
                        val treasuryImmediate = partyTxs
                            .filter { it.sourceType != TransactionSourceType.CHEQUE_CLEAR && it.sourceId == purchase.id && it.direction == TransactionDirection.OUT }
                            .sumOf { it.amount }
                        val treasuryCheques = partyCheques
                            .filter {
                                (it.refType == "PURCHASE" && it.refId == purchase.id && it.status == ChequeStatus.CLEARED) ||
                                    (it.status == ChequeStatus.ENDORSED && it.endorsedToPartyId == partyId && it.endorsedRefId == purchase.id)
                            }
                            .sumOf { it.amount }
                        val treasuryPaid = treasuryImmediate + treasuryCheques
                        val legacyDelta = (recordedPaid - treasuryPaid).coerceAtLeast(0L)
                        val displayPaid = maxOf(recordedPaid, treasuryPaid)
                        val statusLabel = when {
                            total > 0L && displayPaid >= total -> "تسویه کامل"
                            displayPaid > 0L -> "پرداخت جزئی"
                            else -> "پرداخت‌نشده / نسیه"
                        }
                        ComputedInvoice(
                            item = PartyInvoiceItem(
                                id = purchase.id,
                                number = purchase.purchaseNumber,
                                totalAmount = total,
                                paidAmount = displayPaid,
                                createdAt = purchase.createdAt,
                                dueDate = purchase.paymentDueDate,
                                deliveryDate = purchase.deliveredAt ?: purchase.expectedDeliveryDate,
                                statusLabel = statusLabel,
                                isFullyPaid = total > 0L && displayPaid >= total
                            ),
                            legacyPaidDelta = legacyDelta
                        )
                    }
            }
            PartyType.OTHER -> emptyList()
        }
    }
}
