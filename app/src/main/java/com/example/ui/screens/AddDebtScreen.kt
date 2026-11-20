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
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Switch
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import com.example.util.IouDatePickerDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.DebtViewModel
import com.example.ui.components.CalculatorKeypad
import com.example.util.CurrencyHelper
import com.example.util.CurrencyOption
import com.example.util.IouStrings
import com.example.util.RecurrenceHelper
import com.example.util.str
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.layout.ExperimentalLayoutApi

import androidx.compose.material.icons.filled.Folder

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddDebtScreen(
    viewModel: DebtViewModel,
    preselectedPersonId: Long? = null,
    initialFolderId: Long? = null,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val themeOption by viewModel.themeOption.collectAsState()
    val defaultCurrency by viewModel.currency.collectAsState()
    val allPersons by viewModel.personSummaries.collectAsState()

    var selectedPersonId by remember { mutableStateOf(preselectedPersonId ?: allPersons.firstOrNull()?.person?.id) }
    var personMenuExpanded by remember { mutableStateOf(false) }

    var selectedFolderId by remember { mutableStateOf(initialFolderId ?: 0L) }
    var folderMenuExpanded by remember { mutableStateOf(false) }
    val personFolders by remember(selectedPersonId) {
        if (selectedPersonId != null) {
            viewModel.getFoldersForPerson(selectedPersonId!!)
        } else {
            kotlinx.coroutines.flow.flowOf(emptyList())
        }
    }.collectAsState(initial = emptyList())

    var amountText by remember { mutableStateOf("") }
    var isIOwe by remember { mutableStateOf(true) } // Default: I owe them (-)
    var noteText by remember { mutableStateOf("") }
    var selectedDateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showDatePickerDialog by remember { mutableStateOf(false) }

    // Recurring payment state
    var isRecurring by remember { mutableStateOf(false) }
    var recurrenceInterval by remember { mutableStateOf("MONTHLY") } // "WEEKLY", "MONTHLY", "YEARLY", "DAILY", "CUSTOM"
    var selectedDailyWeekdays by remember { mutableStateOf<Set<String>>(emptySet()) }
    var customIntervalValue by remember { mutableStateOf("3") }
    var customIntervalUnit by remember { mutableStateOf("Days") }
    var recurrenceEndType by remember { mutableStateOf("INDEFINITE") } // "INDEFINITE", "UNTIL_DATE", "OCCURRENCES"
    var recurrenceEndDateMillis by remember { mutableLongStateOf(System.currentTimeMillis() + 90L * 24 * 3600 * 1000L) }
    var showRecurrenceDatePicker by remember { mutableStateOf(false) }
    var recurrenceCountText by remember { mutableStateOf("6") }

    // Currency for THIS specific debt (doesn't alter default app currency)
    var debtCurrency by remember { mutableStateOf(defaultCurrency) }
    var showCurrencyDialog by remember { mutableStateOf(false) }

    val initialPersonId = remember { preselectedPersonId ?: allPersons.firstOrNull()?.person?.id }
    val initialFolderIdValue = initialFolderId ?: 0L
    val initialDateMillis = remember { selectedDateMillis }
    val initialCurrencyCode = remember { defaultCurrency.code }

    var isCalculatorVisible by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showUnsavedChangesDialog by remember { mutableStateOf(false) }

    val hasUnsavedChanges =
        selectedPersonId != initialPersonId ||
        selectedFolderId != initialFolderIdValue ||
        amountText.isNotBlank() ||
        !isIOwe ||
        noteText.isNotBlank() ||
        selectedDateMillis != initialDateMillis ||
        debtCurrency.code != initialCurrencyCode ||
        isRecurring

    fun handleBackNavigation() {
        if (hasUnsavedChanges) {
            isCalculatorVisible = false
            keyboardController?.hide()
            focusManager.clearFocus()
            showUnsavedChangesDialog = true
        } else {
            onNavigateBack()
        }
    }

    fun attemptSave() {
        val amt = CurrencyHelper.parseAmount(amountText)
        if (amt == null || amt < 0.0) {
            errorMessage = "Please enter 0 or a valid positive amount"
            return
        }
        val personId = selectedPersonId
        if (personId == null || personId <= 0) {
            errorMessage = "Please select a contact"
            return
        }

        val maxCount = if (isRecurring && recurrenceEndType == "OCCURRENCES") {
            recurrenceCountText.toIntOrNull() ?: 6
        } else null

        val endDate = if (isRecurring && recurrenceEndType == "UNTIL_DATE") {
            recurrenceEndDateMillis
        } else null

        val finalInterval = if (isRecurring) {
            when (recurrenceInterval) {
                "CUSTOM" -> {
                    val count = customIntervalValue.toIntOrNull()?.coerceAtLeast(1) ?: 3
                    "Every $count $customIntervalUnit"
                }
                "DAILY" -> RecurrenceHelper.encodeDailyInterval(selectedDailyWeekdays)
                else -> recurrenceInterval
            }
        } else null

        viewModel.addDebt(
            personId = personId,
            amount = amt,
            isIOwe = isIOwe,
            note = noteText.trim().ifEmpty { null },
            date = selectedDateMillis,
            currencyCode = if (debtCurrency.code != defaultCurrency.code) debtCurrency.code else null,
            isRecurring = isRecurring,
            recurrenceInterval = finalInterval,
            recurrenceEndType = if (isRecurring) recurrenceEndType else null,
            recurrenceEndDate = endDate,
            recurrenceMaxCount = maxCount,
            folderId = selectedFolderId
        ) {
            onNavigateBack()
        }
    }

    val currentDateFormat by viewModel.dateFormat.collectAsState()
    val dateFormat = remember(currentDateFormat) {
        SimpleDateFormat(currentDateFormat, Locale.US)
    }

    BackHandler {
        if (isCalculatorVisible) {
            isCalculatorVisible = false
        } else {
            handleBackNavigation()
        }
    }

    if (showUnsavedChangesDialog) {
        AlertDialog(
            onDismissRequest = { showUnsavedChangesDialog = false },
            title = {
                Text(
                    text = str("Unsaved Changes", "تغييرات غير محفوظة", "Modifications non enregistrées", "Cambios sin guardar", "Ungespeicherte Änderungen"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    str(
                        "You have unsaved changes. Do you want to save or discard them?",
                        "لديك تغييرات غير محفوظة. هل تريد حفظها أم تجاهلها؟",
                        "Vous avez des modifications non enregistrées. Voulez-vous les enregistrer ou les ignorer ?",
                        "Tienes cambios sin guardar. ¿Quieres guardarlos o descartarlos?",
                        "Sie haben ungespeicherte Änderungen. Möchten Sie speichern oder verwerfen?"
                    )
                )
            },
            confirmButton = {
                Button(onClick = {
                    showUnsavedChangesDialog = false
                    attemptSave()
                }) {
                    Text(str("Save", "حفظ", "Enregistrer", "Guardar", "Speichern"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { showUnsavedChangesDialog = false }) {
                        Text(str("Cancel", "إلغاء", "Annuler", "Cancelar", "Abbrechen"))
                    }
                    TextButton(onClick = {
                        showUnsavedChangesDialog = false
                        onNavigateBack()
                    }) {
                        Text(
                            text = str("Discard", "تجاهل", "Ignorer", "Descartar", "Verwerfen"),
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        )
    }

    // Material 3 Date Picker Dialog matching app theme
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

    if (showRecurrenceDatePicker) {
        val recurrenceDatePickerState = rememberDatePickerState(
            initialSelectedDateMillis = IouDatePickerDefaults.localMillisToUtcPickerMillis(recurrenceEndDateMillis)
        )
        DatePickerDialog(
            onDismissRequest = { showRecurrenceDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    recurrenceDatePickerState.selectedDateMillis?.let {
                        recurrenceEndDateMillis = IouDatePickerDefaults.combinePickerDateWithTime(it, recurrenceEndDateMillis)
                    }
                    showRecurrenceDatePicker = false
                }) {
                    Text("OK", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRecurrenceDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(
                state = recurrenceDatePickerState,
                dateFormatter = IouDatePickerDefaults.formatter
            )
        }
    }

    // Currency Picker Dialog
    if (showCurrencyDialog) {
        AlertDialog(
            onDismissRequest = { showCurrencyDialog = false },
            title = { Text("Currency for this Debt", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Select currency for this transaction only (app default remains ${defaultCurrency.code}):", fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    CurrencyHelper.POPULAR_CURRENCIES.forEach { curr ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    debtCurrency = curr
                                    showCurrencyDialog = false
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = debtCurrency.code == curr.code,
                                onClick = {
                                    debtCurrency = curr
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
                title = { Text(str("Add Debt", "إضافة معاملة", "Ajouter une dette", "Añadir deuda", "Schuld hinzufügen"), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { handleBackNavigation() }) {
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
                    .padding(bottom = if (isCalculatorVisible) 300.dp else 10.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Type Selector: I Owe Them (-) on the left (Red), They Owe Me (+) on the right (Green)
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
                        Text(IouStrings.iOwe(), fontWeight = FontWeight.Bold)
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
                        Text(IouStrings.theyOwe(), fontWeight = FontWeight.Bold)
                    }
                }

                // Contact selector if not preselected
                if (preselectedPersonId == null || preselectedPersonId <= 0) {
                    val selectedPerson = allPersons.find { it.person.id == selectedPersonId }?.person
                    ExposedDropdownMenuBox(
                        expanded = personMenuExpanded,
                        onExpandedChange = { personMenuExpanded = !personMenuExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedPerson?.name ?: "Select Contact *",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Contact") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = personMenuExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        ExposedDropdownMenu(
                            expanded = personMenuExpanded,
                            onDismissRequest = { personMenuExpanded = false }
                        ) {
                            allPersons.forEach { s ->
                                DropdownMenuItem(
                                    text = { Text(s.person.name) },
                                    onClick = {
                                        selectedPersonId = s.person.id
                                        personMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                if (personFolders.isNotEmpty() || selectedFolderId != 0L) {
                    val currentFolder = personFolders.find { it.id == selectedFolderId }
                    val currentFolderDisplay = currentFolder?.name ?: "No Folder (Root)"

                    ExposedDropdownMenuBox(
                        expanded = folderMenuExpanded,
                        onExpandedChange = { folderMenuExpanded = !folderMenuExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = currentFolderDisplay,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Folder / Subfolder") },
                            leadingIcon = { Icon(Icons.Default.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = folderMenuExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        ExposedDropdownMenu(
                            expanded = folderMenuExpanded,
                            onDismissRequest = { folderMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("No Folder (Root)") },
                                leadingIcon = { Icon(Icons.Default.Folder, contentDescription = null, tint = Color.Gray) },
                                onClick = {
                                    selectedFolderId = 0L
                                    folderMenuExpanded = false
                                }
                            )
                            personFolders.forEach { folder ->
                                val isSub = folder.parentFolderId != null && folder.parentFolderId != 0L
                                DropdownMenuItem(
                                    text = {
                                        Text(if (isSub) "  ↳ ${folder.name}" else folder.name)
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Default.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    },
                                    onClick = {
                                        selectedFolderId = folder.id
                                        folderMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Amount input with Currency Badge Button & Calculator trigger (No system numerical keyboard)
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
                        label = { Text("${IouStrings.amount()} *") },
                        placeholder = { Text("0.00") },
                        leadingIcon = {
                            // Small button with currency that can be changed for THIS debt
                            Surface(
                                modifier = Modifier
                                    .padding(start = 8.dp)
                                    .clickable {
                                        isCalculatorVisible = false
                                        showCurrencyDialog = true
                                    },
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = debtCurrency.symbol,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontSize = 13.sp
                                )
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
                    // Transparent clickable overlay covering the amount text area so tapping it ALWAYS re-opens the calculator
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

                // Description / Note field
                OutlinedTextField(
                    value = noteText,
                    onValueChange = {
                        noteText = it
                        isCalculatorVisible = false
                    },
                    label = { Text(IouStrings.description()) },
                    placeholder = { Text(str("e.g. Dinner, Rent, Loan, Groceries", "مثلاً: عشاء، إيجار، سلفة، مشتريات", "Ex: Dîner, Loyer, Prêt", "Ej: Cena, Alquiler, Préstamo", "z.B. Abendessen, Miete, Darlehen")) },
                    leadingIcon = { Icon(Icons.Default.Notes, contentDescription = null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { if (it.isFocused) isCalculatorVisible = false },
                    maxLines = 2,
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Recurring Payment Section
                OutlinedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            isCalculatorVisible = false
                            keyboardController?.hide()
                            focusManager.clearFocus()
                        },
                    shape = RoundedCornerShape(12.dp)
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Repeat, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(IouStrings.recurringPayment(), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Text(str("Schedule future recurrences automatically", "جدولة التكرار تلقائياً في المستقبل", "Planifier les récurrences", "Programar pagos futuros", "Zukünftige Zahlungen planen"), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Switch(
                                checked = isRecurring,
                                onCheckedChange = {
                                    isRecurring = it
                                    isCalculatorVisible = false
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                }
                            )
                        }

                        if (isRecurring) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Recurrence Frequency", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            Spacer(modifier = Modifier.height(6.dp))

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(
                                    "MONTHLY" to "Monthly",
                                    "WEEKLY" to "Weekly",
                                    "DAILY" to "Daily",
                                    "YEARLY" to "Yearly",
                                    "CUSTOM" to "Custom..."
                                ).forEach { (key, label) ->
                                    FilterChip(
                                        selected = recurrenceInterval == key,
                                        onClick = {
                                            recurrenceInterval = key
                                            isCalculatorVisible = false
                                            keyboardController?.hide()
                                            focusManager.clearFocus()
                                        },
                                        label = { Text(label, maxLines = 1, softWrap = false) }
                                    )
                                }
                            }

                            if (recurrenceInterval == "DAILY") {
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = str("Repeat on Days:", "تكرار في أيام:", "Répéter les jours :", "Repetir los días:", "An Tagen wiederholen:"),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            FilterChip(
                                                selected = selectedDailyWeekdays.isEmpty(),
                                                onClick = { selectedDailyWeekdays = emptySet() },
                                                label = { Text(str("All Days", "كل الأيام", "Tous", "Todos", "Täglich"), fontSize = 12.sp, maxLines = 1, softWrap = false) }
                                            )
                                            RecurrenceHelper.WEEKDAYS.forEach { day ->
                                                val dayLabel = str(day.shortEn, day.shortAr, day.shortFr, day.shortEs, day.shortDe)
                                                val isDaySelected = selectedDailyWeekdays.contains(day.code)
                                                FilterChip(
                                                    selected = isDaySelected,
                                                    onClick = {
                                                        val updated = if (isDaySelected) {
                                                            selectedDailyWeekdays - day.code
                                                        } else {
                                                            selectedDailyWeekdays + day.code
                                                        }
                                                        selectedDailyWeekdays = if (updated.size >= RecurrenceHelper.WEEKDAYS.size) emptySet() else updated
                                                    },
                                                    label = { Text(dayLabel, fontSize = 12.sp, maxLines = 1, softWrap = false) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (recurrenceInterval == "CUSTOM") {
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text("Repeat Every:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = customIntervalValue,
                                                onValueChange = { customIntervalValue = it.filter { ch -> ch.isDigit() } },
                                                label = { Text("Interval") },
                                                placeholder = { Text("3") },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                modifier = Modifier.width(90.dp),
                                                singleLine = true,
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            FlowRow(
                                                modifier = Modifier.weight(1f),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                listOf("Days", "Weeks", "Months").forEach { unit ->
                                                    FilterChip(
                                                        selected = customIntervalUnit.equals(unit, ignoreCase = true),
                                                        onClick = { customIntervalUnit = unit },
                                                        label = { Text(unit, fontSize = 12.sp, maxLines = 1, softWrap = false) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Stop Condition", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            Spacer(modifier = Modifier.height(6.dp))

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(
                                    "INDEFINITE" to "Indefinitely",
                                    "UNTIL_DATE" to "Until Date",
                                    "OCCURRENCES" to "Number of Times"
                                ).forEach { (key, label) ->
                                    FilterChip(
                                        selected = recurrenceEndType == key,
                                        onClick = { recurrenceEndType = key },
                                        label = { Text(label, maxLines = 1, softWrap = false) }
                                    )
                                }
                            }

                            if (recurrenceEndType == "UNTIL_DATE") {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showRecurrenceDatePicker = true },
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Recur Until: ${IouDatePickerDefaults.sanitizeMonthText(dateFormat.format(Date(recurrenceEndDateMillis)))}", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                        Text("Change", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            } else if (recurrenceEndType == "OCCURRENCES") {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = recurrenceCountText,
                                    onValueChange = { recurrenceCountText = it },
                                    label = { Text("Number of Occurrences") },
                                    placeholder = { Text("e.g. 6") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(8.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Save Button
                Button(
                    onClick = { attemptSave() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isRecurring) str("Schedule Recurring Debt", "جدولة المعاملة الدورية", "Planifier la dette récurrente", "Programar deuda periódica", "Wiederkehrende Schuld planen") else str("Save Debt", "حفظ المعاملة", "Enregistrer la dette", "Guardar deuda", "Schuld speichern"),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Anchored Calculator Keypad Overlay (Slides up and replaces keyboard)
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
                        onDone = {
                            isCalculatorVisible = false
                        },
                        onClose = {
                            isCalculatorVisible = false
                        },
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}
