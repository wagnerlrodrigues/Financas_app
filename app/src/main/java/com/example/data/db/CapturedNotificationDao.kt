package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.CapturedNotification
import kotlinx.coroutines.flow.Flow

@Dao
interface CapturedNotificationDao {
    @Query("SELECT * FROM captured_notifications ORDER BY timestamp DESC")
    fun getAllCapturedNotifications(): Flow<List<CapturedNotification>>

    @Query("SELECT * FROM captured_notifications WHERE isProcessed = 0 ORDER BY timestamp DESC")
    fun getPendingCapturedNotifications(): Flow<List<CapturedNotification>>

    @Query("SELECT * FROM captured_notifications WHERE isProcessed = 1 ORDER BY timestamp DESC")
    fun getProcessedCapturedNotifications(): Flow<List<CapturedNotification>>

    @Query("SELECT * FROM captured_notifications WHERE id = :id LIMIT 1")
    suspend fun getNotificationById(id: Long): CapturedNotification?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: CapturedNotification): Long

    @Update
    suspend fun updateNotification(notification: CapturedNotification)

    @Delete
    suspend fun deleteNotification(notification: CapturedNotification)

    @Query("DELETE FROM captured_notifications WHERE id = :id")
    suspend fun deleteNotificationById(id: Long)

    @Query("UPDATE captured_notifications SET isProcessed = 1 WHERE id = :id")
    suspend fun markAsProcessed(id: Long)

    @Query("DELETE FROM captured_notifications")
    suspend fun clearAll()
}
