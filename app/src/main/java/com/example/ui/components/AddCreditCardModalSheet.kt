package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CreditCard
import com.example.data.model.CreditCardBrand
import com.example.ui.theme.Emerald600
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddCreditCardModalSheet(
    existingCard: CreditCard? = null,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        brand: String,
        limit: Double,
        closingDay: Int,
        dueDay: Int,
        colorHex: String,
        lastFourDigits: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var cardName by remember { mutableStateOf(existingCard?.name ?: "") }
    var selectedBrand by remember { mutableStateOf(existingCard?.brand ?: "Mastercard") }
    var limitText by remember { mutableStateOf(if (existingCard != null) String.format(Locale.US, "%.2f", existingCard.cardLimit) else "5000") }
    var closingDay by remember { mutableIntStateOf(existingCard?.closingDay ?: 25) }
    var dueDay by remember { mutableIntStateOf(existingCard?.dueDay ?: 5) }
    var selectedColorHex by remember { mutableStateOf(existingCard?.colorHex ?: "#8A05BE") }
    var lastFourDigits by remember { mutableStateOf(existingCard?.lastFourDigits ?: "") }

    val brands = remember {
        listOf(
            CreditCardBrand.MASTERCARD,
            CreditCardBrand.VISA,
            CreditCardBrand.ELO,
            CreditCardBrand.HIPERCARD,
            CreditCardBrand.AMEX,
            CreditCardBrand.OUTRA
        )
    }

    val colorPresets = remember {
        listOf(
            "#8A05BE" to "Nubank",
            "#FF7A00" to "Inter",
            "#002D72" to "Itaú",
            "#1E1E1E" to "Black",
            "#059669" to "Esmeralda",
            "#DC2626" to "Santander",
            "#D97706" to "Gold",
            "#0284C7" to "Azul Sky"
        )
    }

    val parsedLimit = limitText.replace(',', '.').toDoubleOrNull() ?: 0.0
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
                Text(
                    text = if (existingCard == null) "Novo Cartão de Crédito" else "Editar Cartão",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Fechar")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Realistic Live Card Preview
            val baseColor = try {
                Color(android.graphics.Color.parseColor(selectedColorHex))
            } catch (e: Exception) {
                Emerald600
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    baseColor,
                                    baseColor.copy(alpha = 0.8f),
                                    Color.Black.copy(alpha = 0.4f)
                                )
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = cardName.ifBlank { "Nome do Cartão" },
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            )

                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color.White.copy(alpha = 0.25f)
                            ) {
                                Text(
                                    text = selectedBrand.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Black,
                                        color = Color.White
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        // Card number preview
                        Text(
                            text = "•••• •••• •••• " + (lastFourDigits.ifBlank { "••••" }),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.9f),
                                letterSpacing = 2.sp
                            )
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text(
                                    text = "Limite",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.7f)
                                )
                                Text(
                                    text = currencyFormatter.format(parsedLimit),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "Fecha dia",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.7f)
                                    )
                                    Text(
                                        text = "$closingDay",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "Vence dia",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.7f)
                                    )
                                    Text(
                                        text = "$dueDay",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Card Name Input
            OutlinedTextField(
                value = cardName,
                onValueChange = { cardName = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_card_name"),
                label = { Text("Nome do Cartão") },
                placeholder = { Text("Ex: Nubank Ultravioleta, Itaú Black, Inter") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Brand Selection
            Text(
                text = "Bandeira do Cartão",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                brands.forEach { brand ->
                    val isSelected = selectedBrand.equals(brand.displayName, ignoreCase = true)
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedBrand = brand.displayName
                            if (cardName.isBlank()) {
                                cardName = brand.displayName
                            }
                        },
                        label = { Text(brand.displayName, fontSize = 12.sp) },
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Card Limit Input
            OutlinedTextField(
                value = limitText,
                onValueChange = { input ->
                    limitText = input.filter { it.isDigit() || it == '.' || it == ',' }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_card_limit"),
                label = { Text("Limite Total do Cartão (R$)") },
                prefix = { Text("R$ ", fontWeight = FontWeight.Bold) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Billing dates (Closing Day and Due Day)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = if (closingDay > 0) closingDay.toString() else "",
                    onValueChange = { input ->
                        val day = input.filter { it.isDigit() }.toIntOrNull()
                        if (day != null && day in 1..31) {
                            closingDay = day
                        } else if (input.isEmpty()) {
                            closingDay = 1
                        }
                    },
                    modifier = Modifier.weight(1f),
                    label = { Text("Dia Fechamento") },
                    placeholder = { Text("Ex: 25") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )

                OutlinedTextField(
                    value = if (dueDay > 0) dueDay.toString() else "",
                    onValueChange = { input ->
                        val day = input.filter { it.isDigit() }.toIntOrNull()
                        if (day != null && day in 1..31) {
                            dueDay = day
                        } else if (input.isEmpty()) {
                            dueDay = 1
                        }
                    },
                    modifier = Modifier.weight(1f),
                    label = { Text("Dia Vencimento") },
                    placeholder = { Text("Ex: 5") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Last 4 digits (optional)
            OutlinedTextField(
                value = lastFourDigits,
                onValueChange = { input ->
                    if (input.length <= 4) {
                        lastFourDigits = input.filter { it.isDigit() }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Últimos 4 dígitos (opcional)") },
                placeholder = { Text("Ex: 8492") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Color Palette Selector
            Text(
                text = "Cor de Destaque",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                colorPresets.forEach { (hex, label) ->
                    val color = Color(android.graphics.Color.parseColor(hex))
                    val isSelected = selectedColorHex.equals(hex, ignoreCase = true)

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(color)
                            .clickable { selectedColorHex = hex }
                            .border(
                                width = if (isSelected) 3.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = label,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Save Button
            val isValid = cardName.isNotBlank() && parsedLimit > 0
            Button(
                onClick = {
                    if (isValid) {
                        onSave(
                            cardName,
                            selectedBrand,
                            parsedLimit,
                            closingDay,
                            dueDay,
                            selectedColorHex,
                            lastFourDigits
                        )
                        onDismiss()
                    }
                },
                enabled = isValid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("btn_save_credit_card"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Emerald600)
            ) {
                Text(
                    text = if (existingCard == null) "Cadastrar Cartão" else "Atualizar Cartão",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
