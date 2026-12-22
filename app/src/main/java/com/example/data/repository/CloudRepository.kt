package com.example.data.repository

import com.example.data.model.CreditCard
import com.example.data.model.FinancialGoal
import com.example.data.model.PaymentBill
import com.example.data.model.Transaction
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class CloudRepository {
    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private val userId: String?
        get() = auth.currentUser?.uid

    private fun userDoc() = userId?.let { firestore.collection("users").document(it) }

    suspend fun syncTransaction(transaction: Transaction) {
        val userDoc = userDoc() ?: return
        val data = hashMapOf(
            "title" to transaction.title,
            "amount" to transaction.amount,
            "type" to transaction.type.name,
            "category" to transaction.category,
            "date" to transaction.date,
            "note" to transaction.note,
            "paymentMethod" to transaction.paymentMethod,
            "cardId" to transaction.cardId,
            "cardName" to transaction.cardName,
            "installmentNumber" to transaction.installmentNumber,
            "totalInstallments" to transaction.totalInstallments,
            "installmentGroupId" to transaction.installmentGroupId,
            "isRecurring" to transaction.isRecurring,
            "recurrenceFrequency" to transaction.recurrenceFrequency,
            "recurringGroupId" to transaction.recurringGroupId,
            "dueDate" to transaction.dueDate,
            "isPaid" to transaction.isPaid,
            "paidAt" to transaction.paidAt,
            "localId" to transaction.id,
            "originalDate" to transaction.originalDate,
            "billId" to transaction.billId,
        )
        userDoc.collection("transactions").document(transaction.id.toString()).set(data).await()
    }

    suspend fun deleteTransaction(transactionId: Long) {
        val userDoc = userDoc() ?: return
        userDoc.collection("transactions").document(transactionId.toString()).delete().await()
    }

    suspend fun syncGoal(goal: FinancialGoal) {
        val userDoc = userDoc() ?: return
        val data = hashMapOf(
            "title" to goal.title,
            "targetAmount" to goal.targetAmount,
            "currentAmount" to goal.currentAmount,
            "targetDate" to goal.targetDate,
            "isCompleted" to goal.isCompleted,
            "completedAt" to goal.completedAt,
            "category" to goal.category,
            "colorHex" to goal.colorHex,
            "iconName" to goal.iconName,
            "notes" to goal.notes,
            "localId" to goal.id
        )
        userDoc.collection("goals").document(goal.id.toString()).set(data).await()
    }

    suspend fun syncGoalMovement(movement: com.example.data.model.GoalMovement) {
        val userDoc = userDoc() ?: return
        val data = hashMapOf(
            "goalId" to movement.goalId,
            "goalTitle" to movement.goalTitle,
            "amount" to movement.amount,
            "isDeposit" to movement.isDeposit,
            "timestamp" to movement.timestamp,
            "note" to movement.note,
            "localId" to movement.id
        )
        userDoc.collection("goal_movements").document(movement.id.toString()).set(data).await()
    }

    suspend fun syncBudget(budget: com.example.data.model.CategoryBudget) {
        val userDoc = userDoc() ?: return
        val data = hashMapOf(
            "category" to budget.category,
            "monthlyLimit" to budget.monthlyLimit
        )
        userDoc.collection("budgets").document(budget.category).set(data).await()
    }

    suspend fun deleteGoal(goalId: Long) {
        val userDoc = userDoc() ?: return
        userDoc.collection("goals").document(goalId.toString()).delete().await()
    }

    suspend fun syncCard(card: CreditCard) {
        val userDoc = userDoc() ?: return
        val data = hashMapOf(
            "name" to card.name,
            "brand" to card.brand,
            "cardLimit" to card.cardLimit,
            "closingDay" to card.closingDay,
            "dueDay" to card.dueDay,
            "colorHex" to card.colorHex,
            "lastFourDigits" to card.lastFourDigits,
            "localId" to card.id
        )
        userDoc.collection("cards").document(card.id.toString()).set(data).await()
    }

    suspend fun deleteCard(cardId: Long) {
        val userDoc = userDoc() ?: return
        userDoc.collection("cards").document(cardId.toString()).delete().await()
    }

    suspend fun syncBill(bill: PaymentBill) {
        val userDoc = userDoc() ?: return
        val data = hashMapOf(
            "title" to bill.title,
            "amount" to bill.amount,
            "dueDate" to bill.dueDate,
            "isPaid" to bill.isPaid,
            "paidDate" to bill.paidDate,
            "category" to bill.category,
            "notificationEnabled" to bill.notificationEnabled,
            "reminderDaysBefore" to bill.reminderDaysBefore,
            "barcodeOrPixKey" to bill.barcodeOrPixKey,
            "notes" to bill.notes,
            "localId" to bill.id
        )
        userDoc.collection("bills").document(bill.id.toString()).set(data).await()
    }

    suspend fun deleteBill(billId: Long) {
        val userDoc = userDoc() ?: return
        userDoc.collection("bills").document(billId.toString()).delete().await()
    }

    suspend fun fetchAllTransactions(): List<Transaction> {
        val userDoc = userDoc() ?: return emptyList()
        return try {
            val snapshot = userDoc.collection("transactions").get().await()
            snapshot.documents.mapNotNull { doc ->
                val typeStr = doc.getString("type") ?: "EXPENSE"
                Transaction(
                    id = doc.getLong("localId") ?: 0L,
                    title = doc.getString("title") ?: "",
                    amount = doc.getDouble("amount") ?: 0.0,
                    type = com.example.data.model.TransactionType.valueOf(typeStr),
                    category = doc.getString("category") ?: "",
                    date = doc.getLong("date") ?: System.currentTimeMillis(),
                    note = doc.getString("note") ?: "",
                    paymentMethod = doc.getString("paymentMethod") ?: "PIX",
                    cardId = doc.getLong("cardId"),
                    cardName = doc.getString("cardName"),
                    installmentNumber = doc.getLong("installmentNumber")?.toInt() ?: 1,
                    totalInstallments = doc.getLong("totalInstallments")?.toInt() ?: 1,
                    installmentGroupId = doc.getString("installmentGroupId"),
                    isRecurring = doc.getBoolean("isRecurring") ?: false,
                    recurrenceFrequency = doc.getString("recurrenceFrequency") ?: "MONTHLY",
                    recurringGroupId = doc.getString("recurringGroupId"),
                    dueDate = doc.getLong("dueDate"),
                    isPaid = doc.getBoolean("isPaid") ?: true,
                    paidAt = doc.getLong("paidAt"),
                    originalDate = doc.getLong("originalDate"),
                    billId = doc.getLong("billId")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun fetchAllCards(): List<CreditCard> {
        val userDoc = userDoc() ?: return emptyList()
        return try {
            val snapshot = userDoc.collection("cards").get().await()
            snapshot.documents.mapNotNull { doc ->
                CreditCard(
                    id = doc.getLong("localId") ?: 0L,
                    name = doc.getString("name") ?: "",
                    brand = doc.getString("brand") ?: "",
                    cardLimit = doc.getDouble("cardLimit") ?: 0.0,
                    closingDay = doc.getLong("closingDay")?.toInt() ?: 1,
                    dueDay = doc.getLong("dueDay")?.toInt() ?: 10,
                    colorHex = doc.getString("colorHex") ?: "#CCCCCC",
                    lastFourDigits = doc.getString("lastFourDigits") ?: ""
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun fetchAllBills(): List<PaymentBill> {
        val userDoc = userDoc() ?: return emptyList()
        return try {
            val snapshot = userDoc.collection("bills").get().await()
            snapshot.documents.mapNotNull { doc ->
                PaymentBill(
                    id = doc.getLong("localId") ?: 0L,
                    title = doc.getString("title") ?: "",
                    amount = doc.getDouble("amount") ?: 0.0,
                    dueDate = doc.getLong("dueDate") ?: System.currentTimeMillis(),
                    isPaid = doc.getBoolean("isPaid") ?: false,
                    paidDate = doc.getLong("paidDate"),
                    category = doc.getString("category") ?: "",
                    notificationEnabled = doc.getBoolean("notificationEnabled") ?: false,
                    reminderDaysBefore = doc.getLong("reminderDaysBefore")?.toInt() ?: 1,
                    barcodeOrPixKey = doc.getString("barcodeOrPixKey") ?: "",
                    notes = doc.getString("notes") ?: ""
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun fetchAllGoals(): List<FinancialGoal> {
        val userDoc = userDoc() ?: return emptyList()
        return try {
            val snapshot = userDoc.collection("goals").get().await()
            snapshot.documents.mapNotNull { doc ->
                FinancialGoal(
                    id = doc.getLong("localId") ?: 0L,
                    title = doc.getString("title") ?: "",
                    targetAmount = doc.getDouble("targetAmount") ?: 0.0,
                    currentAmount = doc.getDouble("currentAmount") ?: 0.0,
                    targetDate = doc.getLong("targetDate"),
                    isCompleted = doc.getBoolean("isCompleted") ?: false,
                    completedAt = doc.getLong("completedAt"),
                    category = doc.getString("category") ?: "Geral",
                    colorHex = doc.getString("colorHex") ?: "#10B981",
                    iconName = doc.getString("iconName") ?: "savings",
                    notes = doc.getString("notes") ?: ""
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun fetchAllGoalMovements(): List<com.example.data.model.GoalMovement> {
        val userDoc = userDoc() ?: return emptyList()
        return try {
            val snapshot = userDoc.collection("goal_movements").get().await()
            snapshot.documents.mapNotNull { doc ->
                com.example.data.model.GoalMovement(
                    id = doc.getLong("localId") ?: 0L,
                    goalId = doc.getLong("goalId") ?: 0L,
                    goalTitle = doc.getString("goalTitle") ?: "",
                    amount = doc.getDouble("amount") ?: 0.0,
                    isDeposit = doc.getBoolean("isDeposit") ?: true,
                    timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis(),
                    note = doc.getString("note") ?: ""
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun fetchAllBudgets(): List<com.example.data.model.CategoryBudget> {
        val userDoc = userDoc() ?: return emptyList()
        return try {
            val snapshot = userDoc.collection("budgets").get().await()
            snapshot.documents.mapNotNull { doc ->
                com.example.data.model.CategoryBudget(
                    category = doc.getString("category") ?: "",
                    monthlyLimit = doc.getDouble("monthlyLimit") ?: 0.0
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
