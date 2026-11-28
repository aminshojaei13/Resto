package com.braveboy.resto.domain.validation

/**
 * اعتبارسنجی مشترک فیلدهای ورودی. هر قاعده فقط در این فایل تعریف می‌شود.
 */
object PhoneValidator {

    /**
     * ارقام فارسی/عربی را به لاتین تبدیل می‌کند، جداکننده‌ها و فاصله را حذف می‌کند
     * و پیشوند +98 / 0098 را به 0 تبدیل می‌کند.
     */
    fun normalize(input: String): String {
        val digits = buildString {
            for (ch in input) {
                when (ch) {
                    in '۰'..'۹' -> append('0' + (ch - '۰'))
                    in '٠'..'٩' -> append('0' + (ch - '٠'))
                    else -> append(ch)
                }
            }
        }
        val stripped = digits.filterNot { it == ' ' || it == '-' || it == '(' || it == ')' || it == '.' || it == '\u200c' || it == '\u00a0' }
        return when {
            stripped.startsWith("+98") -> "0" + stripped.removePrefix("+98")
            stripped.startsWith("0098") -> "0" + stripped.removePrefix("0098")
            else -> stripped
        }
    }

    /** موبایل: 09XXXXXXXXX؛ تلفن ثابت: 0 + کد شهر (۱ تا ۸) + ۷ یا ۸ رقم. */
    fun isValid(input: String): Boolean {
        val normalized = normalize(input)
        return MOBILE.matches(normalized) || LANDLINE.matches(normalized)
    }

    private val MOBILE = Regex("^09\\d{9}$")
    private val LANDLINE = Regex("^0[1-8]\\d{9,10}$")
}

object EmailValidator {
    private val PATTERN = Regex("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?)*\\.[A-Za-z]{2,}$")

    fun isValid(input: String): Boolean = PATTERN.matches(input.trim()) && input.trim().length <= 254
}
