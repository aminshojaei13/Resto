package com.braveboy.resto.data.local.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.braveboy.resto.data.model.AccountTransaction
import com.braveboy.resto.data.model.BankSmsRecord
import com.braveboy.resto.data.model.Cheque
import com.braveboy.resto.data.model.CreditDebt
import com.braveboy.resto.data.model.FinancialAccount
import com.braveboy.resto.domain.treasury.AccountType
import com.braveboy.resto.domain.treasury.BankSmsAppliedTarget
import com.braveboy.resto.domain.treasury.BankSmsStatus
import com.braveboy.resto.domain.treasury.ChequeDirection
import com.braveboy.resto.domain.treasury.ChequeStatus
import com.braveboy.resto.domain.treasury.CreditGuaranteeType
import com.braveboy.resto.domain.treasury.DebtDirection
import com.braveboy.resto.domain.treasury.DebtStatus
import com.braveboy.resto.domain.treasury.PartyType
import com.braveboy.resto.domain.treasury.TransactionDirection
import com.braveboy.resto.domain.treasury.TransactionMethod
import com.braveboy.resto.domain.treasury.TransactionSourceType

@Entity(
    tableName = "financial_accounts",
    indices = [Index("orgId"), Index("storeId"), Index("type")]
)
data class FinancialAccountEntity(
    @PrimaryKey val id: String,
    val orgId: String,
    val storeId: String,
    /** BANK | CASH_BOX */
    val type: String,
    val title: String,
    val bankName: String = "",
    val ownerName: String = "",
    val cardNumber: String = "",
    val iban: String = "",
    val accountNumber: String = "",
    val initialBalance: Long = 0L,
    val initialBalanceDate: Long = 0L,
    val isDefault: Boolean = false,
    val isActive: Boolean = true,
    val note: String = "",
    val createdAt: Long = 0L
) {
    fun toDomain() = FinancialAccount(
        id = id,
        orgId = orgId,
        storeId = storeId,
        type = AccountType.fromCode(type),
        title = title,
        bankName = bankName,
        ownerName = ownerName,
        cardNumber = cardNumber,
        iban = iban,
        accountNumber = accountNumber,
        initialBalance = initialBalance,
        initialBalanceDate = initialBalanceDate,
        isDefault = isDefault,
        isActive = isActive,
        note = note,
        createdAt = createdAt
    )
}

fun FinancialAccount.toEntity() = FinancialAccountEntity(
    id = id,
    orgId = orgId,
    storeId = storeId,
    type = type.code,
    title = title,
    bankName = bankName,
    ownerName = ownerName,
    cardNumber = cardNumber,
    iban = iban,
    accountNumber = accountNumber,
    initialBalance = initialBalance,
    initialBalanceDate = initialBalanceDate,
    isDefault = isDefault,
    isActive = isActive,
    note = note,
    createdAt = createdAt
)

@Entity(
    tableName = "account_transactions",
    indices = [
        Index("orgId"),
        Index("accountId"),
        Index("occurredAt"),
        Index("sourceType", "sourceId")
    ]
)
data class AccountTransactionEntity(
    @PrimaryKey val id: String,
    val orgId: String,
    val storeId: String,
    val accountId: String,
    val relatedAccountId: String? = null,
    /** IN | OUT */
    val direction: String,
    val amount: Long,
    val method: String,
    val sourceType: String,
    val sourceId: String? = null,
    val partyType: String? = null,
    val partyId: String? = null,
    val partyName: String = "",
    val receiptRefNumber: String = "",
    val receiptImagePath: String? = null,
    val occurredAt: Long,
    val note: String = "",
    val createdAt: Long = 0L
) {
    fun toDomain() = AccountTransaction(
        id = id,
        orgId = orgId,
        storeId = storeId,
        accountId = accountId,
        relatedAccountId = relatedAccountId,
        direction = TransactionDirection.fromCode(direction),
        amount = amount,
        method = TransactionMethod.fromCode(method),
        sourceType = TransactionSourceType.fromCode(sourceType),
        sourceId = sourceId,
        partyType = partyType?.let { PartyType.fromCode(it) },
        partyId = partyId,
        partyName = partyName,
        receiptRefNumber = receiptRefNumber,
        receiptImagePath = receiptImagePath,
        occurredAt = occurredAt,
        note = note,
        createdAt = createdAt
    )
}

