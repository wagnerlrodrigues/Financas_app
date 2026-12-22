package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "captured_notifications")
data class CapturedNotification(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val packageName: String,
    val bankName: String,
    val rawTitle: String,
    val rawText: String,
    val parsedAmount: Double,
    val parsedMerchant: String,
    val parsedCategory: String,
    val parsedPaymentMethod: String,
    val cardLastDigits: String? = null,
    val isExpense: Boolean = true,
    val aiParsed: Boolean = false,
    val aiSummary: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val isProcessed: Boolean = false
)
