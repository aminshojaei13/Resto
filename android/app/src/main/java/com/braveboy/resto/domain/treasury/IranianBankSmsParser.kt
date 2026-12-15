package com.braveboy.resto.domain.treasury

import com.braveboy.resto.data.model.FinancialAccount
import java.security.MessageDigest

/**
 * خروجی تجزیهٔ قطعی یک پیامک بانکی ایرانی.
 * تمام مبلغ‌های بانکی که با «ریال» ارسال شده باشند در صورت انتخاب «تومان» به‌صورت خودکار تقسیم بر ۱۰ می‌شوند.
 */
data class ParsedBankSms(
    val bankName: String,
    val direction: TransactionDirection,
    val amountToman: Long,
    val originalAmountRaw: Long,
    val rawUnit: String, // "RIAL" | "TOMAN"
    val method: TransactionMethod,
    val cardLast4: String = "",
    val accountFragment: String = "",
    val refNumber: String = "",
    val balanceAfter: Long? = null,
    val isChequeHint: Boolean = false,
    val chequeNumber: String = "",
    val counterpartyHint: String = "",
    val messageHash: String = ""
)

object IranianBankSmsParser {

    private val PERSIAN_TO_EN = mapOf(
        '۰' to '0', '۱' to '1', '۲' to '2', '۳' to '3', '۴' to '4',
        '۵' to '5', '۶' to '6', '۷' to '7', '۸' to '8', '۹' to '9',
        '٠' to '0', '١' to '1', '٢' to '2', '٣' to '3', '٤' to '4',
        '٥' to '5', '٦' to '6', '٧' to '7', '٨' to '8', '٩' to '9'
    )

    private val BANK_SENDERS_AND_KEYWORDS = listOf(
        "mellat" to "ملت",
        "ملت" to "ملت",
        "melli" to "ملی",
        "bmi" to "ملی",
        "ملی" to "ملی",
        "saderat" to "صادرات",
        "bsi" to "صادرات",
        "صادرات" to "صادرات",
        "tejarat" to "تجارت",
        "تجارت" to "تجارت",
        "saman" to "سامان",
        "سامان" to "سامان",
        "pasargad" to "پاسارگاد",
        "bpi" to "پاسارگاد",
        "پاسارگاد" to "پاسارگاد",
        "parsian" to "پارسیان",
        "پارسیان" to "پارسیان",
        "sepah" to "سپه",
        "سپه" to "سپه",
        "keshavarzi" to "کشاورزی",
        "bki" to "کشاورزی",
        "کشاورزی" to "کشاورزی",
        "maskan" to "مسکن",
        "مسکن" to "مسکن",
        "refah" to "رفاه",
        "رفاه" to "رفاه",
        "resalat" to "رسالت",
        "رسالت" to "رسالت",
        "mehreiran" to "مهر ایران",
        "مهر ایران" to "مهر ایران",
        "مهرایران" to "مهر ایران",
        "enbank" to "اقتصاد نوین",
        "اقتصاد نوین" to "اقتصاد نوین",
        "اقتصادنوین" to "اقتصاد نوین",
        "shahr" to "شهر",
        "شهر" to "شهر",
        "ayandeh" to "آینده",
        "آینده" to "آینده",
        "sina" to "سینا",
        "سینا" to "سینا",
        "karafarin" to "کارآفرین",
        "کارآفرین" to "کارآفرین",
        "day" to "دی",
        "بانک دی" to "دی",
        "blubank" to "بلو",
        "blu" to "بلو",
        "بلو" to "بلو",
        "wepod" to "ویپاد",
        "ویپاد" to "ویپاد",
        "postbank" to "پست بانک",
        "پست بانک" to "پست بانک",
        "گردشگری" to "گردشگری",
        "ایران زمین" to "ایران زمین",
        "سرمایه" to "سرمایه",
        "خاورمیانه" to "خاورمیانه"
    )

    private val OTP_NOISE_KEYWORDS = listOf(
        "رمز پویا", "رمزپویا", "رمز دوم", "کد تایید", "کد تأیید",
        "کد ورود", "otp", "cvv", "رمز اینترنتی", "رمز یکبار"
    )

