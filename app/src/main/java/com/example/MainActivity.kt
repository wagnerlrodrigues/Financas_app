package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.FinancialGoal
import com.example.data.model.TransactionType
import com.example.ui.components.AddBillModalSheet
import com.example.ui.components.AddCreditCardModalSheet
import com.example.ui.components.AddGoalModalSheet
import com.example.ui.components.BackupModalSheet
import com.example.ui.components.GeminiAiAdvisorModalSheet
import com.example.ui.components.GoalDepositModalSheet
import com.example.ui.components.QuickAddTransactionSheet
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.BillsScreen
import com.example.ui.screens.CardsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.theme.Emerald600
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.FinanceViewModel

sealed class NavItem(
    val routeIndex: Int,
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    data object Home : NavItem(0, "Início", Icons.Filled.Dashboard, Icons.Outlined.Dashboard)
    @Suppress("DEPRECATION")
    data object Extrato : NavItem(1, "Extrato", Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong)
    data object Cartoes : NavItem(2, "Cartões", Icons.Filled.CreditCard, Icons.Outlined.CreditCard)
    data object Relatorios : NavItem(3, "Relatórios", Icons.Filled.BarChart, Icons.Outlined.BarChart)
    data object Contas : NavItem(4, "Contas", Icons.Filled.NotificationsActive, Icons.Filled.NotificationsNone)
}

class MainActivity : ComponentActivity() {

    private val viewModel: FinanceViewModel by viewModels()

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Handle navigation extra from notification if clicked
        val navTabExtra = intent.getStringExtra("EXTRA_NAV_TAB")
        if (navTabExtra == "BILLS") {
            viewModel.setSelectedTab(4)
        }

        com.example.service.BankingNotificationListenerService.ensureListenerConnected(this)