fun AccountTransaction.toEntity() = AccountTransactionEntity(
    id = id,
    orgId = orgId,
    storeId = storeId,
    accountId = accountId,
    relatedAccountId = relatedAccountId,
    direction = direction.code,
    amount = amount,
    method = method.code,
    sourceType = sourceType.code,
    sourceId = sourceId,
    partyType = partyType?.code,
    partyId = partyId,
    partyName = partyName,
    receiptRefNumber = receiptRefNumber,
    receiptImagePath = receiptImagePath,
    occurredAt = occurredAt,
    note = note,
    createdAt = createdAt
)

@Entity(
    tableName = "cheques",
    indices = [
        Index("orgId"),
        Index("bankAccountId"),
        Index("dueDate"),
        Index("status"),
        Index("refType", "refId")
    ]
)
data class ChequeEntity(
    @PrimaryKey val id: String,
    val orgId: String,
    val storeId: String,
    /** RECEIVABLE | PAYABLE */
    val direction: String,
    val chequeNumber: String,
    val sayadId: String = "",
    val issuerBankName: String = "",
    val bankAccountId: String? = null,
    val partyType: String,
    val partyId: String = "",
    val partyName: String = "",
    val refType: String = "MANUAL",
    val refId: String? = null,
    val refNumber: String = "",
    val amount: Long,
    val settledAmount: Long = 0L,
    val issueDate: Long,
    val dueDate: Long,
    /** PENDING | DEPOSITED | CLEARED | BOUNCED | ENDORSED | CANCELLED */
    val status: String,
    val endorsedToPartyId: String? = null,
    val endorsedToPartyName: String? = null,
    val endorsedRefId: String? = null,
    val imagePath: String? = null,
    val clearedAt: Long? = null,
    val clearedTransactionId: String? = null,
    val note: String = "",
    val createdAt: Long = 0L
) {
    fun toDomain() = Cheque(
        id = id,
        orgId = orgId,
        storeId = storeId,
        direction = ChequeDirection.fromCode(direction),
        chequeNumber = chequeNumber,
        sayadId = sayadId,
        issuerBankName = issuerBankName,
        bankAccountId = bankAccountId,
        partyType = PartyType.fromCode(partyType),
        partyId = partyId,
        partyName = partyName,
        refType = refType,
        refId = refId,
        refNumber = refNumber,
        amount = amount,
        settledAmount = settledAmount,
        issueDate = issueDate,
        dueDate = dueDate,
        status = ChequeStatus.fromCode(status),
        endorsedToPartyId = endorsedToPartyId,
        endorsedToPartyName = endorsedToPartyName,
        endorsedRefId = endorsedRefId,
        imagePath = imagePath,
        clearedAt = clearedAt,
        clearedTransactionId = clearedTransactionId,
        note = note,
        createdAt = createdAt
    )
}

fun Cheque.toEntity() = ChequeEntity(
    id = id,
    orgId = orgId,
    storeId = storeId,
    direction = direction.code,
    chequeNumber = chequeNumber,
    sayadId = sayadId,
    issuerBankName = issuerBankName,
    bankAccountId = bankAccountId,
    partyType = partyType.code,
    partyId = partyId,
    partyName = partyName,
    refType = refType,
    refId = refId,
    refNumber = refNumber,
    amount = amount,
    settledAmount = settledAmount,
    issueDate = issueDate,
    dueDate = dueDate,
    status = status.code,
    endorsedToPartyId = endorsedToPartyId,
    endorsedToPartyName = endorsedToPartyName,
    endorsedRefId = endorsedRefId,
    imagePath = imagePath,
    clearedAt = clearedAt,
    clearedTransactionId = clearedTransactionId,
    note = note,
    createdAt = createdAt
)

@Entity(
    tableName = "credit_debts",
    indices = [
        Index("orgId"),
        Index("partyType", "partyId"),
        Index("dueDate"),
        Index("status"),
        Index("refType", "refId")
    ]
)
data class CreditDebtEntity(
    @PrimaryKey val id: String,
    val orgId: String,
    val storeId: String,
    /** RECEIVABLE | PAYABLE */
    val direction: String,
    val partyType: String,
    val partyId: String,
    val partyName: String,
    val refType: String,
    val refId: String,
    val refNumber: String = "",
    val installmentLabel: String = "",
    val totalAmount: Long,
    val paidAmount: Long = 0L,
    val dueDate: Long,
    /** OPEN | PARTIAL | SETTLED | CANCELLED */
    val status: String,
    /** NONE | RECEIPT | PROMISSORY_NOTE | GUARANTEE_CHEQUE (اختیاری) */
    val guaranteeType: String = "NONE",
    val guaranteeRef: String = "",
    val guaranteeImagePath: String? = null,
    val note: String = "",
    val createdAt: Long = 0L,
    val settledAt: Long? = null
) {
    fun toDomain() = CreditDebt(
        id = id,
        orgId = orgId,
        storeId = storeId,
        direction = DebtDirection.fromCode(direction),
        partyType = PartyType.fromCode(partyType),
        partyId = partyId,
        partyName = partyName,
        refType = refType,
        refId = refId,
        refNumber = refNumber,
        installmentLabel = installmentLabel,
        totalAmount = totalAmount,
        paidAmount = paidAmount,
        dueDate = dueDate,
        status = DebtStatus.fromCode(status),
        guaranteeType = CreditGuaranteeType.fromCode(guaranteeType),
        guaranteeRef = guaranteeRef,
        guaranteeImagePath = guaranteeImagePath,
        note = note,
        createdAt = createdAt,
        settledAt = settledAt
    )
}