    private val INFLOW_KEYWORDS = listOf(
        "واریز", "واريز", "بستانکار", "افزایش", "دریافت", "دريافت",
        "پاس شد", "وصول", "برگشت وجه", "تسهیلات واریز"
    )

    private val OUTFLOW_KEYWORDS = listOf(
        "برداشت", "بدهکار", "کسر", "پرداخت", "خرید از", "خريد",
        "کارمزد", "قبض", "انتقال از", "انتقال به غیر"
    )

    fun normalizeDigits(text: String): String = buildString(text.length) {
        for (ch in text) {
            append(PERSIAN_TO_EN[ch] ?: ch)
        }
    }

    /**
     * بررسی می‌کند آیا پیامک دریافت‌شده یک پیامک تراکنش بانکی واقعی است (نه رمز پویا/تبلیغات).
     */
    fun parse(
        sender: String,
        rawBody: String,
        receivedAt: Long,
        appCurrencyUnit: String = "تومان"
    ): ParsedBankSms? {
        if (rawBody.isBlank()) return null
        val normalized = normalizeDigits(rawBody)
            .replace('ي', 'ی')
            .replace('ك', 'ک')
            .replace('\u200C', ' ')
        val lower = normalized.lowercase()
        val senderLower = normalizeDigits(sender).lowercase()

        // پیامک‌های رمز پویا یا ورود را رد کن مگر این‌که صراحتاً واریز/برداشت قطعی باشند
        val hasTxKeyword = INFLOW_KEYWORDS.any { lower.contains(it) } ||
            OUTFLOW_KEYWORDS.any { lower.contains(it) } ||
            Regex("""[+-]\s*[\d,٬]{3,}""").containsMatchIn(normalized)
        if (OTP_NOISE_KEYWORDS.any { lower.contains(it) } &&
            !lower.contains("واریز") && !lower.contains("برداشت")
        ) {
            return null
        }

        val bankName = detectBankName(senderLower, lower)
        val hasAccountIndicator = lower.contains("حساب") ||
            lower.contains("کارت") ||
            lower.contains("مانده") ||
            lower.contains("موجودی") ||
            lower.contains("مبلغ") ||
            lower.contains("شبا") ||
            lower.contains("چک")

        if (!hasTxKeyword || (!hasAccountIndicator && bankName.isBlank())) {
            return null
        }

        val direction = detectDirection(normalized, lower) ?: return null
        val amountInfo = extractAmount(normalized, lower, appCurrencyUnit) ?: return null
        if (amountInfo.amountInAppUnit <= 0L) return null

        val balanceAfter = extractBalance(normalized, amountInfo.rawUnit, appCurrencyUnit)
        val cardLast4 = extractCardLast4(normalized)
        val accountFragment = extractAccountFragment(normalized)
        val refNumber = extractRefNumber(normalized)
        val isCheque = lower.contains("چک") || lower.contains("صیاد") || lower.contains("کلر")
        val chequeNo = if (isCheque) extractChequeNumber(normalized) else ""
        val method = detectMethod(lower, isCheque)
        val counterpartyHint = extractCounterpartyHint(normalized)

        return ParsedBankSms(
            bankName = bankName,
            direction = direction,
            amountToman = amountInfo.amountInAppUnit,
            originalAmountRaw = amountInfo.rawAmount,
            rawUnit = amountInfo.rawUnit,
            method = method,
            cardLast4 = cardLast4,
            accountFragment = accountFragment,
            refNumber = refNumber,
            balanceAfter = balanceAfter,
            isChequeHint = isCheque,
            chequeNumber = chequeNo,
            counterpartyHint = counterpartyHint,
            messageHash = computeMessageHash(sender, rawBody, receivedAt)
        )
    }

