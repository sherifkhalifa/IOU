package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.util.CalculatorEngine
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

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

    fun hasMathExpression(expr: String): Boolean {
        val clean = expr.trim()
        if (clean.isEmpty()) return false
        if (clean.contains('(') || clean.contains(')')) return true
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
        if (!hasMathExpression(nextExpr)) {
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
                    var next = if (trimmed.length > 1) trimmed.dropLast(1).trimEnd() else ""
                    if (next.length >= 2 && next.last() in listOf('+', '-', '×', '÷', '*', '/') && next[next.length - 2] == ' ') {
                        next += " "
                    }
                    updateExpression(next)
                }
            }
            "=" -> {
                val evaluated = evaluateExpression(expressionText)
                if (evaluated.isNotEmpty()) {
                    expressionText = evaluated
                    onAmountChange(evaluated)
                }
                onDone()
            }
            "(" -> {
                val trimmed = expressionText.trimEnd()
                val lastChar = trimmed.lastOrNull()
                val prevChar = if (trimmed.length >= 2) trimmed[trimmed.length - 2] else null
                val next = when {
                    trimmed.isEmpty() || trimmed == "0" -> "("
                    lastChar == '(' -> "$trimmed("
                    lastChar == '-' && (prevChar == null || prevChar == '(') -> "$trimmed("
                    lastChar in listOf('+', '-', '×', '÷', '*', '/') -> {
                        if (expressionText.endsWith(" ")) "$expressionText(" else "$trimmed ("
                    }
                    lastChar == '.' -> "${trimmed.dropLast(1).ifEmpty { "0" }} × ("
                    else -> "$trimmed × ("
                }
                updateExpression(next)
            }
            ")" -> {
                val openCount = expressionText.count { it == '(' }
                val closeCount = expressionText.count { it == ')' }
                if (openCount > closeCount) {
                    val trimmed = expressionText.trimEnd()
                    val lastChar = trimmed.lastOrNull()
                    if (lastChar != null && (lastChar.isDigit() || lastChar == ')' || lastChar == '.')) {
                        val next = if (lastChar == '.') "${trimmed}0)" else "$trimmed)"
                        updateExpression(next)
                    }
                }
            }
            "+", "-", "×", "÷" -> {
                if (expressionText.isNotEmpty()) {
                    val trimmed = expressionText.trimEnd()
                    val lastChar = trimmed.lastOrNull()
                    val prevChar = if (trimmed.length >= 2) trimmed[trimmed.length - 2] else null
                    when {
                        lastChar == '(' -> {
                            if (key == "-") {
                                updateExpression("$trimmed-")
                            }
                        }
                        lastChar == '-' && (prevChar == null || prevChar == '(') -> {
                            if (key == "+" && prevChar == '(') {
                                updateExpression(trimmed.dropLast(1))
                            }
                        }
                        lastChar in listOf('+', '-', '×', '÷', '*', '/') -> {
                            val withoutLast = trimmed.dropLast(1).trimEnd()
                            if (withoutLast.isNotEmpty()) {
                                updateExpression("$withoutLast $key ")
                            }
                        }
                        else -> {
                            val cleanTrimmed = if (lastChar == '.') trimmed.dropLast(1).ifEmpty { "0" } else trimmed
                            updateExpression("$cleanTrimmed $key ")
                        }
                    }
                }
            }
            "." -> {
                val numericSuffix = expressionText.takeLastWhile { it.isDigit() || it == '.' }
                if (!numericSuffix.contains('.')) {
                    val trimmed = expressionText.trimEnd()
                    val next = when {
                        trimmed.isEmpty() -> "0."
                        trimmed.endsWith(")") -> "$trimmed × 0."
                        numericSuffix.isEmpty() -> "${expressionText}0."
                        else -> "$expressionText."
                    }
                    updateExpression(next)
                }
            }
            "00" -> {
                val numericSuffix = expressionText.takeLastWhile { it.isDigit() || it == '.' }
                val trimmed = expressionText.trimEnd()
                val next = when {
                    trimmed.endsWith(")") -> "$trimmed × 0"
                    numericSuffix.isEmpty() -> "${expressionText}0"
                    numericSuffix == "0" -> expressionText
                    else -> "${expressionText}00"
                }
                updateExpression(next)
            }
            else -> {
                val numericSuffix = expressionText.takeLastWhile { it.isDigit() || it == '.' }
                val trimmed = expressionText.trimEnd()
                val next = when {
                    trimmed.endsWith(")") -> "$trimmed × $key"
                    numericSuffix == "0" -> expressionText.dropLast(1) + key
                    else -> expressionText + key
                }
                updateExpression(next)
            }
        }
    }

    val isOperatorActive = hasMathExpression(expressionText)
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
        containerColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.055f),
        contentColor: Color = MaterialTheme.colorScheme.onSurface,
        fontSize: Int = 21,
        fontWeight: FontWeight = FontWeight.SemiBold,
        isBackspace: Boolean = false
    ) {
        val currentOnClick by rememberUpdatedState { onKeyClick(label) }
        val keyModifier = if (isBackspace) {
            val interactionSource = remember { MutableInteractionSource() }
            val repeatScope = rememberCoroutineScope()
            modifier
                .height(height)
                .clip(RoundedCornerShape(12.dp))
                .indication(interactionSource, LocalIndication.current)
                .semantics {
                    role = Role.Button
                    contentDescription = "Backspace"
                }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        val press = PressInteraction.Press(down.position)
                        interactionSource.tryEmit(press)
                        currentOnClick()
                        val repeatJob = repeatScope.launch {
                            delay(380L)
                            var step = 0
                            while (isActive) {
                                currentOnClick()
                                step++
                                delay(if (step < 6) 75L else 42L)
                            }
                        }
                        val up = try {
                            waitForUpOrCancellation()
                        } finally {
                            repeatJob.cancel()
                        }
                        if (up != null) {
                            up.consume()
                            interactionSource.tryEmit(PressInteraction.Release(press))
                        } else {
                            interactionSource.tryEmit(PressInteraction.Cancel(press))
                        }
                    }
                }
        } else {
            modifier
                .height(height)
                .clip(RoundedCornerShape(12.dp))
                .clickable { currentOnClick() }
        }

        Surface(
            modifier = keyModifier,
            color = containerColor,
            shape = RoundedCornerShape(12.dp),
            shadowElevation = 0.dp,
            tonalElevation = 0.dp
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
                        color = contentColor,
                        maxLines = 1
                    )
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null
            ) { /* consume taps on spaces between buttons so calculator stays open */ }
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(keySpacing)
    ) {
        // Prominent Equation Display & Done Bar (equation shown ONLY here above the calculator)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
            tonalElevation = 0.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val textMeasurer = rememberTextMeasurer()
                val line1ScrollState = rememberScrollState()
                val coroutineScope = rememberCoroutineScope()
                val exprTextStyle = remember {
                    TextStyle(
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        lineHeight = 23.sp
                    )
                }
                val displayExpr = expressionText.ifBlank { "0" }

                Column(modifier = Modifier.weight(1f)) {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val containerWidthPx = constraints.maxWidth
                        val twoLineMeasure = remember(displayExpr, containerWidthPx) {
                            if (containerWidthPx > 0) {
                                textMeasurer.measure(
                                    text = AnnotatedString(displayExpr),
                                    style = exprTextStyle,
                                    maxLines = 2,
                                    constraints = Constraints(maxWidth = containerWidthPx)
                                )
                            } else null
                        }
                        val overflowsTwoLines = twoLineMeasure?.hasVisualOverflow == true

                        if (!overflowsTwoLines || containerWidthPx <= 0) {
                            Text(
                                text = displayExpr,
                                style = exprTextStyle,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2
                            )
                        } else {
                            // Find the longest trailing substring that fits cleanly on Line 2
                            val splitIdx = remember(displayExpr, containerWidthPx) {
                                var lo = 0
                                var hi = displayExpr.length
                                while (lo < hi) {
                                    val mid = (lo + hi) / 2
                                    val sub = displayExpr.substring(mid).trimStart()
                                    val w = textMeasurer.measure(
                                        text = AnnotatedString(sub),
                                        style = exprTextStyle,
                                        maxLines = 1,
                                        softWrap = false
                                    ).size.width
                                    if (w <= containerWidthPx) {
                                        hi = mid
                                    } else {
                                        lo = mid + 1
                                    }
                                }
                                val exactIdx = lo.coerceIn(0, (displayExpr.length - 1).coerceAtLeast(0))
                                if (exactIdx > 0 && displayExpr[exactIdx - 1] != ' ' && displayExpr[exactIdx] != ' ') {
                                    val nextSpace = displayExpr.indexOf(' ', startIndex = exactIdx)
                                    if (nextSpace != -1 && nextSpace + 1 < displayExpr.length && nextSpace - exactIdx <= 12) {
                                        nextSpace + 1
                                    } else {
                                        exactIdx
                                    }
                                } else {
                                    exactIdx
                                }
                            }

                            val line1Text = displayExpr.substring(0, splitIdx).trimEnd()
                            val line2Text = displayExpr.substring(splitIdx).trimStart()

                            LaunchedEffect(displayExpr, line1ScrollState.maxValue) {
                                if (line1ScrollState.maxValue > 0) {
                                    line1ScrollState.scrollTo(line1ScrollState.maxValue)
                                }
                            }

                            Column(modifier = Modifier.fillMaxWidth()) {
                                if (line1Text.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (line1ScrollState.value > 2) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = primaryColor.copy(alpha = 0.14f),
                                                modifier = Modifier
                                                    .padding(end = 4.dp)
                                                    .clickable {
                                                        coroutineScope.launch {
                                                            line1ScrollState.animateScrollTo(0)
                                                        }
                                                    }
                                            ) {
                                                Text(
                                                    text = "◀ …",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = primaryColor,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .horizontalScroll(line1ScrollState)
                                        ) {
                                            Text(
                                                text = line1Text,
                                                style = exprTextStyle,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                        if (line1ScrollState.value < line1ScrollState.maxValue - 2) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = primaryColor.copy(alpha = 0.14f),
                                                modifier = Modifier
                                                    .padding(start = 4.dp)
                                                    .clickable {
                                                        coroutineScope.launch {
                                                            line1ScrollState.animateScrollTo(line1ScrollState.maxValue)
                                                        }
                                                    }
                                            ) {
                                                Text(
                                                    text = "… ▶",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = primaryColor,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = line2Text,
                                    style = exprTextStyle,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .draggable(
                                            orientation = Orientation.Horizontal,
                                            state = rememberDraggableState { delta ->
                                                coroutineScope.launch {
                                                    line1ScrollState.scrollBy(-delta)
                                                }
                                            }
                                        )
                                )
                            }
                        }
                    }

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

        val opBg = primaryColor.copy(alpha = 0.13f)
        val parenBg = primaryColor.copy(alpha = 0.085f)

        // Row 1: C, (, ), ÷, ×, ⌫
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CalcKey(
                label = "C",
                modifier = Modifier.weight(1f),
                containerColor = Color(0xFFFEE2E2),
                contentColor = Color(0xFFDC2626),
                fontSize = 19,
                fontWeight = FontWeight.ExtraBold
            )
            CalcKey(
                label = "(",
                modifier = Modifier.weight(1f),
                containerColor = parenBg,
                contentColor = primaryColor,
                fontSize = 20,
                fontWeight = FontWeight.Bold
            )
            CalcKey(
                label = ")",
                modifier = Modifier.weight(1f),
                containerColor = parenBg,
                contentColor = primaryColor,
                fontSize = 20,
                fontWeight = FontWeight.Bold
            )
            CalcKey(
                label = "÷",
                modifier = Modifier.weight(1f),
                containerColor = opBg,
                contentColor = primaryColor,
                fontSize = 22,
                fontWeight = FontWeight.Bold
            )
            CalcKey(
                label = "×",
                modifier = Modifier.weight(1f),
                containerColor = opBg,
                contentColor = primaryColor,
                fontSize = 22,
                fontWeight = FontWeight.Bold
            )
            CalcKey(
                label = "⌫",
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f),
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                isBackspace = true
            )
        }

        // Row 2: 7, 8, 9, -
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(keySpacing)
        ) {
            CalcKey("7", modifier = Modifier.weight(1f))
            CalcKey("8", modifier = Modifier.weight(1f))
            CalcKey("9", modifier = Modifier.weight(1f))
            CalcKey(
                label = "-",
                modifier = Modifier.weight(1f),
                containerColor = opBg,
                contentColor = primaryColor,
                fontSize = 26,
                fontWeight = FontWeight.ExtraBold
            )
        }

        // Rows 3-4: [4,5,6] & [1,2,3] on the left, and an extra-large 2-row-tall '+' directly above '=' on the right!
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
                    CalcKey("4", modifier = Modifier.weight(1f))
                    CalcKey("5", modifier = Modifier.weight(1f))
                    CalcKey("6", modifier = Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(keySpacing)
                ) {
                    CalcKey("1", modifier = Modifier.weight(1f))
                    CalcKey("2", modifier = Modifier.weight(1f))
                    CalcKey("3", modifier = Modifier.weight(1f))
                }
            }

            // Extra-large, high-visibility '+' button spanning 2 full rows directly above '='
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(plusHeight)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onKeyClick("+") },
                color = primaryColor,
                shape = RoundedCornerShape(14.dp),
                shadowElevation = 0.dp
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
                fontSize = 24,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}
