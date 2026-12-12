package com.braveboy.resto.domain.treasury

/** نوع حساب مالی: حساب بانکی یا صندوق نقدی. */
enum class AccountType(val code: String, val titleFa: String) {
    BANK("BANK", "حساب بانکی"),
    CASH_BOX("CASH_BOX", "صندوق نقدی");

    companion object {
        fun fromCode(code: String?): AccountType =
            entries.find { it.code.equals(code, ignoreCase = true) } ?: BANK
    }
}

/** جهت تراکنش نقدی روی حساب. */
enum class TransactionDirection(val code: String, val titleFa: String) {
    IN("IN", "ورودی"),
    OUT("OUT", "خروجی");

    companion object {
        fun fromCode(code: String?): TransactionDirection =
            entries.find { it.code.equals(code, ignoreCase = true) } ?: IN
    }
}

/** روش انتقال وجه واقعی در گردش حساب. */
enum class TransactionMethod(val code: String, val titleFa: String) {
    CASH("CASH", "نقدی"),
    POS("POS", "کارتخوان"),
    CARD_TO_CARD("CARD_TO_CARD", "کارت به کارت"),
    TRANSFER_SHABA("TRANSFER_SHABA", "حواله / شبا / پایا"),
    CHEQUE_CLEAR("CHEQUE_CLEAR", "وصول چک"),
    INTERNAL_TRANSFER("INTERNAL_TRANSFER", "انتقال بین حساب‌ها");

    companion object {
        fun fromCode(code: String?): TransactionMethod =
            entries.find { it.code.equals(code, ignoreCase = true) } ?: CARD_TO_CARD
    }
}

/** منشأ تراکنش حساب. */
enum class TransactionSourceType(val code: String, val titleFa: String) {
    SALE("SALE", "فروش"),
    PURCHASE("PURCHASE", "خرید کالا"),
    EXPENSE("EXPENSE", "هزینه جاری"),
    CUSTOMER_SETTLEMENT("CUSTOMER_SETTLEMENT", "دریافت از مشتری"),
    SUPPLIER_SETTLEMENT("SUPPLIER_SETTLEMENT", "پرداخت به تأمین‌کننده"),
    CHEQUE_CLEAR("CHEQUE_CLEAR", "پاس شدن چک"),
    TRANSFER("TRANSFER", "انتقال داخلی"),
    MANUAL("MANUAL", "سند دستی");

    companion object {
        fun fromCode(code: String?): TransactionSourceType =
            entries.find { it.code.equals(code, ignoreCase = true) } ?: MANUAL
    }
}

/** جهت چک: دریافتی از مشتری یا پرداختی (کشیده‌شده توسط ما). */
enum class ChequeDirection(val code: String, val titleFa: String) {
    RECEIVABLE("RECEIVABLE", "چک دریافتی"),
    PAYABLE("PAYABLE", "چک پرداختی");

    companion object {
        fun fromCode(code: String?): ChequeDirection =
            entries.find { it.code.equals(code, ignoreCase = true) } ?: RECEIVABLE
    }
}

/** وضعیت چرخهٔ حیات چک. */
enum class ChequeStatus(val code: String, val titleFa: String) {
    PENDING("PENDING", "در جریان"),
    DEPOSITED("DEPOSITED", "واگذار به بانک"),
    CLEARED("CLEARED", "پاس شده"),
    BOUNCED("BOUNCED", "برگشتی"),
    ENDORSED("ENDORSED", "خرج شده"),
    CANCELLED("CANCELLED", "ابطال شده");

    fun isActiveExposure(): Boolean = this == PENDING || this == DEPOSITED

    companion object {
        fun fromCode(code: String?): ChequeStatus =
            entries.find { it.code.equals(code, ignoreCase = true) } ?: PENDING
    }
}

/** جهت تعهد نسیه/قسط. */
enum class DebtDirection(val code: String, val titleFa: String) {
    RECEIVABLE("RECEIVABLE", "طلب از مشتری"),
    PAYABLE("PAYABLE", "بدهی به تأمین‌کننده");

    companion object {
        fun fromCode(code: String?): DebtDirection =
            entries.find { it.code.equals(code, ignoreCase = true) } ?: RECEIVABLE
    }
}

/** وضعیت تعهد نسیه/قسط. */
enum class DebtStatus(val code: String, val titleFa: String) {
    OPEN("OPEN", "باز"),
    PARTIAL("PARTIAL", "تسویه جزئی"),
    SETTLED("SETTLED", "تسویه کامل"),
    CANCELLED("CANCELLED", "لغو شده");

    fun isOpen(): Boolean = this == OPEN || this == PARTIAL

    companion object {
        fun fromCode(code: String?): DebtStatus =
            entries.find { it.code.equals(code, ignoreCase = true) } ?: OPEN
    }
}

/** نوع طرف حساب در تراکنش، چک و نسیه. */
enum class PartyType(val code: String, val titleFa: String) {
    CUSTOMER("CUSTOMER", "مشتری"),
    SUPPLIER("SUPPLIER", "تأمین‌کننده"),
    OTHER("OTHER", "متفرقه");

    companion object {
        fun fromCode(code: String?): PartyType =
            entries.find { it.code.equals(code, ignoreCase = true) } ?: OTHER
    }
}

/** سطح فوریت سررسید چک یا نسیه. */
enum class DueUrgency(val titleFa: String) {
    OVERDUE("سررسید گذشته"),
    DUE_TODAY("سررسید امروز"),
    DUE_SOON("نزدیک سررسید"),
    UPCOMING("آینده")
}

/** ورودی یک پرداخت فوری (نقد، کارتخوان، کارت‌به‌کارت، حواله). */
data class ImmediatePaymentInput(
    val accountId: String,
    val method: TransactionMethod,
    val amount: Long,
    val receiptRefNumber: String = "",
    val receiptImagePath: String? = null,
    val note: String = ""
)

/** ورودی یک فقره چک در پرداخت ترکیبی یا ثبت چک. */
data class ChequeInput(
    val chequeNumber: String,
    val sayadId: String = "",
    val issuerBankName: String = "",
    val bankAccountId: String? = null,
    val amount: Long,
    val issueDate: Long,
    val dueDate: Long,
    val imagePath: String? = null,
    val note: String = ""
)

/** ورودی یک قسط یا تعهد نسیه. */
data class CreditInstallmentInput(
    val label: String,
    val amount: Long,
    val dueDate: Long,
    val note: String = ""
)

/** برنامهٔ کامل تسویهٔ یک فاکتور (نقد/بانکی + چک‌ها + نسیه/اقساط). */
data class PaymentSplitPlan(
    val immediatePayments: List<ImmediatePaymentInput> = emptyList(),
    val cheques: List<ChequeInput> = emptyList(),
    val creditInstallments: List<CreditInstallmentInput> = emptyList()
) {
    val immediateTotal: Long get() = immediatePayments.sumOf { it.amount.coerceAtLeast(0L) }
    val chequesTotal: Long get() = cheques.sumOf { it.amount.coerceAtLeast(0L) }
    val creditTotal: Long get() = creditInstallments.sumOf { it.amount.coerceAtLeast(0L) }
    val grandAllocated: Long get() = immediateTotal + chequesTotal + creditTotal
    val isEmpty: Boolean get() = immediatePayments.isEmpty() && cheques.isEmpty() && creditInstallments.isEmpty()
}