    /** تطبیق هوشمند پیامک با حساب‌های بانکی تعریف‌شده در اپ. */
    fun matchBankAccount(
        parsed: ParsedBankSms,
        accounts: List<FinancialAccount>
    ): FinancialAccount? {
        val bankAccounts = accounts.filter { it.isActive && it.type == AccountType.BANK }
        if (bankAccounts.isEmpty()) return null

        if (parsed.cardLast4.isNotBlank()) {
            bankAccounts.firstOrNull {
                normalizeDigits(it.cardNumber).endsWith(parsed.cardLast4)
            }?.let { return it }
        }
        if (parsed.accountFragment.length >= 4) {
            val frag = parsed.accountFragment
            bankAccounts.firstOrNull { acct ->
                val cleanAcct = normalizeDigits(acct.accountNumber)
                val cleanIban = normalizeDigits(acct.iban)
                cleanAcct.endsWith(frag) || cleanAcct.contains(frag) || cleanIban.endsWith(frag)
            }?.let { return it }
        }
        if (parsed.bankName.isNotBlank()) {
            val matchedByBank = bankAccounts.filter { acct ->
                acct.bankName.contains(parsed.bankName, ignoreCase = true) ||
                    acct.title.contains(parsed.bankName, ignoreCase = true)
            }
            if (matchedByBank.size == 1) return matchedByBank.first()
            matchedByBank.firstOrNull { it.isDefault }?.let { return it }
            if (matchedByBank.isNotEmpty()) return matchedByBank.first()
        }
        return null
    }

    fun computeMessageHash(sender: String, rawBody: String, receivedAt: Long): String {
        val minuteBucket = receivedAt / 60_000L
        val seed = "${normalizeDigits(sender).trim()}|${normalizeDigits(rawBody).trim().replace(Regex("\\s+"), " ")}|$minuteBucket"
        val digest = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(32)
    }

    private fun detectBankName(senderLower: String, bodyLower: String): String {
        for ((key, faName) in BANK_SENDERS_AND_KEYWORDS) {
            if (senderLower.contains(key) || bodyLower.contains(key)) return faName
        }
        return ""
    }

    private fun detectDirection(normalized: String, lower: String): TransactionDirection? {
        val outScore = OUTFLOW_KEYWORDS.count { lower.contains(it) } +
            if (Regex("""برداشت|بدهکار|انتقال\s+از|کسر|-""").containsMatchIn(normalized)) 2 else 0
        val inScore = INFLOW_KEYWORDS.count { lower.contains(it) } +
            if (Regex("""واریز|بستانکار|دریافت|\+""").containsMatchIn(normalized)) 2 else 0

        // در پیامک‌هایی مثل «انتقال وجه از کارت ... به کارت ...»، اگر عبارت «واریز» بود ورودی است؛ اگر «برداشت/انتقال از» بدون واریز بود خروجی است
        return when {
            inScore > outScore -> TransactionDirection.IN
            outScore > inScore -> TransactionDirection.OUT
            lower.contains("واریز") -> TransactionDirection.IN
            lower.contains("برداشت") || lower.contains("پرداخت") || lower.contains("خرید") -> TransactionDirection.OUT
            else -> null
        }
    }

    private data class AmountExtract(
        val rawAmount: Long,
        val rawUnit: String,
        val amountInAppUnit: Long
    )

    private fun extractAmount(
        normalized: String,
        lower: String,
        appCurrencyUnit: String
    ): AmountExtract? {
        val patterns = listOf(
            Regex("""(?:مبلغ|واريز|واریز|برداشت|انتقال|پرداخت|خريد|خرید|مبلغ\s*تراکنش)\s*:?\s*[+-]?\s*([\d,٬]+)\s*(ريال|ریال|تومان)?"""),
            Regex("""[+-]\s*([\d,٬]{3,})\s*(ريال|ریال|تومان)?"""),
            Regex("""([\d,٬]{4,})\s*(ريال|ریال|تومان)""")
        )
        for (regex in patterns) {
            val match = regex.find(normalized) ?: continue
            val rawNum = parseCleanNumber(match.groupValues[1]) ?: continue
            if (rawNum <= 0L) continue
            val explicitUnit = match.groupValues.getOrNull(2).orEmpty()
            val rawUnit = when {
                explicitUnit.contains("تومان") -> "TOMAN"
                explicitUnit.contains("ریال") || explicitUnit.contains("ريال") -> "RIAL"
                lower.contains("تومان") -> "TOMAN"
                else -> "RIAL" // پیش‌فرض پیامک‌های بانکی ایران ریال است
            }
            val converted = convertUnit(rawNum, rawUnit, appCurrencyUnit)
            return AmountExtract(rawNum, rawUnit, converted)
        }
        return null
    }

