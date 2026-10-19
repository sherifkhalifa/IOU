package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.PersonEntity
import com.example.util.CurrencyOption
import com.example.util.ThemeHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDebtBottomSheet(
    allPersons: List<PersonEntity>,
    preselectedPersonId: Long? = null,
    currency: CurrencyOption,
    onDismiss: () -> Unit,
    onResolveContactFromUri: (Uri) -> Pair<String, String>?,
    onSaveDebt: (
        personId: Long,
        newPersonName: String?,
        newPersonPhone: String?,
        amount: Double,
        isIOwe: Boolean, // true = I owe them, false = they owe me
        note: String?,
        imageUri: String?
    ) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val defaultTypeSetting = remember { ThemeHelper.getDefaultDebtType(context) }
    // User requested: "make the default i owe and a setting to change the default"
    var isIOwe by remember { mutableStateOf(defaultTypeSetting == "I_OWE") }

    var selectedPersonId by remember { mutableStateOf(preselectedPersonId) }
    var isNewPersonMode by remember { mutableStateOf(preselectedPersonId == null && allPersons.isEmpty()) }
    var newPersonName by remember { mutableStateOf("") }
    var newPersonPhone by remember { mutableStateOf("") }

    var amountText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var attachedImageUri by remember { mutableStateOf<Uri?>(null) }
    var showCalculator by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) attachedImageUri = uri
    }

    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickContact()
    ) { uri: Uri? ->
        if (uri != null) {
            val resolved = onResolveContactFromUri(uri)
            if (resolved != null) {
                newPersonName = resolved.first
                newPersonPhone = resolved.second
                isNewPersonMode = true
                selectedPersonId = null
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = "Add Debt",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Debt Direction Switcher: "I owe them" vs "They owe me" (Defaults to "I owe them")
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = isIOwe,
                    onClick = { isIOwe = true },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = Color(0xFFEF4444),
                        activeContentColor = Color.White
                    )
                ) {
                    Text("I owe them", fontWeight = FontWeight.Bold)
                }
                SegmentedButton(
                    selected = !isIOwe,
                    onClick = { isIOwe = false },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = Color(0xFF10B981),
                        activeContentColor = Color.White
                    )
                ) {
                    Text("They owe me", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Contact Selector
            if (preselectedPersonId == null) {
                Text(
                    text = "Person",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { contactPickerLauncher.launch(null) },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(imageVector = Icons.Default.ContactPhone, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Phone Contacts")
                    }

                    FilterChip(
                        selected = isNewPersonMode,
                        onClick = {
                            isNewPersonMode = true
                            selectedPersonId = null
                        },
                        leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("New Person") }
                    )

                    allPersons.forEach { person ->
                        FilterChip(
                            selected = selectedPersonId == person.id && !isNewPersonMode,
                            onClick = {
                                selectedPersonId = person.id
                                isNewPersonMode = false
                            },
                            label = { Text(person.name) }
                        )
                    }
                }

                if (isNewPersonMode) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = newPersonName,
                        onValueChange = {
                            newPersonName = it
                            errorMessage = null
                        },
                        label = { Text("Person Name *") },
                        placeholder = { Text("e.g. Ahmed") },
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newPersonPhone,
                        onValueChange = { newPersonPhone = it },
                        label = { Text("Phone Number (optional)") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Amount Field: Allows zero entry (0, 0.0), Strictly blocks text!
            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    // Reject non-numeric input (allow only digits and decimal point)
                    if (input.isEmpty() || input.matches("^\\d*\\.?\\d*$".toRegex())) {
                        amountText = input
                        errorMessage = null
                    }
                },
                label = { Text("Amount (${currency.symbol}) * (0 allowed, no text)") },
                placeholder = { Text("0") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = {
                    IconButton(onClick = { showCalculator = true }) {
                        Icon(
                            imageVector = Icons.Default.Calculate,
                            contentDescription = "Open Calculator",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Note / Description
            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text("Note / Description (optional)") },
                placeholder = { Text("e.g. Lunch, Loan, Maintenance") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Photo attachment
            if (attachedImageUri != null) {
                Box(
                    modifier = Modifier
                        .size(90.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                ) {
                    AsyncImage(
                        model = attachedImageUri,
                        contentDescription = "Receipt photo",
                        modifier = Modifier.matchParentSize(),
                        contentScale = ContentScale.Crop
                    )
                    IconButton(
                        onClick = { attachedImageUri = null },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(26.dp)
                            .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Remove photo", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            } else {
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Attach Photo (optional)")
                }
            }

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Save Button
            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull()
                    // Allow zero entry (amount >= 0.0)
                    if (amount == null || amount < 0.0) {
                        errorMessage = "Please enter a valid amount (0 or positive number)"
                        return@Button
                    }
                    if (preselectedPersonId == null) {
                        if (isNewPersonMode && newPersonName.isBlank()) {
                            errorMessage = "Please enter a person name"
                            return@Button
                        }
                        if (!isNewPersonMode && selectedPersonId == null) {
                            errorMessage = "Please select or enter a person"
                            return@Button
                        }
                    }

                    onSaveDebt(
                        selectedPersonId ?: preselectedPersonId ?: 0L,
                        if (isNewPersonMode) newPersonName.trim() else null,
                        if (isNewPersonMode) newPersonPhone.trim() else null,
                        amount,
                        isIOwe,
                        if (noteText.isNotBlank()) noteText.trim() else null,
                        attachedImageUri?.toString()
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isIOwe) Color(0xFFEF4444) else Color(0xFF10B981)
                )
            ) {
                Text(
                    text = "Save",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (showCalculator) {
        CalculatorDialog(
            initialValue = amountText,
            onDismiss = { showCalculator = false },
            onConfirmResult = { calculated ->
                amountText = calculated
                showCalculator = false
                errorMessage = null
            }
        )
    }
}
