package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DebtPaybackEntity
import com.example.util.CalculatorEngine
import com.example.util.CurrencyHelper
import com.example.util.CurrencyOption

@Composable
fun AddPaymentDialog(
    targetDebt: DebtPaybackEntity,
    personName: String,
    currency: CurrencyOption,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, note: String) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("Payment") }
    var isCalculatorVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val debtAmount = kotlin.math.abs(targetDebt.amount)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = "Add Payment",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "For $personName: ${targetDebt.note ?: "Debt"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Original Debt:",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = CurrencyHelper.formatAmount(debtAmount, currency),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Quick amount chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = amountText == CalculatorEngine.formatResult(debtAmount),
                        onClick = { amountText = CalculatorEngine.formatResult(debtAmount) },
                        label = { Text("Full (${CurrencyHelper.formatAmountRaw(debtAmount)})") }
                    )
                    if (debtAmount > 10) {
                        val half = debtAmount / 2.0
                        FilterChip(
                            selected = amountText == CalculatorEngine.formatResult(half),
                            onClick = { amountText = CalculatorEngine.formatResult(half) },
                            label = { Text("50% (${CurrencyHelper.formatAmountRaw(half)})") }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Amount Field: Read-only so keyboard never opens.
                // Clicking this field toggles the on-screen calculator!
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = amountText.ifEmpty { "0" },
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Payment Amount (${currency.symbol}) * (tap to calculate)") },
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = {
                            IconButton(onClick = { isCalculatorVisible = !isCalculatorVisible }) {
                                Icon(
                                    imageVector = Icons.Default.Calculate,
                                    contentDescription = "Toggle Calculator",
                                    tint = if (isCalculatorVisible) MaterialTheme.colorScheme.primary else Color.Gray
                                )
                            }
                        },
                        isError = errorMessage != null,
                        supportingText = errorMessage?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                        singleLine = true
                    )

                    // Click overlay ensuring calculator opens on tap anywhere on field
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { isCalculatorVisible = !isCalculatorVisible }
                    )
                }

                // Calculator appears ONLY when the amount field is clicked
                AnimatedVisibility(visible = isCalculatorVisible) {
                    Column {
                        Spacer(modifier = Modifier.height(6.dp))
                        CalculatorKeypad(
                            amountText = amountText,
                            onAmountChange = {
                                amountText = it
                                errorMessage = null
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Payment Note") },
                    placeholder = { Text("e.g. Cash, Bank Transfer") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull()
                    if (amount == null || amount < 0.0) {
                        errorMessage = "Please enter a valid amount (0 or positive number)"
                        return@Button
                    }
                    onConfirm(amount, noteText.trim())
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Save Payment")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
