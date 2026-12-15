package com.braveboy.resto.data.repository

import android.content.Context
import android.provider.Telephony
import androidx.room.withTransaction
import com.braveboy.resto.data.local.db.AppDatabase
import com.braveboy.resto.data.local.db.dao.BankSmsDao
import com.braveboy.resto.data.local.db.dao.FinancialAccountDao
import com.braveboy.resto.data.local.db.entity.toEntity
import com.braveboy.resto.data.model.BankSmsRecord
import com.braveboy.resto.data.model.Cheque
import com.braveboy.resto.data.model.CreditDebt
import com.braveboy.resto.data.model.Customer
import com.braveboy.resto.data.model.Expense
import com.braveboy.resto.data.model.FulfillmentStatus
import com.braveboy.resto.data.model.PaymentStatus
import com.braveboy.resto.data.model.Purchase
import com.braveboy.resto.data.model.SalesOrder
import com.braveboy.resto.data.model.Supplier
import com.braveboy.resto.domain.money.MoneyAdapter
import com.braveboy.resto.domain.treasury.BankSmsAppliedTarget
import com.braveboy.resto.domain.treasury.BankSmsStatus
import com.braveboy.resto.domain.treasury.ChequeDirection
import com.braveboy.resto.domain.treasury.DebtDirection
import com.braveboy.resto.domain.treasury.ImmediatePaymentInput
import com.braveboy.resto.domain.treasury.IranianBankSmsParser
import com.braveboy.resto.domain.treasury.PartyType
import com.braveboy.resto.domain.treasury.PaymentSplitPlan
import com.braveboy.resto.domain.treasury.TransactionDirection
import com.braveboy.resto.domain.treasury.TransactionMethod
import com.braveboy.resto.domain.treasury.TreasuryMath
import com.braveboy.resto.util.PersianFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

data class SmsScanResult(
    val scannedTotal: Int = 0,
    val newBankSmsCount: Int = 0
)

data class BankSmsMatchSuggestions(
    val matchingCheques: List<Cheque> = emptyList(),
    val matchingDebts: List<CreditDebt> = emptyList(),
    val matchingOrders: List<SalesOrder> = emptyList(),
    val matchingPurchases: List<Purchase> = emptyList(),
    val hintedCustomer: Customer? = null,
    val hintedSupplier: Supplier? = null
)

interface BankSmsRepository {
    fun getSmsRecords(orgId: String): Flow<List<BankSmsRecord>>
    fun getPendingCount(orgId: String): Flow<Int>

    suspend fun ingestSmsText(
        orgId: String,
        sender: String,
        rawBody: String,
        receivedAt: Long,
        appCurrencyUnit: String
    ): BankSmsRecord?

    suspend fun scanDeviceInbox(
        context: Context,
        orgId: String,
        daysBack: Int = 30,
        appCurrencyUnit: String = "تومان"
    ): SmsScanResult

    fun findSuggestions(
        sms: BankSmsRecord,
        openDebts: List<CreditDebt>,
        activeCheques: List<Cheque>,
        orders: List<SalesOrder>,
        purchases: List<Purchase>,
        customers: List<Customer>,
        suppliers: List<Supplier>
    ): BankSmsMatchSuggestions

    suspend fun applyAsAccountTransaction(
        smsId: String,
        orgId: String,
        storeId: String,
        accountId: String,
        direction: TransactionDirection,
        amount: Long,
        method: TransactionMethod,
        partyType: PartyType?,
        partyId: String?,
        partyName: String,
        note: String
    )

    suspend fun applyAsCreditDebtSettlement(
        smsId: String,
        debtId: String,
        accountId: String,
        amount: Long,
        method: TransactionMethod,
        note: String
    )

    suspend fun applyAsPartyGradualSettlement(
        smsId: String,
        orgId: String,
        storeId: String,
        partyType: PartyType,
        partyId: String,
        partyName: String,
        accountId: String,
        amount: Long,
        method: TransactionMethod,
        note: String
    ): GradualSettlementResult

    suspend fun applyAsChequeClear(
        smsId: String,
        chequeId: String,
        bankAccountId: String
    )

    suspend fun applyAsExpense(
        smsId: String,
        orgId: String,
        storeId: String,
        category: String,
        accountId: String,
        amount: Long,
        notes: String
    )

    suspend fun applyAsOrderOrPurchaseSettlement(
        smsId: String,
        orgId: String,
        storeId: String,
        isSaleOrder: Boolean,
        docId: String,
        accountId: String,
        amount: Long,
        method: TransactionMethod,
        note: String
    )

