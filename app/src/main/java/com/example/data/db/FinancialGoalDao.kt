package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.FinancialGoal
import kotlinx.coroutines.flow.Flow

@Dao
interface FinancialGoalDao {
    @Query("SELECT * FROM financial_goals ORDER BY isCompleted ASC, createdAt DESC")
    fun getAllGoals(): Flow<List<FinancialGoal>>

    @Query("SELECT * FROM financial_goals WHERE isCompleted = 0 ORDER BY createdAt DESC")
    fun getActiveGoals(): Flow<List<FinancialGoal>>

    @Query("SELECT * FROM financial_goals WHERE isCompleted = 1 ORDER BY completedAt DESC, createdAt DESC")
    fun getCompletedGoals(): Flow<List<FinancialGoal>>

    @Query("SELECT * FROM financial_goals WHERE id = :id LIMIT 1")
    suspend fun getGoalById(id: Long): FinancialGoal?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: FinancialGoal): Long

    @Update
    suspend fun updateGoal(goal: FinancialGoal)

    @Delete
    suspend fun deleteGoal(goal: FinancialGoal)

    @Query("DELETE FROM financial_goals WHERE id = :id")
    suspend fun deleteGoalById(id: Long)

    @Query("UPDATE financial_goals SET isCompleted = 1, completedAt = :completedAt WHERE id = :id")
    suspend fun completeGoal(id: Long, completedAt: Long = System.currentTimeMillis())

    @Query("UPDATE financial_goals SET isCompleted = 0, completedAt = NULL WHERE id = :id")
    suspend fun reopenGoal(id: Long)

    @Query("SELECT COUNT(*) FROM financial_goals")
    suspend fun getGoalsCount(): Int
}
