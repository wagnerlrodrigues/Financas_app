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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PendingActions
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CreditCard
import com.example.data.model.TransactionType
import com.example.ui.theme.Emerald600
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.WarningAmber
import com.example.util.CardInvoiceCalculator
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickAddTransactionSheet(
    creditCards: List<CreditCard> = emptyList(),
    initialType: TransactionType = TransactionType.EXPENSE,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        amount: Double,
        type: TransactionType,
        category: String,
        date: Long,
        paymentMethod: String,
        note: String,
        cardId: Long?,
        cardName: String?,
        totalInstallments: Int,
        isRecurring: Boolean,
        recurrenceFrequency: String,
        isInfiniteRecurring: Boolean,
        recurrenceCount: Int,
        dueDate: Long?,
        isPaid: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var transactionType by remember { mutableStateOf(initialType) }
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var selectedPaymentMethod by remember { mutableStateOf("PIX") }
    var selectedCreditCard by remember(creditCards) { mutableStateOf(creditCards.firstOrNull()) }
    var totalInstallments by remember { mutableIntStateOf(1) }
    var isRecurring by remember { mutableStateOf(false) }
    var recurrenceFrequency by remember { mutableStateOf("MONTHLY") }
    var isInfiniteRecurring by remember { mutableStateOf(true) }
    var recurrenceCount by remember { mutableIntStateOf(12) }
    var selectedDateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var isPaid by remember(transactionType) { mutableStateOf(transactionType == TransactionType.INCOME) }
    var dueDateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var hasDueDate by remember { mutableStateOf(false) }
    var isTotalAmountMode by remember { mutableStateOf(true) }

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
    var selectedCategory by remember(transactionType) { mutableStateOf(activeCategories.first()) }

    val paymentMethods = listOf("PIX", "Cartão de Crédito", "Cartão de Débito", "Boleto", "Dinheiro")

    val parsedAmount = amountText.replace(',', '.').toDoubleOrNull() ?: 0.0
    val currencyFormatter = remember { NumberFormat.getCurrencyInstance(Locale("pt", "BR")) }
    val dateFormatter = remember { SimpleDateFormat("dd/MM/yyyy (EEE)", Locale("pt", "BR")) }
    val dueDateFormatter = remember { SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")) }
    val monthNameFormatter = remember { SimpleDateFormat("MMMM", Locale("pt", "BR")) }

    // Date calculation helper
    val txCalendar = Calendar.getInstance().apply { timeInMillis = selectedDateMillis }
    val txDayOfMonth = txCalendar.get(Calendar.DAY_OF_MONTH)

    // Check if after closing day for selected credit card
    val isAfterClosingDay = selectedPaymentMethod == "Cartão de Crédito" &&
            selectedCreditCard != null &&
            txDayOfMonth >= selectedCreditCard!!.closingDay

    val nextMonthName = remember(selectedDateMillis) {
        val nextCal = Calendar.getInstance().apply {
            timeInMillis = selectedDateMillis
            add(Calendar.MONTH, 1)
        }
        monthNameFormatter.format(nextCal.time)
    }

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
                Text(
                    text = "Nova Transação",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Fechar")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Segmented Type Selector (Despesa / Receita)
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("segmented_type_selector")
            ) {
                SegmentedButton(
                    selected = transactionType == TransactionType.EXPENSE,
                    onClick = {
                        transactionType = TransactionType.EXPENSE
                        selectedCategory = expenseCategories.first()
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
                        selectedCategory = incomeCategories.first()
                        if (selectedPaymentMethod == "Cartão de Crédito") {
                            selectedPaymentMethod = "PIX"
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

            // 1. Categories Selector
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

            // 2. Payment Method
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
                        onClick = {
                            selectedPaymentMethod = method
                            if (method != "Cartão de Crédito") {
                                totalInstallments = 1
                            }
                        },
                        label = { Text(method, fontSize = 12.sp) },
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            }

            // If Credit Card is selected: show Card Selection
            if (selectedPaymentMethod == "Cartão de Crédito") {
                Spacer(modifier = Modifier.height(16.dp))

                // Card Selection
                Text(
                    text = "Selecione o Cartão de Crédito",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))

                if (creditCards.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "Nenhum cartão cadastrado ainda. A transação será registrada como Cartão de Crédito geral.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        creditCards.forEach { card ->
                            val isSelected = selectedCreditCard?.id == card.id
                            val cardColor = try {
                                Color(android.graphics.Color.parseColor(card.colorHex))
                            } catch (e: Exception) {
                                Emerald600
                            }

                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedCreditCard = card },
                                label = {
                                    Text(
                                        "${card.name} (${card.brand})",
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(cardColor)
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = cardColor.copy(alpha = 0.15f),
                                    selectedLabelColor = cardColor
                                )
                            )
                        }
                    }
                }

                // Credit Card Closing Day & Invoice Competency Notice
                if (selectedCreditCard != null) {
                    val card = selectedCreditCard!!
                    val invoiceInfo = CardInvoiceCalculator.getInvoiceExplanation(selectedDateMillis, card)
                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (invoiceInfo.isBestDayToBuy) Color(0xFFECFDF5) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(
                            1.dp,
                            if (invoiceInfo.isBestDayToBuy) Emerald600.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (invoiceInfo.isBestDayToBuy) Icons.Default.Info else Icons.Default.CreditCard,
                                contentDescription = null,
                                tint = if (invoiceInfo.isBestDayToBuy) Emerald600 else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Fatura Prevista: ${invoiceInfo.invoiceLabel}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (invoiceInfo.isBestDayToBuy) Emerald600 else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (invoiceInfo.isBestDayToBuy) {
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = Emerald600.copy(alpha = 0.15f)
                                        ) {
                                            Text(
                                                text = "Melhor Dia!",
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Emerald600,
                                                fontSize = 10.sp
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = if (invoiceInfo.isBestDayToBuy)
                                        "Compra a partir do fechamento (dia ${card.closingDay}). Entra na Fatura de ${invoiceInfo.invoiceLabel} com vencimento em ${invoiceInfo.dueDateFormatted} (+30 dias para pagar)."
                                    else
                                        "Compra antes do fechamento (dia ${card.closingDay}). Entra na Fatura de ${invoiceInfo.invoiceLabel} com vencimento em ${invoiceInfo.dueDateFormatted}.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else if (transactionType == TransactionType.EXPENSE) {
                // Payment Status / Due Date for Expenses (non-Credit Card)
                Spacer(modifier = Modifier.height(16.dp))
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
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 3. Amount Input Field
            if (selectedPaymentMethod == "Cartão de Crédito" && totalInstallments > 1) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                ) {
                    SegmentedButton(
                        selected = isTotalAmountMode,
                        onClick = { isTotalAmountMode = true },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        Text("Valor Total", style = MaterialTheme.typography.labelSmall)
                    }
                    SegmentedButton(
                        selected = !isTotalAmountMode,
                        onClick = { isTotalAmountMode = false },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) {
                        Text("Valor da Parcela", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    val clean = input.filter { it.isDigit() || it == '.' || it == ',' }
                    amountText = clean
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_transaction_amount"),
                label = { 
                    val labelText = when {
                        selectedPaymentMethod == "Cartão de Crédito" && totalInstallments > 1 -> {
                            if (isTotalAmountMode) "Valor Total da Compra (R$)" else "Valor de Cada Parcela (R$)"
                        }
                        else -> "Valor (R$)"
                    }
                    Text(labelText) 
                },
                placeholder = { Text("0,00") },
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

            // If Installments: show Installment Options
            if (selectedPaymentMethod == "Cartão de Crédito" && !isRecurring) {
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Parcelamento",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (totalInstallments == 1) "À vista (1x)" else "${totalInstallments} parcelas",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { if (totalInstallments > 1) totalInstallments-- },
                            enabled = totalInstallments > 1,
                            modifier = Modifier
                                .size(36.dp)
                                .background(MaterialTheme.colorScheme.surface, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = "Diminuir parcelas",
                                tint = if (totalInstallments > 1) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Text(
                            text = totalInstallments.toString(),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.widthIn(min = 32.dp),
                            textAlign = TextAlign.Center
                        )

                        IconButton(
                            onClick = { if (totalInstallments < 60) totalInstallments++ },
                            enabled = totalInstallments < 60,
                            modifier = Modifier
                                .size(36.dp)
                                .background(MaterialTheme.colorScheme.surface, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Aumentar parcelas",
                                tint = if (totalInstallments < 60) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                if (totalInstallments > 1 && parsedAmount > 0) {
                    val perInstallment = if (isTotalAmountMode) parsedAmount / totalInstallments else parsedAmount
                    val totalValue = if (isTotalAmountMode) parsedAmount else parsedAmount * totalInstallments
                    
                    val calEnd = Calendar.getInstance().apply { 
                        timeInMillis = selectedDateMillis 
                        if (selectedCreditCard != null && txDayOfMonth >= selectedCreditCard!!.closingDay) {
                            add(Calendar.MONTH, 1)
                        }
                        add(Calendar.MONTH, totalInstallments - 1)
                    }
                    val endDateStr = SimpleDateFormat("MMMM/yyyy", Locale("pt", "BR")).format(calEnd.time)

                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Resumo do Parcelamento", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                Text("${totalInstallments}x de ${currencyFormatter.format(perInstallment)}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
                            }
                            Text("Valor Total: ${currencyFormatter.format(totalValue)}", style = MaterialTheme.typography.bodySmall)
                            Text("Última parcela em: ${endDateStr.replaceFirstChar { it.uppercase() }}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 4. Description / Title Field
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_transaction_title"),
                label = { Text("Descrição / Título") },
                placeholder = {
                    Text(
                        if (transactionType == TransactionType.EXPENSE)
                            "Ex: Supermercado, Netflix, Combustível"
                        else
                            "Ex: Salário, Freelance"
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 5. Transaction Date Selector
            Text(
                text = "Data da Transação",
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
                        text = "Alterar",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Quick Date selection chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val todayCal = Calendar.getInstance()
                val isToday = txCalendar.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
                        txCalendar.get(Calendar.DAY_OF_YEAR) == todayCal.get(Calendar.DAY_OF_YEAR)

                val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
                val isYesterday = txCalendar.get(Calendar.YEAR) == yesterdayCal.get(Calendar.YEAR) &&
                        txCalendar.get(Calendar.DAY_OF_YEAR) == yesterdayCal.get(Calendar.DAY_OF_YEAR)

                FilterChip(
                    selected = isToday,
                    onClick = { selectedDateMillis = System.currentTimeMillis() },
                    label = { Text("Hoje", fontSize = 12.sp) },
                    shape = RoundedCornerShape(10.dp)
                )

                FilterChip(
                    selected = isYesterday,
                    onClick = { selectedDateMillis = yesterdayCal.timeInMillis },
                    label = { Text("Ontem", fontSize = 12.sp) },
                    shape = RoundedCornerShape(10.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 6. Recurrence Section (if not Credit Card)
            if (selectedPaymentMethod != "Cartão de Crédito") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isRecurring)
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                        else
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    ),
                    border = if (isRecurring) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)) else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(if (isRecurring) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Repeat,
                                        contentDescription = null,
                                        tint = if (isRecurring) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = if (transactionType == TransactionType.EXPENSE) "Despesa Recorrente (Fixa)" else "Receita Recorrente (Fixa)",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Lança automaticamente para os próximos meses",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Switch(
                                checked = isRecurring,
                                onCheckedChange = {
                                    isRecurring = it
                                    if (it) {
                                        totalInstallments = 1
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.primary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }

                        AnimatedVisibility(visible = isRecurring) {
                            Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Frequência de Repetição",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = recurrenceFrequency == "MONTHLY",
                                        onClick = { recurrenceFrequency = "MONTHLY" },
                                        label = { Text("Todo Mês", fontSize = 12.sp) },
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    FilterChip(
                                        selected = recurrenceFrequency == "YEARLY",
                                        onClick = { recurrenceFrequency = "YEARLY" },
                                        label = { Text("Todo Ano", fontSize = 12.sp) },
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Tipo de Recorrência",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = isInfiniteRecurring,
                                        onClick = { isInfiniteRecurring = true },
                                        label = { Text("Contínua (Sempre)", fontSize = 12.sp) },
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    FilterChip(
                                        selected = !isInfiniteRecurring,
                                        onClick = { isInfiniteRecurring = false },
                                        label = { Text("Com limite de vezes", fontSize = 12.sp) },
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                }

                                AnimatedVisibility(visible = !isInfiniteRecurring) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                                .padding(horizontal = 16.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Quantidade: $recurrenceCount ${if (recurrenceFrequency == "MONTHLY") "meses" else "anos"}",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )

                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                IconButton(
                                                    onClick = { if (recurrenceCount > 1) recurrenceCount-- },
                                                    enabled = recurrenceCount > 1,
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .background(MaterialTheme.colorScheme.surface, CircleShape)
                                                ) {
                                                    Icon(imageVector = Icons.Default.Remove, contentDescription = "Diminuir", modifier = Modifier.size(16.dp))
                                                }

                                                Text(
                                                    text = recurrenceCount.toString(),
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.widthIn(min = 28.dp),
                                                    textAlign = TextAlign.Center
                                                )

                                                IconButton(
                                                    onClick = { if (recurrenceCount < 60) recurrenceCount++ },
                                                    enabled = recurrenceCount < 60,
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .background(MaterialTheme.colorScheme.surface, CircleShape)
                                                ) {
                                                    Icon(imageVector = Icons.Default.Add, contentDescription = "Aumentar", modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Spacer(modifier = Modifier.height(16.dp))
            }

            // 7. Note (Optional)
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Observações (opcional)") },
                shape = RoundedCornerShape(14.dp),
                maxLines = 2
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Save Button
            val isValid = title.isNotBlank() && parsedAmount > 0.0

            Button(
                onClick = {
                    if (isValid) {
                        val cardId = if (selectedPaymentMethod == "Cartão de Crédito") selectedCreditCard?.id else null
                        val cardName = if (selectedPaymentMethod == "Cartão de Crédito") selectedCreditCard?.name else null
                        val installmentsToSave = if (selectedPaymentMethod == "Cartão de Crédito" && !isRecurring) totalInstallments else 1
                        
                        // Calculate final amount based on mode (Total vs Per Installment)
                        val finalAmount = if (selectedPaymentMethod == "Cartão de Crédito" && totalInstallments > 1 && !isTotalAmountMode) {
                            parsedAmount * totalInstallments
                        } else {
                            parsedAmount
                        }

                        onSave(
                            title,
                            finalAmount,
                            transactionType,
                            selectedCategory,
                            selectedDateMillis,
                            selectedPaymentMethod,
                            note,
                            cardId,
                            cardName,
                            installmentsToSave,
                            isRecurring,
                            recurrenceFrequency,
                            isInfiniteRecurring,
                            recurrenceCount,
                            if (transactionType == TransactionType.EXPENSE && hasDueDate && selectedPaymentMethod != "Cartão de Crédito") dueDateMillis else null,
                            isPaid
                        )
                        onDismiss()
                    }
                },
                enabled = isValid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("btn_save_transaction"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (transactionType == TransactionType.EXPENSE) ExpenseRed else Emerald600
                )
            ) {
                val buttonText = when {
                    isRecurring -> "Salvar como ${if (transactionType == TransactionType.EXPENSE) "Despesa" else "Receita"} Recorrente"
                    totalInstallments > 1 -> "Salvar Compra Parcelada (${totalInstallments}x)"
                    else -> "Salvar ${if (transactionType == TransactionType.EXPENSE) "Despesa" else "Receita"}"
                }
                Text(
                    text = buttonText,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
