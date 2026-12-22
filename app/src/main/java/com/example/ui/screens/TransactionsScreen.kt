package com.example.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Transaction
import com.example.data.model.TransactionType
import com.example.ui.components.TransactionItemCard
import com.example.ui.theme.Emerald600
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.FinanceUiState
import com.example.util.CsvExporter
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    uiState: FinanceUiState,
    onSearchQueryChange: (String) -> Unit,
    onFilterTypeChange: (TransactionType?) -> Unit,
    onFilterCategoryChange: (String?) -> Unit,
    onFilterCardChange: (Long?) -> Unit,
    onFilterPaidChange: (Boolean?) -> Unit = {},
    onPrevMonth: () -> Unit = {},
    onNextMonth: () -> Unit = {},
    onDeleteTransaction: (Transaction) -> Unit,
    onEditTransaction: (Transaction) -> Unit,
    onTogglePaid: (Transaction) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currencyFormatter = remember { NumberFormat.getCurrencyInstance(Locale("pt", "BR")) }
    var showExportSheet by remember { mutableStateOf(false) }
    var showAllMonthsScope by remember { mutableStateOf(false) }
    var showAdvancedFilters by remember { mutableStateOf(false) }

    val categories = remember {
        listOf(
            "Alimentação", "Moradia", "Transporte", "Saúde",
            "Educação", "Lazer", "Compras", "Salário", "Freelance/Extra"
        )
    }

    // Source list: either filtered transactions for current selected month OR full history
    val displayedTransactions = remember(
        showAllMonthsScope,
        uiState.filteredTransactions,
        uiState.allTransactionsList,
        uiState.searchQuery,
        uiState.filterType,
        uiState.filterCategory,
        uiState.filterCardId,
        uiState.filterPaidStatus
    ) {
        if (!showAllMonthsScope) {
            uiState.filteredTransactions
        } else {
            uiState.allTransactionsList.filter { tx ->
                val matchesQuery = uiState.searchQuery.isBlank() ||
                        tx.title.contains(uiState.searchQuery, ignoreCase = true) ||
                        tx.category.contains(uiState.searchQuery, ignoreCase = true) ||
                        tx.paymentMethod.contains(uiState.searchQuery, ignoreCase = true) ||
                        (tx.cardName?.contains(uiState.searchQuery, ignoreCase = true) == true) ||
                        tx.note.contains(uiState.searchQuery, ignoreCase = true)
                val matchesType = uiState.filterType == null || tx.type == uiState.filterType
                val matchesCat = uiState.filterCategory == null || tx.category == uiState.filterCategory
                val matchesCard = uiState.filterCardId == null || tx.cardId == uiState.filterCardId
                val matchesPaid = uiState.filterPaidStatus == null || tx.isPaid == uiState.filterPaidStatus
                matchesQuery && matchesType && matchesCat && matchesCard && matchesPaid
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("transactions_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header & CSV Export Button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Extrato Financeiro",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (showAllMonthsScope) "Todo o Histórico • ${displayedTransactions.size} registros" else "${uiState.formattedMonthYear} • ${displayedTransactions.size} registros",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Button(
                    onClick = { showExportSheet = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("btn_export_csv")
                ) {
                    Icon(imageVector = Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Exportar CSV", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Scope Switcher & Month Navigation
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    // Scope chips: "Mês Selecionado" vs "Todo o Histórico"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !showAllMonthsScope,
                            onClick = { showAllMonthsScope = false },
                            label = { Text("Mês Selecionado") },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = showAllMonthsScope,
                            onClick = { showAllMonthsScope = true },
                            label = { Text("Todo o Histórico") },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (!showAllMonthsScope) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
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
                }
            }
        }

        // Search Bar
        item {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_search_transactions"),
                placeholder = { Text("Buscar por nome, categoria ou cartão...") },
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Limpar")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Emerald600
                )
            )
        }

        // Filters: Type, Status, Cards & Categories
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Type Filter Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = uiState.filterType == null,
                        onClick = { onFilterTypeChange(null) },
                        label = { Text("Todas") },
                        shape = RoundedCornerShape(10.dp)
                    )

                    FilterChip(
                        selected = uiState.filterType == TransactionType.EXPENSE,
                        onClick = {
                            onFilterTypeChange(if (uiState.filterType == TransactionType.EXPENSE) null else TransactionType.EXPENSE)
                        },
                        label = { Text("Despesas") },
                        shape = RoundedCornerShape(10.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ExpenseRed.copy(alpha = 0.15f),
                            selectedLabelColor = ExpenseRed
                        )
                    )

                    FilterChip(
                        selected = uiState.filterType == TransactionType.INCOME,
                        onClick = {
                            onFilterTypeChange(if (uiState.filterType == TransactionType.INCOME) null else TransactionType.INCOME)
                        },
                        label = { Text("Receitas") },
                        shape = RoundedCornerShape(10.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = IncomeGreen.copy(alpha = 0.15f),
                            selectedLabelColor = IncomeGreen
                        )
                    )
                }

                // Status Filter Chips (Pago vs Pendente)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = uiState.filterPaidStatus == null,
                        onClick = { onFilterPaidChange(null) },
                        label = { Text("Todos os Status") },
                        shape = RoundedCornerShape(10.dp)
                    )
                    FilterChip(
                        selected = uiState.filterPaidStatus == true,
                        onClick = { onFilterPaidChange(if (uiState.filterPaidStatus == true) null else true) },
                        label = { Text("✅ Pagas/Recebidas") },
                        shape = RoundedCornerShape(10.dp)
                    )
                    FilterChip(
                        selected = uiState.filterPaidStatus == false,
                        onClick = { onFilterPaidChange(if (uiState.filterPaidStatus == false) null else false) },
                        label = { Text("⏳ Pendentes") },
                        shape = RoundedCornerShape(10.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = WarningAmber.copy(alpha = 0.2f),
                            selectedLabelColor = WarningAmber
                        )
                    )
                }

                // Expandable Advanced Filters Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showAdvancedFilters = !showAdvancedFilters }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val activeFiltersCount = (if (uiState.filterCardId != null) 1 else 0) + (if (uiState.filterCategory != null) 1 else 0)
                    Text(
                        text = if (activeFiltersCount > 0) "🔍 Filtros Avançados ($activeFiltersCount ativo(s))" else "🔍 Filtros Avançados (Cartões e Categorias)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Emerald600
                    )
                    Icon(
                        imageVector = if (showAdvancedFilters) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = Emerald600,
                        modifier = Modifier.size(20.dp)
                    )
                }

                AnimatedVisibility(visible = showAdvancedFilters || uiState.filterCardId != null || uiState.filterCategory != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Card Filter Chips (if any cards registered)
                        if (uiState.creditCards.isNotEmpty()) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                uiState.creditCards.forEach { card ->
                                    val isSelected = uiState.filterCardId == card.id
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            onFilterCardChange(if (isSelected) null else card.id)
                                        },
                                        label = { Text("💳 ${card.name}", fontSize = 11.sp) },
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                }
                            }
                        }

                        // Category Chips
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            categories.forEach { cat ->
                                val isSelected = uiState.filterCategory == cat
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        onFilterCategoryChange(if (isSelected) null else cat)
                                    },
                                    label = { Text(cat, fontSize = 11.sp) },
                                    shape = RoundedCornerShape(8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Summary Bar for currently displayed items
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Entradas Filtradas",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = currencyFormatter.format(displayedTransactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = IncomeGreen
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Saídas Filtradas",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = currencyFormatter.format(displayedTransactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = ExpenseRed
                        )
                    }
                }
            }
        }

        // Transactions Items
        if (displayedTransactions.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Nenhuma transação encontrada",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Tente mudar os filtros ou adicione um novo registro.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(
                items = displayedTransactions,
                key = { it.id }
            ) { transaction ->
                TransactionItemCard(
                    transaction = transaction,
                    onClick = onEditTransaction,
                    onDelete = onDeleteTransaction,
                    onTogglePaid = onTogglePaid
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(40.dp))
        }
    }

    // Modal Sheet for Exporting CSV / Planilha
    if (showExportSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showExportSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.TableChart,
                            contentDescription = null,
                            tint = Emerald600,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "Exportar Planilha (CSV)",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = { showExportSheet = false }) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Fechar")
                    }
                }

                Text(
                    text = "Gere uma planilha compatível com Excel, Google Sheets, LibreOffice ou envie diretamente por WhatsApp/E-mail com formatação brasileira.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Option 1: Export Current Filtered / Month
                Button(
                    onClick = {
                        CsvExporter.exportAndShareCsv(
                            context = context,
                            transactions = displayedTransactions,
                            periodName = if (showAllMonthsScope) "Historico_Completo" else uiState.formattedMonthYear
                        )
                        showExportSheet = false
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald600)
                ) {
                    Icon(imageVector = Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Exportar Selecionados (${displayedTransactions.size} itens)", fontWeight = FontWeight.Bold)
                }

                // Option 2: Export All Transactions History
                OutlinedButton(
                    onClick = {
                        CsvExporter.exportAndShareCsv(
                            context = context,
                            transactions = uiState.allTransactionsList,
                            periodName = "Historico_Completo"
                        )
                        showExportSheet = false
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(imageVector = Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Exportar Histórico Completo (${uiState.allTransactionsList.size} itens)")
                }

                // Option 3: Copy to Clipboard
                OutlinedButton(
                    onClick = {
                        CsvExporter.copyCsvToClipboard(
                            context = context,
                            transactions = displayedTransactions,
                            label = if (showAllMonthsScope) "Histórico Completo" else uiState.formattedMonthYear
                        )
                        showExportSheet = false
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Copiar CSV para Área de Transferência")
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
