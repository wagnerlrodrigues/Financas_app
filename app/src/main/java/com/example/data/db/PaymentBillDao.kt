package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.PaymentBill
import kotlinx.coroutines.flow.Flow

@Dao
interface PaymentBillDao {
    @Query("SELECT * FROM payment_bills ORDER BY isPaid ASC, dueDate ASC")
    fun getAllBills(): Flow<List<PaymentBill>>

    @Query("SELECT * FROM payment_bills WHERE isPaid = 0 ORDER BY dueDate ASC")
    fun getPendingBills(): Flow<List<PaymentBill>>

    @Query("SELECT * FROM payment_bills WHERE isPaid = 1 ORDER BY paidDate DESC")
    fun getPaidBills(): Flow<List<PaymentBill>>

    @Query("SELECT * FROM payment_bills WHERE isPaid = 0 AND dueDate <= :timestamp ORDER BY dueDate ASC")
    fun getOverdueOrDueBills(timestamp: Long): Flow<List<PaymentBill>>

    @Query("SELECT * FROM payment_bills WHERE id = :id LIMIT 1")
    suspend fun getBillById(id: Long): PaymentBill?

    @Query("SELECT * FROM payment_bills WHERE isPaid = 0 AND notificationEnabled = 1")
    suspend fun getActiveNotificationBills(): List<PaymentBill>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBill(bill: PaymentBill): Long

    @Update
    suspend fun updateBill(bill: PaymentBill)

    @Delete
    suspend fun deleteBill(bill: PaymentBill)

    @Query("DELETE FROM payment_bills WHERE id = :id")
    suspend fun deleteBillById(id: Long)

    @Query("SELECT COUNT(*) FROM payment_bills")
    suspend fun getBillCount(): Int
}
