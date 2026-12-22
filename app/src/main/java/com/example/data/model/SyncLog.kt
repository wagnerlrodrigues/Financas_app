package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class SyncType {
    UPLOAD,
    DOWNLOAD
}

enum class SyncStatus {
    SUCCESS,
    FAILURE
}

@Entity(tableName = "sync_logs")
data class SyncLog(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val syncType: SyncType,
    val itemCounts: String, // e.g., "10 txs, 2 cards"
    val status: SyncStatus,
    val message: String = ""
)
