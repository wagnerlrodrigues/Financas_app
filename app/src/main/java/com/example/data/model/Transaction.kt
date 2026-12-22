package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class TransactionType {
    EXPENSE, // Despesa
    INCOME   // Receita
}

enum class TransactionCategory(
    val displayName: String,
    val isExpense: Boolean,
    val iconName: String
) {
    // Despesas
    ALIMENTACAO("Alimentação", true, "restaurant"),
    MORADIA("Moradia", true, "home"),
    TRANSPORTE("Transporte", true, "directions_car"),
    SAUDE("Saúde", true, "medical_services"),
    EDUCACAO("Educação", true, "school"),
    LAZER("Lazer", true, "sports_esports"),
    COMPRAS("Compras", true, "shopping_bag"),
    SERVICOS("Contas e Serviços", true, "receipt_long"),
    OUTROS_DESPESA("Outros Gastos", true, "more_horiz"),

    // Receitas
    SALARIO("Salário", false, "payments"),
    INVESTIMENTOS("Investimentos", false, "trending_up"),
    FREELANCE("Freelance/Extra", false, "work"),
    PRESENTE("Presente/Reembolso", false, "redeem"),
    OUTROS_RECEITA("Outras Receitas", false, "account_balance_wallet");

    companion object {
        fun fromString(name: String): TransactionCategory {
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) || it.displayName.equals(name, ignoreCase = true) }
                ?: OUTROS_DESPESA
        }
    }
}

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val amount: Double,
    val type: TransactionType,
    val category: String,
    val date: Long = System.currentTimeMillis(),
    val note: String = "",
    val paymentMethod: String = "PIX", // PIX, Cartão de Crédito, Débito, Boleto, Dinheiro, Outro
    val cardId: Long? = null,
    val cardName: String? = null,
    val installmentNumber: Int = 1,
    val totalInstallments: Int = 1,
    val installmentGroupId: String? = null,
    val isRecurring: Boolean = false,
    val recurrenceFrequency: String = "MONTHLY", // MONTHLY, YEARLY
    val isInfiniteRecurring: Boolean = false,
    val recurrenceCount: Int = 12,
    val recurringGroupId: String? = null,
    val dueDate: Long? = null, // Data de vencimento para despesas e dívidas pendentes
    val isPaid: Boolean = true, // false para despesas/dívidas pendentes a pagar
    val paidAt: Long? = null, // timestamp de quando foi paga
    val importedFromNotification: Boolean = false, // true se veio de captura de notificação bancária
    val billId: Long? = null, // ID da conta vinculada se veio de um lembrete
    val originalDate: Long? = null // Data original para manter consistência em recorrências
)
