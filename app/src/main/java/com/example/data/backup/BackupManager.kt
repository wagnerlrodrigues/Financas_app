package com.example.data.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.model.CategoryBudget
import com.example.data.model.CreditCard
import com.example.data.model.FinancialGoal
import com.example.data.model.PaymentBill
import com.example.data.model.Transaction
import com.example.data.repository.FinanceRepository
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@JsonClass(generateAdapter = true)
data class FullDatabaseBackup(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val appVersion: String = "1.0",
    val transactions: List<Transaction> = emptyList(),
    val bills: List<PaymentBill> = emptyList(),
    val budgets: List<CategoryBudget> = emptyList(),
    val cards: List<CreditCard> = emptyList(),
    val goals: List<FinancialGoal> = emptyList()
)

data class BackupStats(
    val totalTransactions: Int,
    val totalBills: Int,
    val totalBudgets: Int,
    val totalCards: Int,
    val totalGoals: Int,
    val fileSizeFormatted: String
)

class BackupManager(private val context: Context) {

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(FullDatabaseBackup::class.java).indent("  ")

    suspend fun createBackupJson(
        transactions: List<Transaction>,
        bills: List<PaymentBill>,
        budgets: List<CategoryBudget>,
        cards: List<CreditCard>,
        goals: List<FinancialGoal>
    ): String = withContext(Dispatchers.Default) {
        val backup = FullDatabaseBackup(
            transactions = transactions,
            bills = bills,
            budgets = budgets,
            cards = cards,
            goals = goals
        )
        adapter.toJson(backup)
    }

    suspend fun exportAndShareBackup(
        transactions: List<Transaction>,
        bills: List<PaymentBill>,
        budgets: List<CategoryBudget>,
        cards: List<CreditCard>,
        goals: List<FinancialGoal>
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val jsonString = createBackupJson(transactions, bills, budgets, cards, goals)
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val fileName = "financas_backup_$timeStamp.json"
            val file = File(context.cacheDir, fileName)
            file.writeText(jsonString)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Backup Finanças Pessoais - $timeStamp")
                putExtra(Intent.EXTRA_TEXT, "Arquivo de backup completo das suas finanças.")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(shareIntent, "Salvar / Compartilhar Backup JSON").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)

            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun parseAndRestoreBackup(
        jsonString: String,
        repository: FinanceRepository
    ): Result<BackupStats> = withContext(Dispatchers.IO) {
        try {
            val backup = adapter.fromJson(jsonString)
                ?: return@withContext Result.failure(IllegalArgumentException("Arquivo de backup inválido ou corrompido."))

            // Restore all items into the repository (preserving IDs to prevent duplication via OnConflictStrategy.REPLACE)
            for (card in backup.cards) {
                repository.insertCard(card)
            }
            for (budget in backup.budgets) {
                repository.setBudget(budget)
            }
            for (bill in backup.bills) {
                repository.insertBill(bill)
            }
            for (goal in backup.goals) {
                repository.insertGoal(goal)
            }
            for (tx in backup.transactions) {
                repository.insertTransaction(tx, syncToCloud = false)
            }

            val stats = BackupStats(
                totalTransactions = backup.transactions.size,
                totalBills = backup.bills.size,
                totalBudgets = backup.budgets.size,
                totalCards = backup.cards.size,
                totalGoals = backup.goals.size,
                fileSizeFormatted = "${jsonString.length / 1024} KB"
            )

            Result.success(stats)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun readBackupFromUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                val jsonString = inputStream.bufferedReader().readText()
                Result.success(jsonString)
            } ?: Result.failure(Exception("Não foi possível abrir o arquivo."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
