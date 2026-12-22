package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class RecurrenceType(val displayName: String) {
    ONCE("Única"),
    MONTHLY("Mensal"),
    YEARLY("Anual")
}

@Entity(tableName = "payment_bills")
data class PaymentBill(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val amount: Double,
    val dueDate: Long, // timestamp in millis
    val category: String = "Contas e Serviços",
    val isPaid: Boolean = false,
    val paidDate: Long? = null,
    val notificationEnabled: Boolean = true,
    val reminderDaysBefore: Int = 1, // 0 = no dia, 1 = 1 dia antes, 3 = 3 dias antes
    val recurrence: RecurrenceType = RecurrenceType.MONTHLY,
    val barcodeOrPixKey: String = "",
    val notes: String = ""
)