    suspend fun applyAsInternalTransfer(
        smsId: String,
        orgId: String,
        storeId: String,
        fromAccountId: String,
        toAccountId: String,
        amount: Long,
        note: String
    )

    suspend fun ignoreSms(smsId: String)
    suspend fun reopenSms(smsId: String)
}

class BankSmsRepositoryImpl(
    private val database: AppDatabase,
    private val bankSmsDao: BankSmsDao,
    private val accountDao: FinancialAccountDao,
    private val treasuryRepository: TreasuryRepository,
    private val expenseRepository: ExpenseRepository
) : BankSmsRepository {

    override fun getSmsRecords(orgId: String): Flow<List<BankSmsRecord>> {
        if (orgId.isBlank()) return kotlinx.coroutines.flow.flowOf(emptyList())
        return bankSmsDao.getSmsByOrg(orgId).map { list -> list.map { it.toDomain() } }
    }

    override fun getPendingCount(orgId: String): Flow<Int> {
        if (orgId.isBlank()) return kotlinx.coroutines.flow.flowOf(0)
        return bankSmsDao.getPendingCountByOrg(orgId)
    }

    override suspend fun ingestSmsText(
        orgId: String,
        sender: String,
        rawBody: String,
        receivedAt: Long,
        appCurrencyUnit: String
    ): BankSmsRecord? {
        if (orgId.isBlank()) return null
        val parsed = IranianBankSmsParser.parse(sender, rawBody, receivedAt, appCurrencyUnit) ?: return null
        val existing = bankSmsDao.getSmsByHashDirect(orgId, parsed.messageHash)
        if (existing != null) return null

        val accounts = accountDao.getActiveAccountsByOrgDirect(orgId).map { it.toDomain() }
        val matchedAcct = IranianBankSmsParser.matchBankAccount(parsed, accounts)

        val record = BankSmsRecord(
            id = UUID.randomUUID().toString(),
            orgId = orgId,
            sender = sender.trim(),
            rawBody = rawBody.trim(),
            messageHash = parsed.messageHash,
            receivedAt = receivedAt,
            bankName = parsed.bankName,
            direction = parsed.direction,
            amountToman = parsed.amountToman,
            originalAmountRaw = parsed.originalAmountRaw,
            rawUnit = parsed.rawUnit,
            method = parsed.method,
            cardLast4 = parsed.cardLast4,
            accountFragment = parsed.accountFragment,
            refNumber = parsed.refNumber,
            balanceAfter = parsed.balanceAfter,
            isChequeHint = parsed.isChequeHint,
            chequeNumber = parsed.chequeNumber,
            counterpartyHint = parsed.counterpartyHint,
            matchedAccountId = matchedAcct?.id,
            status = BankSmsStatus.PENDING
        )
        bankSmsDao.insertSms(record.toEntity())
        return record
    }

    override suspend fun scanDeviceInbox(
        context: Context,
        orgId: String,
        daysBack: Int,
        appCurrencyUnit: String
    ): SmsScanResult = withContext(Dispatchers.IO) {
        if (orgId.isBlank()) return@withContext SmsScanResult()
        val accounts = accountDao.getActiveAccountsByOrgDirect(orgId).map { it.toDomain() }
        val sinceMillis = System.currentTimeMillis() - daysBack.coerceAtLeast(1) * TreasuryMath.DAY_MILLIS

        var scannedTotal = 0
        val toInsert = mutableListOf<BankSmsRecord>()
        val seenHashes = mutableSetOf<String>()

        val projection = arrayOf(
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE
        )
        val selection = "${Telephony.Sms.DATE} >= ?"
        val selectionArgs = arrayOf(sinceMillis.toString())

        context.contentResolver.query(
            Telephony.Sms.Inbox.CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            "${Telephony.Sms.DATE} DESC"
        )?.use { cursor ->
            val addrIdx = cursor.getColumnIndex(Telephony.Sms.ADDRESS)
            val bodyIdx = cursor.getColumnIndex(Telephony.Sms.BODY)
            val dateIdx = cursor.getColumnIndex(Telephony.Sms.DATE)

            while (cursor.moveToNext()) {
                scannedTotal++
                val sender = if (addrIdx >= 0) cursor.getString(addrIdx).orEmpty() else ""
                val body = if (bodyIdx >= 0) cursor.getString(bodyIdx).orEmpty() else ""
                val date = if (dateIdx >= 0) cursor.getLong(dateIdx) else System.currentTimeMillis()

                val parsed = IranianBankSmsParser.parse(sender, body, date, appCurrencyUnit) ?: continue
                if (!seenHashes.add(parsed.messageHash)) continue
                val existing = bankSmsDao.getSmsByHashDirect(orgId, parsed.messageHash)
                if (existing != null) continue

                val matched = IranianBankSmsParser.matchBankAccount(parsed, accounts)
                toInsert += BankSmsRecord(
                    id = UUID.randomUUID().toString(),
                    orgId = orgId,
                    sender = sender.trim(),
                    rawBody = body.trim(),
                    messageHash = parsed.messageHash,
                    receivedAt = date,
                    bankName = parsed.bankName,
                    direction = parsed.direction,
                    amountToman = parsed.amountToman,
                    originalAmountRaw = parsed.originalAmountRaw,
                    rawUnit = parsed.rawUnit,
                    method = parsed.method,
                    cardLast4 = parsed.cardLast4,
                    accountFragment = parsed.accountFragment,
                    refNumber = parsed.refNumber,
                    balanceAfter = parsed.balanceAfter,
                    isChequeHint = parsed.isChequeHint,
                    chequeNumber = parsed.chequeNumber,
                    counterpartyHint = parsed.counterpartyHint,
                    matchedAccountId = matched?.id,
                    status = BankSmsStatus.PENDING
                )
            }
        }

        if (toInsert.isNotEmpty()) {
            bankSmsDao.insertSmsListIgnoreConflicts(toInsert.map { it.toEntity() })
        }
        SmsScanResult(scannedTotal = scannedTotal, newBankSmsCount = toInsert.size)
    }

    override fun findSuggestions(
        sms: BankSmsRecord,
        openDebts: List<CreditDebt>,
        activeCheques: List<Cheque>,
        orders: List<SalesOrder>,
        purchases: List<Purchase>,
        customers: List<Customer>,
        suppliers: List<Supplier>
    ): BankSmsMatchSuggestions {
        val isIn = sms.direction == TransactionDirection.IN
        val targetAmt = sms.amountToman
        val hintLower = "${sms.counterpartyHint} ${sms.rawBody}".lowercase()

        val suggestedCheques = activeCheques
            .filter { chq ->
                chq.status.isActiveExposure() &&
                    ((isIn && chq.direction == ChequeDirection.RECEIVABLE) || (!isIn && chq.direction == ChequeDirection.PAYABLE))
            }
            .sortedWith(
                compareByDescending<Cheque> {
                    sms.chequeNumber.isNotBlank() && it.chequeNumber.contains(sms.chequeNumber)
                }
                    .thenByDescending { it.amount == targetAmt || it.remainingAmount == targetAmt }
                    .thenBy { kotlin.math.abs(it.remainingAmount - targetAmt) }
            )
            .filter {
                (sms.chequeNumber.isNotBlank() && it.chequeNumber.contains(sms.chequeNumber)) ||
                    it.amount == targetAmt ||
                    it.remainingAmount == targetAmt ||
                    sms.isChequeHint
            }
            .take(5)

        val suggestedDebts = openDebts
            .filter { debt ->
                debt.status.isOpen() &&
                    debt.remainingAmount > 0L &&
                    ((isIn && debt.direction == DebtDirection.RECEIVABLE) || (!isIn && debt.direction == DebtDirection.PAYABLE))
            }
            .sortedWith(
                compareByDescending<CreditDebt> { it.remainingAmount == targetAmt }
                    .thenByDescending { it.partyName.isNotBlank() && hintLower.contains(it.partyName.lowercase()) }
                    .thenByDescending { it.remainingAmount > targetAmt } // مناسب تسویه تدریجی
                    .thenBy { kotlin.math.abs(it.remainingAmount - targetAmt) }
            )
            .take(5)

        val suggestedOrders = if (isIn) {
            orders.filter {
                it.fulfillmentStatus != FulfillmentStatus.CANCELLED &&
                    it.paymentStatus != PaymentStatus.PAID &&
                    it.paymentStatus != PaymentStatus.REFUNDED
            }.sortedBy {
                val rem = (MoneyAdapter.toLong(it.totalAmount) - MoneyAdapter.toLong(it.paidAmount)).coerceAtLeast(0L)
                kotlin.math.abs(rem - targetAmt)
            }.take(4)
        } else emptyList()

        val suggestedPurchases = if (!isIn) {
            purchases.filter {
                !it.status.equals("REJECTED", true) &&
                    !it.status.equals("CANCELLED", true) &&
                    !it.paymentStatus.equals("PAID", true)
            }.sortedBy {
                val rem = (MoneyAdapter.toLong(it.totalAmount) - MoneyAdapter.toLong(it.paidAmount)).coerceAtLeast(0L)
                kotlin.math.abs(rem - targetAmt)
            }.take(4)
        } else emptyList()

        val hintedCustomer = if (isIn) {
            customers.firstOrNull { it.name.length >= 3 && hintLower.contains(it.name.lowercase()) }
        } else null
        val hintedSupplier = if (!isIn) {
            suppliers.firstOrNull { it.name.length >= 3 && hintLower.contains(it.name.lowercase()) }
        } else null

        return BankSmsMatchSuggestions(
            matchingCheques = suggestedCheques,
            matchingDebts = suggestedDebts,
            matchingOrders = suggestedOrders,
            matchingPurchases = suggestedPurchases,
            hintedCustomer = hintedCustomer,
            hintedSupplier = hintedSupplier
        )
    }

    override suspend fun applyAsAccountTransaction(
        smsId: String,
        orgId: String,
        storeId: String,
        accountId: String,
        direction: TransactionDirection,
        amount: Long,
        method: TransactionMethod,
        partyType: PartyType?,
        partyId: String?,
        partyName: String,
        note: String
    ) {
        val sms = bankSmsDao.getSmsByIdDirect(smsId)?.toDomain() ?: error("پیامک یافت نشد")
        val tx = treasuryRepository.recordManualTransaction(
            orgId = orgId,
            storeId = storeId,
            accountId = accountId,
            direction = direction,
            amount = amount,
            method = method,
            partyType = partyType,
            partyId = partyId,
            partyName = partyName,
            receiptRefNumber = sms.refNumber,
            receiptImagePath = null,
            occurredAt = sms.receivedAt,
            note = note.ifBlank { "ثبت از پیامک بانکی ${sms.bankName}" },
            recordLedger = true
        )
        markSmsApplied(sms, accountId, BankSmsAppliedTarget.ACCOUNT_TX, tx.id, note)
    }

    override suspend fun applyAsCreditDebtSettlement(
        smsId: String,
        debtId: String,
        accountId: String,
        amount: Long,
        method: TransactionMethod,
        note: String
    ) {
        val sms = bankSmsDao.getSmsByIdDirect(smsId)?.toDomain() ?: error("پیامک یافت نشد")
        treasuryRepository.settleCreditDebt(
            debtId = debtId,
            accountId = accountId,
            method = method,
            amount = amount,
            receiptRefNumber = sms.refNumber,
            receiptImagePath = null,
            occurredAt = sms.receivedAt,
            note = note.ifBlank { "تسویه از پیامک بانکی ${sms.bankName}" }
        )
        markSmsApplied(sms, accountId, BankSmsAppliedTarget.CREDIT_DEBT, debtId, note)
    }

    override suspend fun applyAsPartyGradualSettlement(
        smsId: String,
        orgId: String,
        storeId: String,
        partyType: PartyType,
        partyId: String,
        partyName: String,
        accountId: String,
        amount: Long,
        method: TransactionMethod,
        note: String
    ): GradualSettlementResult {
        val sms = bankSmsDao.getSmsByIdDirect(smsId)?.toDomain() ?: error("پیامک یافت نشد")
        val result = treasuryRepository.settlePartyDebtsGradually(
            orgId = orgId,
            storeId = storeId,
            partyType = partyType,
            partyId = partyId,
            partyName = partyName,
            plan = PaymentSplitPlan(
                immediatePayments = listOf(
                    ImmediatePaymentInput(
                        accountId = accountId,
                        method = method,
                        amount = amount,
                        receiptRefNumber = sms.refNumber,
                        note = note.ifBlank { "تسویه تدریجی از پیامک بانکی" }
                    )
                )
            ),
            occurredAt = sms.receivedAt,
            note = note
        )
        markSmsApplied(sms, accountId, BankSmsAppliedTarget.PARTY_GRADUAL, partyId, note)
        return result
    }

    override suspend fun applyAsChequeClear(
        smsId: String,
        chequeId: String,
        bankAccountId: String
    ) {
        val sms = bankSmsDao.getSmsByIdDirect(smsId)?.toDomain() ?: error("پیامک یافت نشد")
        treasuryRepository.clearCheque(
            chequeId = chequeId,
            bankAccountId = bankAccountId,
            clearedAt = sms.receivedAt
        )
        markSmsApplied(sms, bankAccountId, BankSmsAppliedTarget.CHEQUE_CLEAR, chequeId, "وصول چک از پیامک")
    }

    override suspend fun applyAsExpense(
        smsId: String,
        orgId: String,
        storeId: String,
        category: String,
        accountId: String,
        amount: Long,
        notes: String
    ) {
        val sms = bankSmsDao.getSmsByIdDirect(smsId)?.toDomain() ?: error("پیامک یافت نشد")
        val expense = Expense(
            id = UUID.randomUUID().toString(),
            orgId = orgId,
            storeId = storeId,
            category = category.trim().ifBlank { "سایر هزینه‌ها" },
            amount = amount.toDouble(),
            paymentMethod = sms.method.code,
            accountId = accountId,
            receiptRefNumber = sms.refNumber,
            date = PersianFormatter.formatShamsiDate(sms.receivedAt),
            notes = notes.ifBlank { "ثبت از پیامک بانکی ${sms.bankName}" },
            createdAt = sms.receivedAt,
            occurredOn = sms.receivedAt
        )
        expenseRepository.addExpense(expense)
        markSmsApplied(sms, accountId, BankSmsAppliedTarget.EXPENSE, expense.id, notes)
    }

    override suspend fun applyAsOrderOrPurchaseSettlement(
        smsId: String,
        orgId: String,
        storeId: String,
        isSaleOrder: Boolean,
        docId: String,
        accountId: String,
        amount: Long,
        method: TransactionMethod,
        note: String
    ) {
        val sms = bankSmsDao.getSmsByIdDirect(smsId)?.toDomain() ?: error("پیامک یافت نشد")
        val plan = PaymentSplitPlan(
            immediatePayments = listOf(
                ImmediatePaymentInput(
                    accountId = accountId,
                    method = method,
                    amount = amount,
                    receiptRefNumber = sms.refNumber,
                    note = note.ifBlank { "واریزی از پیامک بانکی ${sms.bankName}" }
                )
            )
        )
        if (isSaleOrder) {
            treasuryRepository.settleSaleOrderAddition(orgId, storeId, docId, plan, sms.receivedAt)
            markSmsApplied(sms, accountId, BankSmsAppliedTarget.SALE_ORDER, docId, note)
        } else {
            treasuryRepository.settlePurchaseAddition(orgId, storeId, docId, plan, sms.receivedAt)
            markSmsApplied(sms, accountId, BankSmsAppliedTarget.PURCHASE, docId, note)
        }
    }

    override suspend fun applyAsInternalTransfer(
        smsId: String,
        orgId: String,
        storeId: String,
        fromAccountId: String,
        toAccountId: String,
        amount: Long,
        note: String
    ) {
        val sms = bankSmsDao.getSmsByIdDirect(smsId)?.toDomain() ?: error("پیامک یافت نشد")
        treasuryRepository.transferBetweenAccounts(
            orgId = orgId,
            storeId = storeId,
            fromAccountId = fromAccountId,
            toAccountId = toAccountId,
            amount = amount,
            receiptRefNumber = sms.refNumber,
            occurredAt = sms.receivedAt,
            note = note.ifBlank { "انتقال از پیامک بانکی" }
        )
        markSmsApplied(sms, fromAccountId, BankSmsAppliedTarget.TRANSFER, toAccountId, note)
    }

    override suspend fun ignoreSms(smsId: String) {
        val entity = bankSmsDao.getSmsByIdDirect(smsId) ?: return
        bankSmsDao.insertSms(entity.copy(status = BankSmsStatus.IGNORED.code))
    }

    override suspend fun reopenSms(smsId: String) {
        val entity = bankSmsDao.getSmsByIdDirect(smsId) ?: return
        bankSmsDao.insertSms(
            entity.copy(
                status = BankSmsStatus.PENDING.code,
                appliedTargetType = null,
                appliedTargetId = null
            )
        )
    }

    private suspend fun markSmsApplied(
        sms: BankSmsRecord,
        accountId: String?,
        target: BankSmsAppliedTarget,
        targetId: String?,
        note: String
    ) {
        database.withTransaction {
            bankSmsDao.insertSms(
                sms.copy(
                    matchedAccountId = accountId ?: sms.matchedAccountId,
                    status = BankSmsStatus.APPLIED,
                    appliedTargetType = target,
                    appliedTargetId = targetId,
                    note = note.ifBlank { sms.note }
                ).toEntity()
            )
        }
    }
}
