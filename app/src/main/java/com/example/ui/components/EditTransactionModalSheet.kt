package com.example.ui.components

import android.app.DatePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CreditCard
import com.example.data.model.Transaction
import com.example.data.model.TransactionType
import com.example.ui.theme.Emerald600
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.WarningAmber
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditTransactionModalSheet(
    transaction: Transaction,
    creditCards: List<CreditCard> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (Transaction) -> Unit,
    onSaveWithScope: (Transaction, com.example.data.repository.FinanceRepository.UpdateScope) -> Unit = { _, _ -> },
    onDelete: (Long) -> Unit,
    onDeleteWithScope: (Transaction, com.example.data.repository.FinanceRepository.UpdateScope) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember { mutableStateOf(transaction.title) }
    var amountText by remember { mutableStateOf(String.format(Locale.US, "%.2f", transaction.amount).replace('.', ',')) }
    var transactionType by remember { mutableStateOf(transaction.type) }
    var selectedCategory by remember { mutableStateOf(transaction.category) }
    var selectedPaymentMethod by remember { mutableStateOf(transaction.paymentMethod) }
    var selectedCreditCard by remember(creditCards) {
        mutableStateOf(creditCards.firstOrNull { it.id == transaction.cardId } ?: creditCards.firstOrNull())
    }
    var selectedDateMillis by remember { mutableLongStateOf(transaction.date) }
    var isPaid by remember { mutableStateOf(transaction.isPaid) }
    var dueDateMillis by remember { mutableLongStateOf(transaction.dueDate ?: transaction.date) }
    var hasDueDate by remember { mutableStateOf(transaction.dueDate != null || !transaction.isPaid) }
    var note by remember { mutableStateOf(transaction.note) }
    var showScopeUpdateDialog by remember { mutableStateOf(false) }
    var showScopeDeleteDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    val isGrouped = transaction.recurringGroupId != null || transaction.installmentGroupId != null

    val expenseCategories = remember {
        listOf(
            "Alimentação", "Moradia", "Transporte", "Saúde",
            "Educação", "Lazer", "Compras", "Contas e Serviços", "Investimentos", "Outros Gastos"
        )
    }
    val incomeCategories = remember {
        listOf(
            "Salário", "Investimentos", "Freelance/Extra", "Presente/Reembolso", "Outras Receitas"
        )
    }

    val activeCategories = if (transactionType == TransactionType.EXPENSE) expenseCategories else incomeCategories
    val paymentMethods = listOf("PIX", "Cartão de Crédito", "Cartão de Débito", "Boleto", "Dinheiro", "Outro")

    val parsedAmount = amountText.replace(',', '.').toDoubleOrNull() ?: 0.0
    val dateFormatter = remember { SimpleDateFormat("dd/MM/yyyy (EEE)", Locale("pt", "BR")) }
    val dueDateFormatter = remember { SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")) }
    val currencyFormatter = remember { NumberFormat.getCurrencyInstance(Locale("pt", "BR")) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Editar Lançamento",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (transaction.importedFromNotification) {
                        Text(
                            text = "✨ Capturado automaticamente via notificação",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (isGrouped) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Text(
                                text = if (transaction.recurringGroupId != null) "🔁 Despesa Recorrente" else "💳 Compra Parcelada (${transaction.installmentNumber}/${transaction.totalInstallments})",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            )
                        }
                    }
                }

                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Fechar")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Segmented Type Selector (Despesa / Receita)
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_segmented_type_selector")
            ) {
                SegmentedButton(
                    selected = transactionType == TransactionType.EXPENSE,
                    onClick = {
                        transactionType = TransactionType.EXPENSE
                        if (selectedCategory !in expenseCategories) {
                            selectedCategory = expenseCategories.first()
                        }
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = ExpenseRed.copy(alpha = 0.15f),
                        activeContentColor = ExpenseRed
                    )
                ) {
                    Text(text = "Despesa", fontWeight = FontWeight.Bold)
                }

                SegmentedButton(
                    selected = transactionType == TransactionType.INCOME,
                    onClick = {
                        transactionType = TransactionType.INCOME
                        if (selectedCategory !in incomeCategories) {
                            selectedCategory = incomeCategories.first()
                        }
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = IncomeGreen.copy(alpha = 0.15f),
                        activeContentColor = IncomeGreen
                    )
                ) {
                    Text(text = "Receita", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Amount Input Field
            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    val clean = input.filter { it.isDigit() || it == '.' || it == ',' }
                    amountText = clean
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_input_amount"),
                label = { Text("Valor (R$)") },
                prefix = {
                    Text(
                        "R$ ",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (transactionType == TransactionType.EXPENSE) ExpenseRed else IncomeGreen
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = if (transactionType == TransactionType.EXPENSE) ExpenseRed else IncomeGreen,
                    focusedLabelColor = if (transactionType == TransactionType.EXPENSE) ExpenseRed else IncomeGreen
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Description / Title Field
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_input_title"),
                label = { Text("Descrição / Título") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Payment Status / Due Date for Expenses
            if (transactionType == TransactionType.EXPENSE && selectedPaymentMethod != "Cartão de Crédito") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (!isPaid) WarningAmber.copy(alpha = 0.12f) else Emerald600.copy(alpha = 0.08f)
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (!isPaid) WarningAmber.copy(alpha = 0.4f) else Emerald600.copy(alpha = 0.3f)
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(if (!isPaid) WarningAmber.copy(alpha = 0.2f) else Emerald600.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (!isPaid) Icons.Default.PendingActions else Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = if (!isPaid) WarningAmber else Emerald600,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Column {
                                    Text(
                                        text = if (isPaid) "Despesa Paga / Liquidada" else "Dívida / Pendente a Pagar",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (isPaid) "Valor já debitado das contas" else "Consta em aberto no controle de dívidas",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Switch(
                                checked = isPaid,
                                onCheckedChange = { checked ->
                                    isPaid = checked
                                    if (!checked) {
                                        hasDueDate = true
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Emerald600,
                                    checkedTrackColor = Emerald600.copy(alpha = 0.3f)
                                )
                            )
                        }

                        // Due Date Picker (Data de Vencimento)
                        if (!isPaid || hasDueDate) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Data de Vencimento",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val cal = Calendar.getInstance().apply { timeInMillis = dueDateMillis }
                                        DatePickerDialog(
                                            context,
                                            { _, y, m, d ->
                                                val sel = Calendar.getInstance().apply { set(y, m, d, 23, 59, 59) }
                                                dueDateMillis = sel.timeInMillis
                                            },
                                            cal.get(Calendar.YEAR),
                                            cal.get(Calendar.MONTH),
                                            cal.get(Calendar.DAY_OF_MONTH)
                                        ).show()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Event,
                                            contentDescription = null,
                                            tint = WarningAmber,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Vence em: ${dueDateFormatter.format(Date(dueDateMillis))}",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Text(
                                        text = "Alterar Vencimento",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            // Transaction Date (Data do Lançamento / Compra)
            Text(
                text = "Data da Transação / Competência",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val cal = Calendar.getInstance().apply { timeInMillis = selectedDateMillis }
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                val selectedCal = Calendar.getInstance().apply {
                                    set(y, m, d, 12, 0, 0)
                                }
                                selectedDateMillis = selectedCal.timeInMillis
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = dateFormatter.format(Date(selectedDateMillis)),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Text(
                        text = "Alterar Data",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Categories Selector
            Text(
                text = "Categoria",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                activeCategories.forEach { category ->
                    val isSelected = selectedCategory == category
                    val catColor = CategoryHelper.getCategoryColor(category)
                    val catIcon = CategoryHelper.getCategoryIcon(category)

                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedCategory = category },
                        label = { Text(category, fontSize = 12.sp) },
                        leadingIcon = {
                            Icon(
                                imageVector = catIcon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (isSelected) catColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = catColor.copy(alpha = 0.15f),
                            selectedLabelColor = catColor
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Payment Method
            Text(
                text = "Forma de Pagamento",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                paymentMethods.forEach { method ->
                    val isSelected = selectedPaymentMethod == method
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedPaymentMethod = method },
                        label = { Text(method, fontSize = 12.sp) },
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            }

            // Credit card picker if payment method is Cartão de Crédito
            if (selectedPaymentMethod == "Cartão de Crédito" && creditCards.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Cartão Vinculado",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    creditCards.forEach { card ->
                        val isSelected = selectedCreditCard?.id == card.id
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedCreditCard = card },
                            label = { Text("${card.name} (${card.brand})", fontSize = 12.sp) },
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Note (Optional)
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Observações (opcional)") },
                shape = RoundedCornerShape(14.dp),
                maxLines = 3
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Action Buttons (Save & Delete)
            val isValid = title.isNotBlank() && parsedAmount > 0.0

            if (isGrouped) {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(20.dp))
                        Text(
                            text = "Este item faz parte de uma série. Ao salvar, você poderá escolher se a mudança afeta apenas este mês ou os próximos.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            Button(
                onClick = {
                    if (isValid) {
                        val isCC = selectedPaymentMethod == "Cartão de Crédito"
                        val finalIsPaid = if (transactionType == TransactionType.EXPENSE && isCC) true else isPaid
                        val finalDueDate = if (transactionType == TransactionType.EXPENSE && isCC) null else if (!finalIsPaid || hasDueDate) dueDateMillis else null
                        
                        val updated = transaction.copy(
                            title = title.trim(),
                            amount = parsedAmount,
                            type = transactionType,
                            category = selectedCategory,
                            date = selectedDateMillis,
                            paymentMethod = selectedPaymentMethod,
                            note = note.trim(),
                            cardId = if (isCC) selectedCreditCard?.id else null,
                            cardName = if (isCC) selectedCreditCard?.name else null,
                            isPaid = finalIsPaid,
                            dueDate = finalDueDate,
                            paidAt = if (finalIsPaid && transaction.paidAt == null) System.currentTimeMillis() else if (!finalIsPaid) null else transaction.paidAt
                        )

                        if (isGrouped) {
                            showScopeUpdateDialog = true
                        } else {
                            onSave(updated)
                            onDismiss()
                        }
                    }
                },
                enabled = isValid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("btn_save_edited_transaction"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (transactionType == TransactionType.EXPENSE) ExpenseRed else Emerald600
                )
            ) {
                Icon(imageVector = Icons.Default.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Salvar Alterações",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = { 
                    if (isGrouped) {
                        showScopeDeleteDialog = true
                    } else {
                        showDeleteConfirmDialog = true 
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("btn_delete_transaction"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = ExpenseRed
                ),
                border = BorderStroke(1.dp, ExpenseRed.copy(alpha = 0.5f))
            ) {
                Icon(imageVector = Icons.Default.Delete, contentDescription = null, tint = ExpenseRed)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Excluir Lançamento", color = ExpenseRed, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showScopeUpdateDialog) {
        val updated = transaction.copy(
            title = title.trim(),
            amount = parsedAmount,
            type = transactionType,
            category = selectedCategory,
            date = selectedDateMillis,
            paymentMethod = selectedPaymentMethod,
            note = note.trim(),
            cardId = if (selectedPaymentMethod == "Cartão de Crédito") selectedCreditCard?.id else null,
            cardName = if (selectedPaymentMethod == "Cartão de Crédito") selectedCreditCard?.name else null,
            isPaid = isPaid,
            dueDate = if (!isPaid || hasDueDate) dueDateMillis else null
        )

        AlertDialog(
            onDismissRequest = { showScopeUpdateDialog = false },
            title = { Text("Aplicar alterações a quais itens?", fontWeight = FontWeight.Bold) },
            text = { Text("Este item faz parte de uma série (recorrente ou parcelada). Como deseja salvar?") },
            confirmButton = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            onSaveWithScope(updated, com.example.data.repository.FinanceRepository.UpdateScope.SINGLE)
                            showScopeUpdateDialog = false
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald600)
                    ) {
                        Text("Apenas este item")
                    }
                    Button(
                        onClick = {
                            onSaveWithScope(updated, com.example.data.repository.FinanceRepository.UpdateScope.THIS_AND_FUTURE)
                            showScopeUpdateDialog = false
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Este e os próximos")
                    }
                    TextButton(
                        onClick = {
                            onSaveWithScope(updated, com.example.data.repository.FinanceRepository.UpdateScope.ALL)
                            showScopeUpdateDialog = false
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Todos os itens da série")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showScopeUpdateDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showScopeDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showScopeDeleteDialog = false },
            title = { Text("Excluir quais itens?", fontWeight = FontWeight.Bold) },
            icon = { Icon(Icons.Default.Delete, contentDescription = null, tint = ExpenseRed) },
            text = { Text("Deseja excluir apenas este item ou outros da mesma série?") },
            confirmButton = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            onDeleteWithScope(transaction, com.example.data.repository.FinanceRepository.UpdateScope.SINGLE)
                            showScopeDeleteDialog = false
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed)
                    ) {
                        Text("Apenas este")
                    }
                    Button(
                        onClick = {
                            onDeleteWithScope(transaction, com.example.data.repository.FinanceRepository.UpdateScope.THIS_AND_FUTURE)
                            showScopeDeleteDialog = false
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Este e os próximos")
                    }
                    TextButton(
                        onClick = {
                            onDeleteWithScope(transaction, com.example.data.repository.FinanceRepository.UpdateScope.ALL)
                            showScopeDeleteDialog = false
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Todos da série")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showScopeDeleteDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = ExpenseRed) },
            title = { Text("Excluir Lançamento?", fontWeight = FontWeight.Bold) },
            text = { Text("Deseja realmente remover \"${transaction.title}\" no valor de ${currencyFormatter.format(transaction.amount)}?") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        onDelete(transaction.id)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed)
                ) {
                    Text("Sim, Excluir", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
