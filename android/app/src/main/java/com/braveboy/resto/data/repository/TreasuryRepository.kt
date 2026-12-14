package com.braveboy.resto.data.repository

import androidx.room.withTransaction
import com.braveboy.resto.data.local.db.AppDatabase
import com.braveboy.resto.data.local.db.dao.AccountTransactionDao
import com.braveboy.resto.data.local.db.dao.ChequeDao
import com.braveboy.resto.data.local.db.dao.CreditDebtDao
import com.braveboy.resto.data.local.db.dao.FinancialAccountDao
import com.braveboy.resto.data.local.db.dao.LedgerDao
import com.braveboy.resto.data.local.db.dao.PurchaseDao
import com.braveboy.resto.data.local.db.dao.SalesOrderDao
import com.braveboy.resto.data.local.db.entity.toEntity
import com.braveboy.resto.data.model.AccountTransaction
import com.braveboy.resto.data.model.Cheque
import com.braveboy.resto.data.model.CreditDebt
import com.braveboy.resto.data.model.FinancialAccount
import com.braveboy.resto.data.model.FinancialAccountWithBalance
import com.braveboy.resto.data.model.LedgerCategory
import com.braveboy.resto.data.model.LedgerEntry
import com.braveboy.resto.data.model.LedgerType
import com.braveboy.resto.data.model.PaymentStatus
import com.braveboy.resto.data.model.TreasuryOverview
import com.braveboy.resto.domain.money.MoneyAdapter
import com.braveboy.resto.domain.treasury.AccountTxSummary
import com.braveboy.resto.domain.treasury.AccountType
import com.braveboy.resto.domain.treasury.ChequeDirection
import com.braveboy.resto.domain.treasury.ChequeInput
import com.braveboy.resto.domain.treasury.ChequeStatus
import com.braveboy.resto.domain.treasury.CreditGuaranteeType
import com.braveboy.resto.domain.treasury.DebtDirection
import com.braveboy.resto.domain.treasury.DebtStatus
import com.braveboy.resto.domain.treasury.DueUrgency
import com.braveboy.resto.domain.treasury.PartyFinancialSummary
import com.braveboy.resto.domain.treasury.PartyStatement
import com.braveboy.resto.domain.treasury.PartyStatementCalculator
import com.braveboy.resto.domain.treasury.PartyType
import com.braveboy.resto.domain.treasury.PaymentSplitPlan
import com.braveboy.resto.domain.treasury.TransactionDirection
import com.braveboy.resto.domain.treasury.TransactionMethod
import com.braveboy.resto.domain.treasury.TransactionSourceType
import com.braveboy.resto.domain.treasury.TreasuryMath
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.UUID

sealed class DeleteAccountOutcome {
    data object Deleted : DeleteAccountOutcome()
    data class Archived(val transactionCount: Int, val chequeCount: Int) : DeleteAccountOutcome()
}

data class ChequeConversionOutcome(
    val partialUpdated: Boolean,
    val converted: Boolean,
    val remainingOnCheque: Long
)

data class GradualSettlementResult(
    val totalAppliedToDebts: Long,
    val settledDebtsCount: Int,
    val partialDebtsCount: Int,
    val advanceCreditAmount: Long,
    val remainingOpenCreditAfter: Long
)

interface TreasuryRepository {
    fun getAccountsWithBalances(orgId: String): Flow<List<FinancialAccountWithBalance>>
    fun getTransactions(orgId: String, accountId: String? = null): Flow<List<AccountTransaction>>
    fun getCheques(orgId: String): Flow<List<Cheque>>
    fun getCreditDebts(orgId: String): Flow<List<CreditDebt>>
    fun getCreditDebtsByParty(partyType: PartyType, partyId: String): Flow<List<CreditDebt>>
    fun getChequesByParty(partyType: PartyType, partyId: String): Flow<List<Cheque>>
    fun getTreasuryOverview(orgId: String, leadDays: Int = 1): Flow<TreasuryOverview>
    fun getPartySummary(
        orgId: String,
        partyType: PartyType,
        partyId: String
    ): Flow<PartyFinancialSummary>

    fun getAllPartySummaries(
        orgId: String,
        partyType: PartyType
    ): Flow<Map<String, PartyFinancialSummary>>

    fun getPartyStatement(
        orgId: String,
        partyType: PartyType,
        partyId: String,
        partyName: String,
        fromMillis: Long,
        toMillis: Long
    ): Flow<PartyStatement>

    suspend fun ensureDefaultCashBox(orgId: String, storeId: String): FinancialAccount?
    suspend fun upsertAccount(account: FinancialAccount)
    suspend fun archiveAccount(accountId: String)
    suspend fun deleteAccount(accountId: String): DeleteAccountOutcome

    suspend fun recordManualTransaction(
        orgId: String,
        storeId: String,
        accountId: String,
        direction: TransactionDirection,
        amount: Long,
        method: TransactionMethod,
        partyType: PartyType? = null,
        partyId: String? = null,
        partyName: String = "",
        receiptRefNumber: String = "",
        receiptImagePath: String? = null,
        occurredAt: Long = System.currentTimeMillis(),
        note: String = "",
        recordLedger: Boolean = true
    ): AccountTransaction

    suspend fun transferBetweenAccounts(
        orgId: String,
        storeId: String,
        fromAccountId: String,
        toAccountId: String,
        amount: Long,
        receiptRefNumber: String = "",
        receiptImagePath: String? = null,
        occurredAt: Long = System.currentTimeMillis(),
        note: String = ""
    )

    suspend fun recordSaleSettlement(
        orgId: String,
        storeId: String,
        orderId: String,
        orderNumber: String,
        customerId: String?,
        customerName: String,
        totalAmount: Long,
        plan: PaymentSplitPlan,
        occurredAt: Long = System.currentTimeMillis()
    )

    suspend fun recordPurchaseSettlement(
        orgId: String,
        storeId: String,
        purchaseId: String,
        purchaseNumber: String,
        supplierId: String,
        supplierName: String,
        totalAmount: Long,
        plan: PaymentSplitPlan,
        occurredAt: Long = System.currentTimeMillis()
    )

    suspend fun settleSaleOrderAddition(
        orgId: String,
        storeId: String,
        orderId: String,
        plan: PaymentSplitPlan,
        occurredAt: Long = System.currentTimeMillis()
    )

    suspend fun settlePurchaseAddition(
        orgId: String,
        storeId: String,
        purchaseId: String,
        plan: PaymentSplitPlan,
        occurredAt: Long = System.currentTimeMillis()
    )

    suspend fun settleCreditDebt(
        debtId: String,
        accountId: String,
        method: TransactionMethod,
        amount: Long,
        receiptRefNumber: String = "",
        receiptImagePath: String? = null,
        occurredAt: Long = System.currentTimeMillis(),
        note: String = ""
    )

    suspend fun settleCreditDebtWithCheque(
        debtId: String,
        chequeInput: ChequeInput
    )

    suspend fun settleCreditDebtWithPlan(
        debtId: String,
        plan: PaymentSplitPlan,
        occurredAt: Long = System.currentTimeMillis(),
        note: String = ""
    )

    suspend fun settlePartyDebtsGradually(
        orgId: String,
        storeId: String,
        partyType: PartyType,
        partyId: String,
        partyName: String,
        plan: PaymentSplitPlan,
        occurredAt: Long = System.currentTimeMillis(),
        note: String = ""
    ): GradualSettlementResult

    suspend fun settleOrConvertCheque(
        chequeId: String,
        plan: PaymentSplitPlan,
        keepChequeOpenIfPartial: Boolean = false,
        occurredAt: Long = System.currentTimeMillis(),
        note: String = ""
    ): ChequeConversionOutcome

    suspend fun createStandaloneCreditDebt(
        orgId: String,
        storeId: String,
        direction: DebtDirection,
        partyType: PartyType,
        partyId: String,
        partyName: String,
        amount: Long,
        dueDate: Long,
        installmentLabel: String = "نسیه مستقیم",
        refNumber: String = "",
        guaranteeType: CreditGuaranteeType = CreditGuaranteeType.NONE,
        guaranteeRef: String = "",
        guaranteeImagePath: String? = null,
        note: String = ""
    ): CreditDebt

    suspend fun createStandaloneCheque(
        orgId: String,
        storeId: String,
        direction: ChequeDirection,
        partyType: PartyType,
        partyId: String,
        partyName: String,
        input: ChequeInput,
        refType: String = "MANUAL",
        refId: String? = null,
        refNumber: String = ""
    ): Cheque

    suspend fun depositCheque(chequeId: String, bankAccountId: String)
    suspend fun clearCheque(
        chequeId: String,
        bankAccountId: String,
        clearedAt: Long = System.currentTimeMillis()
    )

    suspend fun bounceCheque(chequeId: String, note: String = "")
    suspend fun endorseCheque(
        chequeId: String,
        supplierId: String,
        supplierName: String,
        purchaseId: String? = null,
        note: String = ""
    )

    suspend fun cancelCheque(chequeId: String, note: String = "")
}

