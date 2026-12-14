package com.braveboy.resto.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.braveboy.resto.data.local.db.entity.AccountTransactionEntity
import com.braveboy.resto.data.local.db.entity.BankSmsRecordEntity
import com.braveboy.resto.data.local.db.entity.ChequeEntity
import com.braveboy.resto.data.local.db.entity.CreditDebtEntity
import com.braveboy.resto.data.local.db.entity.FinancialAccountEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FinancialAccountDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: FinancialAccountEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccounts(accounts: List<FinancialAccountEntity>)

    @Query("SELECT * FROM financial_accounts WHERE orgId = :orgId AND isActive = 1 ORDER BY isDefault DESC, type ASC, createdAt ASC")
    fun getActiveAccountsByOrg(orgId: String): Flow<List<FinancialAccountEntity>>

    @Query("SELECT * FROM financial_accounts WHERE orgId = :orgId ORDER BY isActive DESC, isDefault DESC, createdAt ASC")
    fun getAllAccountsByOrg(orgId: String): Flow<List<FinancialAccountEntity>>

    @Query("SELECT * FROM financial_accounts WHERE orgId = :orgId AND isActive = 1")
    suspend fun getActiveAccountsByOrgDirect(orgId: String): List<FinancialAccountEntity>

    @Query("SELECT * FROM financial_accounts")
    suspend fun getAllAccountsDirect(): List<FinancialAccountEntity>

    @Query("SELECT * FROM financial_accounts WHERE id = :id")
    suspend fun getAccountByIdDirect(id: String): FinancialAccountEntity?

    @Query("SELECT COUNT(*) FROM financial_accounts WHERE orgId = :orgId")
    suspend fun getTotalAccountCountForOrg(orgId: String): Int

    @Query("UPDATE financial_accounts SET isDefault = 0 WHERE orgId = :orgId AND id != :keepId")
    suspend fun clearDefaultExcept(orgId: String, keepId: String)

    @Query("UPDATE financial_accounts SET isActive = 0, isDefault = 0 WHERE id = :id")
    suspend fun archiveAccount(id: String)

    @Query("DELETE FROM financial_accounts WHERE id = :id")
    suspend fun deleteAccountById(id: String)
}

@Dao
interface AccountTransactionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(tx: AccountTransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(txs: List<AccountTransactionEntity>)

    @Query("SELECT * FROM account_transactions WHERE orgId = :orgId ORDER BY occurredAt DESC, createdAt DESC")
    fun getTransactionsByOrg(orgId: String): Flow<List<AccountTransactionEntity>>

    @Query("SELECT * FROM account_transactions WHERE accountId = :accountId ORDER BY occurredAt DESC, createdAt DESC")
    fun getTransactionsByAccount(accountId: String): Flow<List<AccountTransactionEntity>>

    @Query("SELECT * FROM account_transactions WHERE sourceType = :sourceType AND sourceId = :sourceId ORDER BY occurredAt DESC")
    fun getTransactionsBySource(sourceType: String, sourceId: String): Flow<List<AccountTransactionEntity>>

    @Query("SELECT * FROM account_transactions WHERE sourceType = :sourceType AND sourceId = :sourceId")
    suspend fun getTransactionsBySourceDirect(sourceType: String, sourceId: String): List<AccountTransactionEntity>

    @Query("SELECT * FROM account_transactions")
    suspend fun getAllTransactionsDirect(): List<AccountTransactionEntity>

    @Query("SELECT COUNT(*) FROM account_transactions WHERE accountId = :accountId OR relatedAccountId = :accountId")
    suspend fun countTransactionsForAccount(accountId: String): Int

    @Query("DELETE FROM account_transactions WHERE id = :id")
    suspend fun deleteTransactionById(id: String)
}

