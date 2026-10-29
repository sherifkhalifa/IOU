package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardHide
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
            }
            "✓" -> {
                val evaluated = evaluateExpression(amountText)
                onAmountChange(evaluated)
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
            "00" -> {
                if (amountText.isNotEmpty() && amountText != "0") {
                    onAmountChange(amountText + "00")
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
        // Minimal header: Clean live value display on the left, dismiss button on the right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (amountText.isNotBlank()) amountText else "0.00",
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1
            )

            IconButton(
                onClick = {
                    val evaluated = evaluateExpression(amountText)
                    onAmountChange(evaluated)
                    onDone()
                },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardHide,
                    contentDescription = "Hide calculator",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Clean 4-column balanced keypad with no bold frames
        val rows = listOf(
            listOf("C", "÷", "×", "⌫"),
            listOf("7", "8", "9", "-"),
            listOf("4", "5", "6", "+"),
            listOf("1", "2", "3", "="),
            listOf("00", "0", ".", "✓")
        )

        rows.forEach { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.5.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                row.forEach { label ->
                    val isDone = label == "✓"
                    val isClear = label == "C"
                    val isOperator = label in listOf("÷", "×", "-", "+", "=")

                    val bgColor = when {
                        isDone -> MaterialTheme.colorScheme.primary
                        isClear -> Color(0xFFFEE2E2)
                        isOperator -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        label == "⌫" -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    }

                    val textColor = when {
                        isDone -> Color.White
                        isClear -> Color(0xFFDC2626)
                        isOperator -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurface
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onKeyClick(label) },
                        color = bgColor,
                        shape = RoundedCornerShape(10.dp),
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isDone) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Done",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Text(
                                    text = label,
                                    fontSize = if (label.length > 1) 16.sp else 18.sp,
                                    fontWeight = if (isOperator || isClear || isDone) FontWeight.Bold else FontWeight.Medium,
                                    color = textColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
