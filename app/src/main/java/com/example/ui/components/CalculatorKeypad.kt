package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.DecimalFormat

@Composable
fun CalculatorKeypad(
    amountText: String,
    onAmountChange: (String) -> Unit,
    onDone: () -> Unit = {},
    onClose: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    fun evaluateExpression(expr: String): String {
        try {
            val cleaned = expr.trim()
            if (cleaned.isEmpty()) return "0"
            val operators = listOf("+", "-", "×", "÷", "*", "/")
            val op = operators.firstOrNull { cleaned.contains(it) && !cleaned.startsWith("-") }
                ?: if (cleaned.startsWith("-")) {
                    operators.firstOrNull { cleaned.substring(1).contains(it) }
                } else null

            if (op != null) {
                val idx = if (cleaned.startsWith("-")) {
                    cleaned.indexOf(op, 1)
                } else {
                    cleaned.indexOf(op)
                }
                if (idx > 0 && idx < cleaned.length - 1) {
                    val p1 = cleaned.substring(0, idx).trim().toDoubleOrNull()
                    val p2 = cleaned.substring(idx + 1).trim().toDoubleOrNull()
                    if (p1 != null && p2 != null) {
                        val res = when (op) {
                            "+", " " -> p1 + p2
                            "-" -> p1 - p2
                            "×", "*" -> p1 * p2
                            "÷", "/" -> if (p2 != 0.0) p1 / p2 else p1
                            else -> p1
                        }
                        val df = DecimalFormat("#.##")
                        return df.format(res)
                    }
                }
            }
            return cleaned
        } catch (_: Exception) {
            return expr
        }
    }

    fun onKeyClick(key: String) {
        when (key) {
            "C" -> onAmountChange("")
            "⌫" -> {
                if (amountText.isNotEmpty()) {
                    onAmountChange(amountText.dropLast(1))
                }
            }
            "=" -> {
                val evaluated = evaluateExpression(amountText)
                onAmountChange(evaluated)
                // Press equal in calculator means done and hide it!
                onDone()
            }
            "+", "-", "×", "÷" -> {
                if (amountText.isNotEmpty() && !amountText.endsWith("+") && !amountText.endsWith("-") && !amountText.endsWith("×") && !amountText.endsWith("÷")) {
                    onAmountChange("$amountText $key ")
                }
            }
            "." -> {
                val tokens = amountText.split(" ")
                val lastToken = tokens.lastOrNull() ?: ""
                if (!lastToken.contains(".")) {
                    onAmountChange(if (amountText.isEmpty()) "0." else "$amountText.")
                }
            }
            else -> {
                if (amountText == "0" && key != ".") {
                    onAmountChange(key)
                } else {
                    onAmountChange(amountText + key)
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        // Top Action Bar with Done and Close buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (amountText.isNotBlank()) amountText else "0.00",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = onClose,
                    modifier = Modifier.height(36.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Close", fontSize = 13.sp)
                }

                Button(
                    onClick = {
                        val evaluated = evaluateExpression(amountText)
                        onAmountChange(evaluated)
                        onDone()
                    },
                    modifier = Modifier.height(36.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Default.Check, contentDescription = "Done", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Done", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        val rows = listOf(
            listOf("7", "8", "9", "÷"),
            listOf("4", "5", "6", "×"),
            listOf("1", "2", "3", "-"),
            listOf("C", "0", ".", "+"),
            listOf("⌫", "=")
        )

        rows.forEach { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                row.forEach { label ->
                    val isOperator = label in listOf("÷", "×", "-", "+", "=")
                    val isAction = label in listOf("C", "⌫")

                    val bgColor = when {
                        label == "=" -> MaterialTheme.colorScheme.primary
                        isOperator -> MaterialTheme.colorScheme.primaryContainer
                        isAction -> MaterialTheme.colorScheme.surfaceVariant
                        else -> MaterialTheme.colorScheme.surface
                    }

                    val textColor = when {
                        label == "=" -> MaterialTheme.colorScheme.onPrimary
                        isOperator -> MaterialTheme.colorScheme.onPrimaryContainer
                        isAction -> MaterialTheme.colorScheme.onSurfaceVariant
                        else -> MaterialTheme.colorScheme.onSurface
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onKeyClick(label) },
                        color = bgColor,
                        shape = RoundedCornerShape(8.dp),
                        tonalElevation = 2.dp,
                        shadowElevation = 1.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                fontSize = if (label == "=") 22.sp else 18.sp,
                                fontWeight = if (isOperator || isAction) FontWeight.Bold else FontWeight.SemiBold,
                                color = textColor
                            )
                        }
                    }
                }
            }
        }
    }
}