@Dao
interface ChequeDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCheque(cheque: ChequeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCheques(cheques: List<ChequeEntity>)

    @Query("SELECT * FROM cheques WHERE orgId = :orgId ORDER BY dueDate ASC, createdAt DESC")
    fun getChequesByOrg(orgId: String): Flow<List<ChequeEntity>>

    @Query("SELECT * FROM cheques WHERE bankAccountId = :accountId ORDER BY dueDate ASC")
    fun getChequesByAccount(accountId: String): Flow<List<ChequeEntity>>

    @Query("SELECT * FROM cheques WHERE partyType = :partyType AND partyId = :partyId ORDER BY dueDate ASC")
    fun getChequesByParty(partyType: String, partyId: String): Flow<List<ChequeEntity>>

    @Query("SELECT * FROM cheques WHERE refType = :refType AND refId = :refId ORDER BY dueDate ASC")
    fun getChequesByRef(refType: String, refId: String): Flow<List<ChequeEntity>>

    @Query("SELECT * FROM cheques WHERE id = :id")
    suspend fun getChequeByIdDirect(id: String): ChequeEntity?

    @Query("SELECT * FROM cheques WHERE status IN ('PENDING', 'DEPOSITED') AND dueDate <= :untilMillis ORDER BY dueDate ASC")
    suspend fun getActiveDueChequesUntil(untilMillis: Long): List<ChequeEntity>

    @Query("SELECT * FROM cheques WHERE refType = :refType AND refId = :refId")
    suspend fun getChequesByRefDirect(refType: String, refId: String): List<ChequeEntity>

    @Query("SELECT COUNT(*) FROM cheques WHERE bankAccountId = :accountId")
    suspend fun countChequesForAccount(accountId: String): Int

    @Query("SELECT * FROM cheques")
    suspend fun getAllChequesDirect(): List<ChequeEntity>
}

@Dao
interface CreditDebtDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDebt(debt: CreditDebtEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDebts(debts: List<CreditDebtEntity>)

    @Query("SELECT * FROM credit_debts WHERE orgId = :orgId ORDER BY dueDate ASC, createdAt DESC")
    fun getDebtsByOrg(orgId: String): Flow<List<CreditDebtEntity>>

    @Query("SELECT * FROM credit_debts WHERE partyType = :partyType AND partyId = :partyId ORDER BY dueDate ASC")
    fun getDebtsByParty(partyType: String, partyId: String): Flow<List<CreditDebtEntity>>

    @Query("SELECT * FROM credit_debts WHERE refType = :refType AND refId = :refId ORDER BY dueDate ASC")
    fun getDebtsByRef(refType: String, refId: String): Flow<List<CreditDebtEntity>>

    @Query("SELECT * FROM credit_debts WHERE refType = :refType AND refId = :refId")
    suspend fun getDebtsByRefDirect(refType: String, refId: String): List<CreditDebtEntity>

    @Query("SELECT * FROM credit_debts WHERE id = :id")
    suspend fun getDebtByIdDirect(id: String): CreditDebtEntity?

    @Query("SELECT * FROM credit_debts WHERE status IN ('OPEN', 'PARTIAL') AND dueDate <= :untilMillis ORDER BY dueDate ASC")
    suspend fun getOpenDueDebtsUntil(untilMillis: Long): List<CreditDebtEntity>

    @Query("SELECT * FROM credit_debts")
    suspend fun getAllDebtsDirect(): List<CreditDebtEntity>
}

@Dao
interface BankSmsDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSms(record: BankSmsRecordEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSmsListIgnoreConflicts(records: List<BankSmsRecordEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSmsListReplace(records: List<BankSmsRecordEntity>)

    @Query("SELECT * FROM bank_sms_records WHERE orgId = :orgId ORDER BY receivedAt DESC, createdAt DESC")
    fun getSmsByOrg(orgId: String): Flow<List<BankSmsRecordEntity>>

    @Query("SELECT COUNT(*) FROM bank_sms_records WHERE orgId = :orgId AND status = 'PENDING'")
    fun getPendingCountByOrg(orgId: String): Flow<Int>

    @Query("SELECT * FROM bank_sms_records WHERE orgId = :orgId AND messageHash = :hash LIMIT 1")
    suspend fun getSmsByHashDirect(orgId: String, hash: String): BankSmsRecordEntity?

    @Query("SELECT * FROM bank_sms_records WHERE id = :id LIMIT 1")
    suspend fun getSmsByIdDirect(id: String): BankSmsRecordEntity?

    @Query("SELECT * FROM bank_sms_records")
    suspend fun getAllSmsDirect(): List<BankSmsRecordEntity>
}