        setContent {
            MyApplicationTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                var showAddTransactionSheet by remember { mutableStateOf(value = false) }
                var transactionToEdit by remember { mutableStateOf<com.example.data.model.Transaction?>(null) }
                var addTransactionInitialType by remember { mutableStateOf(TransactionType.EXPENSE) }
                var showAddBillSheet by remember { mutableStateOf(false) }
                var showAddCardSheet by remember { mutableStateOf(false) }
                var showAddGoalSheet by remember { mutableStateOf(false) }
                var showGeminiAdvisorSheet by remember { mutableStateOf(false) }
                var showBackupSheet by remember { mutableStateOf(false) }
                var showNotificationHubSheet by remember { mutableStateOf(false) }
                var selectedGoalForDeposit by remember { mutableStateOf<FinancialGoal?>(null) }

                val navItems = remember {
                    listOf(
                        NavItem.Home,
                        NavItem.Extrato,
                        NavItem.Cartoes,
                        NavItem.Relatorios,
                        NavItem.Contas
                    )
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    topBar = {
                        TopAppBar(
                            title = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Emerald600),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AccountBalanceWallet,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = "Finanças Pessoais",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 19.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { showNotificationHubSheet = true },
                                    modifier = Modifier.testTag("btn_top_notifications")
                                ) {
                                    val pendingCount = uiState.capturedNotificationsCount
                                    if (pendingCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(containerColor = ExpenseRed) {
                                                    Text(
                                                        text = if (pendingCount > 99) "99+" else pendingCount.toString(),
                                                        color = Color.White,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.NotificationsActive,
                                                contentDescription = "Leitor de Notificações Bancárias",
                                                tint = Emerald600
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.NotificationsNone,
                                            contentDescription = "Leitor de Notificações Bancárias",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { showGeminiAdvisorSheet = true },
                                    modifier = Modifier.testTag("btn_top_gemini_advisor")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = "Consultor Gemini IA",
                                        tint = Color(0xFF4F46E5)
                                    )
                                }
                                IconButton(
                                    onClick = { showBackupSheet = true },
                                    modifier = Modifier.testTag("btn_top_backup")
                                ) {
                                    if (uiState.currentUser != null) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(Emerald600.copy(alpha = 0.2f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = uiState.currentUser?.username?.firstOrNull()?.toString() ?: "U",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = Emerald600
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Storage,
                                            contentDescription = "Backup & Armazenamento",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        )
                    },
                    bottomBar = {
                        NavigationBar(
                            modifier = Modifier
                                .navigationBarsPadding()
                                .testTag("bottom_nav_bar"),
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 6.dp
                        ) {
                            navItems.forEach { item ->
                                val isSelected = uiState.selectedTab == item.routeIndex
                                NavigationBarItem(
                                    selected = isSelected,
                                    onClick = { viewModel.setSelectedTab(item.routeIndex) },
                                    icon = {
                                        if ((item == NavItem.Contas) && (uiState.dueSoonBillsCount > 0)) {
                                            BadgedBox(
                                                badge = {
                                                    Badge(containerColor = ExpenseRed) {
                                                        Text(uiState.dueSoonBillsCount.toString())
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                                    contentDescription = item.title
                                                )
                                            }
                                        } else {
                                            Icon(
                                                imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = item.title
                                            )
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                fontSize = 10.sp
                                            )
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Emerald600,
                                        selectedTextColor = Emerald600,
                                        indicatorColor = Emerald600.copy(alpha = 0.15f)
                                    )
                                )
                            }
                        }
                    },
                    floatingActionButton = {
                        ExtendedFloatingActionButton(
                            onClick = {
                                when (uiState.selectedTab) {
                                    2 -> showAddCardSheet = true
                                    4 -> showAddBillSheet = true
                                    else -> {
                                        addTransactionInitialType = TransactionType.EXPENSE
                                        showAddTransactionSheet = true
                                    }
                                }
                            },
                            modifier = Modifier.testTag("fab_add_main"),
                            containerColor = Emerald600,
                            contentColor = Color.White
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            val fabText = when (uiState.selectedTab) {
                                2 -> "Novo Cartão"
                                4 -> "Nova Conta"
                                else -> "Novo Registro"
                            }
                            Text(
                                text = fabText,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (uiState.selectedTab) {
                            0 -> HomeScreen(
                                uiState = uiState,
                                onPrevMonth = { viewModel.prevMonth() },
                                onNextMonth = { viewModel.nextMonth() },
                                onSelectMonth = { year, monthIndex -> viewModel.selectMonth(year, monthIndex) },
                                onOpenAddTransaction = { type ->
                                    addTransactionInitialType = type
                                    showAddTransactionSheet = true
                                },
                                onOpenAddBill = { showAddBillSheet = true },
                                onAddGoalClick = { showAddGoalSheet = true },
                                onGoalClick = { goal -> selectedGoalForDeposit = goal },
                                onNavigateToTab = { tab -> viewModel.setSelectedTab(tab) },
                                onDeleteTransaction = { tx -> viewModel.deleteTransaction(tx.id) },
                                onEditTransaction = { tx -> transactionToEdit = tx },
                                onToggleTransactionPaid = { tx -> viewModel.toggleTransactionPaid(tx) },
                                onOpenGeminiAdvisor = { showGeminiAdvisorSheet = true },
                                onOpenBackup = { showBackupSheet = true },
                                onOpenNotificationHub = { showNotificationHubSheet = true }
                            )

                            1 -> TransactionsScreen(
                                uiState = uiState,
                                onSearchQueryChange = { q -> viewModel.setSearchQuery(q) },
                                onFilterTypeChange = { t -> viewModel.setFilterType(t) },
                                onFilterCategoryChange = { c -> viewModel.setFilterCategory(c) },
                                onFilterCardChange = { cardId -> viewModel.setFilterCardId(cardId) },
                                onFilterPaidChange = { p -> viewModel.setFilterPaidStatus(p) },
                                onPrevMonth = { viewModel.prevMonth() },
                                onNextMonth = { viewModel.nextMonth() },
                                onDeleteTransaction = { tx -> viewModel.deleteTransaction(tx.id) },
                                onEditTransaction = { tx -> transactionToEdit = tx },
                                onTogglePaid = { tx -> viewModel.toggleTransactionPaid(tx) }
                            )

                            2 -> CardsScreen(
                                viewModel = viewModel,
                                uiState = uiState,
                                paddingValues = PaddingValues(0.dp),
                                onPrevMonth = { viewModel.prevMonth() },
                                onNextMonth = { viewModel.nextMonth() },
                                onEditTransaction = { tx -> transactionToEdit = tx },
                                onNavigateToCardHistory = { cardId ->
                                    viewModel.setFilterCardId(cardId)
                                    viewModel.setSelectedTab(1)
                                }
                            )

                            3 -> AnalyticsScreen(
                                uiState = uiState,
                                onPrevMonth = { viewModel.prevMonth() },
                                onNextMonth = { viewModel.nextMonth() },
                                onSelectMonth = { year, monthIndex -> viewModel.selectMonth(year, monthIndex) },
                                onEditTransaction = { tx -> transactionToEdit = tx }
                            )

                            4 -> BillsScreen(
                                uiState = uiState,
                                onTogglePaid = { bill -> viewModel.toggleBillPaid(bill) },
                                onDeleteBill = { bill -> viewModel.deleteBill(bill) },
                                onOpenAddBill = { showAddBillSheet = true },
                                onTestNotification = { viewModel.triggerTestNotification() },
                                onPrevMonth = { viewModel.prevMonth() },
                                onNextMonth = { viewModel.nextMonth() },
                                onToggleTransactionPaid = { tx -> viewModel.toggleTransactionPaid(tx) },
                                onEditTransaction = { tx -> transactionToEdit = tx },
                                onOpenNotificationHub = { showNotificationHubSheet = true }
                            )
                        }
                    }

                    // Quick Add Transaction Sheet Modal
                    if (showAddTransactionSheet) {
                        QuickAddTransactionSheet(
                            creditCards = uiState.creditCards,
                            initialType = addTransactionInitialType,
                            onDismiss = { showAddTransactionSheet = false },
                            onSave = { title, amount, type, category, date, method, note, cardId, cardName, totalInstallments, isRecurring, recurrenceFrequency, isInfiniteRecurring, recurrenceCount, dueDate, isPaid ->
                                viewModel.addTransaction(
                                    title = title,
                                    amount = amount,
                                    type = type,
                                    category = category,
                                    date = date,
                                    paymentMethod = method,
                                    note = note,
                                    cardId = cardId,
                                    cardName = cardName,
                                    totalInstallments = totalInstallments,
                                    isRecurring = isRecurring,
                                    recurrenceFrequency = recurrenceFrequency,
                                    isInfiniteRecurring = isInfiniteRecurring,
                                    recurrenceCount = recurrenceCount,
                                    dueDate = dueDate,
                                    isPaid = isPaid
                                )
                            }
                        )
                    }

                    if (transactionToEdit != null) {
                        com.example.ui.components.EditTransactionModalSheet(
                            transaction = transactionToEdit!!,
                            creditCards = uiState.creditCards,
                            onDismiss = { transactionToEdit = null },
                            onSave = { updated ->
                                viewModel.updateTransaction(updated)
                                transactionToEdit = null
                            },
                            onSaveWithScope = { updated, scope ->
                                viewModel.updateTransactionWithScope(updated, scope)
                                transactionToEdit = null
                            },
                            onDelete = { id ->
                                viewModel.deleteTransaction(id)
                                transactionToEdit = null
                            },
                            onDeleteWithScope = { tx, scope ->
                                viewModel.deleteTransactionWithScope(tx, scope)
                                transactionToEdit = null
                            }
                        )
                    }

                    // Add Bill & Reminder Sheet Modal
                    if (showAddBillSheet) {
                        AddBillModalSheet(
                            onDismiss = { showAddBillSheet = false },
                            onSave = { title, amount, dueDate, category, notificationEnabled, reminderDays, barcode, notes ->
                                viewModel.addBill(
                                    title = title,
                                    amount = amount,
                                    dueDate = dueDate,
                                    category = category,
                                    notificationEnabled = notificationEnabled,
                                    reminderDaysBefore = reminderDays,
                                    barcodeOrPixKey = barcode,
                                    notes = notes
                                )
                            }
                        )
                    }

                    // Add Credit Card Modal
                    if (showAddCardSheet) {
                        AddCreditCardModalSheet(
                            onDismiss = { showAddCardSheet = false },
                            onSave = { name, brand, limit, closingDay, dueDay, colorHex, lastFour ->
                                viewModel.addCreditCard(
                                    name = name,
                                    brand = brand,
                                    cardLimit = limit,
                                    closingDay = closingDay,
                                    dueDay = dueDay,
                                    colorHex = colorHex,
                                    lastFourDigits = lastFour
                                )
                                showAddCardSheet = false
                            }
                        )
                    }

                    // Add Goal Modal
                    if (showAddGoalSheet) {
                        AddGoalModalSheet(
                            onDismiss = { showAddGoalSheet = false },
                            onSave = { title, targetAmount, currentAmount, targetDate, category, colorHex, notes ->
                                viewModel.addFinancialGoal(
                                    title = title,
                                    targetAmount = targetAmount,
                                    currentAmount = currentAmount,
                                    targetDate = targetDate,
                                    category = category,
                                    colorHex = colorHex,
                                    notes = notes
                                )
                            }
                        )
                    }

                    // Goal Deposit / Withdraw / Management Modal
                    selectedGoalForDeposit?.let { goal ->
                        GoalDepositModalSheet(
                            goal = goal,
                            movementsFlow = viewModel.getGoalMovements(goal.id),
                            onDismiss = { selectedGoalForDeposit = null },
                            onConfirmDepositWithdraw = { isDeposit, amount ->
                                if (isDeposit) {
                                    viewModel.depositToGoal(goal.id, amount)
                                } else {
                                    viewModel.withdrawFromGoal(goal.id, amount)
                                }
                            },
                            onCompleteGoal = { goalId ->
                                viewModel.completeFinancialGoal(goalId)
                            },
                            onReopenGoal = { goalId ->
                                viewModel.reopenFinancialGoal(goalId)
                            },
                            onDeleteGoal = { goalToDelete ->
                                viewModel.deleteFinancialGoal(goalToDelete)
                            }
                        )
                    }

                    // Gemini AI Advisor Sheet Modal
                    if (showGeminiAdvisorSheet) {
                        GeminiAiAdvisorModalSheet(
                            viewModel = viewModel,
                            uiState = uiState,
                            onDismiss = { showGeminiAdvisorSheet = false }
                        )
                    }

                    // Backup & Storage Sheet Modal
                    if (showBackupSheet) {
                        val pickFileLauncher = rememberLauncherForActivityResult(
                            ActivityResultContracts.GetContent()
                        ) { uri ->
                            uri?.let {
                                viewModel.restoreBackupFromUri(it) { _, msg ->
                                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_LONG).show()
                                }
                            }
                        }

                        BackupModalSheet(
                            viewModel = viewModel,
                            uiState = uiState,
                            onDismiss = { showBackupSheet = false },
                            onPickBackupFile = {
                                pickFileLauncher.launch("application/json")
                            }
                        )
                    }

                    // Bank Notification Hub Modal
                    if (showNotificationHubSheet) {
                        com.example.ui.components.BankNotificationHubSheet(
                            pendingNotifications = uiState.pendingCapturedNotifications,
                            allNotifications = uiState.allCapturedNotifications,
                            processedNotifications = uiState.processedCapturedNotifications,
                            unpaidExpenses = uiState.unpaidExpenses,
                            creditCards = uiState.creditCards,
                            onDismiss = { showNotificationHubSheet = false },
                            onApproveQuickNotification = { notification ->
                                viewModel.approveAndSaveCapturedNotification(notification)
                            },
                            onSaveCustomTransaction = { notification, title, amount, type, category, paymentMethod, date, cardId, cardName, note, isPaid ->
                                viewModel.saveNotificationAsTransaction(
                                    notification = notification,
                                    title = title,
                                    amount = amount,
                                    type = type,
                                    category = category,
                                    paymentMethod = paymentMethod,
                                    date = date,
                                    cardId = cardId,
                                    cardName = cardName,
                                    note = note,
                                    isPaid = isPaid
                                )
                            },
                            onParseWithAi = { notification, onComplete ->
                                viewModel.parseNotificationWithAi(notification, onComplete)
                            },
                            onDismissNotification = { id ->
                                viewModel.dismissCapturedNotification(id)
                            },
                            onClearAll = {
                                viewModel.clearAllCapturedNotifications()
                            },
                            onSimulate = { bank, merchant, amount, method, cardDigits, category, isExpense, rawTitle, rawText ->
                                viewModel.simulateBankNotification(
                                    bankName = bank,
                                    merchant = merchant,
                                    amount = amount,
                                    paymentMethod = method,
                                    cardDigits = cardDigits,
                                    category = category,
                                    isExpense = isExpense,
                                    rawTitle = rawTitle,
                                    rawText = rawText
                                )
                            },
                            onMarkAsPaid = { id, isPaid ->
                                viewModel.markTransactionPaid(id, isPaid)
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        com.example.service.BankingNotificationListenerService.ensureListenerConnected(this)
    }
}

