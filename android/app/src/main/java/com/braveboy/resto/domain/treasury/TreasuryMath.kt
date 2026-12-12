package com.braveboy.resto.domain.treasury

import com.braveboy.resto.util.PersianFormatter
import java.util.Calendar

data class AccountTxSummary(
    val direction: TransactionDirection,
    val amount: Long
)

data class PartyFinancialSummary(
    val totalInvoiced: Long = 0L,
    val immediatePaid: Long = 0L,
    val chequesPending: Long = 0L,
    val chequesCleared: Long = 0L,
    val chequesBounced: Long = 0L,
    val openCredit: Long = 0L,
    val overdueCredit: Long = 0L
) {
    val totalExposure: Long get() = openCredit + chequesPending + chequesBounced
}

/**
 * محاسبات خالص خزانه، تراز حساب‌ها، تقسیم اقساط و اعتبارسنجی پرداخت ترکیبی.
 */
object TreasuryMath {

    /** موجودی فعلی یک حساب = موجودی اولیه + جمع ورودی‌ها − جمع خروجی‌ها. */
    fun computeAccountBalance(
        initialBalance: Long,
        transactions: List<AccountTxSummary>
    ): Long {
        var balance = initialBalance
        for (tx in transactions) {
            if (tx.amount <= 0L) continue
            balance += when (tx.direction) {
                TransactionDirection.IN -> tx.amount
                TransactionDirection.OUT -> -tx.amount
            }
        }
        return balance
    }

    /**
     * اعتبارسنجی برنامهٔ پرداخت ترکیبی:
     * - مبالغ باید مثبت باشند
     * - هر پرداخت فوری باید حساب مبدا/مقصد داشته باشد
     * - برای چک پرداختی، انتخاب حساب بانکی خودمان الزامی است
     * - در صورت `requireExactMatch` جمع کل باید دقیقاً برابر مبلغ فاکتور باشد.
     */
    fun validatePaymentSplit(
        totalAmount: Long,
        plan: PaymentSplitPlan,
        isPayableCheque: Boolean,
        requireExactMatch: Boolean = true
    ): String? {
        if (totalAmount <= 0L) return "مبلغ کل باید بیشتر از صفر باشد"
        if (plan.isEmpty) return "حداقل یک روش پرداخت ثبت کنید"

        for (p in plan.immediatePayments) {
            if (p.amount <= 0L) return "مبلغ پرداخت نقدی/بانکی باید بیشتر از صفر باشد"
            if (p.accountId.isBlank()) return "حساب بانکی یا صندوق برای پرداخت مشخص نشده است"
        }

        for (c in plan.cheques) {
            if (c.amount <= 0L) return "مبلغ چک باید بیشتر از صفر باشد"
            if (c.chequeNumber.isBlank()) return "شماره چک را وارد کنید"
            if (isPayableCheque && c.bankAccountId.isNullOrBlank()) {
                return "مشخص کنید چک پرداختی از کدام حساب بانکی کشیده شده است"
            }
            if (c.dueDate <= 0L) return "تاریخ سررسید چک را مشخص کنید"
        }

        for (d in plan.creditInstallments) {
            if (d.amount <= 0L) return "مبلغ نسیه یا قسط باید بیشتر از صفر باشد"
            if (d.dueDate <= 0L) return "تاریخ سررسید نسیه/قسط را مشخص کنید"
        }

        val allocated = plan.grandAllocated
        if (requireExactMatch && allocated != totalAmount) {
            return if (allocated < totalAmount) {
                "مبلغ تخصیص‌یافته کمتر از جمع کل است"
            } else {
                "مبلغ تخصیص‌یافته بیشتر از جمع کل است"
            }
        }
        if (!requireExactMatch && allocated > totalAmount) {
            return "جمع پرداخت‌ها نمی‌تواند بیشتر از مبلغ کل باشد"
        }
        return null
    }