class TreasuryRepositoryImpl(
    private val database: AppDatabase,
    private val accountDao: FinancialAccountDao,
    private val txDao: AccountTransactionDao,
    private val chequeDao: ChequeDao,
    private val debtDao: CreditDebtDao,
    private val salesOrderDao: SalesOrderDao,
    private val purchaseDao: PurchaseDao,
    private val ledgerDao: LedgerDao
) : TreasuryRepository {

    override fun getAccountsWithBalances(orgId: String): Flow<List<FinancialAccountWithBalance>> {
        if (orgId.isBlank()) return kotlinx.coroutines.flow.flowOf(emptyList())
        return combine(
            accountDao.getActiveAccountsByOrg(orgId),
            txDao.getTransactionsByOrg(orgId),
            chequeDao.getChequesByOrg(orgId)
        ) { accountEntities, txEntities, chequeEntities ->
            val txByAccount = txEntities.groupBy { it.accountId }
            val chequesByAccount = chequeEntities.groupBy { it.bankAccountId }

            accountEntities.map { entity ->
                val account = entity.toDomain()
                val txs = txByAccount[account.id].orEmpty()
                val summaries = txs.map {
                    AccountTxSummary(
                        direction = TransactionDirection.fromCode(it.direction),
                        amount = it.amount
                    )
                }
                val inflow =
                    txs.filter { it.direction == TransactionDirection.IN.code }.sumOf { it.amount }
                val outflow =
                    txs.filter { it.direction == TransactionDirection.OUT.code }.sumOf { it.amount }
                val balance = TreasuryMath.computeAccountBalance(account.initialBalance, summaries)
                val acctCheques = chequesByAccount[account.id].orEmpty()
                val pendingRecv = acctCheques
                    .filter {
                        it.direction == ChequeDirection.RECEIVABLE.code &&
                                ChequeStatus.fromCode(it.status).isActiveExposure()
                    }
                    .sumOf { it.amount }
                val pendingPay = acctCheques
                    .filter {
                        it.direction == ChequeDirection.PAYABLE.code &&
                                ChequeStatus.fromCode(it.status).isActiveExposure()
                    }
                    .sumOf { it.amount }

                FinancialAccountWithBalance(
                    account = account,
                    currentBalance = balance,
                    totalInflow = inflow,
                    totalOutflow = outflow,
                    pendingReceivableCheques = pendingRecv,
                    pendingPayableCheques = pendingPay
                )
            }
        }
    }

    override fun getTransactions(
        orgId: String,
        accountId: String?
    ): Flow<List<AccountTransaction>> {
        if (orgId.isBlank()) return kotlinx.coroutines.flow.flowOf(emptyList())
        val base = if (accountId.isNullOrBlank()) {
            txDao.getTransactionsByOrg(orgId)
        } else {
            txDao.getTransactionsByAccount(accountId)
        }
        return base.map { list -> list.map { it.toDomain() } }
    }

    override fun getCheques(orgId: String): Flow<List<Cheque>> {
        if (orgId.isBlank()) return kotlinx.coroutines.flow.flowOf(emptyList())
        return chequeDao.getChequesByOrg(orgId).map { list -> list.map { it.toDomain() } }
    }

    override fun getCreditDebts(orgId: String): Flow<List<CreditDebt>> {
        if (orgId.isBlank()) return kotlinx.coroutines.flow.flowOf(emptyList())
        return debtDao.getDebtsByOrg(orgId).map { list -> list.map { it.toDomain() } }
    }

    override fun getCreditDebtsByParty(
        partyType: PartyType,
        partyId: String
    ): Flow<List<CreditDebt>> {
        if (partyId.isBlank()) return kotlinx.coroutines.flow.flowOf(emptyList())
        return debtDao.getDebtsByParty(partyType.code, partyId)
            .map { list -> list.map { it.toDomain() } }
    }

    override fun getChequesByParty(partyType: PartyType, partyId: String): Flow<List<Cheque>> {
        if (partyId.isBlank()) return kotlinx.coroutines.flow.flowOf(emptyList())
        return chequeDao.getChequesByParty(partyType.code, partyId)
            .map { list -> list.map { it.toDomain() } }
    }

    override fun getTreasuryOverview(orgId: String, leadDays: Int): Flow<TreasuryOverview> {
        if (orgId.isBlank()) return kotlinx.coroutines.flow.flowOf(TreasuryOverview())
        return combine(
            getAccountsWithBalances(orgId),
            getCheques(orgId),
            getCreditDebts(orgId)
        ) { accounts, cheques, debts ->
            val bankBalance =
                accounts.filter { it.account.type == AccountType.BANK }.sumOf { it.currentBalance }
            val cashBalance = accounts.filter { it.account.type == AccountType.CASH_BOX }
                .sumOf { it.currentBalance }

            val now = System.currentTimeMillis()
            val activeCheques = cheques.filter { it.status.isActiveExposure() }
            val recvCheques = activeCheques.filter { it.direction == ChequeDirection.RECEIVABLE }
            val payCheques = activeCheques.filter { it.direction == ChequeDirection.PAYABLE }

            val openDebts = debts.filter { it.status.isOpen() && it.remainingAmount > 0L }
            val recvDebts = openDebts.filter { it.direction == DebtDirection.RECEIVABLE }
            val payDebts = openDebts.filter { it.direction == DebtDirection.PAYABLE }

            val chequeUrgencies =
                activeCheques.map { TreasuryMath.classifyDueUrgency(it.dueDate, now, leadDays) }
            val debtUrgencies =
                openDebts.map { TreasuryMath.classifyDueUrgency(it.dueDate, now, leadDays) }

            TreasuryOverview(
                totalBankBalance = bankBalance,
                totalCashBoxBalance = cashBalance,
                totalLiquidity = bankBalance + cashBalance,
                pendingReceivableChequesAmount = recvCheques.sumOf { it.amount },
                pendingReceivableChequesCount = recvCheques.size,
                pendingPayableChequesAmount = payCheques.sumOf { it.amount },
                pendingPayableChequesCount = payCheques.size,
                openReceivableCreditAmount = recvDebts.sumOf { it.remainingAmount },
                openPayableCreditAmount = payDebts.sumOf { it.remainingAmount },
                overdueChequesCount = chequeUrgencies.count { it == DueUrgency.OVERDUE },
                dueSoonChequesCount = chequeUrgencies.count { it == DueUrgency.DUE_TODAY || it == DueUrgency.DUE_SOON },
                overdueDebtsCount = debtUrgencies.count { it == DueUrgency.OVERDUE },
                dueSoonDebtsCount = debtUrgencies.count { it == DueUrgency.DUE_TODAY || it == DueUrgency.DUE_SOON }
            )
        }
    }

    override fun getPartySummary(
        orgId: String,
        partyType: PartyType,
        partyId: String
    ): Flow<PartyFinancialSummary> {
        if (orgId.isBlank() || partyId.isBlank()) {
            return kotlinx.coroutines.flow.flowOf(PartyFinancialSummary())
        }
        return combine(
            txDao.getTransactionsByOrg(orgId),
            chequeDao.getChequesByOrg(orgId),
            debtDao.getDebtsByParty(partyType.code, partyId),
            salesOrderDao.getAllOrdersByOrg(orgId),
            purchaseDao.getPurchasesByOrg(orgId)
        ) { txs, cheques, debts, orders, purchases ->
            PartyStatementCalculator.computePartySummary(
                partyType = partyType,
                partyId = partyId,
                allTransactions = txs.map { it.toDomain() },
                allCheques = cheques.map { it.toDomain() },
                partyDebts = debts.map { it.toDomain() },
                allOrders = if (partyType == PartyType.CUSTOMER) orders.map { it.toDomain() } else emptyList(),
                allPurchases = if (partyType == PartyType.SUPPLIER) purchases.map { it.toDomain() } else emptyList()
            )
        }
    }

    override fun getAllPartySummaries(
        orgId: String,
        partyType: PartyType
    ): Flow<Map<String, PartyFinancialSummary>> {
        if (orgId.isBlank()) return kotlinx.coroutines.flow.flowOf(emptyMap())
        return combine(
            txDao.getTransactionsByOrg(orgId),
            chequeDao.getChequesByOrg(orgId),
            debtDao.getDebtsByOrg(orgId),
            salesOrderDao.getAllOrdersByOrg(orgId),
            purchaseDao.getPurchasesByOrg(orgId)
        ) { txs, cheques, debts, orders, purchases ->
            PartyStatementCalculator.computeAllPartySummaries(
                partyType = partyType,
                partyIds = emptySet(),
                allTransactions = txs.map { it.toDomain() },
                allCheques = cheques.map { it.toDomain() },
                allDebts = debts.map { it.toDomain() },
                allOrders = if (partyType == PartyType.CUSTOMER) orders.map { it.toDomain() } else emptyList(),
                allPurchases = if (partyType == PartyType.SUPPLIER) purchases.map { it.toDomain() } else emptyList()
            )
        }
    }

    override fun getPartyStatement(
        orgId: String,
        partyType: PartyType,
        partyId: String,
        partyName: String,
        fromMillis: Long,
        toMillis: Long
    ): Flow<PartyStatement> {
        if (orgId.isBlank() || partyId.isBlank()) {
            return kotlinx.coroutines.flow.flowOf(
                PartyStatement(partyType = partyType, partyId = partyId, partyName = partyName)
            )
        }
        val baseFlow = combine(
            txDao.getTransactionsByOrg(orgId),
            chequeDao.getChequesByOrg(orgId),
            debtDao.getDebtsByParty(partyType.code, partyId),
            salesOrderDao.getAllOrdersByOrg(orgId),
            purchaseDao.getPurchasesByOrg(orgId)
        ) { txs, cheques, debts, orders, purchases ->
            Triple(txs, cheques, debts) to (orders to purchases)
        }
        return combine(
            baseFlow,
            accountDao.getAllAccountsByOrg(orgId)
        ) { (trio, docs), accountEntities ->
            val (txs, cheques, debts) = trio
            val (orders, purchases) = docs
            val accountNames = accountEntities.associate { it.id to it.title }
            PartyStatementCalculator.computePartyStatement(
                partyType = partyType,
                partyId = partyId,
                partyName = partyName,
                fromMillis = fromMillis,
                toMillis = toMillis,
                allTransactions = txs.map { it.toDomain() },
                allCheques = cheques.map { it.toDomain() },
                partyDebts = debts.map { it.toDomain() },
                allOrders = if (partyType == PartyType.CUSTOMER) orders.map { it.toDomain() } else emptyList(),
                allPurchases = if (partyType == PartyType.SUPPLIER) purchases.map { it.toDomain() } else emptyList(),
                accountNames = accountNames
            )
        }
    }

    override suspend fun ensureDefaultCashBox(orgId: String, storeId: String): FinancialAccount? {
        require(orgId.isNotBlank()) { "شناسه کسب‌وکار نامعتبر است" }
        // Seed the default cash box only once when an org has no accounts at all (including archived),
        // so an intentionally deleted or archived cash box is not recreated on the next visit.
        if (accountDao.getTotalAccountCountForOrg(orgId) > 0) {
            return accountDao.getActiveAccountsByOrgDirect(orgId)
                .firstOrNull { it.type == AccountType.CASH_BOX.code }
                ?.toDomain()
        }
        val created = FinancialAccount(
            id = "cash_${orgId}",
            orgId = orgId,
            storeId = storeId,
            type = AccountType.CASH_BOX,
            title = "صندوق نقدی فروشگاه",
            isDefault = true
        )
        accountDao.insertAccount(created.toEntity())
        return created
    }

    override suspend fun upsertAccount(account: FinancialAccount) {
        database.withTransaction {
            if (account.isDefault) {
                accountDao.clearDefaultExcept(account.orgId, account.id)
            }
            accountDao.insertAccount(account.toEntity())
        }
    }

    override suspend fun archiveAccount(accountId: String) {
        accountDao.archiveAccount(accountId)
    }

    override suspend fun deleteAccount(accountId: String): DeleteAccountOutcome {
        return database.withTransaction {
            val target = accountDao.getAccountByIdDirect(accountId)?.toDomain()
                ?: return@withTransaction DeleteAccountOutcome.Deleted
            val txCount = txDao.countTransactionsForAccount(accountId)
            val chequeCount = chequeDao.countChequesForAccount(accountId)
            val outcome = if (txCount == 0 && chequeCount == 0) {
                accountDao.deleteAccountById(accountId)
                DeleteAccountOutcome.Deleted
            } else {
                accountDao.archiveAccount(accountId)
                DeleteAccountOutcome.Archived(
                    transactionCount = txCount,
                    chequeCount = chequeCount
                )
            }
            if (target.isDefault) {
                val nextDefault = accountDao.getActiveAccountsByOrgDirect(target.orgId)
                    .firstOrNull()
                if (nextDefault != null) {
                    accountDao.insertAccount(nextDefault.copy(isDefault = true))
                }
            }
            outcome
        }
    }

    override suspend fun recordManualTransaction(
        orgId: String,
        storeId: String,
        accountId: String,
        direction: TransactionDirection,
        amount: Long,
        method: TransactionMethod,
        partyType: PartyType?,
        partyId: String?,
        partyName: String,
        receiptRefNumber: String,
        receiptImagePath: String?,
        occurredAt: Long,
        note: String,
        recordLedger: Boolean
    ): AccountTransaction {
        require(amount > 0L) { "مبلغ تراکنش باید بیشتر از صفر باشد" }
        return database.withTransaction {
            val tx = AccountTransaction(
                orgId = orgId,
                storeId = storeId,
                accountId = accountId,
                direction = direction,
                amount = amount,
                method = method,
                sourceType = TransactionSourceType.MANUAL,
                partyType = partyType,
                partyId = partyId,
                partyName = partyName.trim(),
                receiptRefNumber = receiptRefNumber.trim(),
                receiptImagePath = receiptImagePath,
                occurredAt = occurredAt,
                note = note.trim()
            )
            txDao.insertTransaction(tx.toEntity())

            if (recordLedger) {
                val acct = accountDao.getAccountByIdDirect(accountId)
                val acctLabel = acct?.title?.let { " · $it" } ?: ""
                ledgerDao.insertLedgerEntry(
                    LedgerEntry(
                        orgId = orgId,
                        storeId = storeId,
                        entryNumber = "TX-${System.currentTimeMillis().toString().takeLast(6)}",
                        type = if (direction == TransactionDirection.IN) LedgerType.CREDIT else LedgerType.DEBIT,
                        category = if (direction == TransactionDirection.IN) LedgerCategory.CASH_IN else LedgerCategory.CASH_OUT,
                        amount = amount.toDouble(),
                        description = (note.ifBlank { direction.titleFa }) + acctLabel,
                        referenceId = tx.id,
                        accountId = accountId,
                        receiptRefNumber = receiptRefNumber.trim(),
                        receiptImagePath = receiptImagePath,
                        createdAt = occurredAt
                    ).toEntity()
                )
            }
            tx
        }
    }

    override suspend fun transferBetweenAccounts(
        orgId: String,
        storeId: String,
        fromAccountId: String,
        toAccountId: String,
        amount: Long,
        receiptRefNumber: String,
        receiptImagePath: String?,
        occurredAt: Long,
        note: String
    ) {
        require(fromAccountId != toAccountId) { "حساب مبدأ و مقصد نمی‌توانند یکی باشند" }
        require(amount > 0L) { "مبلغ انتقال باید بیشتر از صفر باشد" }
        database.withTransaction {
            val fromAcct = accountDao.getAccountByIdDirect(fromAccountId)
            val toAcct = accountDao.getAccountByIdDirect(toAccountId)
            val transferGroupId = UUID.randomUUID().toString()
            val desc = note.ifBlank {
                "انتقال از ${fromAcct?.title ?: "حساب"} به ${toAcct?.title ?: "حساب"}"
            }

            val outTx = AccountTransaction(
                orgId = orgId,
                storeId = storeId,
                accountId = fromAccountId,
                relatedAccountId = toAccountId,
                direction = TransactionDirection.OUT,
                amount = amount,
                method = TransactionMethod.INTERNAL_TRANSFER,
                sourceType = TransactionSourceType.TRANSFER,
                sourceId = transferGroupId,
                partyName = toAcct?.title ?: "",
                receiptRefNumber = receiptRefNumber.trim(),
                receiptImagePath = receiptImagePath,
                occurredAt = occurredAt,
                note = desc
            )
            val inTx = AccountTransaction(
                orgId = orgId,
                storeId = storeId,
                accountId = toAccountId,
                relatedAccountId = fromAccountId,
                direction = TransactionDirection.IN,
                amount = amount,
                method = TransactionMethod.INTERNAL_TRANSFER,
                sourceType = TransactionSourceType.TRANSFER,
                sourceId = transferGroupId,
                partyName = fromAcct?.title ?: "",
                receiptRefNumber = receiptRefNumber.trim(),
                receiptImagePath = receiptImagePath,
                occurredAt = occurredAt,
                note = desc
            )
            txDao.insertTransactions(listOf(outTx.toEntity(), inTx.toEntity()))
        }
    }

    override suspend fun recordSaleSettlement(
        orgId: String,
        storeId: String,
        orderId: String,
        orderNumber: String,
        customerId: String?,
        customerName: String,
        totalAmount: Long,
        plan: PaymentSplitPlan,
        occurredAt: Long
    ) {
        if (plan.isEmpty) return
        database.withTransaction {
            applySplitToDocument(
                orgId = orgId,
                storeId = storeId,
                isSale = true,
                refId = orderId,
                refNumber = orderNumber,
                partyId = customerId ?: "",
                partyName = customerName,
                plan = plan,
                occurredAt = occurredAt
            )
            reconcileSaleOrderStatus(orderId)
        }
    }

    override suspend fun recordPurchaseSettlement(
        orgId: String,
        storeId: String,
        purchaseId: String,
        purchaseNumber: String,
        supplierId: String,
        supplierName: String,
        totalAmount: Long,
        plan: PaymentSplitPlan,
        occurredAt: Long
    ) {
        if (plan.isEmpty) return
        database.withTransaction {
            applySplitToDocument(
                orgId = orgId,
                storeId = storeId,
                isSale = false,
                refId = purchaseId,
                refNumber = purchaseNumber,
                partyId = supplierId,
                partyName = supplierName,
                plan = plan,
                occurredAt = occurredAt
            )
            reconcilePurchaseStatus(purchaseId)
        }
    }

    override suspend fun settleSaleOrderAddition(
        orgId: String,
        storeId: String,
        orderId: String,
        plan: PaymentSplitPlan,
        occurredAt: Long
    ) {
        if (plan.isEmpty) return
        database.withTransaction {
            val order = salesOrderDao.getOrderByIdDirect(orderId)
                ?: error("سفارش یافت نشد")
            applySplitToDocument(
                orgId = orgId,
                storeId = storeId,
                isSale = true,
                refId = order.id,
                refNumber = order.orderNumber,
                partyId = order.customerId ?: "",
                partyName = order.customerName,
                plan = plan,
                occurredAt = occurredAt
            )
            // اگر پرداخت نقد/بانک یا چک دریافت شد و بدهی نسیهٔ قبلی باز بود، از بدهی نسیه کسر کن
            val settledAmount = plan.immediateTotal + plan.chequesTotal
            if (settledAmount > 0L) {
                reduceOpenDebtsForRef("SALE_ORDER", order.id, settledAmount, occurredAt)
            }
            reconcileSaleOrderStatus(order.id)
        }
    }

    override suspend fun settlePurchaseAddition(
        orgId: String,
        storeId: String,
        purchaseId: String,
        plan: PaymentSplitPlan,
        occurredAt: Long
    ) {
        if (plan.isEmpty) return
        database.withTransaction {
            val purchase = purchaseDao.getPurchaseByIdDirect(purchaseId)
                ?: error("فاکتور خرید یافت نشد")
            applySplitToDocument(
                orgId = orgId,
                storeId = storeId,
                isSale = false,
                refId = purchase.id,
                refNumber = purchase.purchaseNumber,
                partyId = purchase.supplierId,
                partyName = purchase.supplierName,
                plan = plan,
                occurredAt = occurredAt
            )
            val settledAmount = plan.immediateTotal + plan.chequesTotal
            if (settledAmount > 0L) {
                reduceOpenDebtsForRef("PURCHASE", purchase.id, settledAmount, occurredAt)
            }
            reconcilePurchaseStatus(purchase.id)
        }
    }

    override suspend fun settleCreditDebt(
        debtId: String,
        accountId: String,
        method: TransactionMethod,
        amount: Long,
        receiptRefNumber: String,
        receiptImagePath: String?,
        occurredAt: Long,
        note: String
    ) {
        require(amount > 0L) { "مبلغ تسویه باید بیشتر از صفر باشد" }
        database.withTransaction {
            val entity = debtDao.getDebtByIdDirect(debtId) ?: error("سند نسیه یافت نشد")
            val debt = entity.toDomain()
            val remaining = debt.remainingAmount
            require(remaining > 0L) { "این بدهی قبلاً تسویه شده است" }
            val applied = amount.coerceAtMost(remaining)
            val isReceivable = debt.direction == DebtDirection.RECEIVABLE

            val tx = AccountTransaction(
                orgId = debt.orgId,
                storeId = debt.storeId,
                accountId = accountId,
                direction = if (isReceivable) TransactionDirection.IN else TransactionDirection.OUT,
                amount = applied,
                method = method,
                sourceType = if (isReceivable) TransactionSourceType.CUSTOMER_SETTLEMENT else TransactionSourceType.SUPPLIER_SETTLEMENT,
                sourceId = debt.refId,
                partyType = debt.partyType,
                partyId = debt.partyId,
                partyName = debt.partyName,
                receiptRefNumber = receiptRefNumber.trim(),
                receiptImagePath = receiptImagePath,
                occurredAt = occurredAt,
                note = note.ifBlank { "تسویه ${debt.installmentLabel} (${debt.refNumber})" }
            )
            txDao.insertTransaction(tx.toEntity())

            val newPaid = debt.paidAmount + applied
            val newStatus =
                if (newPaid >= debt.totalAmount) DebtStatus.SETTLED else DebtStatus.PARTIAL
            debtDao.insertDebt(
                debt.copy(
                    paidAmount = newPaid,
                    status = newStatus,
                    settledAt = if (newStatus == DebtStatus.SETTLED) occurredAt else null
                ).toEntity()
            )

            ledgerDao.insertLedgerEntry(
                LedgerEntry(
                    orgId = debt.orgId,
                    storeId = debt.storeId,
                    entryNumber = "SET-${System.currentTimeMillis().toString().takeLast(6)}",
                    type = if (isReceivable) LedgerType.CREDIT else LedgerType.DEBIT,
                    category = if (isReceivable) LedgerCategory.CASH_IN else LedgerCategory.CASH_OUT,
                    amount = applied.toDouble(),
                    description = "${if (isReceivable) "دریافت نسیه از" else "پرداخت نسیه به"} ${debt.partyName} (${debt.refNumber})",
                    referenceId = debt.refId,
                    accountId = accountId,
                    receiptRefNumber = receiptRefNumber.trim(),
                    receiptImagePath = receiptImagePath,
                    createdAt = occurredAt
                ).toEntity()
            )

            if (debt.refType == "SALE_ORDER") reconcileSaleOrderStatus(debt.refId)
            else if (debt.refType == "PURCHASE") reconcilePurchaseStatus(debt.refId)
        }
    }

    override suspend fun settleCreditDebtWithCheque(debtId: String, chequeInput: ChequeInput) {
        database.withTransaction {
            val entity = debtDao.getDebtByIdDirect(debtId) ?: error("سند نسیه یافت نشد")
            val debt = entity.toDomain()
            val isReceivable = debt.direction == DebtDirection.RECEIVABLE
            val applied = chequeInput.amount.coerceAtMost(debt.remainingAmount)
            require(applied > 0L) { "مبلغ چک باید بیشتر از صفر باشد" }

            val cheque = Cheque(
                orgId = debt.orgId,
                storeId = debt.storeId,
                direction = if (isReceivable) ChequeDirection.RECEIVABLE else ChequeDirection.PAYABLE,
                chequeNumber = chequeInput.chequeNumber.trim(),
                sayadId = chequeInput.sayadId.trim(),
                issuerBankName = chequeInput.issuerBankName.trim(),
                bankAccountId = chequeInput.bankAccountId,
                partyType = debt.partyType,
                partyId = debt.partyId,
                partyName = debt.partyName,
                refType = debt.refType,
                refId = debt.refId,
                refNumber = debt.refNumber,
                amount = chequeInput.amount,
                issueDate = chequeInput.issueDate,
                dueDate = chequeInput.dueDate,
                status = ChequeStatus.PENDING,
                imagePath = chequeInput.imagePath,
                note = chequeInput.note.ifBlank { "بابت ${debt.installmentLabel} (${debt.refNumber})" }
            )
            chequeDao.insertCheque(cheque.toEntity())

            val newPaid = debt.paidAmount + applied
            val newStatus =
                if (newPaid >= debt.totalAmount) DebtStatus.SETTLED else DebtStatus.PARTIAL
            debtDao.insertDebt(
                debt.copy(
                    paidAmount = newPaid,
                    status = newStatus,
                    settledAt = if (newStatus == DebtStatus.SETTLED) System.currentTimeMillis() else null
                ).toEntity()
            )

            if (debt.refType == "SALE_ORDER") reconcileSaleOrderStatus(debt.refId)
            else if (debt.refType == "PURCHASE") reconcilePurchaseStatus(debt.refId)
        }
    }

    override suspend fun settleCreditDebtWithPlan(
        debtId: String,
        plan: PaymentSplitPlan,
        occurredAt: Long,
        note: String
    ) {
        val paymentTotal = plan.immediateTotal + plan.chequesTotal
        require(paymentTotal > 0L) { "حداقل یک پرداخت نقدی/بانکی یا چک وارد کنید" }
        database.withTransaction {
            val entity = debtDao.getDebtByIdDirect(debtId) ?: error("سند نسیه یافت نشد")
            val debt = entity.toDomain()
            val remaining = debt.remainingAmount
            require(remaining > 0L) { "این بدهی قبلاً تسویه شده است" }
            require(paymentTotal <= remaining) { "مجموع پرداخت از مانده بدهی بیشتر است" }

            val isReceivable = debt.direction == DebtDirection.RECEIVABLE
            for (p in plan.immediatePayments) {
                if (p.amount <= 0L) continue
                val tx = AccountTransaction(
                    orgId = debt.orgId,
                    storeId = debt.storeId,
                    accountId = p.accountId,
                    direction = if (isReceivable) TransactionDirection.IN else TransactionDirection.OUT,
                    amount = p.amount,
                    method = p.method,
                    sourceType = if (isReceivable) TransactionSourceType.CUSTOMER_SETTLEMENT else TransactionSourceType.SUPPLIER_SETTLEMENT,
                    sourceId = debt.refId,
                    partyType = debt.partyType,
                    partyId = debt.partyId,
                    partyName = debt.partyName,
                    receiptRefNumber = p.receiptRefNumber.trim(),
                    receiptImagePath = p.receiptImagePath,
                    occurredAt = occurredAt,
                    note = p.note.ifBlank { note.ifBlank { "تسویه تدریجی ${debt.installmentLabel} (${debt.refNumber})" } }
                )
                txDao.insertTransaction(tx.toEntity())
                ledgerDao.insertLedgerEntry(
                    LedgerEntry(
                        orgId = debt.orgId,
                        storeId = debt.storeId,
                        entryNumber = "SET-${System.currentTimeMillis().toString().takeLast(6)}",
                        type = if (isReceivable) LedgerType.CREDIT else LedgerType.DEBIT,
                        category = if (isReceivable) LedgerCategory.CASH_IN else LedgerCategory.CASH_OUT,
                        amount = p.amount.toDouble(),
                        description = "${if (isReceivable) "دریافت تدریجی از" else "پرداخت تدریجی به"} ${debt.partyName} (${debt.refNumber})",
                        referenceId = debt.refId,
                        accountId = p.accountId,
                        receiptRefNumber = p.receiptRefNumber.trim(),
                        receiptImagePath = p.receiptImagePath,
                        createdAt = occurredAt
                    ).toEntity()
                )
            }

            for (c in plan.cheques) {
                if (c.amount <= 0L) continue
                val cheque = Cheque(
                    orgId = debt.orgId,
                    storeId = debt.storeId,
                    direction = if (isReceivable) ChequeDirection.RECEIVABLE else ChequeDirection.PAYABLE,
                    chequeNumber = c.chequeNumber.trim(),
                    sayadId = c.sayadId.trim(),
                    issuerBankName = c.issuerBankName.trim(),
                    bankAccountId = c.bankAccountId,
                    partyType = debt.partyType,
                    partyId = debt.partyId,
                    partyName = debt.partyName,
                    refType = debt.refType,
                    refId = debt.refId,
                    refNumber = debt.refNumber,
                    amount = c.amount,
                    issueDate = c.issueDate,
                    dueDate = c.dueDate,
                    status = ChequeStatus.PENDING,
                    imagePath = c.imagePath,
                    note = c.note.ifBlank { note.ifBlank { "تسویه ${debt.installmentLabel}" } }
                )
                chequeDao.insertCheque(cheque.toEntity())
            }

            val newPaid = debt.paidAmount + paymentTotal
            val newStatus = if (newPaid >= debt.totalAmount) DebtStatus.SETTLED else DebtStatus.PARTIAL
            debtDao.insertDebt(
                debt.copy(
                    paidAmount = newPaid,
                    status = newStatus,
                    settledAt = if (newStatus == DebtStatus.SETTLED) occurredAt else null
                ).toEntity()
            )
            if (debt.refType == "SALE_ORDER") reconcileSaleOrderStatus(debt.refId)
            else if (debt.refType == "PURCHASE") reconcilePurchaseStatus(debt.refId)
        }
    }

    override suspend fun settlePartyDebtsGradually(
        orgId: String,
        storeId: String,
        partyType: PartyType,
        partyId: String,
        partyName: String,
        plan: PaymentSplitPlan,
        occurredAt: Long,
        note: String
    ): GradualSettlementResult {
        val totalPayment = plan.immediateTotal + plan.chequesTotal
        require(totalPayment > 0L) { "مبلغ پرداخت باید بیشتر از صفر باشد" }
        require(partyId.isNotBlank()) { "طرف حساب مشخص نشده است" }

        return database.withTransaction {
            val isCustomer = partyType == PartyType.CUSTOMER
            val openDebts = debtDao.getAllDebtsDirect()
                .map { it.toDomain() }
                .filter { it.orgId == orgId && it.partyType == partyType && it.partyId == partyId && it.status.isOpen() && it.remainingAmount > 0L }
                .sortedWith(compareBy<CreditDebt> { it.dueDate }.thenBy { it.createdAt })

            var remainingToAllocate = totalPayment
            var totalAppliedToDebts = 0L
            var settledCount = 0
            var partialCount = 0
            val touchedRefs = linkedSetOf<Pair<String, String>>()

            for (debt in openDebts) {
                if (remainingToAllocate <= 0L) break
                val take = remainingToAllocate.coerceAtMost(debt.remainingAmount)
                val newPaid = debt.paidAmount + take
                val newStatus = if (newPaid >= debt.totalAmount) DebtStatus.SETTLED else DebtStatus.PARTIAL
                debtDao.insertDebt(
                    debt.copy(
                        paidAmount = newPaid,
                        status = newStatus,
                        settledAt = if (newStatus == DebtStatus.SETTLED) occurredAt else null
                    ).toEntity()
                )
                if (newStatus == DebtStatus.SETTLED) settledCount++ else partialCount++
                touchedRefs += debt.refType to debt.refId
                totalAppliedToDebts += take
                remainingToAllocate -= take
            }

            val primaryRef = touchedRefs.firstOrNull()
            for (p in plan.immediatePayments) {
                if (p.amount <= 0L) continue
                val tx = AccountTransaction(
                    orgId = orgId,
                    storeId = storeId,
                    accountId = p.accountId,
                    direction = if (isCustomer) TransactionDirection.IN else TransactionDirection.OUT,
                    amount = p.amount,
                    method = p.method,
                    sourceType = if (isCustomer) TransactionSourceType.CUSTOMER_SETTLEMENT else TransactionSourceType.SUPPLIER_SETTLEMENT,
                    sourceId = primaryRef?.second,
                    partyType = partyType,
                    partyId = partyId,
                    partyName = partyName,
                    receiptRefNumber = p.receiptRefNumber.trim(),
                    receiptImagePath = p.receiptImagePath,
                    occurredAt = occurredAt,
                    note = p.note.ifBlank { note.ifBlank { "تسویه تدریجی / علی‌الحساب ($partyName)" } }
                )
                txDao.insertTransaction(tx.toEntity())
                ledgerDao.insertLedgerEntry(
                    LedgerEntry(
                        orgId = orgId,
                        storeId = storeId,
                        entryNumber = "GRD-${System.currentTimeMillis().toString().takeLast(6)}",
                        type = if (isCustomer) LedgerType.CREDIT else LedgerType.DEBIT,
                        category = if (isCustomer) LedgerCategory.CASH_IN else LedgerCategory.CASH_OUT,
                        amount = p.amount.toDouble(),
                        description = "${if (isCustomer) "دریافت تدریجی از" else "پرداخت تدریجی به"} $partyName",
                        referenceId = primaryRef?.second ?: tx.id,
                        accountId = p.accountId,
                        receiptRefNumber = p.receiptRefNumber.trim(),
                        receiptImagePath = p.receiptImagePath,
                        createdAt = occurredAt
                    ).toEntity()
                )
            }

            for (c in plan.cheques) {
                if (c.amount <= 0L) continue
                val cheque = Cheque(
                    orgId = orgId,
                    storeId = storeId,
                    direction = if (isCustomer) ChequeDirection.RECEIVABLE else ChequeDirection.PAYABLE,
                    chequeNumber = c.chequeNumber.trim(),
                    sayadId = c.sayadId.trim(),
                    issuerBankName = c.issuerBankName.trim(),
                    bankAccountId = c.bankAccountId,
                    partyType = partyType,
                    partyId = partyId,
                    partyName = partyName,
                    refType = primaryRef?.first ?: "MANUAL",
                    refId = primaryRef?.second,
                    refNumber = "",
                    amount = c.amount,
                    issueDate = c.issueDate,
                    dueDate = c.dueDate,
                    status = ChequeStatus.PENDING,
                    imagePath = c.imagePath,
                    note = c.note.ifBlank { note.ifBlank { "چک بابت تسویه تدریجی ($partyName)" } }
                )
                chequeDao.insertCheque(cheque.toEntity())
            }

            for ((refType, refId) in touchedRefs) {
                if (refType == "SALE_ORDER") reconcileSaleOrderStatus(refId)
                else if (refType == "PURCHASE") reconcilePurchaseStatus(refId)
            }

            val remainingOpenAfter = debtDao.getAllDebtsDirect()
                .map { it.toDomain() }
                .filter { it.orgId == orgId && it.partyType == partyType && it.partyId == partyId && it.status.isOpen() }
                .sumOf { it.remainingAmount }

            GradualSettlementResult(
                totalAppliedToDebts = totalAppliedToDebts,
                settledDebtsCount = settledCount,
                partialDebtsCount = partialCount,
                advanceCreditAmount = remainingToAllocate,
                remainingOpenCreditAfter = remainingOpenAfter
            )
        }
    }

    override suspend fun settleOrConvertCheque(
        chequeId: String,
        plan: PaymentSplitPlan,
        keepChequeOpenIfPartial: Boolean,
        occurredAt: Long,
        note: String
    ): ChequeConversionOutcome {
        require(!plan.isEmpty) { "حداقل یک روش تسویه یا تبدیل انتخاب کنید" }
        return database.withTransaction {
            val entity = chequeDao.getChequeByIdDirect(chequeId) ?: error("چک یافت نشد")
            val cheque = entity.toDomain()
            require(cheque.status.canSettleAlternatively()) { "این چک در وضعیت قابل تسویه یا تبدیل نیست" }
            val remaining = cheque.remainingAmount
            require(remaining > 0L) { "مانده این چک قبلاً تسویه شده است" }

            val isReceivable = cheque.direction == ChequeDirection.RECEIVABLE
            val sourceType = if (isReceivable) TransactionSourceType.CUSTOMER_SETTLEMENT else TransactionSourceType.SUPPLIER_SETTLEMENT
            val docRefId = cheque.refId ?: cheque.id

            if (keepChequeOpenIfPartial &&
                plan.cheques.isEmpty() &&
                plan.creditInstallments.isEmpty() &&
                plan.immediateTotal < remaining
            ) {
                require(plan.immediateTotal > 0L) { "مبلغ پرداخت جزئی باید بیشتر از صفر باشد" }
                for (p in plan.immediatePayments) {
                    if (p.amount <= 0L) continue
                    val tx = AccountTransaction(
                        orgId = cheque.orgId,
                        storeId = cheque.storeId,
                        accountId = p.accountId,
                        direction = if (isReceivable) TransactionDirection.IN else TransactionDirection.OUT,
                        amount = p.amount,
                        method = p.method,
                        sourceType = sourceType,
                        sourceId = docRefId,
                        partyType = cheque.partyType,
                        partyId = cheque.partyId,
                        partyName = cheque.partyName,
                        receiptRefNumber = p.receiptRefNumber.trim().ifBlank { cheque.chequeNumber },
                        receiptImagePath = p.receiptImagePath,
                        occurredAt = occurredAt,
                        note = p.note.ifBlank { note.ifBlank { "تسویه جزئی چک #${cheque.chequeNumber}" } }
                    )
                    txDao.insertTransaction(tx.toEntity())
                    ledgerDao.insertLedgerEntry(
                        LedgerEntry(
                            orgId = cheque.orgId,
                            storeId = cheque.storeId,
                            entryNumber = "CHQP-${cheque.chequeNumber.takeLast(5)}",
                            type = if (isReceivable) LedgerType.CREDIT else LedgerType.DEBIT,
                            category = if (isReceivable) LedgerCategory.CASH_IN else LedgerCategory.CASH_OUT,
                            amount = p.amount.toDouble(),
                            description = "تسویه جزئی چک #${cheque.chequeNumber} · ${cheque.partyName}",
                            referenceId = docRefId,
                            accountId = p.accountId,
                            receiptRefNumber = p.receiptRefNumber.trim().ifBlank { cheque.chequeNumber },
                            receiptImagePath = p.receiptImagePath,
                            createdAt = occurredAt
                        ).toEntity()
                    )
                }

                val newSettled = cheque.settledAmount + plan.immediateTotal
                val updatedNote = listOfNotNull(
                    cheque.note.ifBlank { null },
                    note.trim().ifBlank { "پرداخت جزئی ${plan.immediateTotal} روی چک" }
                ).joinToString(" | ")
                chequeDao.insertCheque(
                    cheque.copy(
                        settledAmount = newSettled,
                        note = updatedNote
                    ).toEntity()
                )
                if (cheque.refType == "SALE_ORDER" && !cheque.refId.isNullOrBlank()) {
                    reconcileSaleOrderStatus(cheque.refId)
                } else if (cheque.refType == "PURCHASE" && !cheque.refId.isNullOrBlank()) {
                    reconcilePurchaseStatus(cheque.refId)
                }
                return@withTransaction ChequeConversionOutcome(
                    partialUpdated = true,
                    converted = false,
                    remainingOnCheque = (cheque.amount - newSettled).coerceAtLeast(0L)
                )
            }

            // تبدیل کامل مانده چک به ترکیبی از نقد/بانک + چک جدید + نسیه/اقساط
            val validationError = TreasuryMath.validatePaymentSplit(
                totalAmount = remaining,
                plan = plan,
                isPayableCheque = !isReceivable,
                requireExactMatch = true
            )
            require(validationError == null) { validationError ?: "جمع مبلغ تسویه با مانده چک (${remaining}) برابر نیست" }

            for (p in plan.immediatePayments) {
                if (p.amount <= 0L) continue
                val tx = AccountTransaction(
                    orgId = cheque.orgId,
                    storeId = cheque.storeId,
                    accountId = p.accountId,
                    direction = if (isReceivable) TransactionDirection.IN else TransactionDirection.OUT,
                    amount = p.amount,
                    method = p.method,
                    sourceType = sourceType,
                    sourceId = docRefId,
                    partyType = cheque.partyType,
                    partyId = cheque.partyId,
                    partyName = cheque.partyName,
                    receiptRefNumber = p.receiptRefNumber.trim().ifBlank { cheque.chequeNumber },
                    receiptImagePath = p.receiptImagePath,
                    occurredAt = occurredAt,
                    note = p.note.ifBlank { note.ifBlank { "تسویه جایگزین چک #${cheque.chequeNumber}" } }
                )
                txDao.insertTransaction(tx.toEntity())
                ledgerDao.insertLedgerEntry(
                    LedgerEntry(
                        orgId = cheque.orgId,
                        storeId = cheque.storeId,
                        entryNumber = "CHQC-${cheque.chequeNumber.takeLast(5)}",
                        type = if (isReceivable) LedgerType.CREDIT else LedgerType.DEBIT,
                        category = if (isReceivable) LedgerCategory.CASH_IN else LedgerCategory.CASH_OUT,
                        amount = p.amount.toDouble(),
                        description = "تسویه جایگزین چک #${cheque.chequeNumber} · ${cheque.partyName}",
                        referenceId = docRefId,
                        accountId = p.accountId,
                        receiptRefNumber = p.receiptRefNumber.trim().ifBlank { cheque.chequeNumber },
                        receiptImagePath = p.receiptImagePath,
                        createdAt = occurredAt
                    ).toEntity()
                )
            }

            for (c in plan.cheques) {
                if (c.amount <= 0L) continue
                val replacement = Cheque(
                    orgId = cheque.orgId,
                    storeId = cheque.storeId,
                    direction = cheque.direction,
                    chequeNumber = c.chequeNumber.trim(),
                    sayadId = c.sayadId.trim(),
                    issuerBankName = c.issuerBankName.trim(),
                    bankAccountId = c.bankAccountId,
                    partyType = cheque.partyType,
                    partyId = cheque.partyId,
                    partyName = cheque.partyName,
                    refType = cheque.refType,
                    refId = cheque.refId,
                    refNumber = cheque.refNumber,
                    amount = c.amount,
                    issueDate = c.issueDate,
                    dueDate = c.dueDate,
                    status = ChequeStatus.PENDING,
                    imagePath = c.imagePath,
                    note = c.note.ifBlank { "چک جایگزین چک #${cheque.chequeNumber}" }
                )
                chequeDao.insertCheque(replacement.toEntity())
            }

            for (d in plan.creditInstallments) {
                if (d.amount <= 0L) continue
                val newDebt = CreditDebt(
                    orgId = cheque.orgId,
                    storeId = cheque.storeId,
                    direction = if (isReceivable) DebtDirection.RECEIVABLE else DebtDirection.PAYABLE,
                    partyType = cheque.partyType,
                    partyId = cheque.partyId,
                    partyName = cheque.partyName,
                    refType = cheque.refType,
                    refId = cheque.refId ?: cheque.id,
                    refNumber = cheque.refNumber.ifBlank { cheque.chequeNumber },
                    installmentLabel = d.label.ifBlank { "مانده تبدیل چک #${cheque.chequeNumber}" },
                    totalAmount = d.amount,
                    paidAmount = 0L,
                    dueDate = d.dueDate,
                    status = DebtStatus.OPEN,
                    note = d.note.ifBlank { "تبدیل از چک #${cheque.chequeNumber}" }
                )
                debtDao.insertDebt(newDebt.toEntity())
            }

            val convertedNote = listOfNotNull(
                cheque.note.ifBlank { null },
                note.trim().ifBlank { "تبدیل و تسویه جایگزین انجام شد" }
            ).joinToString(" | ")
            chequeDao.insertCheque(
                cheque.copy(
                    status = ChequeStatus.CONVERTED,
                    settledAmount = cheque.amount,
                    clearedAt = occurredAt,
                    note = convertedNote
                ).toEntity()
            )

            if (cheque.refType == "SALE_ORDER" && !cheque.refId.isNullOrBlank()) {
                reconcileSaleOrderStatus(cheque.refId)
            } else if (cheque.refType == "PURCHASE" && !cheque.refId.isNullOrBlank()) {
                reconcilePurchaseStatus(cheque.refId)
            }

            ChequeConversionOutcome(
                partialUpdated = false,
                converted = true,
                remainingOnCheque = 0L
            )
        }
    }

    override suspend fun createStandaloneCreditDebt(
        orgId: String,
        storeId: String,
        direction: DebtDirection,
        partyType: PartyType,
        partyId: String,
        partyName: String,
        amount: Long,
        dueDate: Long,
        installmentLabel: String,
        refNumber: String,
        guaranteeType: CreditGuaranteeType,
        guaranteeRef: String,
        guaranteeImagePath: String?,
        note: String
    ): CreditDebt {
        require(amount > 0L) { "مبلغ نسیه باید بیشتر از صفر باشد" }
        require(partyName.isNotBlank()) { "نام طرف حساب الزامی است" }
        val debt = CreditDebt(
            orgId = orgId,
            storeId = storeId,
            direction = direction,
            partyType = partyType,
            partyId = partyId,
            partyName = partyName.trim(),
            refType = "MANUAL",
            refId = "MANUAL-${System.currentTimeMillis()}",
            refNumber = refNumber.trim(),
            installmentLabel = installmentLabel.trim().ifBlank { "نسیه مستقیم" },
            totalAmount = amount,
            paidAmount = 0L,
            dueDate = dueDate,
            status = DebtStatus.OPEN,
            guaranteeType = guaranteeType,
            guaranteeRef = guaranteeRef.trim(),
            guaranteeImagePath = guaranteeImagePath,
            note = note.trim()
        )
        debtDao.insertDebt(debt.toEntity())
        return debt
    }

    override suspend fun createStandaloneCheque(
        orgId: String,
        storeId: String,
        direction: ChequeDirection,
        partyType: PartyType,
        partyId: String,
        partyName: String,
        input: ChequeInput,
        refType: String,
        refId: String?,
        refNumber: String
    ): Cheque {
        require(input.amount > 0L) { "مبلغ چک باید بیشتر از صفر باشد" }
        require(input.chequeNumber.isNotBlank()) { "شماره چک الزامی است" }
        if (direction == ChequeDirection.PAYABLE) {
            require(!input.bankAccountId.isNullOrBlank()) { "حساب بانکی صادرکننده چک الزامی است" }
        }
        val cheque = Cheque(
            orgId = orgId,
            storeId = storeId,
            direction = direction,
            chequeNumber = input.chequeNumber.trim(),
            sayadId = input.sayadId.trim(),
            issuerBankName = input.issuerBankName.trim(),
            bankAccountId = input.bankAccountId,
            partyType = partyType,
            partyId = partyId,
            partyName = partyName.trim(),
            refType = refType,
            refId = refId,
            refNumber = refNumber,
            amount = input.amount,
            issueDate = input.issueDate,
            dueDate = input.dueDate,
            status = ChequeStatus.PENDING,
            imagePath = input.imagePath,
            note = input.note.trim()
        )
        chequeDao.insertCheque(cheque.toEntity())
        return cheque
    }

    override suspend fun depositCheque(chequeId: String, bankAccountId: String) {
        database.withTransaction {
            val entity = chequeDao.getChequeByIdDirect(chequeId) ?: error("چک یافت نشد")
            val cheque = entity.toDomain()
            require(cheque.direction == ChequeDirection.RECEIVABLE) { "فقط چک دریافتی به بانک واگذار می‌شود" }
            require(cheque.status == ChequeStatus.PENDING) { "چک در وضعیت قابل واگذاری نیست" }
            chequeDao.insertCheque(
                cheque.copy(
                    status = ChequeStatus.DEPOSITED,
                    bankAccountId = bankAccountId
                ).toEntity()
            )
        }
    }

    override suspend fun clearCheque(chequeId: String, bankAccountId: String, clearedAt: Long) {
        require(bankAccountId.isNotBlank()) { "حساب بانکی برای پاس شدن چک مشخص نشده است" }
        database.withTransaction {
            val entity = chequeDao.getChequeByIdDirect(chequeId) ?: error("چک یافت نشد")
            val cheque = entity.toDomain()
            if (cheque.status == ChequeStatus.CLEARED) return@withTransaction

            val isReceivable = cheque.direction == ChequeDirection.RECEIVABLE
            val clearAmount = cheque.remainingAmount
            val tx = AccountTransaction(
                orgId = cheque.orgId,
                storeId = cheque.storeId,
                accountId = bankAccountId,
                direction = if (isReceivable) TransactionDirection.IN else TransactionDirection.OUT,
                amount = clearAmount,
                method = TransactionMethod.CHEQUE_CLEAR,
                sourceType = TransactionSourceType.CHEQUE_CLEAR,
                sourceId = cheque.id,
                partyType = cheque.partyType,
                partyId = cheque.partyId,
                partyName = cheque.partyName,
                receiptRefNumber = cheque.chequeNumber,
                receiptImagePath = cheque.imagePath,
                occurredAt = clearedAt,
                note = "پاس شدن چک شماره ${cheque.chequeNumber} (${cheque.partyName})"
            )
            txDao.insertTransaction(tx.toEntity())

            chequeDao.insertCheque(
                cheque.copy(
                    status = ChequeStatus.CLEARED,
                    bankAccountId = bankAccountId,
                    clearedAt = clearedAt,
                    clearedTransactionId = tx.id
                ).toEntity()
            )

            ledgerDao.insertLedgerEntry(
                LedgerEntry(
                    orgId = cheque.orgId,
                    storeId = cheque.storeId,
                    entryNumber = "CHQ-${cheque.chequeNumber.takeLast(6)}",
                    type = if (isReceivable) LedgerType.CREDIT else LedgerType.DEBIT,
                    category = if (isReceivable) LedgerCategory.CASH_IN else LedgerCategory.CASH_OUT,
                    amount = clearAmount.toDouble(),
                    description = "وصول چک ${cheque.chequeNumber} · ${cheque.partyName}",
                    referenceId = cheque.refId ?: cheque.id,
                    accountId = bankAccountId,
                    receiptRefNumber = cheque.chequeNumber,
                    createdAt = clearedAt
                ).toEntity()
            )

            if (cheque.refType == "SALE_ORDER" && !cheque.refId.isNullOrBlank()) {
                reconcileSaleOrderStatus(cheque.refId)
            } else if (cheque.refType == "PURCHASE" && !cheque.refId.isNullOrBlank()) {
                reconcilePurchaseStatus(cheque.refId)
            }
        }
    }

    override suspend fun bounceCheque(chequeId: String, note: String) {
        database.withTransaction {
            val entity = chequeDao.getChequeByIdDirect(chequeId) ?: error("چک یافت نشد")
            val cheque = entity.toDomain()
            cheque.clearedTransactionId?.let { txId ->
                txDao.deleteTransactionById(txId)
            }
            val combinedNote =
                listOfNotNull(cheque.note.ifBlank { null }, note.trim().ifBlank { null })
                    .joinToString(" | ")
            chequeDao.insertCheque(
                cheque.copy(
                    status = ChequeStatus.BOUNCED,
                    clearedAt = null,
                    clearedTransactionId = null,
                    note = combinedNote
                ).toEntity()
            )

            if (cheque.refType == "SALE_ORDER" && !cheque.refId.isNullOrBlank()) {
                reconcileSaleOrderStatus(cheque.refId)
            } else if (cheque.refType == "PURCHASE" && !cheque.refId.isNullOrBlank()) {
                reconcilePurchaseStatus(cheque.refId)
            }
        }
    }

    override suspend fun endorseCheque(
        chequeId: String,
        supplierId: String,
        supplierName: String,
        purchaseId: String?,
        note: String
    ) {
        database.withTransaction {
            val entity = chequeDao.getChequeByIdDirect(chequeId) ?: error("چک یافت نشد")
            val cheque = entity.toDomain()
            require(cheque.direction == ChequeDirection.RECEIVABLE) { "فقط چک دریافتی قابل خرج کردن است" }
            require(cheque.status.isActiveExposure()) { "این چک در وضعیت قابل خرج نیست" }

            chequeDao.insertCheque(
                cheque.copy(
                    status = ChequeStatus.ENDORSED,
                    endorsedToPartyId = supplierId,
                    endorsedToPartyName = supplierName.trim(),
                    endorsedRefId = purchaseId,
                    note = listOfNotNull(
                        cheque.note.ifBlank { null },
                        "خرج‌شده برای ${supplierName.trim()}",
                        note.trim().ifBlank { null }
                    ).joinToString(" | ")
                ).toEntity()
            )

            if (!purchaseId.isNullOrBlank()) {
                reduceOpenDebtsForRef(
                    "PURCHASE",
                    purchaseId,
                    cheque.amount,
                    System.currentTimeMillis()
                )
                reconcilePurchaseStatus(purchaseId, endorsedAmountOverride = cheque.amount)
            }
        }
    }

    override suspend fun cancelCheque(chequeId: String, note: String) {
        database.withTransaction {
            val entity = chequeDao.getChequeByIdDirect(chequeId) ?: error("چک یافت نشد")
            val cheque = entity.toDomain()
            cheque.clearedTransactionId?.let { txId ->
                txDao.deleteTransactionById(txId)
            }
            chequeDao.insertCheque(
                cheque.copy(
                    status = ChequeStatus.CANCELLED,
                    clearedAt = null,
                    clearedTransactionId = null,
                    note = listOfNotNull(cheque.note.ifBlank { null }, note.trim().ifBlank { null })
                        .joinToString(" | ")
                ).toEntity()
            )
            if (cheque.refType == "SALE_ORDER" && !cheque.refId.isNullOrBlank()) {
                reconcileSaleOrderStatus(cheque.refId)
            } else if (cheque.refType == "PURCHASE" && !cheque.refId.isNullOrBlank()) {
                reconcilePurchaseStatus(cheque.refId)
            }
        }
    }

    // ------------------------------------------------------------------
    // Shared internal helpers (avoid duplicating logic across sale/purchase)
    // ------------------------------------------------------------------

    private suspend fun applySplitToDocument(
        orgId: String,
        storeId: String,
        isSale: Boolean,
        refId: String,
        refNumber: String,
        partyId: String,
        partyName: String,
        plan: PaymentSplitPlan,
        occurredAt: Long
    ) {
        val partyType = if (isSale) PartyType.CUSTOMER else PartyType.SUPPLIER
        val refType = if (isSale) "SALE_ORDER" else "PURCHASE"

        for (p in plan.immediatePayments) {
            if (p.amount <= 0L) continue
            val tx = AccountTransaction(
                orgId = orgId,
                storeId = storeId,
                accountId = p.accountId,
                direction = if (isSale) TransactionDirection.IN else TransactionDirection.OUT,
                amount = p.amount,
                method = p.method,
                sourceType = if (isSale) TransactionSourceType.SALE else TransactionSourceType.PURCHASE,
                sourceId = refId,
                partyType = partyType,
                partyId = partyId,
                partyName = partyName,
                receiptRefNumber = p.receiptRefNumber.trim(),
                receiptImagePath = p.receiptImagePath,
                occurredAt = occurredAt,
                note = p.note.ifBlank { "${if (isSale) "فروش" else "خرید"} $refNumber" }
            )
            txDao.insertTransaction(tx.toEntity())
        }

        for (c in plan.cheques) {
            if (c.amount <= 0L) continue
            val cheque = Cheque(
                orgId = orgId,
                storeId = storeId,
                direction = if (isSale) ChequeDirection.RECEIVABLE else ChequeDirection.PAYABLE,
                chequeNumber = c.chequeNumber.trim(),
                sayadId = c.sayadId.trim(),
                issuerBankName = c.issuerBankName.trim(),
                bankAccountId = c.bankAccountId,
                partyType = partyType,
                partyId = partyId,
                partyName = partyName,
                refType = refType,
                refId = refId,
                refNumber = refNumber,
                amount = c.amount,
                issueDate = c.issueDate,
                dueDate = c.dueDate,
                status = ChequeStatus.PENDING,
                imagePath = c.imagePath,
                note = c.note.ifBlank { "${if (isSale) "فاکتور فروش" else "فاکتور خرید"} $refNumber" }
            )
            chequeDao.insertCheque(cheque.toEntity())
        }

        for (d in plan.creditInstallments) {
            if (d.amount <= 0L) continue
            val debt = CreditDebt(
                orgId = orgId,
                storeId = storeId,
                direction = if (isSale) DebtDirection.RECEIVABLE else DebtDirection.PAYABLE,
                partyType = partyType,
                partyId = partyId,
                partyName = partyName,
                refType = refType,
                refId = refId,
                refNumber = refNumber,
                installmentLabel = d.label.ifBlank { "مانده نسیه" },
                totalAmount = d.amount,
                paidAmount = 0L,
                dueDate = d.dueDate,
                status = DebtStatus.OPEN,
                guaranteeType = d.guaranteeType,
                guaranteeRef = d.guaranteeRef.trim(),
                guaranteeImagePath = d.guaranteeImagePath,
                note = d.note
            )
            debtDao.insertDebt(debt.toEntity())
        }
    }

    private suspend fun reduceOpenDebtsForRef(
        refType: String,
        refId: String,
        amountToApply: Long,
        occurredAt: Long
    ) {
        var remainingToApply = amountToApply
        if (remainingToApply <= 0L) return
        val openDebts = debtDao.getDebtsByRefDirect(refType, refId)
            .map { it.toDomain() }
            .filter { it.status.isOpen() && it.remainingAmount > 0L }
            .sortedBy { it.dueDate }

        for (debt in openDebts) {
            if (remainingToApply <= 0L) break
            val take = remainingToApply.coerceAtMost(debt.remainingAmount)
            val newPaid = debt.paidAmount + take
            val newStatus =
                if (newPaid >= debt.totalAmount) DebtStatus.SETTLED else DebtStatus.PARTIAL
            debtDao.insertDebt(
                debt.copy(
                    paidAmount = newPaid,
                    status = newStatus,
                    settledAt = if (newStatus == DebtStatus.SETTLED) occurredAt else null
                ).toEntity()
            )
            remainingToApply -= take
        }
    }

    private suspend fun reconcileSaleOrderStatus(orderId: String) {
        val order = salesOrderDao.getOrderByIdDirect(orderId) ?: return
        val txs = txDao.getTransactionsBySourceDirect(TransactionSourceType.SALE.code, orderId)
        val directPaid = txs.sumOf { it.amount }
        val clearedCheques = chequeDao.getChequesByRefDirect("SALE_ORDER", orderId)
            .filter { it.status == ChequeStatus.CLEARED.code || it.status == ChequeStatus.ENDORSED.code }
            .sumOf { (it.amount - it.settledAmount).coerceAtLeast(0L) }

        // Only debt settlements that came through settleCreditDebt (account_tx with sourceId = orderId and sourceType = CUSTOMER_SETTLEMENT)
        val debtCashSettlements = txDao.getTransactionsBySourceDirect(
            TransactionSourceType.CUSTOMER_SETTLEMENT.code,
            orderId
        )
            .sumOf { it.amount }

        val totalCashPaid = (directPaid + clearedCheques + debtCashSettlements)
        val totalToman = MoneyAdapter.toLong(order.totalAmount)
        val newStatus = when {
            totalToman > 0L && totalCashPaid >= totalToman -> PaymentStatus.PAID
            totalCashPaid > 0L -> PaymentStatus.PARTIAL
            else -> PaymentStatus.PENDING
        }
        val firstDue = debtDao.getDebtsByRefDirect("SALE_ORDER", orderId)
            .filter { DebtStatus.fromCode(it.status).isOpen() }
            .minOfOrNull { it.dueDate }
            ?: chequeDao.getChequesByRefDirect("SALE_ORDER", orderId)
                .filter { ChequeStatus.fromCode(it.status).isActiveExposure() }
                .minOfOrNull { it.dueDate }

        salesOrderDao.insertSalesOrder(
            order.copy(
                paidAmount = totalCashPaid.toDouble(),
                paymentStatus = newStatus,
                paymentDueDate = firstDue ?: order.paymentDueDate
            )
        )
    }

    private suspend fun reconcilePurchaseStatus(
        purchaseId: String,
        endorsedAmountOverride: Long = 0L
    ) {
        val purchase = purchaseDao.getPurchaseByIdDirect(purchaseId) ?: return
        val directPaid =
            txDao.getTransactionsBySourceDirect(TransactionSourceType.PURCHASE.code, purchaseId)
                .sumOf { it.amount }
        val debtCashPaid = txDao.getTransactionsBySourceDirect(
            TransactionSourceType.SUPPLIER_SETTLEMENT.code,
            purchaseId
        )
            .sumOf { it.amount }
        val clearedCheques = chequeDao.getChequesByRefDirect("PURCHASE", purchaseId)
            .filter { it.status == ChequeStatus.CLEARED.code }
            .sumOf { (it.amount - it.settledAmount).coerceAtLeast(0L) }
        // Sum of customer checks endorsed directly to this purchase
        val endorsedToThisPurchase = chequeDao.getAllChequesDirect()
            .filter { it.status == ChequeStatus.ENDORSED.code && it.endorsedRefId == purchaseId }
            .sumOf { it.amount }

        val totalPaid =
            directPaid + debtCashPaid + clearedCheques + endorsedToThisPurchase.coerceAtLeast(
                endorsedAmountOverride
            )
        val totalToman = MoneyAdapter.toLong(purchase.totalAmount)
        val newPayStatus = when {
            totalToman > 0L && totalPaid >= totalToman -> "PAID"
            totalPaid > 0L -> "PARTIAL"
            else -> "UNPAID"
        }
        val firstDue = debtDao.getDebtsByRefDirect("PURCHASE", purchaseId)
            .filter { DebtStatus.fromCode(it.status).isOpen() }
            .minOfOrNull { it.dueDate }
            ?: chequeDao.getChequesByRefDirect("PURCHASE", purchaseId)
                .filter { ChequeStatus.fromCode(it.status).isActiveExposure() }
                .minOfOrNull { it.dueDate }

        purchaseDao.insertPurchase(
            purchase.copy(
                paidAmount = totalPaid.toDouble(),
                paymentStatus = newPayStatus,
                paymentDueDate = firstDue ?: purchase.paymentDueDate
            )
        )
    }
}
