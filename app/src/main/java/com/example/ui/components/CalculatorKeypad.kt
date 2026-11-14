package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardHide
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.util.CalculatorEngine

@Composable
fun CalculatorKeypad(
    amountText: String,
    onAmountChange: (String) -> Unit,
    onDone: () -> Unit = {},
    onClose: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    // Keep the full math expression strictly inside the calculator's own display bar;
    // send ONLY the evaluated numeric final result back to the parent text box.
    var expressionText by remember { mutableStateOf(amountText) }

    fun hasMathOperator(expr: String): Boolean {
        val clean = expr.trim()
        if (clean.isEmpty()) return false
        return clean.drop(1).any { it == '+' || it == '-' || it == '×' || it == '÷' || it == '*' || it == '/' }
    }

    fun evaluateExpression(expr: String): String {
        try {
            val trimmed = expr.trim()
            if (trimmed.isEmpty()) return ""
            val res = CalculatorEngine.evaluate(trimmed)
            if (res != null) {
                return CalculatorEngine.formatResult(res)
            }
        } catch (_: Exception) {}
        return ""
    }

    fun updateExpression(nextExpr: String) {
        expressionText = nextExpr
        if (nextExpr.isBlank()) {
            onAmountChange("")
            return
        }
        if (!hasMathOperator(nextExpr)) {
            onAmountChange(nextExpr)
        } else {
            val evaluated = evaluateExpression(nextExpr)
            if (evaluated.isNotEmpty()) {
                onAmountChange(evaluated)
            }
        }
    }

    fun onKeyClick(key: String) {
        when (key) {
            "C" -> updateExpression("")
            "⌫" -> {
                if (expressionText.isNotEmpty()) {
                    val trimmed = expressionText.trimEnd()
                    updateExpression(if (trimmed.length > 1) trimmed.dropLast(1).trimEnd() else "")
                }
            }
            "=" -> {
                val evaluated = evaluateExpression(expressionText)
                if (evaluated.isNotEmpty()) {
                    expressionText = evaluated
                    onAmountChange(evaluated)
                }
            }
            "+", "-", "×", "÷" -> {
                if (expressionText.isNotEmpty()) {
                    val trimmed = expressionText.trim()
                    val lastChar = trimmed.lastOrNull()
                    if (lastChar == '+' || lastChar == '-' || lastChar == '×' || lastChar == '÷' || lastChar == '*' || lastChar == '/') {
                        val withoutLast = trimmed.dropLast(1).trimEnd()
                        if (withoutLast.isNotEmpty()) {
                            updateExpression("$withoutLast $key ")
                        }
                    } else {
                        updateExpression("$trimmed $key ")
                    }
                }
            }
            "." -> {
                val tokens = expressionText.split(" ")
                val lastToken = tokens.lastOrNull() ?: ""
                if (!lastToken.contains(".")) {
                    val next = when {
                        expressionText.isEmpty() -> "0."
                        expressionText.endsWith(" ") -> "${expressionText}0."
                        else -> "$expressionText."
                    }
                    updateExpression(next)
                }
            }
            "00" -> {
                val tokens = expressionText.split(" ")
                val lastToken = tokens.lastOrNull() ?: ""
                val next = when {
                    expressionText.isEmpty() || expressionText.endsWith(" ") -> "${expressionText}0"
                    lastToken == "0" -> expressionText
                    else -> "${expressionText}00"
                }
                updateExpression(next)
            }
            else -> {
                val tokens = expressionText.split(" ")
                val lastToken = tokens.lastOrNull() ?: ""
                val next = if (lastToken == "0") {
                    expressionText.dropLast(1) + key
                } else {
                    expressionText + key
                }
                updateExpression(next)
            }
        }
    }

    val isOperatorActive = hasMathOperator(expressionText)
    val liveResultPreview = remember(expressionText) {
        evaluateExpression(expressionText)
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val keySpacing = 8.dp
    val standardKeyHeight = 52.dp

    @Composable
    fun CalcKey(
        label: String,
        modifier: Modifier = Modifier,
        height: Dp = standardKeyHeight,
        containerColor: Color = MaterialTheme.colorScheme.surface,
        contentColor: Color = MaterialTheme.colorScheme.onSurface,
        borderColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f),
        fontSize: Int = 21,
        fontWeight: FontWeight = FontWeight.SemiBold,
        isBackspace: Boolean = false
    ) {
        Surface(
            modifier = modifier
                .height(height)
                .clip(RoundedCornerShape(12.dp))
                .clickable { onKeyClick(label) },
            color = containerColor,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = 2.dp,
            tonalElevation = 1.dp
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                if (isBackspace) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                        contentDescription = "Backspace",
                        tint = contentColor,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Text(
                        text = label,
                        fontSize = fontSize.sp,
                        fontWeight = fontWeight,
                        color = contentColor
                    )
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(keySpacing)
    ) {
        // Prominent Equation Display & Done Bar (equation shown ONLY here above the calculator)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, primaryColor.copy(alpha = 0.45f)),
            tonalElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = expressionText.ifBlank { "0" },
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isOperatorActive && liveResultPreview.isNotEmpty()) {
                        Text(
                            text = "= $liveResultPreview",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = primaryColor,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = {
                            val evaluated = evaluateExpression(expressionText)
                            if (evaluated.isNotEmpty()) {
                                onAmountChange(evaluated)
                            }
                            onDone()
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Done",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Done", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }

                    IconButton(
                        onClick = {
                            val evaluated = evaluateExpression(expressionText)
                            if (evaluated.isNotEmpty()) {
                                onAmountChange(evaluated)
                            }
                            onClose()
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardHide,
                            contentDescription = "Hide calculator",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        val opBg = primaryColor.copy(alpha = 0.14f)
        val opBorder = primaryColor.copy(alpha = 0.35f)

        // Row 1: C, ÷, ×, ⌫
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(keySpacing)
        ) {
            CalcKey(
                label = "C",
                modifier = Modifier.weight(1f),
                containerColor = Color(0xFFFEE2E2),
                contentColor = Color(0xFFDC2626),
                borderColor = Color(0xFFFCA5A5),
                fontWeight = FontWeight.ExtraBold
            )
            CalcKey(
                label = "÷",
                modifier = Modifier.weight(1f),
                containerColor = opBg,
                contentColor = primaryColor,
                borderColor = opBorder,
                fontSize = 23,
                fontWeight = FontWeight.Bold
            )
            CalcKey(
                label = "×",
                modifier = Modifier.weight(1f),
                containerColor = opBg,
                contentColor = primaryColor,
                borderColor = opBorder,
                fontSize = 23,
                fontWeight = FontWeight.Bold
            )
            CalcKey(
                label = "⌫",
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                isBackspace = true
            )
        }

        // Rows 2-3: [7,8,9] & [4,5,6] on the left, and an extra-large 2-row-tall '+' on the right!
        val plusHeight = standardKeyHeight * 2 + keySpacing
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(keySpacing)
        ) {
            Column(
                modifier = Modifier.weight(3f),
                verticalArrangement = Arrangement.spacedBy(keySpacing)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(keySpacing)
                ) {
                    CalcKey("7", modifier = Modifier.weight(1f))
                    CalcKey("8", modifier = Modifier.weight(1f))
                    CalcKey("9", modifier = Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(keySpacing)
                ) {
                    CalcKey("4", modifier = Modifier.weight(1f))
                    CalcKey("5", modifier = Modifier.weight(1f))
                    CalcKey("6", modifier = Modifier.weight(1f))
                }
            }

            // Extra-large, high-visibility '+' button spanning 2 full rows
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(plusHeight)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onKeyClick("+") },
                color = primaryColor,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, primaryColor),
                shadowElevation = 4.dp
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "+",
                        fontSize = 34.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
            }
        }

        // Row 4: 1, 2, 3, -
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(keySpacing)
        ) {
            CalcKey("1", modifier = Modifier.weight(1f))
            CalcKey("2", modifier = Modifier.weight(1f))
            CalcKey("3", modifier = Modifier.weight(1f))
            CalcKey(
                label = "-",
                modifier = Modifier.weight(1f),
                containerColor = opBg,
                contentColor = primaryColor,
                borderColor = opBorder,
                fontSize = 26,
                fontWeight = FontWeight.ExtraBold
            )
        }

        // Row 5: 00, 0, ., =
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(keySpacing)
        ) {
            CalcKey("00", modifier = Modifier.weight(1f), fontSize = 18)
            CalcKey("0", modifier = Modifier.weight(1f))
            CalcKey(".", modifier = Modifier.weight(1f), fontSize = 24, fontWeight = FontWeight.Bold)
            CalcKey(
                label = "=",
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f),
                fontSize = 24,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}
