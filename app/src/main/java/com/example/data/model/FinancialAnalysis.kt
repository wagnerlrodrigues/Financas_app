package com.example.data.model

data class FinancialAnalysis(
    val monthName: String,
    val year: Int,
    
    // Core Metrics
    val totalIncome: Double,
    val realizedIncome: Double,
    val pendingIncome: Double,
    val totalExpense: Double,
    val netBalance: Double,
    val savingsRate: Double,
    
    // Derived Features
    val fixedExpensesTotal: Double,
    val variableExpensesTotal: Double,
    val incomeCommitmentRate: Double, // fixedExpensesTotal / totalIncome
    val realAvailableBalance: Double, // realizedIncome - (pendingBills + upcomingCommitments)
    
    // Credit Card Insights
    val totalCreditCardSpending: Double,
    val totalCreditCardLimit: Double,
    val cardUsagePercentage: Double,
    val activeInstallmentsCount: Int,
    val upcomingInstallmentsTotal: Double, // Sum of next month's installments
    
    // Categories & Budgets
    val categorySummaries: List<CategoryInsight>,
    val topSpendingCategories: List<String>,
    val budgetAlerts: List<String>,
    
    // Trends (Moving Averages)
    val avgMonthlyExpenseLast6Months: Double,
    val expenseTrendPercent: Double, // (Current - Avg) / Avg
    
    // Future Projections
    val totalCommittedFuture6Months: Double,
    val nextMonthEstimatedExpense: Double
)

data class CategoryInsight(
    val category: String,
    val total: Double,
    val percentage: Double,
    val isOverBudget: Boolean,
    val budgetProgress: Double,
    val trend: String // "UP", "DOWN", "STABLE"
)
