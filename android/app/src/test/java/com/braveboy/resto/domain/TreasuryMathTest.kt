package com.braveboy.resto.domain

import com.braveboy.resto.domain.treasury.AccountTxSummary
import com.braveboy.resto.domain.treasury.ChequeInput
import com.braveboy.resto.domain.treasury.CreditGuaranteeType
import com.braveboy.resto.domain.treasury.CreditInstallmentInput
import com.braveboy.resto.domain.treasury.DueUrgency
import com.braveboy.resto.domain.treasury.ImmediatePaymentInput
import com.braveboy.resto.domain.treasury.PaymentSplitPlan
import com.braveboy.resto.domain.treasury.TransactionDirection
import com.braveboy.resto.domain.treasury.TransactionMethod
import com.braveboy.resto.domain.treasury.TreasuryMath
import com.braveboy.resto.util.PersianFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TreasuryMathTest {

    @Test
    fun `computeAccountBalance sums initial plus inflows minus outflows`() {
        val txs = listOf(
            AccountTxSummary(TransactionDirection.IN, 2_500_000L),
            AccountTxSummary(TransactionDirection.OUT, 800_000L),
            AccountTxSummary(TransactionDirection.IN, 300_000L),
            AccountTxSummary(TransactionDirection.OUT, 0L)
        )
        val balance = TreasuryMath.computeAccountBalance(initialBalance = 10_000_000L, transactions = txs)
        assertEquals(12_000_000L, balance)
    }

    @Test
    fun `validatePaymentSplit accepts balanced combined plan`() {
        val now = 1_750_000_000_000L
        val plan = PaymentSplitPlan(
            immediatePayments = listOf(
                ImmediatePaymentInput(
                    accountId = "acc_1",
                    method = TransactionMethod.CARD_TO_CARD,
                    amount = 3_000_000L
                )
            ),
            cheques = listOf(
                ChequeInput(
                    chequeNumber = "100201",
                    bankAccountId = "acc_1",
                    amount = 4_000_000L,
                    issueDate = now,
                    dueDate = now + 30L * TreasuryMath.DAY_MILLIS
                )
            ),
            creditInstallments = listOf(
                CreditInstallmentInput(
                    label = "مانده نسیه",
                    amount = 3_000_000L,
                    dueDate = now + 60L * TreasuryMath.DAY_MILLIS
                )
            )
        )

        assertEquals(10_000_000L, plan.grandAllocated)
        assertNull(TreasuryMath.validatePaymentSplit(10_000_000L, plan, isPayableCheque = true))
    }

    @Test
    fun `validatePaymentSplit requires bankAccountId for payable cheques only`() {
        val now = 1_750_000_000_000L
        val plan = PaymentSplitPlan(
            cheques = listOf(
                ChequeInput(
                    chequeNumber = "554433",
                    bankAccountId = null,
                    amount = 5_000_000L,
                    issueDate = now,
                    dueDate = now + TreasuryMath.DAY_MILLIS
                )
            )
        )

        assertNotNull(TreasuryMath.validatePaymentSplit(5_000_000L, plan, isPayableCheque = true))
        assertNull(TreasuryMath.validatePaymentSplit(5_000_000L, plan, isPayableCheque = false))
    }

    @Test
    fun `validatePaymentSplit rejects mismatched totals when exact match required`() {
        val plan = PaymentSplitPlan(
            immediatePayments = listOf(
                ImmediatePaymentInput(
                    accountId = "acc_1",
                    method = TransactionMethod.CASH,
                    amount = 4_000_000L
                )
            )
        )
        assertNotNull(TreasuryMath.validatePaymentSplit(5_000_000L, plan, isPayableCheque = false, requireExactMatch = true))
        assertNull(TreasuryMath.validatePaymentSplit(5_000_000L, plan, isPayableCheque = false, requireExactMatch = false))
    }

    @Test
    fun `generateMonthlyInstallments preserves exact sum and clamps Jalali month lengths`() {
        // 31 Shahrivar 1404 -> next month Mehr (30 days), ..., Esfand (29 days)
        val start = PersianFormatter.jalaliToMillis(1404, 6, 31)
        val installments = TreasuryMath.generateMonthlyInstallments(
            totalAmount = 10_000_000L,
            count = 3,
            firstDueDateMillis = start
        )
        assertEquals(3, installments.size)
        assertEquals(10_000_000L, installments.sumOf { it.amount })
        assertEquals(3_333_333L, installments[0].amount)
        assertEquals(3_333_334L, installments[2].amount)

        val (_, m0, d0) = PersianFormatter.toJalaliParts(installments[0].dueDate)
        val (_, m1, d1) = PersianFormatter.toJalaliParts(installments[1].dueDate)
        val (_, m2, d2) = PersianFormatter.toJalaliParts(installments[2].dueDate)
        assertEquals(6 to 31, m0 to d0)
        assertEquals(7 to 30, m1 to d1)
        assertEquals(8 to 30, m2 to d2)
    }

    @Test
    fun `classifyDueUrgency distinguishes overdue, today, soon, and upcoming`() {
        val now = PersianFormatter.jalaliToMillis(1405, 5, 10) + 12L * 60 * 60 * 1000
        val yesterday = now - TreasuryMath.DAY_MILLIS
        val today = now + 1_000L
        val tomorrow = now + TreasuryMath.DAY_MILLIS
        val nextWeek = now + 7L * TreasuryMath.DAY_MILLIS

        assertEquals(DueUrgency.OVERDUE, TreasuryMath.classifyDueUrgency(yesterday, now, leadDays = 1))
        assertEquals(DueUrgency.DUE_TODAY, TreasuryMath.classifyDueUrgency(today, now, leadDays = 1))
        assertEquals(DueUrgency.DUE_SOON, TreasuryMath.classifyDueUrgency(tomorrow, now, leadDays = 1))
        assertEquals(DueUrgency.UPCOMING, TreasuryMath.classifyDueUrgency(nextWeek, now, leadDays = 1))
    }

    @Test
    fun `formatAccountShareText outputs clean non-sensitive bank details`() {
        val text = TreasuryMath.formatAccountShareText(
            accountTitle = "حساب اصلی مغازه",
            bankName = "ملت",
            ownerName = "امین شجاعی",
            cardNumber = "6104337912345678",
            iban = "ir120120000000001234567890",
            accountNumber = "12345678"
        )
        assertTrue(text.contains("بانک ملت"))
        assertTrue(text.contains("امین شجاعی"))
        assertTrue(text.contains("۶۱۰۴-۳۳۷۹-۱۲۳۴-۵۶۷۸"))
        assertTrue(text.contains("IR120120000000001234567890"))
    }

    @Test
    fun `credit installments validate cleanly with no receipt promissory note or cheque`() {
        val installments = TreasuryMath.generateMonthlyInstallments(
            totalAmount = 4_500_000L,
            count = 2,
            firstDueDateMillis = 1_780_000_000_000L
        )
        assertTrue(installments.all { it.guaranteeType == CreditGuaranteeType.NONE })
        assertTrue(installments.all { it.guaranteeRef.isEmpty() && it.guaranteeImagePath == null })

        val plan = PaymentSplitPlan(creditInstallments = installments)
        assertNull(
            TreasuryMath.validatePaymentSplit(
                totalAmount = 4_500_000L,
                plan = plan,
                isPayableCheque = true,
                requireExactMatch = true
            )
        )
    }

    @Test
    fun `CreditGuaranteeType fromCode falls back safely to NONE`() {
        assertEquals(CreditGuaranteeType.NONE, CreditGuaranteeType.fromCode(null))
        assertEquals(CreditGuaranteeType.NONE, CreditGuaranteeType.fromCode("UNKNOWN"))
        assertEquals(CreditGuaranteeType.RECEIPT, CreditGuaranteeType.fromCode("receipt"))
        assertEquals(CreditGuaranteeType.PROMISSORY_NOTE, CreditGuaranteeType.fromCode("PROMISSORY_NOTE"))
        assertEquals(CreditGuaranteeType.GUARANTEE_CHEQUE, CreditGuaranteeType.fromCode("GUARANTEE_CHEQUE"))
    }
}
