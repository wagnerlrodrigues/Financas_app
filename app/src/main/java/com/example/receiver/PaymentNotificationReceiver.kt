package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.db.AppDatabase
import com.example.data.repository.CloudRepository
import com.example.data.repository.FinanceRepository
import com.example.notification.NotificationHelper
import com.example.notification.PaymentAlarmScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PaymentNotificationReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_PAYMENT_REMINDER = "com.example.ACTION_PAYMENT_REMINDER"
        const val ACTION_MARK_PAID = "com.example.ACTION_MARK_PAID"

        const val EXTRA_BILL_ID = "EXTRA_BILL_ID"
        const val EXTRA_BILL_TITLE = "EXTRA_BILL_TITLE"
        const val EXTRA_BILL_AMOUNT = "EXTRA_BILL_AMOUNT"
        const val EXTRA_BILL_DUE_DATE = "EXTRA_BILL_DUE_DATE"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val scope = CoroutineScope(Dispatchers.IO)
        val database = AppDatabase.getDatabase(context, scope)
        val repository = FinanceRepository(
            database.transactionDao(),
            database.paymentBillDao(),
            database.categoryBudgetDao(),
            database.creditCardDao(),
            database.financialGoalDao(),
            database.goalMovementDao(),
            database.capturedNotificationDao(),
            database.syncLogDao(),
            CloudRepository(),
            context
        )

        when (action) {
            ACTION_PAYMENT_REMINDER -> {
                val billId = intent.getLongExtra(EXTRA_BILL_ID, -1L)
                val billTitle = intent.getStringExtra(EXTRA_BILL_TITLE) ?: "Conta a pagar"
                val amount = intent.getDoubleExtra(EXTRA_BILL_AMOUNT, 0.0)
                val dueDate = intent.getLongExtra(EXTRA_BILL_DUE_DATE, System.currentTimeMillis())

                scope.launch {
                    val bill = repository.getBillById(billId)
                    // Check if bill is still unpaid and notification is active
                    if (bill != null && !bill.isPaid && bill.notificationEnabled) {
                        val sdf = SimpleDateFormat("dd/MM", Locale("pt", "BR"))
                        val dueText = "Vencimento em ${sdf.format(Date(dueDate))}"
                        NotificationHelper.createNotificationChannel(context)
                        NotificationHelper.showPaymentNotification(
                            context = context,
                            billId = billId,
                            title = billTitle,
                            amount = amount,
                            dueDescription = dueText
                        )
                    }
                }
            }

            ACTION_MARK_PAID -> {
                val billId = intent.getLongExtra(EXTRA_BILL_ID, -1L)
                if (billId != -1L) {
                    scope.launch {
                        repository.markBillAsPaid(billId, true)
                        val scheduler = PaymentAlarmScheduler(context)
                        scheduler.cancelBillReminder(billId)
                    }
                }
            }

            Intent.ACTION_BOOT_COMPLETED -> {
                scope.launch {
                    val activeBills = repository.getActiveNotificationBills()
                    val scheduler = PaymentAlarmScheduler(context)
                    for (bill in activeBills) {
                        scheduler.scheduleBillReminder(bill)
                    }
                }
            }
        }
    }
}
