package com.example.util

import com.example.data.model.CategoryInsight
import com.example.data.model.FinancialAnalysis
import com.example.data.model.TransactionType
import com.example.ui.viewmodel.FinanceUiState
import kotlin.math.abs

object FinancialAnalyzer {

    fun analyze(uiState: FinanceUiState): FinancialAnalysis {
        val totalIncome = uiState.totalIncome
        val totalExpense = uiState.totalExpense
        
        // Fixed Expenses (assuming recurring = fixed for this logic, 
        // or we could use specific categories if defined as fixed)
        val fixedExpensesTotal = uiState.currentMonthTransactions
            .filter { it.type == TransactionType.EXPENSE && (it.isRecurring || it.totalInstallments > 1) }
            .sumOf { it.amount }
            
        val variableExpensesTotal = totalExpense - fixedExpensesTotal
        
        val incomeCommitmentRate = if (totalIncome > 0) fixedExpensesTotal / totalIncome else 0.0
        
        // Real Available Balance = Realized Income - (Pending Bills + Unpaid Expenses for this month)
        // Note: Realized income is already in pocket. Pending bills are obligations.
        val realAvailableBalance = uiState.realizedIncome - uiState.totalPendingBillsAmount - uiState.totalUnpaidExpensesAmount

        // Trends
        val last6Months = uiState.monthlyHistory.takeLast(6)
        val avgMonthlyExpense = if (last6Months.isNotEmpty()) {
            last6Months.sumOf { it.totalExpense } / last6Months.size
        } else {
            totalExpense
        }
        
        val expenseTrendPercent = if (avgMonthlyExpense > 0) {
            (totalExpense - avgMonthlyExpense) / avgMonthlyExpense
        } else {
            0.0
        }

        // Category Insights
        val categoryInsights = uiState.categoryBreakdown.map { cb ->
            // Simple trend detection: compare with 3 month average for this category
            // (Mocking trend logic for now as UiState doesn't have historical category breakdown)
            CategoryInsight(
                category = cb.category,
                total = cb.total,
                percentage = cb.percentage.toDouble(),
                isOverBudget = (cb.budgetProgress ?: 0f) > 1f,
                budgetProgress = cb.budgetProgress?.toDouble() ?: 0.0,
                trend = "STABLE" 
            )
        }

        val budgetAlerts = uiState.categoryBreakdown
            .filter { (it.budgetProgress ?: 0f) > 0.8f }
            .map { 
                if ((it.budgetProgress ?: 0f) >= 1f) "Limite atingido em ${it.category}" 
                else "Próximo do limite em ${it.category} (${String.format("%.0f%%", (it.budgetProgress ?: 0f) * 100)})"
            }

        val upcomingInstallments = uiState.futureProjections.firstOrNull()?.installmentExpensesTotal ?: 0.0

        return FinancialAnalysis(
            monthName = uiState.formattedMonthYear,
            year = uiState.selectedYear,
            totalIncome = totalIncome,
            realizedIncome = uiState.realizedIncome,
            pendingIncome = uiState.pendingIncome,
            totalExpense = totalExpense,
            netBalance = uiState.netBalance,
            savingsRate = uiState.savingsRate,
            fixedExpensesTotal = fixedExpensesTotal,
            variableExpensesTotal = variableExpensesTotal,
            incomeCommitmentRate = incomeCommitmentRate,
            realAvailableBalance = realAvailableBalance,
            totalCreditCardSpending = uiState.totalCreditCardSpending,
            totalCreditCardLimit = uiState.totalCreditCardLimit,
            cardUsagePercentage = if (uiState.totalCreditCardLimit > 0) uiState.totalCreditCardSpending / uiState.totalCreditCardLimit else 0.0,
            activeInstallmentsCount = uiState.cardSummaries.sumOf { it.activeInstallmentsCount },
            upcomingInstallmentsTotal = upcomingInstallments,
            categorySummaries = categoryInsights,
            topSpendingCategories = categoryInsights.take(3).map { it.category },
            budgetAlerts = budgetAlerts,
            avgMonthlyExpenseLast6Months = avgMonthlyExpense,
            expenseTrendPercent = expenseTrendPercent,
            totalCommittedFuture6Months = uiState.futureProjections.sumOf { it.totalCommitted },
            nextMonthEstimatedExpense = uiState.futureProjections.firstOrNull()?.totalCommitted ?: 0.0
        )
    }
}
