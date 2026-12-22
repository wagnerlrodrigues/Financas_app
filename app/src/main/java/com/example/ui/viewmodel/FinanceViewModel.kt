package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.FinancasApplication
import com.example.data.backup.BackupManager
import com.example.data.model.CategoryBudget
import com.example.data.model.CapturedNotification
import com.example.data.model.CreditCard
import com.example.data.model.FinancialGoal
import com.example.data.model.GoalMovement
import com.example.data.model.PaymentBill
import com.example.data.model.Transaction
import com.example.data.model.TransactionType
import com.example.notification.NotificationHelper
import com.example.service.BankingNotificationListenerService
import com.example.data.repository.AuthRepository
import com.example.data.repository.CloudRepository
import com.example.data.repository.UserData
import com.example.util.CardInvoiceCalculator
import com.example.util.FinancialAnalyzer
import com.example.util.LocalFinanceAdvisor
import com.example.util.GoogleAuthUiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class MonthSpendingData(
    val monthName: String,
    val monthIndex: Int,
    val year: Int,
    val totalExpense: Double,
    val totalIncome: Double
)

data class FutureMonthProjection(
    val monthName: String,
    val monthIndex: Int,
    val year: Int,
    val recurringExpensesTotal: Double,
    val installmentExpensesTotal: Double,
    val totalCommitted: Double
)

data class CategoryBreakdown(
    val category: String,
    val total: Double,
    val percentage: Float, // 0 to 1
    val budgetLimit: Double? = null,
    val budgetProgress: Float? = null // 0 to 1+
)

data class CreditCardSummary(
    val card: CreditCard,
    val currentMonthSpending: Double,
    val availableLimit: Double,
    val limitUsagePercentage: Float, // 0 to 1
    val activeInstallmentsCount: Int,
    val currentMonthCardTransactions: List<Transaction> = emptyList()
)

data class FinanceUiState(
    val selectedYear: Int,
    val selectedMonth: Int, // 0-11
    val formattedMonthYear: String,
    val totalIncome: Double = 0.0,
    val realizedIncome: Double = 0.0,
    val pendingIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val netBalance: Double = 0.0,
    val savingsRate: Double = 0.0, // percentage
    val currentMonthTransactions: List<Transaction> = emptyList(),
    val filteredTransactions: List<Transaction> = emptyList(),
    val allTransactionsList: List<Transaction> = emptyList(),
    val recentTransactions: List<Transaction> = emptyList(),
    val unpaidExpenses: List<Transaction> = emptyList(),
    val totalUnpaidExpensesAmount: Double = 0.0,
    val overdueUnpaidExpensesCount: Int = 0,
    val monthlyHistory: List<MonthSpendingData> = emptyList(),
    val futureProjections: List<FutureMonthProjection> = emptyList(),
    val categoryBreakdown: List<CategoryBreakdown> = emptyList(),
    val creditCards: List<CreditCard> = emptyList(),
    val cardSummaries: List<CreditCardSummary> = emptyList(),
    val totalCreditCardSpending: Double = 0.0,
    val totalCreditCardLimit: Double = 0.0,
    val pendingBills: List<PaymentBill> = emptyList(),
    val paidBills: List<PaymentBill> = emptyList(),
    val dueSoonBillsCount: Int = 0,
    val totalPendingBillsAmount: Double = 0.0,
    val financialGoals: List<FinancialGoal> = emptyList(),
    val activeGoals: List<FinancialGoal> = emptyList(),
    val completedGoals: List<FinancialGoal> = emptyList(),
    val totalGoalsSaved: Double = 0.0,
    val totalGoalsTarget: Double = 0.0,
    val syncLogs: List<com.example.data.model.SyncLog> = emptyList(),
    val pendingCapturedNotifications: List<CapturedNotification> = emptyList(),
    val allCapturedNotifications: List<CapturedNotification> = emptyList(),
    val processedCapturedNotifications: List<CapturedNotification> = emptyList(),
    val capturedNotificationsCount: Int = 0,
    val searchQuery: String = "",
    val filterType: TransactionType? = null,
    val filterCategory: String? = null,
    val filterCardId: Long? = null,
    val filterPaidStatus: Boolean? = null, // null = all, true = paid, false = unpaid/pending
    val selectedTab: Int = 0, // 0: Home, 1: Extrato, 2: Cartões, 3: Relatórios, 4: Contas
    val currentUser: UserData? = null
)

class FinanceViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        val MONTH_NAMES = arrayOf("Jan", "Fev", "Mar", "Abr", "Mai", "Jun", "Jul", "Ago", "Set", "Out", "Nov", "Dez")
        val FULL_MONTH_NAMES = arrayOf(
            "Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho",
            "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro"
        )
    }

    private val app = getApplication<FinancasApplication>()
    private val repository = app.repository
    private val alarmScheduler = app.alarmScheduler
    private val authRepository by lazy { AuthRepository() }
    private val cloudRepository by lazy { CloudRepository() }
    private val googleAuthUiClient by lazy { GoogleAuthUiClient(app) }
    val backupManager = BackupManager(app)

    data class SelectedDate(val year: Int, val month: Int)

    private val initialCalendar = Calendar.getInstance()
    private val _selectedDate = MutableStateFlow(
        SelectedDate(initialCalendar.get(Calendar.YEAR), initialCalendar.get(Calendar.MONTH))
    )
    private val _searchQuery = MutableStateFlow("")
    private val _filterType = MutableStateFlow<TransactionType?>(null)
    private val _filterCategory = MutableStateFlow<String?>(null)
    private val _filterCardId = MutableStateFlow<Long?>(null)
    private val _filterPaidStatus = MutableStateFlow<Boolean?>(null)
    private val _selectedTab = MutableStateFlow(0)

    // Financial Advisor State (Local Rule-Based Engine)
    private val _geminiResponse = MutableStateFlow<String?>(null)
    val geminiResponse: StateFlow<String?> = _geminiResponse

    private val _isGeminiLoading = MutableStateFlow(false)
    val isGeminiLoading: StateFlow<Boolean> = _isGeminiLoading

    private val _geminiError = MutableStateFlow<String?>(null)
    val geminiError: StateFlow<String?> = _geminiError

    val selectedTab: StateFlow<Int> = _selectedTab
    val searchQuery: StateFlow<String> = _searchQuery
    val filterType: StateFlow<TransactionType?> = _filterType
    val filterCategory: StateFlow<String?> = _filterCategory
    val filterCardId: StateFlow<Long?> = _filterCardId
    val filterPaidStatus: StateFlow<Boolean?> = _filterPaidStatus

    val allTransactions: StateFlow<List<Transaction>> = repository.allTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allBills: StateFlow<List<PaymentBill>> = repository.allBills
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allBudgets: StateFlow<List<CategoryBudget>> = repository.allBudgets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCards: StateFlow<List<CreditCard>> = repository.allCards
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allGoals: StateFlow<List<FinancialGoal>> = repository.allGoals
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentSyncLogs: StateFlow<List<com.example.data.model.SyncLog>> = repository.recentSyncLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingCapturedNotifications: StateFlow<List<CapturedNotification>> = repository.pendingCapturedNotifications
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCapturedNotifications: StateFlow<List<CapturedNotification>> = repository.allCapturedNotifications
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val processedCapturedNotifications: StateFlow<List<CapturedNotification>> = repository.processedCapturedNotifications
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private data class DataState(
        val transactions: List<Transaction>,
        val bills: List<PaymentBill>,
        val budgets: List<CategoryBudget>,
        val cards: List<CreditCard>,
        val goals: List<FinancialGoal>,
        val syncLogs: List<com.example.data.model.SyncLog>,
        val pendingNotifications: List<CapturedNotification>,
        val allNotifications: List<CapturedNotification>,
        val processedNotifications: List<CapturedNotification>
    )

    private val dataState = combine(
        combine(allTransactions, allBills, allBudgets) { txs, bills, budgets -> Triple(txs, bills, budgets) },
        combine(allCards, allGoals, recentSyncLogs) { cards, goals, logs -> Triple(cards, goals, logs) },
        combine(pendingCapturedNotifications, allCapturedNotifications, processedCapturedNotifications) { pending, all, processed -> Triple(pending, all, processed) }
    ) { group1, group2, group3 ->
        DataState(
            transactions = group1.first,
            bills = group1.second,
            budgets = group1.third,
            cards = group2.first,
            goals = group2.second,
            syncLogs = group2.third,
            pendingNotifications = group3.first,
            allNotifications = group3.second,
            processedNotifications = group3.third
        )
    }

    private data class FilterState(
        val year: Int,
        val month: Int,
        val query: String,
        val typeFilter: TransactionType?,
        val catFilter: String?,
        val cardFilter: Long?,
        val paidFilter: Boolean?
    )

    private val filterState = combine(
        _selectedDate,
        _searchQuery,
        _filterType,
        combine(_filterCategory, _filterCardId, _filterPaidStatus) { cat, card, paid -> Triple(cat, card, paid) }
    ) { date, query, typeFilter, catCardPaid ->
        FilterState(date.year, date.month, query, typeFilter, catCardPaid.first, catCardPaid.second, catCardPaid.third)
    }

    val uiState: StateFlow<FinanceUiState> = combine(
        dataState,
        filterState,
        _selectedTab,
        authRepository.currentUser
    ) { data, filter, tab, user ->
        buildUiState(
            data.transactions,
            data.bills,
            data.budgets,
            data.cards,
            data.goals,
            data.syncLogs,
            data.pendingNotifications,
            data.allNotifications,
            data.processedNotifications,
            filter.year,
            filter.month,
            filter.query,
            filter.typeFilter,
            filter.catFilter,
            filter.cardFilter,
            filter.paidFilter,
            tab,
            user
        )
    }
    .flowOn(Dispatchers.Default)
    .stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        FinanceUiState(
            selectedYear = initialCalendar.get(Calendar.YEAR),
            selectedMonth = initialCalendar.get(Calendar.MONTH),
            formattedMonthYear = getFormattedMonthYear(initialCalendar.get(Calendar.YEAR), initialCalendar.get(Calendar.MONTH))
        )
    )

    fun setSelectedMonth(year: Int, month: Int) {
        _selectedDate.value = SelectedDate(year, month)
    }

    fun selectMonth(year: Int, month: Int) {
        setSelectedMonth(year, month)
    }

    fun nextMonth() {
        val cur = _selectedDate.value
        var y = cur.year
        var m = cur.month + 1
        if (m > 11) {
            m = 0
            y += 1
        }
        _selectedDate.value = SelectedDate(y, m)
    }

    fun prevMonth() {
        val cur = _selectedDate.value
        var y = cur.year
        var m = cur.month - 1
        if (m < 0) {
            m = 11
            y -= 1
        }
        _selectedDate.value = SelectedDate(y, m)
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilterType(type: TransactionType?) {
        _filterType.value = type
    }

    fun setFilterCategory(category: String?) {
        _filterCategory.value = category
    }

    fun setFilterCardId(cardId: Long?) {
        _filterCardId.value = cardId
    }

    fun setFilterPaidStatus(paidStatus: Boolean?) {
        _filterPaidStatus.value = paidStatus
    }

    fun setSelectedTab(tab: Int) {
        _selectedTab.value = tab
    }

    fun addTransaction(
        title: String,
        amount: Double,
        type: TransactionType,
        category: String,
        date: Long,
        paymentMethod: String,
        note: String,
        cardId: Long? = null,
        cardName: String? = null,
        totalInstallments: Int = 1,
        isRecurring: Boolean = false,
        recurrenceFrequency: String = "MONTHLY",
        isInfiniteRecurring: Boolean = false,
        recurrenceCount: Int = 12,
        dueDate: Long? = null,
        isPaid: Boolean = false
    ) {
        viewModelScope.launch {
            if (isRecurring) {
                repository.insertRecurringTransactions(
                    title = title,
                    amount = amount,
                    type = type,
                    category = category,
                    startDate = date,
                    paymentMethod = paymentMethod,
                    note = note,
                    cardId = cardId,
                    cardName = cardName,
                    recurrenceFrequency = recurrenceFrequency,
                    isInfiniteRecurring = isInfiniteRecurring,
                    recurrenceCount = recurrenceCount,
                    isPaid = isPaid
                )
            } else if (totalInstallments > 1) {
                repository.insertInstallmentTransactions(
                    title = title,
                    totalAmount = amount,
                    type = type,
                    category = category,
                    startDate = date,
                    paymentMethod = paymentMethod,
                    note = note,
                    cardId = cardId,
                    cardName = cardName,
                    totalInstallments = totalInstallments,
                    isPaid = isPaid
                )
            } else {
                repository.insertTransaction(
                    Transaction(
                        title = title.trim(),
                        amount = amount,
                        type = type,
                        category = category,
                        date = date,
                        paymentMethod = paymentMethod,
                        note = note.trim(),
                        cardId = cardId,
                        cardName = cardName,
                        installmentNumber = 1,
                        totalInstallments = 1,
                        isRecurring = false,
                        dueDate = dueDate,
                        isPaid = isPaid,
                        paidAt = if (isPaid) System.currentTimeMillis() else null
                    )
                )
            }
        }
    }

    fun updateTransaction(transaction: Transaction) {
        viewModelScope.launch {
            repository.updateTransaction(transaction)
        }
    }

    fun updateTransactionWithScope(transaction: Transaction, scope: com.example.data.repository.FinanceRepository.UpdateScope) {
        viewModelScope.launch {
            repository.updateTransactionWithScope(transaction, scope)
        }
    }

    fun deleteTransactionWithScope(transaction: Transaction, scope: com.example.data.repository.FinanceRepository.UpdateScope) {
        viewModelScope.launch {
            repository.deleteTransactionWithScope(transaction, scope)
        }
    }

    fun toggleTransactionPaid(transaction: Transaction) {
        viewModelScope.launch {
            val newPaid = !transaction.isPaid
            val updated = transaction.copy(
                isPaid = newPaid,
                paidAt = if (newPaid) System.currentTimeMillis() else null
            )
            repository.updateTransaction(updated)
        }
    }

    fun markTransactionPaid(transactionId: Long, isPaid: Boolean) {
        viewModelScope.launch {
            repository.markTransactionPaid(transactionId, isPaid)
        }
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch {
            repository.deleteTransactionById(id)
        }
    }

    // Bank Notification Actions
    fun approveAndSaveCapturedNotification(
        notification: CapturedNotification,
        cardId: Long? = null,
        customCategory: String? = null
    ) {
        viewModelScope.launch {
            val matchingCard = if (cardId != null) {
                allCards.value.firstOrNull { it.id == cardId }
            } else {
                allCards.value.firstOrNull { card ->
                    (notification.cardLastDigits != null && card.lastFourDigits.contains(notification.cardLastDigits)) ||
                            card.name.contains(notification.bankName, ignoreCase = true) ||
                            notification.bankName.contains(card.name, ignoreCase = true)
                }
            }

            val txType = if (notification.isExpense) TransactionType.EXPENSE else TransactionType.INCOME
            val tx = Transaction(
                title = notification.parsedMerchant.ifBlank { "Transação ${notification.bankName}" },
                amount = notification.parsedAmount,
                type = txType,
                category = customCategory ?: notification.parsedCategory,
                date = notification.timestamp,
                paymentMethod = notification.parsedPaymentMethod,
                note = if (!notification.aiSummary.isNullOrBlank()) "IA: ${notification.aiSummary}" else "Importado via notificação do ${notification.bankName}",
                cardId = matchingCard?.id,
                cardName = matchingCard?.name ?: notification.bankName,
                isPaid = true,
                paidAt = notification.timestamp,
                importedFromNotification = true
            )
            repository.insertTransaction(tx)
            repository.markNotificationAsProcessed(notification.id)
        }
    }

    fun saveNotificationAsTransaction(
        notification: CapturedNotification,
        title: String,
        amount: Double,
        type: TransactionType,
        category: String,
        paymentMethod: String,
        date: Long,
        cardId: Long? = null,
        cardName: String? = null,
        note: String = "",
        isPaid: Boolean = true
    ) {
        viewModelScope.launch {
            val tx = Transaction(
                title = title.trim().ifBlank { "Transação ${notification.bankName}" },
                amount = amount,
                type = type,
                category = category,
                date = date,
                paymentMethod = paymentMethod,
                note = note.trim().ifBlank { "Importado de notificação (${notification.bankName})" },
                cardId = cardId,
                cardName = cardName,
                isPaid = isPaid,
                paidAt = if (isPaid) date else null,
                importedFromNotification = true
            )
            repository.insertTransaction(tx)
            repository.markNotificationAsProcessed(notification.id)
        }
    }

    fun parseNotificationWithAi(
        notification: CapturedNotification,
        onComplete: ((Boolean, String?) -> Unit)? = null
    ) {
        // AI Parsing disabled to avoid costs. 
        // Notifications are already parsed by BankingNotificationListenerService using basic patterns.
        onComplete?.invoke(true, "Processamento local concluído.")
    }

    fun dismissCapturedNotification(id: Long) {
        viewModelScope.launch {
            repository.deleteCapturedNotification(id)
        }
    }

    fun clearAllCapturedNotifications() {
        viewModelScope.launch {
            repository.clearAllCapturedNotifications()
        }
    }

    fun simulateBankNotification(
        bankName: String,
        merchant: String,
        amount: Double,
        paymentMethod: String,
        cardDigits: String? = "1234",
        category: String = "Alimentação",
        isExpense: Boolean = true,
        rawTitle: String = "",
        rawText: String = ""
    ) {
        BankingNotificationListenerService.simulateBankNotification(
            context = app,
            bankName = bankName,
            merchant = merchant,
            amount = amount,
            paymentMethod = paymentMethod,
            cardDigits = cardDigits,
            category = category,
            isExpense = isExpense,
            rawTitle = rawTitle,
            rawText = rawText
        )
    }

    // Financial Goals (Metas Financeiras / Cofrinhos)
    fun addFinancialGoal(
        title: String,
        targetAmount: Double,
        currentAmount: Double = 0.0,
        targetDate: Long? = null,
        category: String = "Reserva",
        colorHex: String = "#10B981",
        iconName: String = "savings",
        notes: String = ""
    ) {
        viewModelScope.launch {
            val isCompleted = currentAmount >= targetAmount && targetAmount > 0
            repository.insertGoal(
                FinancialGoal(
                    title = title.trim(),
                    targetAmount = targetAmount,
                    currentAmount = currentAmount,
                    targetDate = targetDate,
                    category = category,
                    colorHex = colorHex,
                    iconName = iconName,
                    notes = notes.trim(),
                    isCompleted = isCompleted,
                    completedAt = if (isCompleted) System.currentTimeMillis() else null
                )
            )
        }
    }

    fun depositToGoal(goalId: Long, amount: Double) {
        viewModelScope.launch {
            repository.depositToGoal(goalId, amount, logTransaction = true)
        }
    }

    fun withdrawFromGoal(goalId: Long, amount: Double) {
        viewModelScope.launch {
            repository.withdrawFromGoal(goalId, amount, logTransaction = true)
        }
    }

    fun completeFinancialGoal(goalId: Long) {
        viewModelScope.launch {
            repository.completeGoal(goalId)
        }
    }

    fun reopenFinancialGoal(goalId: Long) {
        viewModelScope.launch {
            repository.reopenGoal(goalId)
        }
    }

    fun deleteFinancialGoal(goal: FinancialGoal) {
        viewModelScope.launch {
            repository.deleteGoal(goal)
        }
    }

    fun deleteFinancialGoalById(goalId: Long) {
        viewModelScope.launch {
            repository.deleteGoalById(goalId)
        }
    }

    fun getGoalMovements(goalId: Long): Flow<List<GoalMovement>> {
        return repository.getMovementsForGoal(goalId)
    }

    // Credit Card Management
    fun addCreditCard(
        name: String,
        brand: String,
        cardLimit: Double,
        closingDay: Int,
        dueDay: Int,
        colorHex: String,
        lastFourDigits: String
    ) {
        viewModelScope.launch {
            repository.insertCard(
                CreditCard(
                    name = name.trim(),
                    brand = brand.trim(),
                    cardLimit = cardLimit,
                    closingDay = closingDay,
                    dueDay = dueDay,
                    colorHex = colorHex,
                    lastFourDigits = lastFourDigits.trim()
                )
            )
        }
    }

    fun updateCreditCard(card: CreditCard) {
        viewModelScope.launch {
            repository.updateCard(card)
        }
    }

    fun deleteCreditCard(card: CreditCard) {
        viewModelScope.launch {
            repository.deleteCard(card)
        }
    }

    fun addBill(
        title: String,
        amount: Double,
        dueDate: Long,
        category: String,
        notificationEnabled: Boolean,
        reminderDaysBefore: Int,
        barcodeOrPixKey: String,
        notes: String
    ) {
        viewModelScope.launch {
            val bill = PaymentBill(
                title = title.trim(),
                amount = amount,
                dueDate = dueDate,
                category = category,
                isPaid = false,
                notificationEnabled = notificationEnabled,
                reminderDaysBefore = reminderDaysBefore,
                barcodeOrPixKey = barcodeOrPixKey.trim(),
                notes = notes.trim()
            )
            val newId = repository.insertBill(bill)
            if (notificationEnabled) {
                alarmScheduler.scheduleBillReminder(bill.copy(id = newId))
            }
        }
    }

    fun toggleBillPaid(bill: PaymentBill) {
        viewModelScope.launch {
            val newStatus = !bill.isPaid
            repository.markBillAsPaid(bill.id, newStatus)
            if (newStatus) {
                alarmScheduler.cancelBillReminder(bill.id)
            } else if (bill.notificationEnabled) {
                alarmScheduler.scheduleBillReminder(bill.copy(isPaid = false))
            }
        }
    }

    fun deleteBill(bill: PaymentBill) {
        viewModelScope.launch {
            alarmScheduler.cancelBillReminder(bill.id)
            repository.deleteBillById(bill.id)
        }
    }

    fun setBudgetLimit(category: String, limit: Double) {
        viewModelScope.launch {
            repository.setBudgetLimit(category, limit)
        }
    }

    fun clearGeminiState() {
        _geminiResponse.value = null
        _geminiError.value = null
        _isGeminiLoading.value = false
    }

    fun consultGemini(prompt: String) {
        viewModelScope.launch {
            _isGeminiLoading.value = true
            _geminiError.value = null
            _geminiResponse.value = null

            // Small delay to simulate "analyzing" data
            delay(1000)

            // Use the Deterministic Financial Analyzer to build high-level insights
            val analysis = FinancialAnalyzer.analyze(uiState.value)

            // Generate advice locally using rule-based engine
            val advice = LocalFinanceAdvisor.generateInsights(analysis, prompt)
            
            _geminiResponse.value = advice
            _isGeminiLoading.value = false
        }
    }

    fun exportFullBackup(onComplete: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val result = backupManager.exportAndShareBackup(
                transactions = allTransactions.value,
                bills = allBills.value,
                budgets = allBudgets.value,
                cards = allCards.value,
                goals = allGoals.value
            )
            result.onSuccess { file ->
                onComplete(true, "Backup exportado com sucesso (${file.name})!")
            }.onFailure { error ->
                onComplete(false, "Falha ao exportar backup: ${error.message}")
            }
        }
    }

    fun restoreBackup(jsonString: String, onComplete: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val result = backupManager.parseAndRestoreBackup(jsonString, repository)
            result.onSuccess { stats ->
                onComplete(true, "Backup restaurado com sucesso! (${stats.totalTransactions} transações, ${stats.totalCards} cartões, ${stats.totalBills} contas, ${stats.totalGoals} metas)")
            }.onFailure { error ->
                onComplete(false, "Falha ao restaurar backup: ${error.message}")
            }
        }
    }

    fun restoreBackupFromUri(uri: android.net.Uri, onComplete: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val readResult = backupManager.readBackupFromUri(uri)
            readResult.onSuccess { json ->
                restoreBackup(json, onComplete)
            }.onFailure { error ->
                onComplete(false, "Falha ao ler arquivo: ${error.message}")
            }
        }
    }

    fun triggerTestNotification() {
        NotificationHelper.showTestNotification(app)
    }

    // Google Auth Actions
    fun signIn(context: android.content.Context, onResult: (Result<UserData?>) -> Unit) {
        viewModelScope.launch {
            val result = googleAuthUiClient.signIn(context)
            onResult(result)
            if (result.isSuccess && result.getOrNull() != null) {
                syncAllToCloud()
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            googleAuthUiClient.signOut()
        }
    }

    fun syncAllToCloud() {
        viewModelScope.launch {
            try {
                var txCount = 0
                var cardCount = 0
                var billCount = 0
                var goalCount = 0

                allTransactions.value.forEach { cloudRepository.syncTransaction(it); txCount++ }
                allCards.value.forEach { cloudRepository.syncCard(it); cardCount++ }
                allBills.value.forEach { cloudRepository.syncBill(it); billCount++ }
                allGoals.value.forEach { cloudRepository.syncGoal(it); goalCount++ }
                allBudgets.value.forEach { cloudRepository.syncBudget(it) }
                
                allGoals.value.forEach { goal ->
                    repository.getMovementsForGoal(goal.id).collect { movements ->
                        movements.forEach { cloudRepository.syncGoalMovement(it) }
                    }
                }

                repository.insertSyncLog(
                    com.example.data.model.SyncLog(
                        syncType = com.example.data.model.SyncType.UPLOAD,
                        itemCounts = "$txCount txs, $cardCount cards, $billCount bills, $goalCount goals",
                        status = com.example.data.model.SyncStatus.SUCCESS,
                        message = "Sincronização manual enviada"
                    )
                )
            } catch (e: Exception) {
                repository.insertSyncLog(
                    com.example.data.model.SyncLog(
                        syncType = com.example.data.model.SyncType.UPLOAD,
                        itemCounts = "N/A",
                        status = com.example.data.model.SyncStatus.FAILURE,
                        message = e.message ?: "Erro desconhecido"
                    )
                )
            }
        }
    }

    fun syncFromCloud(onComplete: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                val cloudTxs = cloudRepository.fetchAllTransactions()
                val cloudCards = cloudRepository.fetchAllCards()
                val cloudBills = cloudRepository.fetchAllBills()
                val cloudGoals = cloudRepository.fetchAllGoals()
                val cloudMovements = cloudRepository.fetchAllGoalMovements()
                val cloudBudgets = cloudRepository.fetchAllBudgets()

                cloudTxs.forEach { repository.insertTransaction(it, syncToCloud = false) }
                cloudCards.forEach { repository.insertCard(it, syncToCloud = false) }
                cloudBills.forEach { repository.insertBill(it, syncToCloud = false) }
                cloudGoals.forEach { repository.insertGoal(it, syncToCloud = false) }
                cloudBudgets.forEach { repository.setBudgetLimit(it.category, it.monthlyLimit) }
                
                cloudMovements.forEach { movement ->
                    app.database.goalMovementDao().insertMovement(movement)
                }

                repository.insertSyncLog(
                    com.example.data.model.SyncLog(
                        syncType = com.example.data.model.SyncType.DOWNLOAD,
                        itemCounts = "${cloudTxs.size} txs, ${cloudCards.size} cards",
                        status = com.example.data.model.SyncStatus.SUCCESS,
                        message = "Dados baixados com sucesso"
                    )
                )
                onComplete(true, "Dados baixados da nuvem com sucesso!")
            } catch (e: Exception) {
                repository.insertSyncLog(
                    com.example.data.model.SyncLog(
                        syncType = com.example.data.model.SyncType.DOWNLOAD,
                        itemCounts = "N/A",
                        status = com.example.data.model.SyncStatus.FAILURE,
                        message = e.message ?: "Erro desconhecido"
                    )
                )
                onComplete(false, "Falha ao baixar dados: ${e.message}")
            }
        }
    }

    private fun buildUiState(
        allTx: List<Transaction>,
        allBills: List<PaymentBill>,
        budgets: List<CategoryBudget>,
        cards: List<CreditCard>,
        goals: List<FinancialGoal>,
        syncLogs: List<com.example.data.model.SyncLog>,
        pendingNotifications: List<CapturedNotification>,
        allNotifications: List<CapturedNotification>,
        processedNotifications: List<CapturedNotification>,
        year: Int,
        month: Int,
        query: String,
        typeFilter: TransactionType?,
        categoryFilter: String?,
        cardFilter: Long?,
        paidFilter: Boolean?,
        tab: Int,
        user: UserData? = null
    ): FinanceUiState {
        // Reuse a single calendar instance for all date computations in this build
        val cal = Calendar.getInstance()
        cal.set(year, month, 1, 0, 0, 0)
        cal.set(Calendar.MILLISECOND, 0)

        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
        cal.set(Calendar.HOUR_OF_DAY, 23)
        cal.set(Calendar.MINUTE, 59)
        cal.set(Calendar.SECOND, 59)
        cal.set(Calendar.MILLISECOND, 999)

        // Pre-sorted transactions: allTx is usually already sorted or fast to sort
        val sortedAllTx = if (allTx.size <= 1) allTx else allTx.sortedWith(compareByDescending<Transaction> { it.date }.thenByDescending { it.id })

        // Transactions in this month (strictly sorted by date desc)
        val currentMonthTx = ArrayList<Transaction>(sortedAllTx.size)
        var totalIncome = 0.0
        var realizedIncome = 0.0
        var pendingIncome = 0.0
        var totalExpense = 0.0
        
        val cardMap = cards.associateBy { it.id }
        val tempCal = Calendar.getInstance()

        for (tx in sortedAllTx) {
            val (displayYear, displayMonth) = if (tx.paymentMethod == "Cartão de Crédito") {
                val card = cardMap[tx.cardId] ?: cards.find { it.name == tx.cardName }
                if (card != null) {
                    CardInvoiceCalculator.getInvoiceDueMonthYear(tx.date, card.closingDay, card.dueDay)
                } else {
                    tempCal.timeInMillis = tx.date
                    Pair(tempCal.get(Calendar.YEAR), tempCal.get(Calendar.MONTH))
                }
            } else {
                tempCal.timeInMillis = tx.date
                Pair(tempCal.get(Calendar.YEAR), tempCal.get(Calendar.MONTH))
            }

            if (displayYear == year && displayMonth == month) {
                currentMonthTx.add(tx)
                if (tx.type == TransactionType.INCOME) {
                    totalIncome += tx.amount
                    if (tx.isPaid) {
                        realizedIncome += tx.amount
                    } else {
                        pendingIncome += tx.amount
                    }
                } else {
                    totalExpense += tx.amount
                }
            }
        }

        val netBalance = totalIncome - totalExpense
        val savingsRate = if (totalIncome > 0) ((totalIncome - totalExpense) / totalIncome) * 100.0 else 0.0

        // Filtered transactions for the Extrato tab
        val hasQuery = query.isNotBlank()
        val filteredTx = if (!hasQuery && typeFilter == null && categoryFilter == null && cardFilter == null && paidFilter == null) {
            currentMonthTx
        } else {
            currentMonthTx.filter { tx ->
                val matchesQuery = !hasQuery ||
                        tx.title.contains(query, ignoreCase = true) ||
                        tx.category.contains(query, ignoreCase = true) ||
                        tx.paymentMethod.contains(query, ignoreCase = true) ||
                        (tx.cardName?.contains(query, ignoreCase = true) == true) ||
                        tx.note.contains(query, ignoreCase = true)
                val matchesType = typeFilter == null || tx.type == typeFilter
                val matchesCat = categoryFilter == null || tx.category == categoryFilter
                val matchesCard = cardFilter == null || tx.cardId == cardFilter
                val matchesPaid = paidFilter == null || tx.isPaid == paidFilter
                matchesQuery && matchesType && matchesCat && matchesCard && matchesPaid
            }
        }

        // Top recent transactions of all time for dashboard quick glance
        val recentTransactions = sortedAllTx.take(15)

        // Unpaid Expenses (Dívidas & Contas Pendentes do mês selecionado ou acumuladas até o mês selecionado)
        val now = System.currentTimeMillis()
        val selectedMonthCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        val endOfSelectedMonth = selectedMonthCal.timeInMillis

        val unpaidExpenses = sortedAllTx.filter { 
            !it.isPaid && it.type == TransactionType.EXPENSE && (it.dueDate ?: it.date) <= endOfSelectedMonth
        }.sortedBy { it.dueDate ?: it.date }

        val totalUnpaidExpensesAmount = unpaidExpenses.sumOf { it.amount }
        val overdueUnpaidExpensesCount = unpaidExpenses.count { (it.dueDate ?: it.date) < now }

        // Category breakdown for Current Month
        val categoryExpenses = HashMap<String, Double>()
        for (tx in currentMonthTx) {
            if (tx.type == TransactionType.EXPENSE) {
                categoryExpenses[tx.category] = (categoryExpenses[tx.category] ?: 0.0) + tx.amount
            }
        }

        val budgetMap = budgets.associate { it.category to it.monthlyLimit }

        val categoryBreakdown = categoryExpenses.map { (cat, catTotal) ->
            val percentage = if (totalExpense > 0) (catTotal / totalExpense).toFloat() else 0f
            val budgetLimit = budgetMap[cat]
            val budgetProgress = budgetLimit?.let { (catTotal / it).toFloat() }
            CategoryBreakdown(
                category = cat,
                total = catTotal,
                percentage = percentage,
                budgetLimit = budgetLimit,
                budgetProgress = budgetProgress
            )
        }.sortedByDescending { it.total }

        // Monthly Spending History for Bar Chart and Historical Reports (Last 12 Months)
        val monthlyHistory = ArrayList<MonthSpendingData>(12)
        for (i in 11 downTo 0) {
            cal.set(year, month, 1, 0, 0, 0)
            cal.set(Calendar.MILLISECOND, 0)
            cal.add(Calendar.MONTH, -i)
            val hYear = cal.get(Calendar.YEAR)
            val hMonth = cal.get(Calendar.MONTH)

            val hStart = cal.timeInMillis
            val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            cal.set(Calendar.DAY_OF_MONTH, maxDay)
            cal.set(Calendar.HOUR_OF_DAY, 23)
            cal.set(Calendar.MINUTE, 59)
            cal.set(Calendar.SECOND, 59)
            cal.set(Calendar.MILLISECOND, 999)
            val hEnd = cal.timeInMillis

            var mExpense = 0.0
            var mIncome = 0.0
            for (tx in sortedAllTx) {
                if (tx.date in hStart..hEnd) {
                    if (tx.type == TransactionType.EXPENSE) {
                        mExpense += tx.amount
                    } else if (tx.type == TransactionType.INCOME) {
                        mIncome += tx.amount
                    }
                }
            }

            monthlyHistory.add(
                MonthSpendingData(
                    monthName = MONTH_NAMES[hMonth],
                    monthIndex = hMonth,
                    year = hYear,
                    totalExpense = mExpense,
                    totalIncome = mIncome
                )
            )
        }

        // Future 6 Months Commitment Projections (Recorrentes + Parcelas)
        val futureProjections = ArrayList<FutureMonthProjection>(6)
        for (i in 1..6) {
            cal.set(year, month, 1, 0, 0, 0)
            cal.set(Calendar.MILLISECOND, 0)
            cal.add(Calendar.MONTH, i)
            val pYear = cal.get(Calendar.YEAR)
            val pMonth = cal.get(Calendar.MONTH)

            val pStart = cal.timeInMillis
            val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            cal.set(Calendar.DAY_OF_MONTH, maxDay)
            cal.set(Calendar.HOUR_OF_DAY, 23)
            cal.set(Calendar.MINUTE, 59)
            cal.set(Calendar.SECOND, 59)
            cal.set(Calendar.MILLISECOND, 999)
            val pEnd = cal.timeInMillis

            var recTotal = 0.0
            var instTotal = 0.0
            var totalFutureMonth = 0.0

            for (tx in sortedAllTx) {
                if (tx.date in pStart..pEnd && tx.type == TransactionType.EXPENSE) {
                    totalFutureMonth += tx.amount
                    if (tx.isRecurring) {
                        recTotal += tx.amount
                    }
                    if (tx.totalInstallments > 1) {
                        instTotal += tx.amount
                    }
                }
            }

            futureProjections.add(
                FutureMonthProjection(
                    monthName = MONTH_NAMES[pMonth],
                    monthIndex = pMonth,
                    year = pYear,
                    recurringExpensesTotal = recTotal,
                    installmentExpensesTotal = instTotal,
                    totalCommitted = totalFutureMonth
                )
            )
        }

        // Credit Cards Summary - Accurately computed by Card Invoice Cycle (Closing Day & Due Day)
        val cardSummaries = cards.map { card ->
            val cardInvoiceTx = sortedAllTx.filter { tx ->
                (tx.cardId == card.id || tx.cardName.equals(card.name, ignoreCase = true)) &&
                CardInvoiceCalculator.isTransactionInInvoice(tx.date, card, year, month)
            }
            val cardSpending = cardInvoiceTx.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
            val available = (card.cardLimit - cardSpending).coerceAtLeast(0.0)
            val usagePct = if (card.cardLimit > 0) (cardSpending / card.cardLimit).toFloat().coerceIn(0f, 1f) else 0f
            val activeInstallments = sortedAllTx.count {
                (it.cardId == card.id || it.cardName.equals(card.name, ignoreCase = true)) &&
                it.totalInstallments > 1 &&
                CardInvoiceCalculator.isTransactionInInvoice(it.date, card, year, month)
            }

            CreditCardSummary(
                card = card,
                currentMonthSpending = cardSpending,
                availableLimit = available,
                limitUsagePercentage = usagePct,
                activeInstallmentsCount = activeInstallments,
                currentMonthCardTransactions = cardInvoiceTx
            )
        }

        val totalCardSpending = cardSummaries.sumOf { it.currentMonthSpending }
        val totalCardLimit = cards.sumOf { it.cardLimit }

        // Bills info
        val pendingBills = allBills.filter { !it.isPaid }.sortedBy { it.dueDate }
        val paidBills = allBills.filter { it.isPaid }.sortedByDescending { it.paidDate ?: it.dueDate }

        val dueSoonThreshold = now + (3 * 24 * 60 * 60 * 1000L) // in next 3 days or overdue
        val dueSoonCount = pendingBills.count { it.dueDate <= dueSoonThreshold }
        val totalPendingAmount = pendingBills.sumOf { it.amount }

        // Goals info
        val totalSavedInGoals = goals.sumOf { it.currentAmount }
        val totalTargetInGoals = goals.sumOf { it.targetAmount }

        return FinanceUiState(
            selectedYear = year,
            selectedMonth = month,
            formattedMonthYear = getFormattedMonthYear(year, month),
            totalIncome = totalIncome,
            realizedIncome = realizedIncome,
            pendingIncome = pendingIncome,
            totalExpense = totalExpense,
            netBalance = netBalance,
            savingsRate = savingsRate,
            currentMonthTransactions = currentMonthTx,
            filteredTransactions = filteredTx,
            allTransactionsList = sortedAllTx,
            recentTransactions = recentTransactions,
            unpaidExpenses = unpaidExpenses,
            totalUnpaidExpensesAmount = totalUnpaidExpensesAmount,
            overdueUnpaidExpensesCount = overdueUnpaidExpensesCount,
            monthlyHistory = monthlyHistory,
            futureProjections = futureProjections,
            categoryBreakdown = categoryBreakdown,
            creditCards = cards,
            cardSummaries = cardSummaries,
            totalCreditCardSpending = totalCardSpending,
            totalCreditCardLimit = totalCardLimit,
            pendingBills = pendingBills,
            paidBills = paidBills,
            dueSoonBillsCount = dueSoonCount,
            totalPendingBillsAmount = totalPendingAmount,
            financialGoals = goals,
            activeGoals = goals.filter { !it.isCompleted },
            completedGoals = goals.filter { it.isCompleted },
            totalGoalsSaved = totalSavedInGoals,
            totalGoalsTarget = totalTargetInGoals,
            syncLogs = syncLogs,
            pendingCapturedNotifications = pendingNotifications,
            allCapturedNotifications = allNotifications,
            processedCapturedNotifications = processedNotifications,
            capturedNotificationsCount = pendingNotifications.size,
            searchQuery = query,
            filterType = typeFilter,
            filterCategory = categoryFilter,
            filterCardId = cardFilter,
            filterPaidStatus = paidFilter,
            selectedTab = tab,
            currentUser = user
        )
    }

    private fun getFormattedMonthYear(year: Int, month: Int): String {
        val safeMonth = month.coerceIn(0, 11)
        val monthName = FULL_MONTH_NAMES[safeMonth]
        return "$monthName de $year"
    }
}
