package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import com.example.util.IouDatePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.util.IouStrings
import com.example.util.str
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.DebtViewModel
import com.example.ui.components.CalculatorKeypad
import com.example.util.CurrencyHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPaymentScreen(
    personId: Long,
    targetDebtId: Long? = null,
    viewModel: DebtViewModel,
    onNavigateBack: () -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val themeOption by viewModel.themeOption.collectAsState()
    val defaultCurrency by viewModel.currency.collectAsState()
    val allPersons by viewModel.personSummaries.collectAsState()
    val allItems by viewModel.allItems.collectAsState()

    val personSummary = remember(personId, allPersons) {
        allPersons.find { it.person.id == personId }
    }
    val person = personSummary?.person

    val targetDebt = remember(targetDebtId, allItems) {
        if (targetDebtId != null) allItems.find { it.id == targetDebtId } else null
    }

    // Direction default: opposite the original debt or current balance
    // If targetDebt < 0 (I owe), default is "They Owe (+)" (isIOwe = false)
    // If targetDebt > 0 (they owe), default is "I Owe (-)" (isIOwe = true)
    val initialIsIOwe = remember(targetDebt, personSummary) {
        if (targetDebt != null) {
            targetDebt.amount > 0
        } else {
            (personSummary?.netBalance ?: 0.0) >= 0
        }
    }

    var isIOwe by remember { mutableStateOf(initialIsIOwe) }
    var amountText by remember { mutableStateOf("") }
    var noteText by remember {
        mutableStateOf(if (targetDebtId != null) "Partial Payment [ref:$targetDebtId]" else "Payment")
    }
    var selectedDateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showDatePickerDialog by remember { mutableStateOf(false) }

    // Partial payment currency locked to match original debt
    val isCurrencyLocked = targetDebt != null
    var paymentCurrency by remember {
        mutableStateOf(
            targetDebt?.currencyCode?.let { CurrencyHelper.getOptionByCode(it) } ?: defaultCurrency
        )
    }
    var showCurrencyDialog by remember { mutableStateOf(false) }

    var isCalculatorVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val currentDateFormat by viewModel.dateFormat.collectAsState()
    val dateFormat = remember(currentDateFormat) {
        SimpleDateFormat(currentDateFormat, Locale.US)
    }

    BackHandler {
        if (isCalculatorVisible) {
            isCalculatorVisible = false
        } else {
            onNavigateBack()
        }
    }

    // Compose Material 3 DatePickerDialog
    if (showDatePickerDialog) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = IouDatePickerDefaults.localMillisToUtcPickerMillis(selectedDateMillis)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePickerDialog = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let {
                        selectedDateMillis = IouDatePickerDefaults.combinePickerDateWithTime(it)
                    }
                    showDatePickerDialog = false
                }) {
                    Text("OK", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePickerDialog = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(
                state = datePickerState,
                dateFormatter = IouDatePickerDefaults.formatter
            )
        }
    }

    if (showCurrencyDialog && !isCurrencyLocked) {
        AlertDialog(
            onDismissRequest = { showCurrencyDialog = false },
            title = { Text("Currency for this Payment", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Select currency for this payment:", fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    CurrencyHelper.POPULAR_CURRENCIES.forEach { curr ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    paymentCurrency = curr
                                    showCurrencyDialog = false
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = paymentCurrency.code == curr.code,
                                onClick = {
                                    paymentCurrency = curr
                                    showCurrencyDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("${curr.name} (${curr.symbol})", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showCurrencyDialog = false }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (targetDebt != null) str("Partial Payment", "سداد جزء من الدين", "Paiement partiel", "Pago parcial", "Teilzahlung") else IouStrings.recordPayment(), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = themeOption.primaryColor,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null
                ) {
                    isCalculatorVisible = false
                    keyboardController?.hide()
                    focusManager.clearFocus()
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    ) {
                        isCalculatorVisible = false
                        keyboardController?.hide()
                        focusManager.clearFocus()
                    }
                    .padding(horizontal = 18.dp, vertical = 12.dp)
                    .padding(bottom = if (isCalculatorVisible) 280.dp else 10.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header info with target debt details
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(14.dp)
                            .clickable(
                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                indication = null
                            ) {
                                isCalculatorVisible = false
                                keyboardController?.hide()
                                focusManager.clearFocus()
                            }
                    ) {
                        Text(
                            text = "Payment for: ${person?.name ?: "Contact"}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        if (targetDebt != null) {
                            val origAmt = abs(targetDebt.amount)
                            val isDebtTheyOwe = targetDebt.amount > 0
                            Text(
                                text = "Original Debt: ${if (isDebtTheyOwe) "They Owe" else "You Owe"} ${CurrencyHelper.formatAmount(origAmt, paymentCurrency)}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDebtTheyOwe) Color(0xFF16A34A) else Color(0xFFDC2626)
                            )
                        } else {
                            Text(
                                text = "This will offset the ledger balance for this contact.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Direction Selector: "I Owe (-)" on Left (Red), "They Owe (+)" on Right (Green)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = isIOwe,
                        onClick = {
                            isIOwe = true
                            isCalculatorVisible = false
                            keyboardController?.hide()
                            focusManager.clearFocus()
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = Color(0xFFDC2626),
                            activeContentColor = Color.White
                        )
                    ) {
                        Text("I Owe (-)", fontWeight = FontWeight.Bold)
                    }
                    SegmentedButton(
                        selected = !isIOwe,
                        onClick = {
                            isIOwe = false
                            isCalculatorVisible = false
                            keyboardController?.hide()
                            focusManager.clearFocus()
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = Color(0xFF16A34A),
                            activeContentColor = Color.White
                        )
                    ) {
                        Text("They Owe (+)", fontWeight = FontWeight.Bold)
                    }
                }

                // Amount input with Currency Badge & Calculator
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null
                        ) {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                            isCalculatorVisible = true
                        }
                ) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = {
                            amountText = it
                            errorMessage = null
                        },
                        readOnly = true,
                        label = { Text("Payment Amount *") },
                        placeholder = { Text("0.00") },
                        leadingIcon = {
                            Surface(
                                modifier = Modifier
                                    .padding(start = 8.dp)
                                    .clickable(enabled = !isCurrencyLocked) {
                                        isCalculatorVisible = false
                                        showCurrencyDialog = true
                                    },
                                shape = RoundedCornerShape(6.dp),
                                color = if (isCurrencyLocked) {
                                    MaterialTheme.colorScheme.surfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = paymentCurrency.symbol,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isCurrencyLocked) Color.Gray else MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontSize = 13.sp
                                    )
                                    if (isCurrencyLocked) {
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = "Locked to debt currency",
                                            tint = Color.Gray,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                        },
                        trailingIcon = {
                            IconButton(onClick = {
                                isCalculatorVisible = !isCalculatorVisible
                                if (isCalculatorVisible) {
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                }
                            }) {
                                Icon(
                                    imageVector = Icons.Default.Calculate,
                                    contentDescription = "Calculator",
                                    tint = if (isCalculatorVisible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged {
                                if (it.isFocused) {
                                    isCalculatorVisible = true
                                }
                            },
                        isError = errorMessage != null,
                        supportingText = errorMessage?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Overlay to reliably capture tap anywhere in amount area and open calculator
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .padding(start = 72.dp, end = 48.dp)
                            .clickable(
                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                indication = null
                            ) {
                                keyboardController?.hide()
                                focusManager.clearFocus()
                                isCalculatorVisible = true
                            }
                    )
                }

                // Overpayment / Balance Impact Preview Card
                val enteredAmt = CurrencyHelper.parseAmount(amountText) ?: 0.0
                if (enteredAmt > 0 && targetDebt != null) {
                    val origAmt = abs(targetDebt.amount)
                    val remaining = origAmt - enteredAmt
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = when {
                            abs(remaining) <= 0.001 -> Color(0xFFDCFCE7)
                            remaining > 0 -> MaterialTheme.colorScheme.surfaceVariant
                            else -> Color(0xFFFFE4E6)
                        }
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            when {
                                abs(remaining) <= 0.001 -> {
                                    Text(str("This payment will fully settle the debt.", "هذا السداد سيسوي المعاملة بالكامل.", "Ce paiement réglera totalement la dette.", "Este pago saldará la deuda por completo.", "Diese Zahlung begleicht die Schuld vollständig."), fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF15803D))
                                }
                                remaining > 0 -> {
                                    Text("${str("Remaining balance after payment", "المتبقي بعد السداد", "Solde restant après paiement", "Saldo restante tras el pago", "Restbetrag nach Zahlung")}: ${CurrencyHelper.formatAmount(remaining, paymentCurrency)}", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                }
                                else -> {
                                    val over = abs(remaining)
                                    val newDirection = if (targetDebt.amount > 0) str("You will now owe them", "ستصبح أنت مدين له", "Vous lui devrez désormais", "Ahora le deberás tú", "Sie schulden ihm nun") else str("They will now owe you", "سيصبح هو مدين لك", "Il vous devra désormais", "Ahora te deberá a ti", "Er schuldet Ihnen nun")
                                    Text(
                                        text = "${str("Overpayment by", "زيادة في السداد بمقدار", "Surpaiement de", "Pago en exceso de", "Überzahlung von")} ${CurrencyHelper.formatAmount(over, paymentCurrency)}: $newDirection ${CurrencyHelper.formatAmount(over, paymentCurrency)}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = Color(0xFFB91C1C)
                                    )
                                }
                            }
                        }
                    }
                }

                // Date Picker field
                OutlinedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            isCalculatorVisible = false
                            keyboardController?.hide()
                            focusManager.clearFocus()
                            showDatePickerDialog = true
                        },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("${IouStrings.date()}: ${IouDatePickerDefaults.sanitizeMonthText(dateFormat.format(Date(selectedDateMillis)))}", fontWeight = FontWeight.SemiBold)
                        }
                        Text(IouStrings.change(), color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Description
                OutlinedTextField(
                    value = noteText,
                    onValueChange = {
                        noteText = it
                        isCalculatorVisible = false
                    },
                    label = { Text(IouStrings.description()) },
                    leadingIcon = { Icon(Icons.Default.Notes, contentDescription = null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { if (it.isFocused) isCalculatorVisible = false },
                    maxLines = 2,
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Save Payment Button
                Button(
                    onClick = {
                        isCalculatorVisible = false
                        keyboardController?.hide()
                        focusManager.clearFocus()
                        val amt = CurrencyHelper.parseAmount(amountText)
                        if (amt == null || amt <= 0.0) {
                            errorMessage = "Please enter a valid amount"
                            return@Button
                        }

                        // If I Owe: sign is negative (-abs(amt))
                        // If They Owe: sign is positive (+abs(amt))
                        val signedAmount = if (isIOwe) -abs(amt) else abs(amt)

                        viewModel.addPayment(
                            personId = personId,
                            amount = signedAmount,
                            note = noteText.trim().ifEmpty { "Payment" },
                            date = selectedDateMillis,
                            currencyCode = if (paymentCurrency.code != defaultCurrency.code) paymentCurrency.code else null
                        ) {
                            onNavigateBack()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(str("Save Payment", "حفظ الدفعة / السداد", "Enregistrer le paiement", "Guardar pago", "Zahlung speichern"), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Anchored Calculator Keypad
            AnimatedVisibility(
                visible = isCalculatorVisible,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null
                        ) { /* consume taps inside calculator area */ },
                    shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    shadowElevation = 8.dp
                ) {
                    CalculatorKeypad(
                        amountText = amountText,
                        onAmountChange = {
                            amountText = it
                            errorMessage = null
                        },
                        onDone = { isCalculatorVisible = false },
                        onClose = { isCalculatorVisible = false },
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}
