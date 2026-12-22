package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "goal_movements")
data class GoalMovement(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val goalId: Long,
    val goalTitle: String,
    val amount: Double,
    val isDeposit: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
    val note: String = ""
)
