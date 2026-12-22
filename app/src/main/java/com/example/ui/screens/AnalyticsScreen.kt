package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Transaction
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.MonthlyCalendarCard
import com.example.ui.components.MonthlySpendingBarChart
import com.example.ui.components.TransactionItemCard
import com.example.ui.theme.Emerald600
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.FinanceUiState
import com.example.ui.viewmodel.MonthSpendingData
import java.text.NumberFormat
import java.util.Locale

@Composable
fun AnalyticsScreen(
    uiState: FinanceUiState,
    onPrevMonth: () -> Unit = {},
    onNextMonth: () -> Unit = {},
    onSelectMonth: (year: Int, monthIndex: Int) -> Unit = { _, _ -> },
    onEditTransaction: (Transaction) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val currencyFormatter = remember { NumberFormat.getCurrencyInstance(Locale("pt", "BR")) }
    var showAllMonthTransactions by remember { mutableStateOf(false) }

    val topExpenseCategory = uiState.categoryBreakdown.firstOrNull()
    val averageMonthlyExpense = remember(uiState.monthlyHistory) {
        val nonZeroMonths = uiState.monthlyHistory.filter { it.totalExpense > 0 }
        if (nonZeroMonths.isNotEmpty()) nonZeroMonths.sumOf { it.totalExpense } / nonZeroMonths.size else 0.0
    }

    // Comparison with previous month from monthlyHistory
    val currentMonthHistoryIndex = uiState.monthlyHistory.indexOfFirst {
        it.monthIndex == uiState.selectedMonth && it.year == uiState.selectedYear
    }
    val prevMonthData = if (currentMonthHistoryIndex > 0) {
        uiState.monthlyHistory.getOrNull(currentMonthHistoryIndex - 1)
    } else null

    val expenseDiff = if (prevMonthData != null && prevMonthData.totalExpense > 0) {
        ((uiState.totalExpense - prevMonthData.totalExpense) / prevMonthData.totalExpense) * 100.0
    } else null

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("analytics_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Screen Header with Month Selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Relatórios & Análises",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Acesse dados completos de meses anteriores",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Month Navigation Controls
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onPrevMonth) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Mês anterior",
                                tint = Emerald600
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = Emerald600,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = uiState.formattedMonthYear,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        IconButton(onClick = onNextMonth) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Próximo mês",
                                tint = Emerald600
                            )
                        }
                    }
                }

                // Quick Month History Pills (Horizontal scroll of past months)
                if (uiState.monthlyHistory.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.monthlyHistory.forEach { mData ->
                            val isSelected = mData.monthIndex == uiState.selectedMonth && mData.year == uiState.selectedYear
                            FilterChip(
                                selected = isSelected,
                                onClick = { onSelectMonth(mData.year, mData.monthIndex) },
                                label = {
                                    Text(
                                        text = "${mData.monthName}/${mData.year.toString().takeLast(2)}",
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Emerald600,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }
        }

        // 1. Financial Health Scorecard for Selected Month
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Emerald600.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.TrendingUp,
                                    contentDescription = null,
                                    tint = Emerald600,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Column {
                                Text(
                                    text = "Resumo Financeiro",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = uiState.formattedMonthYear,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (uiState.savingsRate >= 15) IncomeGreen.copy(alpha = 0.15f) else WarningAmber.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = "${uiState.savingsRate.toInt()}% poupado",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (uiState.savingsRate >= 15) IncomeGreen else WarningAmber
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Key Balance Numbers
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Receitas (Realizadas e Totais)
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            color = IncomeGreen.copy(alpha = 0.08f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "Receitas",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = IncomeGreen
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = currencyFormatter.format(uiState.totalIncome),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (uiState.pendingIncome > 0) {
                                    Text(
                                        text = "A receber: ${currencyFormatter.format(uiState.pendingIncome)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = WarningAmber
                                    )
                                }
                            }
                        }

                        // Despesas
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            color = ExpenseRed.copy(alpha = 0.08f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "Despesas",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ExpenseRed
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = currencyFormatter.format(uiState.totalExpense),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (expenseDiff != null) {
                                    val isGood = expenseDiff <= 0
                                    Text(
                                        text = "${if (expenseDiff > 0) "+" else ""}${expenseDiff.toInt()}% vs mês ant.",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = if (isGood) IncomeGreen else ExpenseRed
                                    )
                                }
                            }
                        }

                        // Saldo
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            color = Emerald600.copy(alpha = 0.08f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "Saldo Líquido",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Emerald600
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = currencyFormatter.format(uiState.netBalance),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (uiState.netBalance >= 0) IncomeGreen else ExpenseRed
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Spending History Chart (Interactive - taps switch month!)
        item {
            MonthlySpendingBarChart(
                data = uiState.monthlyHistory,
                selectedMonthIndex = uiState.selectedMonth,
                onMonthSelected = { selected ->
                    onSelectMonth(selected.year, selected.monthIndex)
                }
            )
        }

        // 3. Category Breakdown Chart for Selected Month
        item {
            CategoryDonutChart(
                categories = uiState.categoryBreakdown,
                totalExpense = uiState.totalExpense
            )
        }

        // 3.5. Monthly Calendar Card showing purchase dates & types
        item {
            MonthlyCalendarCard(
                year = uiState.selectedYear,
                monthIndex = uiState.selectedMonth,
                transactions = uiState.currentMonthTransactions
            )
        }

        // 4. Detailed Transactions List for the Selected Month (Full Information Access)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAllMonthTransactions = !showAllMonthTransactions },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ReceiptLong,
                                contentDescription = null,
                                tint = Emerald600,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "Transações de ${uiState.formattedMonthYear}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${uiState.currentMonthTransactions.size} lançamentos registrados",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Icon(
                            imageVector = if (showAllMonthTransactions) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (showAllMonthTransactions) "Ocultar" else "Ver todas",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    AnimatedVisibility(visible = showAllMonthTransactions) {
                        Column(
                            modifier = Modifier.padding(top = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (uiState.currentMonthTransactions.isEmpty()) {
                                Text(
                                    text = "Nenhuma transação encontrada para este mês.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 12.dp)
                                )
                            } else {
                                uiState.currentMonthTransactions.forEach { tx ->
                                    TransactionItemCard(
                                        transaction = tx,
                                        onDelete = {},
                                        onClick = { onEditTransaction(tx) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Financial Insights & Tips Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = null,
                            tint = WarningAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Dicas & Insights do Mês",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (topExpenseCategory != null) {
                        Text(
                            text = "• Maior categoria de gasto em ${uiState.formattedMonthYear}: ${topExpenseCategory.category}, totalizando ${currencyFormatter.format(topExpenseCategory.total)} (${(topExpenseCategory.percentage * 100).toInt()}% dos gastos).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    if (uiState.totalUnpaidExpensesAmount > 0) {
                        Text(
                            text = "• Despesas pendentes a pagar neste mês: ${currencyFormatter.format(uiState.totalUnpaidExpensesAmount)}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ExpenseRed
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    if (uiState.totalCreditCardSpending > 0) {
                        Text(
                            text = "• Total comprometido em cartões de crédito: ${currencyFormatter.format(uiState.totalCreditCardSpending)}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    Text(
                        text = "• Média de gastos históricos: ${currencyFormatter.format(averageMonthlyExpense)}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "• Taxa de poupança atual: ${uiState.savingsRate.toInt()}% ${if (uiState.savingsRate >= 15) "(Excelente acumulado)" else "(Recomendado buscar pelo menos 15-20%)"}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (uiState.savingsRate >= 15) IncomeGreen else WarningAmber
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}
