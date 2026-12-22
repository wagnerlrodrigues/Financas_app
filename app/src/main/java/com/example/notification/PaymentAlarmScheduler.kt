package com.example.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.data.model.PaymentBill
import com.example.data.model.Transaction
import com.example.receiver.PaymentNotificationReceiver
import java.util.Calendar

class PaymentAlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun scheduleBillReminder(bill: PaymentBill) {
        if (!bill.notificationEnabled || bill.isPaid) {
            cancelBillReminder(bill.id)
            return
        }

        val intent = Intent(context, PaymentNotificationReceiver::class.java).apply {
            action = PaymentNotificationReceiver.ACTION_PAYMENT_REMINDER
            putExtra(PaymentNotificationReceiver.EXTRA_BILL_ID, bill.id)
            putExtra(PaymentNotificationReceiver.EXTRA_BILL_TITLE, bill.title)
            putExtra(PaymentNotificationReceiver.EXTRA_BILL_AMOUNT, bill.amount)
            putExtra(PaymentNotificationReceiver.EXTRA_BILL_DUE_DATE, bill.dueDate)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            bill.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Calculate trigger timestamp: Days before at 09:00 AM
        val reminderCalendar = Calendar.getInstance().apply {
            timeInMillis = bill.dueDate
            add(Calendar.DAY_OF_YEAR, -bill.reminderDaysBefore)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val triggerTime = reminderCalendar.timeInMillis
        val now = System.currentTimeMillis()

        val actualTriggerTime = if (triggerTime > now) {
            triggerTime
        } else if (bill.dueDate > now) {
            // If the 9 AM reminder passed but due date is still upcoming, trigger in 1 minute
            now + 60_000
        } else {
            // Already overdue
            return
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        actualTriggerTime,
                        pendingIntent
                    )
                } else {
                    alarmManager.set(
                        AlarmManager.RTC_WAKEUP,
                        actualTriggerTime,
                        pendingIntent
                    )
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    actualTriggerTime,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    actualTriggerTime,
                    pendingIntent
                )
            }
            Log.d("PaymentAlarmScheduler", "Alarm scheduled for bill ${bill.title} at $actualTriggerTime")
        } catch (e: SecurityException) {
            Log.e("PaymentAlarmScheduler", "SecurityException scheduling alarm: ${e.message}")
        }
    }

    fun cancelBillReminder(billId: Long) {
        val intent = Intent(context, PaymentNotificationReceiver::class.java).apply {
            action = PaymentNotificationReceiver.ACTION_PAYMENT_REMINDER
            fun scheduleTransactionReminder(transaction: Transaction) {
        if (transaction.isPaid || transaction.dueDate == null) {
            cancelTransactionReminder(transaction.id)
            return
        }

        val intent = Intent(context, PaymentNotificationReceiver::class.java).apply {
            action = PaymentNotificationReceiver.ACTION_PAYMENT_REMINDER
            // To avoid ID clash with bills, we offset transaction IDs by 1000000 for the PendingIntent requestCode
            putExtra(PaymentNotificationReceiver.EXTRA_BILL_ID, transaction.id + 1000000)
            putExtra(PaymentNotificationReceiver.EXTRA_BILL_TITLE, transaction.title)
            putExtra(PaymentNotificationReceiver.EXTRA_BILL_AMOUNT, transaction.amount)
            putExtra(PaymentNotificationReceiver.EXTRA_BILL_DUE_DATE, transaction.dueDate)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            (transaction.id + 1000000).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Calculate trigger timestamp: 1 Day before at 09:00 AM
        val reminderCalendar = Calendar.getInstance().apply {
            timeInMillis = transaction.dueDate
            add(Calendar.DAY_OF_YEAR, -1)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val triggerTime = reminderCalendar.timeInMillis
        val now = System.currentTimeMillis()

        val actualTriggerTime = if (triggerTime > now) {
            triggerTime
        } else if (transaction.dueDate > now) {
            now + 60_000
        } else {
            return
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        actualTriggerTime,
                        pendingIntent
                    )
                } else {
                    alarmManager.set(
                        AlarmManager.RTC_WAKEUP,
                        actualTriggerTime,
                        pendingIntent
                    )
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    actualTriggerTime,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    actualTriggerTime,
                    pendingIntent
                )
            }
        } catch (e: SecurityException) {
            Log.e("PaymentAlarmScheduler", "SecurityException scheduling alarm: ${e.message}")
        }
    }

    fun cancelTransactionReminder(transactionId: Long) {
        val intent = Intent(context, PaymentNotificationReceiver::class.java).apply {
            action = PaymentNotificationReceiver.ACTION_PAYMENT_REMINDER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            (transactionId + 1000000).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }
}
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            billId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
        fun scheduleTransactionReminder(transaction: Transaction) {
        if (transaction.isPaid || transaction.dueDate == null) {
            cancelTransactionReminder(transaction.id)
            return
        }

        val intent = Intent(context, PaymentNotificationReceiver::class.java).apply {
            action = PaymentNotificationReceiver.ACTION_PAYMENT_REMINDER
            // To avoid ID clash with bills, we offset transaction IDs by 1000000 for the PendingIntent requestCode
            putExtra(PaymentNotificationReceiver.EXTRA_BILL_ID, transaction.id + 1000000)
            putExtra(PaymentNotificationReceiver.EXTRA_BILL_TITLE, transaction.title)
            putExtra(PaymentNotificationReceiver.EXTRA_BILL_AMOUNT, transaction.amount)
            putExtra(PaymentNotificationReceiver.EXTRA_BILL_DUE_DATE, transaction.dueDate)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            (transaction.id + 1000000).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Calculate trigger timestamp: 1 Day before at 09:00 AM
        val reminderCalendar = Calendar.getInstance().apply {
            timeInMillis = transaction.dueDate
            add(Calendar.DAY_OF_YEAR, -1)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val triggerTime = reminderCalendar.timeInMillis
        val now = System.currentTimeMillis()

        val actualTriggerTime = if (triggerTime > now) {
            triggerTime
        } else if (transaction.dueDate > now) {
            now + 60_000
        } else {
            return
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        actualTriggerTime,
                        pendingIntent
                    )
                } else {
                    alarmManager.set(
                        AlarmManager.RTC_WAKEUP,
                        actualTriggerTime,
                        pendingIntent
                    )
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    actualTriggerTime,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    actualTriggerTime,
                    pendingIntent
                )
            }
        } catch (e: SecurityException) {
            Log.e("PaymentAlarmScheduler", "SecurityException scheduling alarm: ${e.message}")
        }
    }

    fun cancelTransactionReminder(transactionId: Long) {
        val intent = Intent(context, PaymentNotificationReceiver::class.java).apply {
            action = PaymentNotificationReceiver.ACTION_PAYMENT_REMINDER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            (transactionId + 1000000).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }
}
    fun scheduleTransactionReminder(transaction: Transaction) {
        if (transaction.isPaid || transaction.dueDate == null) {
            cancelTransactionReminder(transaction.id)
            return
        }

        val intent = Intent(context, PaymentNotificationReceiver::class.java).apply {
            action = PaymentNotificationReceiver.ACTION_PAYMENT_REMINDER
            // To avoid ID clash with bills, we offset transaction IDs by 1000000 for the PendingIntent requestCode
            putExtra(PaymentNotificationReceiver.EXTRA_BILL_ID, transaction.id + 1000000)
            putExtra(PaymentNotificationReceiver.EXTRA_BILL_TITLE, transaction.title)
            putExtra(PaymentNotificationReceiver.EXTRA_BILL_AMOUNT, transaction.amount)
            putExtra(PaymentNotificationReceiver.EXTRA_BILL_DUE_DATE, transaction.dueDate)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            (transaction.id + 1000000).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Calculate trigger timestamp: 1 Day before at 09:00 AM
        val reminderCalendar = Calendar.getInstance().apply {
            timeInMillis = transaction.dueDate
            add(Calendar.DAY_OF_YEAR, -1)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val triggerTime = reminderCalendar.timeInMillis
        val now = System.currentTimeMillis()

        val actualTriggerTime = if (triggerTime > now) {
            triggerTime
        } else if (transaction.dueDate > now) {
            now + 60_000
        } else {
            return
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        actualTriggerTime,
                        pendingIntent
                    )
                } else {
                    alarmManager.set(
                        AlarmManager.RTC_WAKEUP,
                        actualTriggerTime,
                        pendingIntent
                    )
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    actualTriggerTime,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    actualTriggerTime,
                    pendingIntent
                )
            }
        } catch (e: SecurityException) {
            Log.e("PaymentAlarmScheduler", "SecurityException scheduling alarm: ${e.message}")
        }
    }

    fun cancelTransactionReminder(transactionId: Long) {
        val intent = Intent(context, PaymentNotificationReceiver::class.java).apply {
            action = PaymentNotificationReceiver.ACTION_PAYMENT_REMINDER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            (transactionId + 1000000).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }
}
