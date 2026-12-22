package com.example

import android.app.Application
import com.example.data.db.AppDatabase
import com.example.data.repository.FinanceRepository
import com.example.data.repository.CloudRepository
import com.example.notification.NotificationHelper
import android.util.Log
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.notification.PaymentAlarmScheduler
import com.example.worker.AutoBackupWorker
import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.initialize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class FinancasApplication : Application() {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    val database by lazy { AppDatabase.getDatabase(this, applicationScope) }
    val repository by lazy {
        FinanceRepository(
            database.transactionDao(),
            database.paymentBillDao(),
            database.categoryBudgetDao(),
            database.creditCardDao(),
            database.financialGoalDao(),
            database.goalMovementDao(),
            database.capturedNotificationDao(),
            database.syncLogDao(),
            CloudRepository(),
            this
        )
    }
    val alarmScheduler by lazy { PaymentAlarmScheduler(this) }

    override fun onCreate() {
        super.onCreate()

        Firebase.initialize(context = this)
        val firebaseAppCheck = Firebase.appCheck
        firebaseAppCheck.installAppCheckProviderFactory(
            if (BuildConfig.DEBUG) {
                // Isso fará o token de depuração aparecer no Logcat
                DebugAppCheckProviderFactory.getInstance()
            } else {
                PlayIntegrityAppCheckProviderFactory.getInstance()
            }
        )
        
        if (BuildConfig.DEBUG) {
            Log.d("AppCheck", "Verifique o Logcat para o 'Debug Token' e registre no Console do Firebase")
        }

        NotificationHelper.createNotificationChannel(this)

        // Reschedule any active alarms on startup
        applicationScope.launch(Dispatchers.IO) {
            val activeBills = repository.getActiveNotificationBills()
            for (bill in activeBills) {
                alarmScheduler.scheduleBillReminder(bill)
            }
            // Ensure banking notification listener is bound if permission is granted
            com.example.service.BankingNotificationListenerService.ensureListenerConnected(this@FinancasApplication)
            
            scheduleAutoBackup()
        }
    }

    private fun scheduleAutoBackup() {
        val backupRequest = PeriodicWorkRequestBuilder<AutoBackupWorker>(
            24, java.util.concurrent.TimeUnit.HOURS
        ).build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "DailyAutoBackup",
            ExistingPeriodicWorkPolicy.KEEP,
            backupRequest
        )
    }
}
