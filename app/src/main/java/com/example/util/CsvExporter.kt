package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.model.Transaction
import com.example.data.model.TransactionType
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CsvExporter {

    private val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "BR"))
    private val fileDateFormat = SimpleDateFormat("yyyyMMdd_HHmmss", Locale("pt", "BR"))
    private val decimalFormat = DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale("pt", "BR")))

    fun generateCsvString(transactions: List<Transaction>, titleSuffix: String = ""): String {
        val sb = StringBuilder()
        // UTF-8 BOM for Excel to properly decode accented letters
        sb.append("\uFEFF")

        // Header
        sb.append("Data;Descrição;Tipo;Categoria;Valor (R$);Forma de Pagamento;Cartão;Parcela;Recorrente;Observações\n")

        val sorted = transactions.sortedByDescending { it.date }
        for (tx in sorted) {
            val dateStr = dateFormat.format(Date(tx.date))
            val titleEscaped = escapeCsv(tx.title)
            val typeStr = if (tx.type == TransactionType.INCOME) "Receita" else "Despesa"
            val categoryEscaped = escapeCsv(tx.category)
            val amountStr = decimalFormat.format(tx.amount)
            val paymentMethodEscaped = escapeCsv(tx.paymentMethod)
            val cardStr = escapeCsv(tx.cardName ?: "-")
            val installmentStr = if (tx.totalInstallments > 1) {
                "${tx.installmentNumber}/${tx.totalInstallments}"
            } else {
                "À vista (1x)"
            }
            val recurringStr = if (tx.isRecurring) "Sim" else "Não"
            val noteEscaped = escapeCsv(tx.note)

            sb.append("$dateStr;$titleEscaped;$typeStr;$categoryEscaped;$amountStr;$paymentMethodEscaped;$cardStr;$installmentStr;$recurringStr;$noteEscaped\n")
        }

        return sb.toString()
    }

    fun exportAndShareCsv(
        context: Context,
        transactions: List<Transaction>,
        periodName: String = "Extrato"
    ) {
        if (transactions.isEmpty()) {
            Toast.makeText(context, "Nenhuma transação para exportar.", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val csvContent = generateCsvString(transactions, periodName)
            val cleanPeriodName = periodName.replace(" ", "_").replace("/", "-")
            val fileName = "financas_${cleanPeriodName}_${fileDateFormat.format(Date())}.csv"

            val exportDir = File(context.cacheDir, "exports")
            if (!exportDir.exists()) {
                exportDir.mkdirs()
            }
            val csvFile = File(exportDir, fileName)

            FileOutputStream(csvFile).use { fos ->
                OutputStreamWriter(fos, StandardCharsets.UTF_8).use { writer ->
                    writer.write(csvContent)
                    writer.flush()
                }
            }

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                csvFile
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_SUBJECT, "Exportação Financeira - $periodName")
                putExtra(Intent.EXTRA_TEXT, "Segue anexo o arquivo CSV com o extrato de finanças ($periodName).")
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(shareIntent, "Exportar / Compartilhar Planilha (CSV)")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Erro ao exportar CSV: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    fun copyCsvToClipboard(
        context: Context,
        transactions: List<Transaction>,
        label: String = "Extrato CSV"
    ) {
        if (transactions.isEmpty()) {
            Toast.makeText(context, "Nenhuma transação para copiar.", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val csvContent = generateCsvString(transactions, label)
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("Extrato Finanças CSV", csvContent)
            clipboard.setPrimaryClip(clip)
            Toast.makeText(context, "Extrato CSV copiado para a área de transferência!", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(context, "Erro ao copiar: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun escapeCsv(value: String): String {
        var clean = value.replace("\n", " ").replace("\r", " ")
        if (clean.contains(";") || clean.contains("\"") || clean.contains(",")) {
            clean = clean.replace("\"", "\"\"")
            clean = "\"$clean\""
        }
        return clean
    }
}
