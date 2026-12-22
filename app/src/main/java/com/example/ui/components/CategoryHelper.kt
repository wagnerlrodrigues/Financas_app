package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.Emerald600
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.OrangeAccent
import com.example.ui.theme.PinkAccent
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.Teal700
import com.example.ui.theme.WarningAmber

object CategoryHelper {

    val EXPENSE_CATEGORIES = listOf(
        "Alimentação",
        "Moradia",
        "Transporte",
        "Saúde",
        "Educação",
        "Lazer",
        "Compras",
        "Contas e Serviços",
        "Outros Gastos"
    )

    val INCOME_CATEGORIES = listOf(
        "Salário",
        "Investimentos",
        "Freelance/Extra",
        "Presente/Reembolso",
        "Outras Receitas"
    )

    fun getCategoryIcon(category: String): ImageVector {
        return when (category.lowercase()) {
            "alimentação", "alimentacao", "comida", "mercado" -> Icons.Default.Restaurant
            "moradia", "casa", "aluguel", "condomínio", "condominio" -> Icons.Default.Home
            "transporte", "combustível", "combustivel", "carro", "uber" -> Icons.Default.DirectionsCar
            "saúde", "saude", "farmácia", "farmacia", "médico" -> Icons.Default.LocalHospital
            "educação", "educacao", "cursos", "escola" -> Icons.Default.School
            "lazer", "jogos", "viagem", "cinema" -> Icons.Default.SportsEsports
            "compras", "shopping", "roupas" -> Icons.Default.ShoppingBag
            "contas e serviços", "contas", "serviços", "servicos", "boletos" -> Icons.Default.ReceiptLong
            "salário", "salario" -> Icons.Default.Payments
            "investimentos", "rendimentos" -> Icons.Default.TrendingUp
            "freelance/extra", "freelance", "extra" -> Icons.Default.Work
            "presente/reembolso", "presente", "reembolso" -> Icons.Default.Redeem
            "outras receitas" -> Icons.Default.AccountBalanceWallet
            else -> Icons.Default.MoreHoriz
        }
    }

    fun getCategoryColor(category: String, index: Int = 0): Color {
        return when (category.lowercase()) {
            "alimentação", "alimentacao" -> OrangeAccent
            "moradia" -> InfoBlue
            "transporte" -> CyanAccent
            "saúde", "saude" -> ExpenseRed
            "educação", "educacao" -> PurpleAccent
            "lazer" -> PinkAccent
            "compras" -> WarningAmber
            "contas e serviços", "contas" -> Teal700
            "salário", "salario" -> IncomeGreen
            "investimentos" -> Emerald600
            "freelance/extra", "freelance" -> Color(0xFF0D9488)
            "presente/reembolso" -> Color(0xFFE11D48)
            else -> {
                val fallbackColors = listOf(
                    OrangeAccent, InfoBlue, CyanAccent, ExpenseRed,
                    PurpleAccent, PinkAccent, WarningAmber, Teal700, Emerald600
                )
                fallbackColors[index % fallbackColors.size]
            }
        }
    }
}