    /**
     * تقسیم یک مبلغ به `count` قسط با فواصل ماهانهٔ شمسی.
     * باقیماندهٔ تقسیم (اگر مبلغ بخش‌پذیر نبود) به آخرین قسط اضافه می‌شود تا جمع اقساط دقیق باشد.
     */
    fun generateMonthlyInstallments(
        totalAmount: Long,
        count: Int,
        firstDueDateMillis: Long,
        labelPrefix: String = "قسط",
        note: String = ""
    ): List<CreditInstallmentInput> {
        if (totalAmount <= 0L || count <= 0) return emptyList()
        if (count == 1) {
            return listOf(
                CreditInstallmentInput(
                    label = if (labelPrefix == "قسط") "مانده نسیه" else labelPrefix,
                    amount = totalAmount,
                    dueDate = firstDueDateMillis,
                    note = note
                )
            )
        }

        val baseAmount = totalAmount / count
        val remainder = totalAmount % count
        val (startYear, startMonth, startDay) = PersianFormatter.toJalaliParts(firstDueDateMillis)

        return (0 until count).map { idx ->
            val totalMonths = (startMonth - 1) + idx
            val targetYear = startYear + (totalMonths / 12)
            val targetMonth = (totalMonths % 12) + 1
            val maxDay = PersianFormatter.jalaliMonthLength(targetYear, targetMonth)
            val targetDay = startDay.coerceAtMost(maxDay)
            val dueMillis = PersianFormatter.jalaliToMillis(targetYear, targetMonth, targetDay)

            val amount = if (idx == count - 1) baseAmount + remainder else baseAmount
            CreditInstallmentInput(
                label = "$labelPrefix ${PersianFormatter.toPersianDigits(idx + 1)} از ${PersianFormatter.toPersianDigits(count)}",
                amount = amount,
                dueDate = dueMillis,
                note = note
            )
        }
    }

    /** طبقه‌بندی فوریت سررسید بر اساس روز تقویمی محلی. */
    fun classifyDueUrgency(
        dueDateMillis: Long,
        nowMillis: Long,
        leadDays: Int = 1
    ): DueUrgency {
        val todayStart = startOfLocalDay(nowMillis)
        val todayEnd = endOfLocalDay(nowMillis)
        val soonEnd = todayEnd + leadDays.coerceAtLeast(0).toLong() * DAY_MILLIS

        return when {
            dueDateMillis < todayStart -> DueUrgency.OVERDUE
            dueDateMillis <= todayEnd -> DueUrgency.DUE_TODAY
            dueDateMillis <= soonEnd -> DueUrgency.DUE_SOON
            else -> DueUrgency.UPCOMING
        }
    }

    fun startOfLocalDay(timestamp: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun endOfLocalDay(timestamp: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    /** قالب‌بندی خوانای شماره کارت ۱۶ رقمی با خط تیره. */
    fun formatCardNumber(raw: String, persianDigits: Boolean = true): String {
        val digits = raw.filter { it.isDigit() || it in '۰'..'۹' }
            .map { if (it in '۰'..'۹') '0' + (it - '۰') else it }
            .joinToString("")
        val grouped = digits.chunked(4).joinToString("-")
        return if (persianDigits) PersianFormatter.toPersianDigits(grouped) else grouped
    }

    /**
     * متن آماده و غیرامنیتی مشخصات حساب بانکی برای ارسال به مشتری (در پیامک، واتساپ یا ذیل فاکتور).
     */
    fun formatAccountShareText(
        accountTitle: String,
        bankName: String,
        ownerName: String,
        cardNumber: String,
        iban: String,
        accountNumber: String
    ): String {
        val lines = mutableListOf<String>()
        lines += "💳 مشخصات حساب جهت واریز:"
        val bankLine = listOfNotNull(
            bankName.trim().takeIf { it.isNotBlank() }?.let { "بانک $it" },
            accountTitle.trim().takeIf { it.isNotBlank() && it != bankName.trim() }
        ).joinToString(" · ")
        if (bankLine.isNotBlank()) lines += bankLine
        if (ownerName.isNotBlank()) lines += "به نام: ${ownerName.trim()}"
        if (cardNumber.isNotBlank()) lines += "شماره کارت: ${formatCardNumber(cardNumber)}"
        if (iban.isNotBlank()) {
            val cleanIban = iban.trim().uppercase().let { if (it.startsWith("IR")) it else "IR$it" }
            lines += "شماره شبا: $cleanIban"
        }
        if (accountNumber.isNotBlank()) {
            lines += "شماره حساب: ${PersianFormatter.toPersianDigits(accountNumber.trim())}"
        }
        return lines.joinToString("\n")
    }

    const val DAY_MILLIS: Long = 24L * 60L * 60L * 1000L
}