fun CreditDebt.toEntity() = CreditDebtEntity(
    id = id,
    orgId = orgId,
    storeId = storeId,
    direction = direction.code,
    partyType = partyType.code,
    partyId = partyId,
    partyName = partyName,
    refType = refType,
    refId = refId,
    refNumber = refNumber,
    installmentLabel = installmentLabel,
    totalAmount = totalAmount,
    paidAmount = paidAmount,
    dueDate = dueDate,
    status = status.code,
    guaranteeType = guaranteeType.code,
    guaranteeRef = guaranteeRef,
    guaranteeImagePath = guaranteeImagePath,
    note = note,
    createdAt = createdAt,
    settledAt = settledAt
)

@Entity(
    tableName = "bank_sms_records",
    indices = [
        Index("orgId"),
        Index(value = ["orgId", "messageHash"], unique = true),
        Index("status"),
        Index("receivedAt")
    ]
)
data class BankSmsRecordEntity(
    @PrimaryKey val id: String,
    val orgId: String,
    val sender: String,
    val rawBody: String,
    val messageHash: String,
    val receivedAt: Long,
    val bankName: String = "",
    val direction: String,
    val amountToman: Long,
    val originalAmountRaw: Long = 0L,
    val rawUnit: String = "RIAL",
    val method: String = "CARD_TO_CARD",
    val cardLast4: String = "",
    val accountFragment: String = "",
    val refNumber: String = "",
    val balanceAfter: Long? = null,
    val isChequeHint: Boolean = false,
    val chequeNumber: String = "",
    val counterpartyHint: String = "",
    val matchedAccountId: String? = null,
    val status: String = "PENDING",
    val appliedTargetType: String? = null,
    val appliedTargetId: String? = null,
    val note: String = "",
    val createdAt: Long = 0L
) {
    fun toDomain() = BankSmsRecord(
        id = id,
        orgId = orgId,
        sender = sender,
        rawBody = rawBody,
        messageHash = messageHash,
        receivedAt = receivedAt,
        bankName = bankName,
        direction = TransactionDirection.fromCode(direction),
        amountToman = amountToman,
        originalAmountRaw = originalAmountRaw,
        rawUnit = rawUnit,
        method = TransactionMethod.fromCode(method),
        cardLast4 = cardLast4,
        accountFragment = accountFragment,
        refNumber = refNumber,
        balanceAfter = balanceAfter,
        isChequeHint = isChequeHint,
        chequeNumber = chequeNumber,
        counterpartyHint = counterpartyHint,
        matchedAccountId = matchedAccountId,
        status = BankSmsStatus.fromCode(status),
        appliedTargetType = BankSmsAppliedTarget.fromCode(appliedTargetType),
        appliedTargetId = appliedTargetId,
        note = note,
        createdAt = createdAt
    )
}

fun BankSmsRecord.toEntity() = BankSmsRecordEntity(
    id = id,
    orgId = orgId,
    sender = sender,
    rawBody = rawBody,
    messageHash = messageHash,
    receivedAt = receivedAt,
    bankName = bankName,
    direction = direction.code,
    amountToman = amountToman,
    originalAmountRaw = originalAmountRaw,
    rawUnit = rawUnit,
    method = method.code,
    cardLast4 = cardLast4,
    accountFragment = accountFragment,
    refNumber = refNumber,
    balanceAfter = balanceAfter,
    isChequeHint = isChequeHint,
    chequeNumber = chequeNumber,
    counterpartyHint = counterpartyHint,
    matchedAccountId = matchedAccountId,
    status = status.code,
    appliedTargetType = appliedTargetType?.code,
    appliedTargetId = appliedTargetId,
    note = note,
    createdAt = createdAt
)