    private fun extractBalance(
        normalized: String,
        defaultUnit: String,
        appCurrencyUnit: String
    ): Long? {
        val regex = Regex("""(?:مانده|موجودی|موجودي)\s*:?\s*([\d,٬]+)\s*(ريال|ریال|تومان)?""")
        val match = regex.find(normalized) ?: return null
        val raw = parseCleanNumber(match.groupValues[1]) ?: return null
        val unit = when {
            match.groupValues[2].contains("تومان") -> "TOMAN"
            match.groupValues[2].contains("ریال") || match.groupValues[2].contains("ريال") -> "RIAL"
            else -> defaultUnit
        }
        return convertUnit(raw, unit, appCurrencyUnit)
    }

    private fun convertUnit(rawAmount: Long, rawUnit: String, appCurrencyUnit: String): Long {
        val appUsesToman = appCurrencyUnit.contains("تومان")
        return when {
            rawUnit == "RIAL" && appUsesToman -> rawAmount / 10L
            rawUnit == "TOMAN" && !appUsesToman -> rawAmount * 10L
            else -> rawAmount
        }
    }

    private fun extractCardLast4(normalized: String): String {
        val cardMasked = Regex("""(?:کارت|card)\s*:?\s*(?:\d{4,6}[*xX\-]{2,8})?(\d{4})\b""", RegexOption.IGNORE_CASE)
            .find(normalized)
        if (cardMasked != null) return cardMasked.groupValues[1]

        val maskedGeneric = Regex("""\b\d{4,6}\*+(\d{4})\b""").find(normalized)
        if (maskedGeneric != null) return maskedGeneric.groupValues[1]

        val star4 = Regex("""\*+(\d{4})\b""").find(normalized)
        return star4?.groupValues?.get(1) ?: ""
    }

    private fun extractAccountFragment(normalized: String): String {
        val acct = Regex("""(?:حساب|شماره حساب|حساب\s*:)\s*:?\s*[\d.\-*xX]*?(\d{4,10})\b""")
            .find(normalized)
        return acct?.groupValues?.get(1) ?: ""
    }

    private fun extractRefNumber(normalized: String): String {
        val ref = Regex("""(?:پیگیری|پيگيري|مرجع|رهگیری|رهگيري|سند)\s*:?\s*([A-Za-z0-9\-]{4,24})""")
            .find(normalized)
        return ref?.groupValues?.get(1) ?: ""
    }

    private fun extractChequeNumber(normalized: String): String {
        val chq = Regex("""(?:چک|صیاد|سریال)\s*(?:شماره|به شماره)?\s*:?\s*(\d{4,16})""")
            .find(normalized)
        return chq?.groupValues?.get(1) ?: ""
    }

    private fun extractCounterpartyHint(normalized: String): String {
        val hint = Regex("""(?:بابت|به نام|به حساب|از طرف|فروشگاه)\s*:?\s*([^\n\r،,]{3,40})""")
            .find(normalized)
        return hint?.groupValues?.get(1)?.trim() ?: ""
    }

    private fun detectMethod(lower: String, isCheque: Boolean): TransactionMethod = when {
        isCheque -> TransactionMethod.CHEQUE_CLEAR
        lower.contains("شبا") || lower.contains("پایا") || lower.contains("ساتنا") || lower.contains("پل") || lower.contains("حواله") ->
            TransactionMethod.TRANSFER_SHABA
        lower.contains("پوز") || lower.contains("کارتخوان") || lower.contains("پایانه") || lower.contains("خرید") ->
            TransactionMethod.POS
        lower.contains("نقد") -> TransactionMethod.CASH
        else -> TransactionMethod.CARD_TO_CARD
    }

    private fun parseCleanNumber(text: String): Long? {
        val digits = text.replace(",", "").replace("٬", "").trim()
        return digits.toLongOrNull()
    }
}
