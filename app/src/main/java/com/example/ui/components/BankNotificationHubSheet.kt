package com.example.ui.components

import android.widget.Toast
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CapturedNotification
import com.example.data.model.CreditCard
import com.example.data.model.Transaction
import com.example.data.model.TransactionType
import com.example.service.BankingNotificationListenerService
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
fun BankNotificationHubSheet(
    pendingNotifications: List<CapturedNotification>,
    allNotifications: List<CapturedNotification>,
    processedNotifications: List<CapturedNotification>,
    unpaidExpenses: List<Transaction>,
    creditCards: List<CreditCard>,
    onDismiss: () -> Unit,
    onApproveQuickNotification: (CapturedNotification) -> Unit,
    onSaveCustomTransaction: (
        notification: CapturedNotification,
        title: String,
        amount: Double,
        type: TransactionType,
        category: String,
        paymentMethod: String,
        date: Long,
        cardId: Long?,
        cardName: String?,
        note: String,
        isPaid: Boolean
    ) -> Unit,
    onParseWithAi: (CapturedNotification, onComplete: (Boolean, String?) -> Unit) -> Unit,
    onDismissNotification: (Long) -> Unit,
    onClearAll: () -> Unit,
    onSimulate: (bank: String, merchant: String, amount: Double, method: String, cardDigits: String?, category: String, isExpense: Boolean, rawTitle: String, rawText: String) -> Unit,
    onMarkAsPaid: (Long, Boolean) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val currencyFormatter = remember { NumberFormat.getCurrencyInstance(Locale("pt", "BR")) }

    var selectedTab by remember { mutableStateOf(0) } // 0 = Notificações, 1 = Despesas a Pagar
    var notificationFilter by remember { mutableStateOf(0) } // 0 = Pendentes, 1 = Todas, 2 = Processadas

    var editingNotification by remember { mutableStateOf<CapturedNotification?>(null) }
    var notificationToDelete by remember { mutableStateOf<CapturedNotification?>(null) }

    var isPermissionGranted by remember {
        mutableStateOf(BankingNotificationListenerService.isNotificationAccessGranted(context))
    }

    LaunchedEffect(Unit) {
        isPermissionGranted = BankingNotificationListenerService.isNotificationAccessGranted(context)
        if (isPermissionGranted) {
            BankingNotificationListenerService.ensureListenerConnected(context)
        }
    }

    val currentNotificationList = when (notificationFilter) {
        0 -> pendingNotifications
        2 -> processedNotifications
        else -> allNotifications
    }

    // Delete Confirmation Dialog
    notificationToDelete?.let { notif ->
        AlertDialog(
            onDismissRequest = { notificationToDelete = null },
            title = {
                Text("Excluir Notificação?", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            },
            text = {
                Text("Deseja remover esta notificação de ${notif.bankName} (${currencyFormatter.format(notif.parsedAmount)}) permanentemente do banco de dados?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDismissNotification(notif.id)
                        notificationToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed)
                ) {
                    Text("Excluir", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { notificationToDelete = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Custom Transaction Registration Modal from Notification
    editingNotification?.let { notif ->
        NotificationToTransactionModalSheet(
            notification = notif,
            creditCards = creditCards,
            onDismiss = { editingNotification = null },
            onSave = { title, amount, type, category, paymentMethod, date, cardId, cardName, note, isPaid ->
                onSaveCustomTransaction(notif, title, amount, type, category, paymentMethod, date, cardId, cardName, note, isPaid)
                editingNotification = null
            },
            onParseWithAi = { onComplete ->
                onParseWithAi(notif, onComplete)
            }
        )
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Emerald600.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = Emerald600,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column {
                        Text(
                            text = "Leitor de Notificações Bancárias",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Captura automática de compras, débitos e PIX",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Fechar")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Main Tab Selector
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Notificações",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (pendingNotifications.isNotEmpty()) {
                            Surface(
                                shape = CircleShape,
                                color = Emerald600
                            ) {
                                Text(
                                    text = "${pendingNotifications.size}",
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "A Pagar",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (unpaidExpenses.isNotEmpty()) {
                            Surface(
                                shape = CircleShape,
                                color = WarningAmber
                            ) {
                                Text(
                                    text = "${unpaidExpenses.size}",
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.Black,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (selectedTab == 0) {
                // Permission Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isPermissionGranted)
                            Emerald600.copy(alpha = 0.10f)
                        else
                            WarningAmber.copy(alpha = 0.12f)
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (isPermissionGranted) Emerald600.copy(alpha = 0.4f) else WarningAmber.copy(alpha = 0.5f)
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (isPermissionGranted) Icons.Default.CheckCircle else Icons.Default.Security,
                                contentDescription = null,
                                tint = if (isPermissionGranted) Emerald600 else WarningAmber,
                                modifier = Modifier.size(24.dp)
                            )

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isPermissionGranted) "Leitor Ativo em Segundo Plano" else "Permissão de Notificação Necessária",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isPermissionGranted)
                                        "O app escuta notificações de compras dos bancos mesmo fora do app e armazena neste banco de dados para você não esquecer de registrar."
                                    else
                                        "Habilite o Acesso a Notificações no Android para permitir que o app capture compras em tempo real.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (!isPermissionGranted) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    BankingNotificationListenerService.openNotificationAccessSettings(context)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("btn_grant_notification_access"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = WarningAmber)
                            ) {
                                Icon(imageVector = Icons.Default.Settings, contentDescription = null, tint = Color.Black)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Habilitar no Android", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        BankingNotificationListenerService.ensureListenerConnected(context)
                                        Toast.makeText(context, "Leitor bancário reconectado com sucesso!", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("btn_reconnect_notification_listener"),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, Emerald600.copy(alpha = 0.6f))
                                ) {
                                    Icon(imageVector = Icons.Default.Sync, contentDescription = null, tint = Emerald600, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Reconectar Leitor", color = Emerald600, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }

                                OutlinedButton(
                                    onClick = {
                                        BankingNotificationListenerService.openNotificationAccessSettings(context)
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Icon(imageVector = Icons.Default.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Configurações", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Test / Simulation Section
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Simular Notificação Bancária",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Emerald600.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = "Teste Rápido",
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Emerald600,
                                    fontSize = 10.sp
                                )
                            }
                        }

                        Text(
                            text = "Toque em um banco para disparar uma notificação simulada e ver como é capturada:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    onSimulate("Nubank", "iFood Restaurante", 52.80, "Cartão de Crédito", "4589", "Alimentação", true, "Compra Aprovada", "Compra de R$ 52,80 aprovada no estabelecimento iFood Restaurante no cartão Nubank.")
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("🟣 Nubank (iFood R$ 52,80)", fontSize = 11.sp)
                            }

                            FilledTonalButton(
                                onClick = {
                                    onSimulate("Itaú", "Posto Ipiranga", 195.00, "Cartão de Crédito", "1234", "Transporte", true, "Cartão Itaú", "Compra aprovada de R$ 195,00 no Posto Ipiranga.")
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("🟠 Itaú (Gasolina R$ 195,00)", fontSize = 11.sp)
                            }

                            FilledTonalButton(
                                onClick = {
                                    onSimulate("Banco Inter", "Drogaria São Paulo", 45.00, "Cartão de Débito", "8821", "Saúde", true, "Débito Inter", "Débito de R$ 45,00 realizado na Drogaria São Paulo.")
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("🔵 Inter (Farmácia R$ 45,00)", fontSize = 11.sp)
                            }

                            FilledTonalButton(
                                onClick = {
                                    onSimulate("Mercado Pago", "Transferência de João Silva", 350.00, "PIX", null, "Salário", false, "PIX Recebido", "Você recebeu um PIX de R$ 350,00 de João Silva.")
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("🟢 PIX Recebido (R$ 350,00)", fontSize = 11.sp)
                            }

                            FilledTonalButton(
                                onClick = {
                                    onSimulate("Bradesco", "Restaurante Tempero Bom", 89.90, "Cartão de Crédito", "9901", "Alimentação", true, "Notificação Bradesco", "Transacao de 89,90 BRL em RESTAURANTE TEMPERO BOM efetuada com sucesso.")
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("🔴 Bradesco (Almoço R$ 89,90)", fontSize = 11.sp)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // List Controls and Filter Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Banco de Dados de Notificações",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (allNotifications.isNotEmpty()) {
                        TextButton(
                            onClick = onClearAll,
                            colors = ButtonDefaults.textButtonColors(contentColor = ExpenseRed)
                        ) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Limpar Tudo", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Sub-filter: Pendentes / Todas / Processadas
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = notificationFilter == 0,
                        onClick = { notificationFilter = 0 },
                        label = { Text("Pendentes (${pendingNotifications.size})", fontSize = 12.sp) },
                        shape = RoundedCornerShape(8.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Emerald600.copy(alpha = 0.15f),
                            selectedLabelColor = Emerald600
                        )
                    )

                    FilterChip(
                        selected = notificationFilter == 1,
                        onClick = { notificationFilter = 1 },
                        label = { Text("Todas (${allNotifications.size})", fontSize = 12.sp) },
                        shape = RoundedCornerShape(8.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        )
                    )

                    FilterChip(
                        selected = notificationFilter == 2,
                        onClick = { notificationFilter = 2 },
                        label = { Text("Salvas (${processedNotifications.size})", fontSize = 12.sp) },
                        shape = RoundedCornerShape(8.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Emerald600.copy(alpha = 0.15f),
                            selectedLabelColor = Emerald600
                        )
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (currentNotificationList.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.ReceiptLong,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = when (notificationFilter) {
                                    0 -> "Nenhuma notificação pendente"
                                    2 -> "Nenhuma notificação processada ainda"
                                    else -> "Nenhuma notificação capturada"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Quando você receber alertas de bancos, eles serão listados aqui em cards separados para você revisar e cadastrar com 1 toque!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                } else {
                    val groupedNotifications = currentNotificationList.groupBy { notif ->
                        val cal = Calendar.getInstance()
                        cal.timeInMillis = notif.timestamp
                        cal.set(Calendar.HOUR_OF_DAY, 0)
                        cal.set(Calendar.MINUTE, 0)
                        cal.set(Calendar.SECOND, 0)
                        cal.set(Calendar.MILLISECOND, 0)
                        cal.timeInMillis
                    }.toSortedMap(compareByDescending { it })

                    val dateFormatter = remember { SimpleDateFormat("dd 'de' MMMM", Locale("pt", "BR")) }

                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        groupedNotifications.forEach { (dayMillis, dayList) ->
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = dateFormatter.format(Date(dayMillis)),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 4.dp)
                                )

                                dayList.forEach { notif ->
                                    NotificationDetailCard(
                                        notification = notif,
                                        onCardClick = { editingNotification = notif },
                                        onQuickApprove = { onApproveQuickNotification(notif) },
                                        onDelete = { notificationToDelete = notif },
                                        onParseWithAi = { onComplete ->
                                            onParseWithAi(notif, onComplete)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Unpaid Expenses (Dívidas a Pagar) Tab
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Despesas Pendentes a Pagar",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = CircleShape,
                            color = if (unpaidExpenses.isNotEmpty()) WarningAmber else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "${unpaidExpenses.size}",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (unpaidExpenses.isNotEmpty()) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (unpaidExpenses.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Emerald600,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Tudo em dia!",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Você não tem nenhuma despesa com status pendente no momento.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        unpaidExpenses.forEach { expense ->
                            UnpaidExpenseCard(
                                transaction = expense,
                                onMarkAsPaid = { onMarkAsPaid(expense.id, true) }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun UnpaidExpenseCard(
    transaction: Transaction,
    onMarkAsPaid: () -> Unit
) {
    val currencyFormatter = remember { NumberFormat.getCurrencyInstance(Locale("pt", "BR")) }
    val dateFormatter = remember { SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")) }
    val catColor = CategoryHelper.getCategoryColor(transaction.category)
    val catIcon = CategoryHelper.getCategoryIcon(transaction.category)

    val isOverdue = transaction.dueDate != null && transaction.dueDate < System.currentTimeMillis()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(
            1.dp,
            if (isOverdue) MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row: Category & Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = catColor.copy(alpha = 0.12f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = catIcon,
                            contentDescription = null,
                            tint = catColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = transaction.category,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = catColor
                        )
                    }
                }

                if (isOverdue) {
                    Text(
                        text = "⚠️ Atrasado",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.error
                    )
                } else if (transaction.dueDate != null) {
                    Text(
                        text = "Vence em: ${dateFormatter.format(Date(transaction.dueDate))}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "Data: ${dateFormatter.format(Date(transaction.date))}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Title & Amount
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = transaction.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Text(
                        text = transaction.paymentMethod + if (transaction.cardName != null) " • ${transaction.cardName}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = currencyFormatter.format(transaction.amount),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = ExpenseRed,
                        fontSize = 18.sp
                    )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action Button
            Button(
                onClick = onMarkAsPaid,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Marcar como Pago",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
fun NotificationDetailCard(
    notification: CapturedNotification,
    onCardClick: () -> Unit,
    onQuickApprove: () -> Unit,
    onDelete: () -> Unit,
    onParseWithAi: (onComplete: (Boolean, String?) -> Unit) -> Unit
) {
    val currencyFormatter = remember { NumberFormat.getCurrencyInstance(Locale("pt", "BR")) }
    val timeFormatter = remember { SimpleDateFormat("HH:mm - dd/MM/yyyy", Locale("pt", "BR")) }
    val catColor = CategoryHelper.getCategoryColor(notification.parsedCategory)
    val catIcon = CategoryHelper.getCategoryIcon(notification.parsedCategory)

    var isAiLoading by remember { mutableStateOf(false) }

    val bankBadgeColor = when {
        notification.bankName.contains("Nubank", ignoreCase = true) -> Color(0xFF8A05BE)
        notification.bankName.contains("Itaú", ignoreCase = true) -> Color(0xFFEC7000)
        notification.bankName.contains("Inter", ignoreCase = true) -> Color(0xFFFF7A00)
        notification.bankName.contains("Bradesco", ignoreCase = true) -> Color(0xFFCC092F)
        notification.bankName.contains("Santander", ignoreCase = true) -> Color(0xFFEC0000)
        notification.bankName.contains("Mercado", ignoreCase = true) -> Color(0xFF00A650)
        else -> Emerald600
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCardClick() }
            .testTag("card_captured_notification_${notification.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(
            1.dp,
            if (notification.isProcessed) Emerald600.copy(alpha = 0.3f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row: Bank badge, Processed status, Date & Delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = bankBadgeColor.copy(alpha = 0.12f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CreditCard,
                                contentDescription = null,
                                tint = bankBadgeColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = notification.bankName,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = bankBadgeColor
                            )
                        }
                    }

                    if (notification.isProcessed) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Emerald600.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = "✓ Salvo no App",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Emerald600,
                                fontSize = 10.sp
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = timeFormatter.format(Date(notification.timestamp)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Excluir notificação",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Merchant / Title & Clickable Amount
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(catColor.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = catIcon,
                            contentDescription = null,
                            tint = catColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column {
                        Text(
                            text = notification.parsedMerchant.ifBlank { notification.bankName },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${notification.parsedCategory} • ${notification.parsedPaymentMethod}" +
                                    if (notification.cardLastDigits != null) " (Final ${notification.cardLastDigits})" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Clickable Amount Badge
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = (if (notification.isExpense) ExpenseRed else IncomeGreen).copy(alpha = 0.10f),
                    modifier = Modifier.clickable { onCardClick() }
                ) {
                    Text(
                        text = if (notification.parsedAmount > 0)
                            (if (notification.isExpense) "-" else "+") + " " + currencyFormatter.format(notification.parsedAmount)
                        else
                            "Definir Valor",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = if (notification.isExpense) ExpenseRed else IncomeGreen
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Raw notification text preview
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "\"${notification.rawText}\"",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    maxLines = 2
                )
            }

            // AI Explanation / Analysis Badge (if already parsed by AI)
            if (!notification.aiSummary.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF4F46E5).copy(alpha = 0.10f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFF4F46E5),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "IA: ${notification.aiSummary}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color(0xFF4F46E5)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Action Buttons (Analisar com IA, Abrir Cadastro, Importar Direto)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // AI Parse Button
                OutlinedButton(
                    onClick = {
                        isAiLoading = true
                        onParseWithAi { success, _ ->
                            isAiLoading = false
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(36.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF4F46E5))
                ) {
                    if (isAiLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Color(0xFF4F46E5))
                    } else {
                        Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (notification.aiParsed) "Reanalisar IA" else "Entender com IA", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onCardClick,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text("Cadastrar...", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    if (!notification.isProcessed && notification.parsedAmount > 0) {
                        Button(
                            onClick = onQuickApprove,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald600),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Salvar Rápido", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NotificationToTransactionModalSheet(
    notification: CapturedNotification,
    creditCards: List<CreditCard>,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        amount: Double,
        type: TransactionType,
        category: String,
        paymentMethod: String,
        date: Long,
        cardId: Long?,
        cardName: String?,
        note: String,
        isPaid: Boolean
    ) -> Unit,
    onParseWithAi: ((Boolean, String?) -> Unit) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var isExpense by remember { mutableStateOf(notification.isExpense) }
    var title by remember { mutableStateOf(notification.parsedMerchant.ifBlank { "Compra em ${notification.bankName}" }) }
    var amountText by remember { mutableStateOf(if (notification.parsedAmount > 0) String.format(Locale.US, "%.2f", notification.parsedAmount) else "") }
    var selectedCategory by remember { mutableStateOf(notification.parsedCategory.ifBlank { "Alimentação" }) }
    var selectedPaymentMethod by remember { mutableStateOf(notification.parsedPaymentMethod.ifBlank { "Cartão de Crédito" }) }
    var selectedDate by remember { mutableStateOf(notification.timestamp) }
    var note by remember { mutableStateOf(if (!notification.aiSummary.isNullOrBlank()) "IA: ${notification.aiSummary}" else "Notificação de ${notification.bankName}") }
    var isPaid by remember { mutableStateOf(selectedPaymentMethod != "Cartão de Crédito") }

    var selectedCardId by remember {
        val matchingCard = creditCards.firstOrNull { card ->
            (notification.cardLastDigits != null && card.lastFourDigits.contains(notification.cardLastDigits)) ||
                    card.name.contains(notification.bankName, ignoreCase = true)
        }
        mutableStateOf(matchingCard?.id)
    }

    var isAiLoading by remember { mutableStateOf(false) }
    var categoryDropdownExpanded by remember { mutableStateOf(false) }

    val expenseCategories = CategoryHelper.EXPENSE_CATEGORIES
    val incomeCategories = CategoryHelper.INCOME_CATEGORIES
    val currentCategories = if (isExpense) expenseCategories else incomeCategories

    val parsedAmount = amountText.replace(',', '.').toDoubleOrNull() ?: 0.0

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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Emerald600.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = Icons.Default.ReceiptLong, contentDescription = null, tint = Emerald600)
                    }
                    Column {
                        Text(
                            text = "Cadastrar Transação",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Origem: Notificação do ${notification.bankName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Fechar")
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // AI Smart Assist Banner
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF4F46E5).copy(alpha = 0.08f),
                border = BorderStroke(1.dp, Color(0xFF4F46E5).copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, tint = Color(0xFF4F46E5), modifier = Modifier.size(18.dp))
                        Text(
                            text = if (notification.aiParsed) "Reconhecido pela IA Gemini" else "Usar IA para identificar estabelecimento e categoria",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF4F46E5)
                        )
                    }

                    Button(
                        onClick = {
                            isAiLoading = true
                            onParseWithAi { success, _ ->
                                isAiLoading = false
                                if (success) {
                                    if (notification.parsedAmount > 0) amountText = String.format(Locale.US, "%.2f", notification.parsedAmount)
                                    if (notification.parsedMerchant.isNotBlank()) title = notification.parsedMerchant
                                    if (notification.parsedCategory.isNotBlank()) selectedCategory = notification.parsedCategory
                                    if (notification.parsedPaymentMethod.isNotBlank()) selectedPaymentMethod = notification.parsedPaymentMethod
                                    isExpense = notification.isExpense
                                    if (!notification.aiSummary.isNullOrBlank()) note = "IA: ${notification.aiSummary}"
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        if (isAiLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = Color.White)
                        } else {
                            Text("Auto-Preencher IA", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Transaction Type Selector (Despesa vs Receita)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = isExpense,
                    onClick = {
                        isExpense = true
                        selectedCategory = expenseCategories.first()
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = ExpenseRed.copy(alpha = 0.15f),
                        activeContentColor = ExpenseRed
                    )
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Despesa", fontWeight = FontWeight.Bold)
                    }
                }

                SegmentedButton(
                    selected = !isExpense,
                    onClick = {
                        isExpense = false
                        selectedCategory = incomeCategories.first()
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = IncomeGreen.copy(alpha = 0.15f),
                        activeContentColor = IncomeGreen
                    )
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.ArrowDownward, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Receita", fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Amount Field
            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    val clean = input.filter { it.isDigit() || it == '.' || it == ',' }
                    amountText = clean
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_notification_tx_amount"),
                label = { Text("Valor (R$)") },
                placeholder = { Text("0,00") },
                prefix = {
                    Text(
                        "R$ ",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isExpense) ExpenseRed else IncomeGreen
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = if (isExpense) ExpenseRed else IncomeGreen,
                    focusedLabelColor = if (isExpense) ExpenseRed else IncomeGreen
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Title Field
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_notification_tx_title"),
                label = { Text(if (isExpense) "Estabelecimento / Descrição" else "Origem / Pagador") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Category Picker
            ExposedDropdownMenuBox(
                expanded = categoryDropdownExpanded,
                onExpandedChange = { categoryDropdownExpanded = !categoryDropdownExpanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = selectedCategory,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Categoria") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryDropdownExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                    shape = RoundedCornerShape(14.dp)
                )

                ExposedDropdownMenu(
                    expanded = categoryDropdownExpanded,
                    onDismissRequest = { categoryDropdownExpanded = false }
                ) {
                    currentCategories.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat) },
                            onClick = {
                                selectedCategory = cat
                                categoryDropdownExpanded = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Payment Method selector
            Text("Forma de Pagamento", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(modifier = Modifier.height(6.dp))

            val paymentMethods = listOf("Cartão de Crédito", "Cartão de Débito", "PIX", "Boleto", "Dinheiro")
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                paymentMethods.forEach { method ->
                    FilterChip(
                        selected = selectedPaymentMethod == method,
                        onClick = { selectedPaymentMethod = method },
                        label = { Text(method, fontSize = 12.sp) },
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            }

            // If Credit Card is selected, allow linking to registered card
            if (selectedPaymentMethod == "Cartão de Crédito" && creditCards.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text("Vincular a Cartão Cadastrado", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(modifier = Modifier.height(6.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    creditCards.forEach { card ->
                        FilterChip(
                            selected = selectedCardId == card.id,
                            onClick = { selectedCardId = if (selectedCardId == card.id) null else card.id },
                            label = { Text("${card.name} (•••• ${card.lastFourDigits})", fontSize = 12.sp) },
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Is Paid Toggle for Expense
            if (isExpense) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (!isPaid) WarningAmber.copy(alpha = 0.12f) else Emerald600.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, if (!isPaid) WarningAmber.copy(alpha = 0.4f) else Emerald600.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(if (!isPaid) WarningAmber.copy(alpha = 0.2f) else Emerald600.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (!isPaid) Icons.Default.PendingActions else Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = if (!isPaid) WarningAmber else Emerald600,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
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
                            onCheckedChange = { isPaid = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Emerald600,
                                checkedTrackColor = Emerald600.copy(alpha = 0.3f)
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Note
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Observação") },
                maxLines = 2,
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))

            val isValid = parsedAmount > 0.0 && title.isNotBlank()

            Button(
                onClick = {
                    if (isValid) {
                        val selectedCard = creditCards.firstOrNull { it.id == selectedCardId }
                        onSave(
                            title,
                            parsedAmount,
                            if (isExpense) TransactionType.EXPENSE else TransactionType.INCOME,
                            selectedCategory,
                            selectedPaymentMethod,
                            selectedDate,
                            selectedCard?.id,
                            selectedCard?.name,
                            note,
                            isPaid
                        )
                    }
                },
                enabled = isValid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("btn_save_notification_tx"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Emerald600)
            ) {
                Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Salvar Transação no App", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
