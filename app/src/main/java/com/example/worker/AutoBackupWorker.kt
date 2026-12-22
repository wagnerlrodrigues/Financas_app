package com.example.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.FinancasApplication
import com.example.data.backup.BackupManager
import kotlinx.coroutines.flow.first
import java.io.File

class AutoBackupWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as FinancasApplication
        val repository = app.repository
        val backupManager = BackupManager(applicationContext)

        return try {
            val transactions = repository.allTransactions.first()
            val bills = repository.allBills.first()
            val budgets = repository.allBudgets.first()
            val cards = repository.allCards.first()
            val goals = repository.allGoals.first()

            val json = backupManager.createBackupJson(
                transactions = transactions,
                bills = bills,
                budgets = budgets,
                cards = cards,
                goals = goals
            )

            val backupDir = File(applicationContext.filesDir, "backups")
            if (!backupDir.exists()) {
                backupDir.mkdirs()
            }

            val timestamp = System.currentTimeMillis()
            val backupFile = File(backupDir, "auto_backup_$timestamp.json")
            backupFile.writeText(json)

            // Keep only last 7 backups
            val files = backupDir.listFiles()?.sortedByDescending { it.lastModified() }
            if (files != null && files.size > 7) {
                files.drop(7).forEach { it.delete() }
            }

            Log.d("AutoBackupWorker", "Backup automático realizado com sucesso: ${backupFile.name}")
            Result.success()
        } catch (e: Exception) {
            Log.e("AutoBackupWorker", "Erro no backup automático", e)
            Result.retry()
        }
    }
}
