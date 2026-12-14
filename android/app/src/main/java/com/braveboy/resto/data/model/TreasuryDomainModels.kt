package com.braveboy.resto.data.model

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
import java.util.UUID

data class FinancialAccount(
    val id: String = UUID.randomUUID().toString(),
    val orgId: String,
    val storeId: String,
    val type: AccountType = AccountType.BANK,
    val title: String,
    val bankName: String = "",
    val ownerName: String = "",
    val cardNumber: String = "",
    val iban: String = "",
    val accountNumber: String = "",
    val initialBalance: Long = 0L,
    val initialBalanceDate: Long = System.currentTimeMillis(),
    val isDefault: Boolean = false,
    val isActive: Boolean = true,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class FinancialAccountWithBalance(
    val account: FinancialAccount,
    val currentBalance: Long,
    val totalInflow: Long,
    val totalOutflow: Long,
    val pendingReceivableCheques: Long = 0L,
    val pendingPayableCheques: Long = 0L
)

data class AccountTransaction(
    val id: String = UUID.randomUUID().toString(),
    val orgId: String,
    val storeId: String,
    val accountId: String,
    val relatedAccountId: String? = null,
    val direction: TransactionDirection,
    val amount: Long,
    val method: TransactionMethod,
    val sourceType: TransactionSourceType,
    val sourceId: String? = null,
    val partyType: PartyType? = null,
    val partyId: String? = null,
    val partyName: String = "",
    val receiptRefNumber: String = "",
    val receiptImagePath: String? = null,
    val occurredAt: Long = System.currentTimeMillis(),
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class Cheque(
    val id: String = UUID.randomUUID().toString(),
    val orgId: String,
    val storeId: String,
    val direction: ChequeDirection,
    val chequeNumber: String,
    val sayadId: String = "",
    val issuerBankName: String = "",
    val bankAccountId: String? = null,
    val partyType: PartyType = PartyType.OTHER,
    val partyId: String = "",
    val partyName: String = "",
    val refType: String = "MANUAL",
    val refId: String? = null,
    val refNumber: String = "",
    val amount: Long,
    val settledAmount: Long = 0L,
    val issueDate: Long = System.currentTimeMillis(),
    val dueDate: Long,
    val status: ChequeStatus = ChequeStatus.PENDING,
    val endorsedToPartyId: String? = null,
    val endorsedToPartyName: String? = null,
    val endorsedRefId: String? = null,
    val imagePath: String? = null,
    val clearedAt: Long? = null,
    val clearedTransactionId: String? = null,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    val remainingAmount: Long get() = (amount - settledAmount).coerceAtLeast(0L)
}

data class CreditDebt(
    val id: String = UUID.randomUUID().toString(),
    val orgId: String,
    val storeId: String,
    val direction: DebtDirection,
    val partyType: PartyType,
    val partyId: String,
    val partyName: String,
    val refType: String,
    val refId: String,
    val refNumber: String = "",
    val installmentLabel: String = "",
    val totalAmount: Long,
    val paidAmount: Long = 0L,
    val dueDate: Long,
    val status: DebtStatus = DebtStatus.OPEN,
    val guaranteeType: CreditGuaranteeType = CreditGuaranteeType.NONE,
    val guaranteeRef: String = "",
    val guaranteeImagePath: String? = null,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val settledAt: Long? = null
) {
    val remainingAmount: Long get() = (totalAmount - paidAmount).coerceAtLeast(0L)
}

data class TreasuryOverview(
    val totalBankBalance: Long = 0L,
    val totalCashBoxBalance: Long = 0L,
    val totalLiquidity: Long = 0L,
    val pendingReceivableChequesAmount: Long = 0L,
    val pendingReceivableChequesCount: Int = 0,
    val pendingPayableChequesAmount: Long = 0L,
    val pendingPayableChequesCount: Int = 0,
    val openReceivableCreditAmount: Long = 0L,
    val openPayableCreditAmount: Long = 0L,
    val overdueChequesCount: Int = 0,
    val dueSoonChequesCount: Int = 0,
    val overdueDebtsCount: Int = 0,
    val dueSoonDebtsCount: Int = 0
) {
    val totalAlertsCount: Int get() = overdueChequesCount + dueSoonChequesCount + overdueDebtsCount + dueSoonDebtsCount
}

data class BankSmsRecord(
    val id: String = UUID.randomUUID().toString(),
    val orgId: String,
    val sender: String,
    val rawBody: String,
    val messageHash: String,
    val receivedAt: Long,
    val bankName: String = "",
    val direction: TransactionDirection,
    val amountToman: Long,
    val originalAmountRaw: Long = amountToman,
    val rawUnit: String = "RIAL",
    val method: TransactionMethod = TransactionMethod.CARD_TO_CARD,
    val cardLast4: String = "",
    val accountFragment: String = "",
    val refNumber: String = "",
    val balanceAfter: Long? = null,
    val isChequeHint: Boolean = false,
    val chequeNumber: String = "",
    val counterpartyHint: String = "",
    val matchedAccountId: String? = null,
    val status: BankSmsStatus = BankSmsStatus.PENDING,
    val appliedTargetType: BankSmsAppliedTarget? = null,
    val appliedTargetId: String? = null,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
