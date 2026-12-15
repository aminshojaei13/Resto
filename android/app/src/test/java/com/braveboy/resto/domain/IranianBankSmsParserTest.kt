package com.braveboy.resto.domain

import com.braveboy.resto.data.model.FinancialAccount
import com.braveboy.resto.domain.treasury.AccountType
import com.braveboy.resto.domain.treasury.IranianBankSmsParser
import com.braveboy.resto.domain.treasury.TransactionDirection
import com.braveboy.resto.domain.treasury.TransactionMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IranianBankSmsParserTest {

    private val now = 1_750_000_000_000L

    @Test
    fun `parses Mellat inflow SMS converting Rial to Toman and extracting card and balance`() {
        val body = """
            بانک ملت
            واریز مبلغ: ۲۵,۰۰۰,۰۰۰ ریال
            حساب: *1234
            کارت: 610433******5678
            مانده: 120,000,000 ریال
            کد پیگیری: 998877
        """.trimIndent()

        val parsed = IranianBankSmsParser.parse("BankMellat", body, now, "تومان")
        assertNotNull(parsed)
        parsed!!
        assertEquals("ملت", parsed.bankName)
        assertEquals(TransactionDirection.IN, parsed.direction)
        assertEquals(2_500_000L, parsed.amountToman)
        assertEquals(25_000_000L, parsed.originalAmountRaw)
        assertEquals("RIAL", parsed.rawUnit)
        assertEquals("5678", parsed.cardLast4)
        assertEquals(12_000_000L, parsed.balanceAfter)
        assertEquals("998877", parsed.refNumber)
    }

    @Test
    fun `parses outflow shaba transfer SMS accurately`() {
        val body = "بانک سامان: برداشت مبلغ 8,500,000 ریال بابت حواله شبا به شرکت پخش بهار پیگیری: 445511"
        val parsed = IranianBankSmsParser.parse("SamanBank", body, now, "تومان")
        assertNotNull(parsed)
        parsed!!
        assertEquals("سامان", parsed.bankName)
        assertEquals(TransactionDirection.OUT, parsed.direction)
        assertEquals(850_000L, parsed.amountToman)
        assertEquals(TransactionMethod.TRANSFER_SHABA, parsed.method)
        assertEquals("445511", parsed.refNumber)
    }

    @Test
    fun `keeps explicit Toman amounts without dividing by 10`() {
        val body = "بلو: واریز ۱,۲۰۰,۰۰۰ تومان به حساب شما بابت علی حسینی"
        val parsed = IranianBankSmsParser.parse("BluBank", body, now, "تومان")
        assertNotNull(parsed)
        parsed!!
        assertEquals("بلو", parsed.bankName)
        assertEquals(TransactionDirection.IN, parsed.direction)
        assertEquals(1_200_000L, parsed.amountToman)
        assertEquals("TOMAN", parsed.rawUnit)
    }

    @Test
    fun `detects cheque SMS and extracts cheque serial number`() {
        val body = "بانک ملی: چک شماره 884422 به مبلغ 50,000,000 ریال به حساب 0102034455 واریز (وصول) شد"
        val parsed = IranianBankSmsParser.parse("BMI", body, now, "تومان")
        assertNotNull(parsed)
        parsed!!
        assertTrue(parsed.isChequeHint)
        assertEquals("884422", parsed.chequeNumber)
        assertEquals(5_000_000L, parsed.amountToman)
        assertEquals(TransactionDirection.IN, parsed.direction)
    }

    @Test
    fun `rejects OTP and dynamic password SMS`() {
        val otp = "بانک ملت: رمز پویا: 482910 مبلغ 1,500,000 ریال جهت خرید اینترنتی"
        assertNull(IranianBankSmsParser.parse("BankMellat", otp, now, "تومان"))
    }

    @Test
    fun `matches parsed SMS to stored bank account by card last 4`() {
        val body = "بانک تجارت: برداشت 4,000,000 ریال کارت 585983******4321"
        val parsed = IranianBankSmsParser.parse("Tejarat", body, now, "تومان")!!
        val accounts = listOf(
            FinancialAccount(
                id = "a1",
                orgId = "o1",
                storeId = "s1",
                type = AccountType.BANK,
                title = "حساب ملی",
                bankName = "ملی",
                cardNumber = "6037991122339999"
            ),
            FinancialAccount(
                id = "a2",
                orgId = "o1",
                storeId = "s1",
                type = AccountType.BANK,
                title = "حساب تجارت اصلی",
                bankName = "تجارت",
                cardNumber = "5859831122334321"
            )
        )
        val matched = IranianBankSmsParser.matchBankAccount(parsed, accounts)
        assertEquals("a2", matched?.id)
    }
}
