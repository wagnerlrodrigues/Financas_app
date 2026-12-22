package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.data.model.SyncLog
import kotlinx.coroutines.flow.Flow

@Dao
interface SyncLogDao {
    @Query("SELECT * FROM sync_logs ORDER BY timestamp DESC LIMIT 10")
    fun getRecentSyncLogs(): Flow<List<SyncLog>>

    @Insert
    suspend fun insertSyncLog(syncLog: SyncLog): Long

    @Query("DELETE FROM sync_logs")
    suspend fun clearSyncLogs()
}
