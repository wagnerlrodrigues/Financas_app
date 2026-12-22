package com.example.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.receiver.PaymentNotificationReceiver
import java.text.NumberFormat
import java.util.Locale

object NotificationHelper {
    const val CHANNEL_ID = "pagamentos_lembretes_channel"
    const val CHANNEL_NAME = "Lembretes de Pagamentos"
    const val CHANNEL_DESC = "Notificações para contas a pagar e vencimentos financeiros"

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = CHANNEL_DESC
                enableLights(true)
                lightColor = Color.parseColor("#10B981")
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 300, 200, 300)
                setShowBadge(true)
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun showPaymentNotification(
        context: Context,
        billId: Long,
        title: String,
        amount: Double,
        dueDescription: String
    ) {
        val currencyFormatter = NumberFormat.getCurrencyInstance(Locale("pt", "BR"))
        val formattedAmount = currencyFormatter.format(amount)

        // Main Tap Intent: Opens MainActivity
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("EXTRA_NAV_TAB", "BILLS")
            putExtra("EXTRA_BILL_ID", billId)
        }
        val pendingOpenIntent = PendingIntent.getActivity(
            context,
            billId.toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Action Intent: Mark as Paid
        val markPaidIntent = Intent(context, PaymentNotificationReceiver::class.java).apply {
            action = PaymentNotificationReceiver.ACTION_MARK_PAID
            putExtra(PaymentNotificationReceiver.EXTRA_BILL_ID, billId)
        }
        val pendingMarkPaidIntent = PendingIntent.getBroadcast(
            context,
            (billId + 10000).toInt(),
            markPaidIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("⏰ Lembrete de Pagamento: $title")
            .setContentText("Valor: $formattedAmount - $dueDescription")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Sua conta \"$title\" no valor de $formattedAmount $dueDescription. Não esqueça de efetuar o pagamento para evitar juros!")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setColor(Color.parseColor("#059669"))
            .setContentIntent(pendingOpenIntent)
            .addAction(
                android.R.drawable.checkbox_on_background,
                "Marcar como Pago",
                pendingMarkPaidIntent
            )
            .build()

        try {
            NotificationManagerCompat.from(context).notify(billId.toInt(), notification)
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
    }

    fun showTestNotification(context: Context) {
        createNotificationChannel(context)
        showPaymentNotification(
            context = context,
            billId = 99999,
            title = "Fatura Cartão de Crédito",
            amount = 1450.80,
            dueDescription = "Vence hoje!"
        )
    }
}
