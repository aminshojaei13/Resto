package com.braveboy.resto

import com.braveboy.resto.domain.validation.EmailValidator
import com.braveboy.resto.domain.validation.PhoneValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FieldValidatorsUnitTest {

    @Test
    fun phoneAcceptsMobileWithPersianAndLatinDigitsAndSeparators() {
        assertTrue(PhoneValidator.isValid("09121234567"))
        assertTrue(PhoneValidator.isValid("۰۹۱۲ ۱۲۳ ۴۵۶۷"))
        assertTrue(PhoneValidator.isValid("0912-123-4567"))
        assertTrue(PhoneValidator.isValid("+98 912 123 4567"))
        assertTrue(PhoneValidator.isValid("02122334455"))
    }

    @Test
    fun phoneRejectsArbitraryText() {
        assertFalse(PhoneValidator.isValid("abc"))
        assertFalse(PhoneValidator.isValid("0912"))
        assertFalse(PhoneValidator.isValid("09121234"))
        assertFalse(PhoneValidator.isValid(""))
    }

    @Test
    fun phoneNormalizesToCanonicalForm() {
        assertEquals("09121234567", PhoneValidator.normalize("+98 912 123 4567"))
        assertEquals("09121234567", PhoneValidator.normalize("۰۹۱۲۱۲۳۴۵۶۷"))
    }

    @Test
    fun emailAcceptsValidAndTrimsWhitespace() {
        assertTrue(EmailValidator.isValid("user@example.com"))
        assertTrue(EmailValidator.isValid("  first.last+tag@shop.co.ir  "))
    }

    @Test
    fun emailRejectsMalformedInput() {
        assertFalse(EmailValidator.isValid("abc"))
        assertFalse(EmailValidator.isValid("user@"))
        assertFalse(EmailValidator.isValid("user@domain"))
        assertFalse(EmailValidator.isValid("@domain.com"))
        assertFalse(EmailValidator.isValid("us er@domain.com"))
        assertFalse(EmailValidator.isValid(""))
    }
}
