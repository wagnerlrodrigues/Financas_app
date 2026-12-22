package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.GoalMovement
import kotlinx.coroutines.flow.Flow

@Dao
interface GoalMovementDao {
    @Query("SELECT * FROM goal_movements WHERE goalId = :goalId ORDER BY timestamp DESC")
    fun getMovementsForGoal(goalId: Long): Flow<List<GoalMovement>>

    @Query("SELECT * FROM goal_movements ORDER BY timestamp DESC")
    fun getAllMovements(): Flow<List<GoalMovement>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMovement(movement: GoalMovement): Long

    @Query("DELETE FROM goal_movements WHERE goalId = :goalId")
    suspend fun deleteMovementsByGoalId(goalId: Long)
}
