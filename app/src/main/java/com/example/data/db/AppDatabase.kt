package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.CategoryBudget
import com.example.data.model.CapturedNotification
import com.example.data.model.CreditCard
import com.example.data.model.FinancialGoal
import com.example.data.model.GoalMovement
import com.example.data.model.PaymentBill
import com.example.data.model.RecurrenceType
import com.example.data.model.Transaction
import com.example.data.model.TransactionType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.UUID

class Converters {
    @TypeConverter
    fun fromTransactionType(type: TransactionType): String = type.name

    @TypeConverter
    fun toTransactionType(value: String): TransactionType = try {
        TransactionType.valueOf(value)
    } catch (e: Exception) {
        TransactionType.EXPENSE
    }

    @TypeConverter
    fun fromRecurrenceType(type: RecurrenceType): String = type.name

    @TypeConverter
    fun toRecurrenceType(value: String): RecurrenceType = try {
        RecurrenceType.valueOf(value)
    } catch (e: Exception) {
        RecurrenceType.MONTHLY
    }

    @TypeConverter
    fun fromSyncType(type: com.example.data.model.SyncType): String = type.name

    @TypeConverter
    fun toSyncType(value: String): com.example.data.model.SyncType = try {
        com.example.data.model.SyncType.valueOf(value)
    } catch (e: Exception) {
        com.example.data.model.SyncType.UPLOAD
    }

    @TypeConverter
    fun fromSyncStatus(status: com.example.data.model.SyncStatus): String = status.name

    @TypeConverter
    fun toSyncStatus(value: String): com.example.data.model.SyncStatus = try {
        com.example.data.model.SyncStatus.valueOf(value)
    } catch (e: Exception) {
        com.example.data.model.SyncStatus.SUCCESS
    }
}

@Database(
    entities = [
        Transaction::class,
        PaymentBill::class,
        CategoryBudget::class,
        CreditCard::class,
        FinancialGoal::class,
        GoalMovement::class,
        CapturedNotification::class,
        com.example.data.model.SyncLog::class
    ],
    version = 7,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun paymentBillDao(): PaymentBillDao
    abstract fun categoryBudgetDao(): CategoryBudgetDao
    abstract fun creditCardDao(): CreditCardDao
    abstract fun financialGoalDao(): FinancialGoalDao
    abstract fun goalMovementDao(): GoalMovementDao
    abstract fun capturedNotificationDao(): CapturedNotificationDao
    abstract fun syncLogDao(): SyncLogDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "financas_database"
                )
                .fallbackToDestructiveMigration()
                .addCallback(DatabaseCallback(scope))
                .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback(
            private val scope: CoroutineScope
        ) : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    scope.launch(Dispatchers.IO) {
                        populateInitialData(database)
                    }
                }
            }
        }

        suspend fun populateInitialData(db: AppDatabase) {
            // Dados fictícios removidos conforme solicitado pelo usuário. O banco de dados inicia vazio.
        }
    }
}
