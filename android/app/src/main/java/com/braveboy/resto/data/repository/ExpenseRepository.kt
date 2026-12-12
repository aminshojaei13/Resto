package com.braveboy.resto.data.repository

import com.braveboy.resto.data.local.db.dao.AccountTransactionDao
import com.braveboy.resto.data.local.db.dao.ExpenseDao
import com.braveboy.resto.data.local.db.entity.AccountTransactionEntity
import com.braveboy.resto.data.local.db.entity.toEntity
import com.braveboy.resto.data.model.Expense
import com.braveboy.resto.data.remote.RestoApiService
import com.braveboy.resto.data.remote.NetworkModule
import com.braveboy.resto.data.remote.dto.ExpenseDto
import com.braveboy.resto.domain.money.MoneyAdapter
import com.braveboy.resto.domain.treasury.TransactionDirection
import com.braveboy.resto.domain.treasury.TransactionMethod
import com.braveboy.resto.domain.treasury.TransactionSourceType
import com.braveboy.resto.util.PersianFormatter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeoutOrNull

interface ExpenseRepository {
    fun getExpenses(orgId: String): Flow<List<Expense>>
    fun getExpenseById(id: String): Flow<Expense?>
    suspend fun addExpense(expense: Expense)
    suspend fun updateExpense(expense: Expense)
    suspend fun deleteExpense(id: String)
    suspend fun refreshExpenses(orgId: String)
}

class ExpenseRepositoryImpl(
    private val expenseDao: ExpenseDao,
    private val apiService: RestoApiService = NetworkModule.apiService,
    private val txDao: AccountTransactionDao? = null
) : ExpenseRepository {

    override suspend fun refreshExpenses(orgId: String) {
        if (orgId.isBlank()) return
        try {
            val response = withTimeoutOrNull(2500L) { apiService.getExpenses(orgId = orgId) }
            if (response != null && response.isSuccessful && response.body() != null) {
                val dtos = response.body()!!
                // Local data is the source of truth: keep the local date fields for known expenses.
                val localById = expenseDao.getExpensesByOrg(orgId).first().associateBy { it.id }
                val expenses = dtos.map { dto ->
                    val local = localById[dto.id]
                    Expense(
                        id = dto.id,
                        orgId = dto.organizationId,
                        storeId = dto.storeId,
                        category = dto.category,
                        amount = dto.amount,
                        paymentMethod = dto.paymentMethod,
                        date = local?.date ?: dto.date,
                        occurredOn = local?.occurredOn?.takeIf { it > 0L }
                            ?: PersianFormatter.parseShamsiDate(dto.date)
                            ?: System.currentTimeMillis(),
                        notes = dto.notes ?: ""
                    )
                }
                expenseDao.insertExpenses(expenses.map { it.toEntity() })
            }
        } catch (_: Exception) {
            // Keep local cache if offline
        }
    }

    override fun getExpenses(orgId: String): Flow<List<Expense>> {
        return expenseDao.getExpensesByOrg(orgId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getExpenseById(id: String): Flow<Expense?> {
        return expenseDao.getExpenseById(id).map { it?.toDomain() }
    }

    override suspend fun addExpense(expense: Expense) {
        // Save locally first for instant response
        expenseDao.insertExpense(expense.toEntity(isSynced = false))
        syncAccountTransactionForExpense(expense)

        try {
            val response = withTimeoutOrNull(2000L) {
                apiService.addExpense(
                    ExpenseDto(
                        id = expense.id,
                        organizationId = expense.orgId,
                        storeId = expense.storeId,
                        category = expense.category,
                        amount = expense.amount,
                        paymentMethod = expense.paymentMethod,
                        date = expense.date,
                        notes = expense.notes
                    )
                )
            }
            if (response != null && response.isSuccessful) {
                expenseDao.markExpenseSynced(expense.id)
            }
        } catch (_: Exception) {
            // SyncManager handles background sync
        }
    }

    override suspend fun updateExpense(expense: Expense) {
        expenseDao.insertExpense(expense.toEntity())
        syncAccountTransactionForExpense(expense)
    }

    override suspend fun deleteExpense(id: String) {
        expenseDao.deleteExpense(id)
        txDao?.getTransactionsBySourceDirect(TransactionSourceType.EXPENSE.code, id)?.forEach {
            txDao.deleteTransactionById(it.id)
        }
    }

    private suspend fun syncAccountTransactionForExpense(expense: Expense) {
        val dao = txDao ?: return
        val existing = dao.getTransactionsBySourceDirect(TransactionSourceType.EXPENSE.code, expense.id)
        existing.forEach { dao.deleteTransactionById(it.id) }
        val accountId = expense.accountId?.takeIf { it.isNotBlank() } ?: return
        val amountLong = MoneyAdapter.toLong(expense.amount)
        if (amountLong <= 0L) return
        val method = when {
            expense.paymentMethod.contains("نقد", ignoreCase = true) -> TransactionMethod.CASH
            expense.paymentMethod.contains("شبا", ignoreCase = true) || expense.paymentMethod.contains("حواله", ignoreCase = true) -> TransactionMethod.TRANSFER_SHABA
            expense.paymentMethod.contains("پوز", ignoreCase = true) || expense.paymentMethod.contains("کارتخوان", ignoreCase = true) -> TransactionMethod.POS
            else -> TransactionMethod.CARD_TO_CARD
        }
        dao.insertTransaction(
            AccountTransactionEntity(
                id = "exp_tx_${expense.id}",
                orgId = expense.orgId,
                storeId = expense.storeId,
                accountId = accountId,
                direction = TransactionDirection.OUT.code,
                amount = amountLong,
                method = method.code,
                sourceType = TransactionSourceType.EXPENSE.code,
                sourceId = expense.id,
                partyName = expense.category,
                receiptRefNumber = expense.receiptRefNumber,
                receiptImagePath = expense.receiptImagePath,
                occurredAt = if (expense.occurredOn > 0L) expense.occurredOn else expense.createdAt,
                note = expense.notes.ifBlank { "هزینه: ${expense.category}" },
                createdAt = expense.createdAt
            )
        )
    }
}

