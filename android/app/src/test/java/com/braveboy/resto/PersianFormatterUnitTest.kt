package com.braveboy.resto

import com.braveboy.resto.util.PersianFormatter
import org.junit.Assert.assertEquals
import org.junit.Test

class PersianFormatterUnitTest {

    @Test
    fun toPersianDigits_convertsEnglishDigitsToPersian() {
        val englishStr = "Order #12345 - Total: $67890.00"
        val persianStr = PersianFormatter.toPersianDigits(englishStr)
        assertEquals("Order #۱۲۳۴۵ - Total: $۶۷۸۹۰.۰۰", persianStr)
    }

    @Test
    fun formatCurrency_formatsTomanCorrectly() {
        val amount = 12500000.0
        val formatted = PersianFormatter.formatCurrency(amount, "تومان", isPersian = true)
        assertEquals("۱۲,۵۰۰,۰۰۰ تومان", formatted)
    }

    @Test
    fun formatShamsiDate_convertsGregorianToPersianSolarHijri() {
        // February 23, 2025 corresponds to 5 Esfand 1403 (1403/12/05)
        val timestamp = 1740312000000L // Feb 23, 2025
        val shamsiStr = PersianFormatter.formatShamsiDate(timestamp, isPersian = true)
        // Should contain Persian year "۱۴۰۳"
        org.junit.Assert.assertTrue(shamsiStr.contains("۱۴۰۳"))
    }

    @Test
    fun jalaliToMillis_firstFarvardin1403_is20March2024() {
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = PersianFormatter.jalaliToMillis(1403, 1, 1) }
        assertEquals(2024, cal.get(java.util.Calendar.YEAR))
        assertEquals(java.util.Calendar.MARCH, cal.get(java.util.Calendar.MONTH))
        assertEquals(20, cal.get(java.util.Calendar.DAY_OF_MONTH))
    }

    @Test
    fun jalaliMonthLength_handlesLeapAndRegularEsfand() {
        assertEquals(31, PersianFormatter.jalaliMonthLength(1403, 1))
        assertEquals(30, PersianFormatter.jalaliMonthLength(1403, 7))
        assertEquals(30, PersianFormatter.jalaliMonthLength(1403, 12))
        assertEquals(29, PersianFormatter.jalaliMonthLength(1402, 12))
        assertEquals(30, PersianFormatter.jalaliMonthLength(1399, 12))
    }

    @Test
    fun shamsiDate_roundTripsThroughParse() {
        val millis = PersianFormatter.jalaliToMillis(1404, 9, 15)
        val text = PersianFormatter.formatShamsiDate(millis)
        assertEquals(millis, PersianFormatter.parseShamsiDate(text))
        assertEquals(null, PersianFormatter.parseShamsiDate("نامعتبر"))
    }
}
