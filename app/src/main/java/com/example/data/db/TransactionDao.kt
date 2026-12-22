package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.Transaction
import com.example.data.model.TransactionType
import kotlinx.coroutines.flow.Flow

data class CategoryTotal(
    val category: String,
    val total: Double
)

data class MonthlyTotal(
    val yearMonth: String,
    val totalIncome: Double,
    val totalExpense: Double
)

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY date DESC")
    fun getAllTransactions(): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE date >= :startTime AND date <= :endTime ORDER BY date DESC")
    fun getTransactionsBetween(startTime: Long, endTime: Long): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE type = :type ORDER BY date DESC")
    fun getTransactionsByType(type: TransactionType): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getTransactionById(id: Long): Transaction?

    @Query("SELECT category, SUM(amount) as total FROM transactions WHERE type = 'EXPENSE' AND date >= :startTime AND date <= :endTime GROUP BY category ORDER BY total DESC")
    fun getExpenseCategoryTotalsBetween(startTime: Long, endTime: Long): Flow<List<CategoryTotal>>

    @Query("SELECT category, SUM(amount) as total FROM transactions WHERE type = 'EXPENSE' GROUP BY category ORDER BY total DESC")
    fun getAllExpenseCategoryTotals(): Flow<List<CategoryTotal>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: Transaction): Long

    @Update
    suspend fun updateTransaction(transaction: Transaction)

    @Delete
    suspend fun deleteTransaction(transaction: Transaction)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransactionById(id: Long)

    @Query("SELECT COUNT(*) FROM transactions")
    suspend fun getTransactionCount(): Int

    @Query("SELECT * FROM transactions WHERE recurringGroupId = :groupId AND date >= :startDate")
    suspend fun getFutureRecurringTransactions(groupId: String, startDate: Long): List<Transaction>

    @Query("SELECT * FROM transactions WHERE recurringGroupId = :groupId")
    suspend fun getAllRecurringTransactions(groupId: String): List<Transaction>

    @Query("SELECT * FROM transactions WHERE installmentGroupId = :groupId AND installmentNumber >= :startNumber")
    suspend fun getFutureInstallmentTransactions(groupId: String, startNumber: Int): List<Transaction>

    @Query("SELECT * FROM transactions WHERE installmentGroupId = :groupId")
    suspend fun getAllInstallmentTransactions(groupId: String): List<Transaction>

    @Query("DELETE FROM transactions WHERE recurringGroupId = :groupId AND date >= :startDate")
    suspend fun deleteFutureRecurringTransactions(groupId: String, startDate: Long)

    @Query("DELETE FROM transactions WHERE installmentGroupId = :groupId AND installmentNumber >= :startNumber")
    suspend fun deleteFutureInstallmentTransactions(groupId: String, startNumber: Int)
}
