package com.example.data.repository

import android.content.Context
import com.example.data.db.CategoryBudgetDao
import com.example.data.db.CategoryTotal
import com.example.data.db.CapturedNotificationDao
import com.example.data.db.CreditCardDao
import com.example.data.db.FinancialGoalDao
import com.example.data.db.GoalMovementDao
import com.example.data.db.PaymentBillDao
import com.example.data.db.SyncLogDao
import com.example.data.db.TransactionDao
import com.example.data.model.CategoryBudget
import com.example.data.model.CapturedNotification
import com.example.data.model.CreditCard
import com.example.data.model.FinancialGoal
import com.example.data.model.GoalMovement
import com.example.data.model.PaymentBill
import com.example.data.model.SyncLog
import com.example.data.model.Transaction
import com.example.data.model.TransactionType
import com.example.notification.PaymentAlarmScheduler
import kotlinx.coroutines.flow.Flow
import java.util.Calendar
import java.util.UUID

class FinanceRepository(
    private val transactionDao: TransactionDao,
    private val paymentBillDao: PaymentBillDao,
    private val categoryBudgetDao: CategoryBudgetDao,
    private val creditCardDao: CreditCardDao,
    private val financialGoalDao: FinancialGoalDao,
    private val goalMovementDao: GoalMovementDao,
    private val capturedNotificationDao: CapturedNotificationDao,
    private val syncLogDao: SyncLogDao,
    private val cloudRepository: CloudRepository = CloudRepository(),
    private val context: Context
) {
    // Transactions
    val allTransactions: Flow<List<Transaction>> = transactionDao.getAllTransactions()
    
    private val paymentAlarmScheduler = PaymentAlarmScheduler(context)

    fun getTransactionsBetween(startTime: Long, endTime: Long): Flow<List<Transaction>> {
        return transactionDao.getTransactionsBetween(startTime, endTime)
    }

    fun getExpenseCategoryTotalsBetween(startTime: Long, endTime: Long): Flow<List<CategoryTotal>> {
        return transactionDao.getExpenseCategoryTotalsBetween(startTime, endTime)
    }

    suspend fun insertTransaction(transaction: Transaction, syncToCloud: Boolean = true): Long {
        val id = transactionDao.insertTransaction(transaction)
        if (!transaction.isPaid && transaction.dueDate != null) {
            paymentAlarmScheduler.scheduleTransactionReminder(transaction.copy(id = id))
        } else {
            paymentAlarmScheduler.cancelTransactionReminder(id)
        }
        if (syncToCloud) {
            val insertedTx = transaction.copy(id = id)
            cloudRepository.syncTransaction(insertedTx)
        }
        return id
    }

    enum class UpdateScope {
        SINGLE, THIS_AND_FUTURE, ALL
    }

    suspend fun updateTransactionWithScope(
        transaction: Transaction,
        scope: UpdateScope = UpdateScope.SINGLE,
        syncToCloud: Boolean = true
    ) {
        when (scope) {
            UpdateScope.SINGLE -> {
                updateTransaction(transaction)
            }
            UpdateScope.THIS_AND_FUTURE -> {
                if (transaction.recurringGroupId != null) {
                    val futureTxs = transactionDao.getFutureRecurringTransactions(transaction.recurringGroupId, transaction.date)
                    futureTxs.forEach { tx ->
                        val updated = tx.copy(
                            title = transaction.title,
                            amount = transaction.amount,
                            category = transaction.category,
                            paymentMethod = transaction.paymentMethod,
                            note = transaction.note,
                            cardId = transaction.cardId,
                            cardName = transaction.cardName
                        )
                        updateTransaction(updated)
                    }
                } else if (transaction.installmentGroupId != null) {
                    val futureTxs = transactionDao.getFutureInstallmentTransactions(transaction.installmentGroupId, transaction.installmentNumber)
                    futureTxs.forEach { tx ->
                        val updated = tx.copy(
                            title = transaction.title, // Might need to handle (X/Y) suffix
                            amount = transaction.amount,
                            category = transaction.category,
                            paymentMethod = transaction.paymentMethod,
                            note = transaction.note,
                            cardId = transaction.cardId,
                            cardName = transaction.cardName
                        )
                        updateTransaction(updated)
                    }
                } else {
                    updateTransaction(transaction)
                }
            }
            UpdateScope.ALL -> {
                if (transaction.recurringGroupId != null) {
                    val allTxs = transactionDao.getAllRecurringTransactions(transaction.recurringGroupId)
                    allTxs.forEach { tx ->
                        val updated = tx.copy(
                            title = transaction.title,
                            amount = transaction.amount,
                            category = transaction.category,
                            paymentMethod = transaction.paymentMethod,
                            note = transaction.note,
                            cardId = transaction.cardId,
                            cardName = transaction.cardName
                        )
                        updateTransaction(updated)
                    }
                } else if (transaction.installmentGroupId != null) {
                    val allTxs = transactionDao.getAllInstallmentTransactions(transaction.installmentGroupId)
                    allTxs.forEach { tx ->
                        val updated = tx.copy(
                            title = transaction.title,
                            amount = transaction.amount,
                            category = transaction.category,
                            paymentMethod = transaction.paymentMethod,
                            note = transaction.note,
                            cardId = transaction.cardId,
                            cardName = transaction.cardName
                        )
                        updateTransaction(updated)
                    }
                } else {
                    updateTransaction(transaction)
                }
            }
        }
    }

    suspend fun deleteTransactionWithScope(
        transaction: Transaction,
        scope: UpdateScope = UpdateScope.SINGLE
    ) {
        when (scope) {
            UpdateScope.SINGLE -> {
                deleteTransaction(transaction)
            }
            UpdateScope.THIS_AND_FUTURE -> {
                if (transaction.recurringGroupId != null) {
                    transactionDao.deleteFutureRecurringTransactions(transaction.recurringGroupId, transaction.date)
                } else if (transaction.installmentGroupId != null) {
                    transactionDao.deleteFutureInstallmentTransactions(transaction.installmentGroupId, transaction.installmentNumber)
                } else {
                    deleteTransaction(transaction)
                }
            }
            UpdateScope.ALL -> {
                if (transaction.recurringGroupId != null) {
                    val allTxs = transactionDao.getAllRecurringTransactions(transaction.recurringGroupId)
                    allTxs.forEach { deleteTransaction(it) }
                } else if (transaction.installmentGroupId != null) {
                    val allTxs = transactionDao.getAllInstallmentTransactions(transaction.installmentGroupId)
                    allTxs.forEach { deleteTransaction(it) }
                } else {
                    deleteTransaction(transaction)
                }
            }
        }
    }

    suspend fun insertRecurringTransactions(
        title: String,
        amount: Double,
        type: TransactionType,
        category: String,
        startDate: Long,
        paymentMethod: String,
        note: String,
        cardId: Long?,
        cardName: String?,
        recurrenceFrequency: String = "MONTHLY",
        isInfiniteRecurring: Boolean = false,
        recurrenceCount: Int = 12,
        isPaid: Boolean = false
    ): List<Long> {
        val recurringGroupId = UUID.randomUUID().toString()
        val insertedIds = mutableListOf<Long>()
        val count = if (isInfiniteRecurring) 12 else recurrenceCount

        for (i in 0 until count) {
            val cal = Calendar.getInstance()
            cal.timeInMillis = startDate

            if (recurrenceFrequency == "YEARLY") {
                cal.add(Calendar.YEAR, i)
            } else {
                cal.add(Calendar.MONTH, i)
            }

            val tx = Transaction(
                title = title.trim(),
                amount = amount,
                type = type,
                category = category,
                date = cal.timeInMillis,
                dueDate = cal.timeInMillis, // Define vencimento para acionar notificações
                paymentMethod = paymentMethod,
                note = note.trim(),
                cardId = cardId,
                cardName = cardName,
                installmentNumber = 1,
                totalInstallments = 1,
                isRecurring = true,
                recurrenceFrequency = recurrenceFrequency,
                isInfiniteRecurring = isInfiniteRecurring,
                recurrenceCount = recurrenceCount,
                recurringGroupId = recurringGroupId,
                originalDate = cal.timeInMillis,
                isPaid = isPaid
            )
            val id = transactionDao.insertTransaction(tx)
            cloudRepository.syncTransaction(tx.copy(id = id))
            insertedIds.add(id)
        }
        return insertedIds
    }

    suspend fun insertInstallmentTransactions(
        title: String,
        totalAmount: Double,
        type: TransactionType,
        category: String,
        startDate: Long,
        paymentMethod: String,
        note: String,
        cardId: Long?,
        cardName: String?,
        totalInstallments: Int,
        isPaid: Boolean = false
    ): List<Long> {
        if (totalInstallments <= 1) {
            val singleTx = Transaction(
                title = title.trim(),
                amount = totalAmount,
                type = type,
                category = category,
                date = startDate,
                paymentMethod = paymentMethod,
                note = note.trim(),
                cardId = cardId,
                cardName = cardName,
                installmentNumber = 1,
                totalInstallments = 1,
                isPaid = isPaid
            )
            return listOf(transactionDao.insertTransaction(singleTx))
        }

        val installmentGroupId = UUID.randomUUID().toString()
        val rawInstallmentAmount = totalAmount / totalInstallments
        val roundedInstallmentAmount = Math.round(rawInstallmentAmount * 100.0) / 100.0
        val remainder = Math.round((totalAmount - (roundedInstallmentAmount * totalInstallments)) * 100.0) / 100.0

        val insertedIds = mutableListOf<Long>()
        val cal = Calendar.getInstance()
        cal.timeInMillis = startDate

        for (i in 0 until totalInstallments) {
            val currentCal = Calendar.getInstance()
            currentCal.timeInMillis = startDate
            currentCal.add(Calendar.MONTH, i)

            // Adjust amount for the first installment if there's any rounding difference
            val installmentAmount = if (i == 0) roundedInstallmentAmount + remainder else roundedInstallmentAmount
            val installmentNumber = i + 1
            val installmentTitle = "$title ($installmentNumber/$totalInstallments)"

            val tx = Transaction(
                title = installmentTitle.trim(),
                amount = installmentAmount,
                type = type,
                category = category,
                date = currentCal.timeInMillis,
                dueDate = currentCal.timeInMillis, // Define vencimento para acionar notificações
                paymentMethod = paymentMethod,
                note = note.trim(),
                cardId = cardId,
                cardName = cardName,
                installmentNumber = installmentNumber,
                totalInstallments = totalInstallments,
                installmentGroupId = installmentGroupId,
                originalDate = currentCal.timeInMillis, // Tracking original date
                isPaid = isPaid
            )
            val id = transactionDao.insertTransaction(tx)
            cloudRepository.syncTransaction(tx.copy(id = id))
            insertedIds.add(id)
        }
        return insertedIds
    }

    suspend fun updateTransaction(transaction: Transaction) {
        transactionDao.updateTransaction(transaction)
        if (!transaction.isPaid && transaction.dueDate != null) {
            paymentAlarmScheduler.scheduleTransactionReminder(transaction)
        } else {
            paymentAlarmScheduler.cancelTransactionReminder(transaction.id)
        }
        cloudRepository.syncTransaction(transaction)
    }

    suspend fun deleteTransaction(transaction: Transaction) {
        transactionDao.deleteTransaction(transaction)
        paymentAlarmScheduler.cancelTransactionReminder(transaction.id)
        cloudRepository.deleteTransaction(transaction.id)
        
        // Integrity: If this transaction was linked to a bill, mark the bill as unpaid
        if (transaction.billId != null) {
            val bill = paymentBillDao.getBillById(transaction.billId)
            if (bill != null && bill.isPaid) {
                paymentBillDao.updateBill(bill.copy(isPaid = false, paidDate = null))
            }
        }
    }

    suspend fun deleteTransactionById(id: Long) {
        transactionDao.deleteTransactionById(id)
        paymentAlarmScheduler.cancelTransactionReminder(id)
        cloudRepository.deleteTransaction(id)
    }

    // Financial Goals (Metas e Cofrinhos de Sonhos)
    val allGoals: Flow<List<FinancialGoal>> = financialGoalDao.getAllGoals()
    val activeGoals: Flow<List<FinancialGoal>> = financialGoalDao.getActiveGoals()
    val completedGoals: Flow<List<FinancialGoal>> = financialGoalDao.getCompletedGoals()

    suspend fun getGoalById(id: Long): FinancialGoal? {
        return financialGoalDao.getGoalById(id)
    }

    suspend fun insertGoal(goal: FinancialGoal, syncToCloud: Boolean = true): Long {
        val id = financialGoalDao.insertGoal(goal)
        if (syncToCloud) {
            cloudRepository.syncGoal(goal.copy(id = id))
        }
        return id
    }

    suspend fun updateGoal(goal: FinancialGoal, syncToCloud: Boolean = true) {
        financialGoalDao.updateGoal(goal)
        if (syncToCloud) {
            cloudRepository.syncGoal(goal)
        }
    }

    suspend fun deleteGoal(goal: FinancialGoal) {
        financialGoalDao.deleteGoal(goal)
        goalMovementDao.deleteMovementsByGoalId(goal.id)
        cloudRepository.deleteGoal(goal.id)
    }

    suspend fun deleteGoalById(id: Long) {
        financialGoalDao.deleteGoalById(id)
        goalMovementDao.deleteMovementsByGoalId(id)
        cloudRepository.deleteGoal(id)
    }

    suspend fun completeGoal(goalId: Long) {
        financialGoalDao.completeGoal(goalId, System.currentTimeMillis())
    }

    suspend fun reopenGoal(goalId: Long) {
        financialGoalDao.reopenGoal(goalId)
    }

    suspend fun depositToGoal(goalId: Long, amount: Double, logTransaction: Boolean = true) {
        val goal = financialGoalDao.getGoalById(goalId) ?: return
        val newAmount = (goal.currentAmount + amount).coerceAtLeast(0.0)
        val shouldAutoComplete = newAmount >= goal.targetAmount && goal.targetAmount > 0
        
        financialGoalDao.updateGoal(
            goal.copy(
                currentAmount = newAmount,
                isCompleted = if (shouldAutoComplete) true else goal.isCompleted,
                completedAt = if (shouldAutoComplete && goal.completedAt == null) System.currentTimeMillis() else goal.completedAt
            )
        )

        goalMovementDao.insertMovement(
            GoalMovement(
                goalId = goalId,
                goalTitle = goal.title,
                amount = amount,
                isDeposit = true,
                timestamp = System.currentTimeMillis(),
                note = "Aporte no cofrinho"
            )
        )

        if (logTransaction && amount > 0) {
            transactionDao.insertTransaction(
                Transaction(
                    title = "Aporte: Meta ${goal.title}",
                    amount = amount,
                    type = TransactionType.EXPENSE,
                    category = "Investimentos",
                    date = System.currentTimeMillis(),
                    paymentMethod = "PIX",
                    note = "Depósito guardado no cofrinho da meta '${goal.title}'"
                )
            )
        }
    }

    suspend fun withdrawFromGoal(goalId: Long, amount: Double, logTransaction: Boolean = true) {
        val goal = financialGoalDao.getGoalById(goalId) ?: return
        val newAmount = (goal.currentAmount - amount).coerceAtLeast(0.0)
        financialGoalDao.updateGoal(goal.copy(currentAmount = newAmount))

        goalMovementDao.insertMovement(
            GoalMovement(
                goalId = goalId,
                goalTitle = goal.title,
                amount = amount,
                isDeposit = false,
                timestamp = System.currentTimeMillis(),
                note = "Resgate do cofrinho"
            )
        )

        if (logTransaction && amount > 0) {
            transactionDao.insertTransaction(
                Transaction(
                    title = "Resgate: Meta ${goal.title}",
                    amount = amount,
                    type = TransactionType.INCOME,
                    category = "Investimentos",
                    date = System.currentTimeMillis(),
                    paymentMethod = "PIX",
                    note = "Resgate do cofrinho da meta '${goal.title}'"
                )
            )
        }
    }

    fun getMovementsForGoal(goalId: Long): Flow<List<GoalMovement>> = goalMovementDao.getMovementsForGoal(goalId)

    // Credit Cards
    val allCards: Flow<List<CreditCard>> = creditCardDao.getAllCards()

    suspend fun getCardById(id: Long): CreditCard? {
        return creditCardDao.getCardById(id)
    }

    suspend fun insertCard(card: CreditCard, syncToCloud: Boolean = true): Long {
        val id = creditCardDao.insertCard(card)
        if (syncToCloud) {
            cloudRepository.syncCard(card.copy(id = id))
        }
        return id
    }

    suspend fun updateCard(card: CreditCard, syncToCloud: Boolean = true) {
        creditCardDao.updateCard(card)
        if (syncToCloud) {
            cloudRepository.syncCard(card)
        }
    }

    suspend fun deleteCard(card: CreditCard) {
        creditCardDao.deleteCard(card)
        cloudRepository.deleteCard(card.id)
    }

    suspend fun deleteCardById(id: Long) {
        creditCardDao.deleteCardById(id)
        cloudRepository.deleteCard(id)
    }

    // Bills
    val allBills: Flow<List<PaymentBill>> = paymentBillDao.getAllBills()
    val pendingBills: Flow<List<PaymentBill>> = paymentBillDao.getPendingBills()
    val paidBills: Flow<List<PaymentBill>> = paymentBillDao.getPaidBills()

    fun getOverdueOrDueBills(timestamp: Long): Flow<List<PaymentBill>> {
        return paymentBillDao.getOverdueOrDueBills(timestamp)
    }

    suspend fun getBillById(id: Long): PaymentBill? {
        return paymentBillDao.getBillById(id)
    }

    suspend fun getActiveNotificationBills(): List<PaymentBill> {
        return paymentBillDao.getActiveNotificationBills()
    }

    suspend fun insertBill(bill: PaymentBill, syncToCloud: Boolean = true): Long {
        val id = paymentBillDao.insertBill(bill)
        if (syncToCloud) {
            cloudRepository.syncBill(bill.copy(id = id))
        }
        return id
    }

    suspend fun updateBill(bill: PaymentBill, syncToCloud: Boolean = true) {
        paymentBillDao.updateBill(bill)
        if (syncToCloud) {
            cloudRepository.syncBill(bill)
        }
    }

    suspend fun markBillAsPaid(billId: Long, paid: Boolean) {
        val bill = paymentBillDao.getBillById(billId) ?: return
        val updated = bill.copy(
            isPaid = paid,
            paidDate = if (paid) System.currentTimeMillis() else null
        )
        paymentBillDao.updateBill(updated)

        // Automatically create a corresponding transaction if marking as paid
        if (paid) {
            transactionDao.insertTransaction(
                Transaction(
                    title = "Pagamento: ${bill.title}",
                    amount = bill.amount,
                    type = TransactionType.EXPENSE,
                    category = bill.category,
                    date = System.currentTimeMillis(),
                    paymentMethod = "Boleto/Débito",
                    note = "Conta paga através de lembrete",
                    billId = bill.id // Link to bill
                )
            )
        }
    }

    suspend fun deleteBill(bill: PaymentBill) {
        paymentBillDao.deleteBill(bill)
        cloudRepository.deleteBill(bill.id)
    }

    suspend fun deleteBillById(id: Long) {
        paymentBillDao.deleteBillById(id)
        cloudRepository.deleteBill(id)
    }

    // Budgets
    val allBudgets: Flow<List<CategoryBudget>> = categoryBudgetDao.getAllBudgets()

    suspend fun setBudget(budget: CategoryBudget) {
        categoryBudgetDao.setBudget(budget)
    }

    suspend fun setBudgetLimit(category: String, limit: Double) {
        categoryBudgetDao.setBudget(CategoryBudget(category, limit))
        cloudRepository.syncBudget(CategoryBudget(category, limit))
    }

    suspend fun deleteBudget(category: String) {
        categoryBudgetDao.deleteBudget(category)
    }

    // Captured Banking Notifications
    val allCapturedNotifications: Flow<List<CapturedNotification>> = capturedNotificationDao.getAllCapturedNotifications()
    val pendingCapturedNotifications: Flow<List<CapturedNotification>> = capturedNotificationDao.getPendingCapturedNotifications()
    val processedCapturedNotifications: Flow<List<CapturedNotification>> = capturedNotificationDao.getProcessedCapturedNotifications()

    suspend fun insertCapturedNotification(notification: CapturedNotification): Long {
        return capturedNotificationDao.insertNotification(notification)
    }

    suspend fun updateCapturedNotification(notification: CapturedNotification) {
        capturedNotificationDao.updateNotification(notification)
    }

    suspend fun markNotificationAsProcessed(id: Long) {
        capturedNotificationDao.markAsProcessed(id)
    }

    suspend fun deleteCapturedNotification(id: Long) {
        capturedNotificationDao.deleteNotificationById(id)
    }

    suspend fun clearAllCapturedNotifications() {
        capturedNotificationDao.clearAll()
    }

    suspend fun markTransactionPaid(transactionId: Long, isPaid: Boolean) {
        val tx = transactionDao.getTransactionById(transactionId) ?: return
        val updated = tx.copy(
            isPaid = isPaid,
            paidAt = if (isPaid) System.currentTimeMillis() else null
        )
        transactionDao.updateTransaction(updated)
    }

    // Sync Logs
    val recentSyncLogs: Flow<List<SyncLog>> = syncLogDao.getRecentSyncLogs()

    suspend fun insertSyncLog(syncLog: SyncLog): Long {
        return syncLogDao.insertSyncLog(syncLog)
    }

    suspend fun clearSyncLogs() {
        syncLogDao.clearSyncLogs()
    }
}
