package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import android.provider.ContactsContract
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.PickedContactData
import com.example.ui.DebtViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPersonScreen(
    viewModel: DebtViewModel,
    prefilledFolderId: Long? = null,
    onNavigateBack: () -> Unit
) {
    BackHandler { onNavigateBack() }

    val themeOption by viewModel.themeOption.collectAsState()
    val allFolders by viewModel.allFolders.collectAsState()

    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var selectedFolderId by remember { mutableStateOf(prefilledFolderId ?: viewModel.currentFolderId.value ?: 0L) }
    var folderMenuExpanded by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Multi-phone selection dialog state
    var pendingPhoneNumbers by remember { mutableStateOf<List<String>?>(null) }
    var selectedPhoneNumberIndex by remember { mutableStateOf(0) }
    var showNoContactsAppDialog by remember { mutableStateOf(false) }
    var fallbackContactsList by remember { mutableStateOf<List<Pair<String, String>>?>(null) }

    val context = LocalContext.current

    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        try {
            val uri: Uri? = result.data?.data
            if (uri != null) {
                val resolved: PickedContactData? = viewModel.resolveContactFromUri(uri)
                if (resolved != null) {
                    name = resolved.name
                    errorMessage = null
                    if (resolved.phoneNumbers.size > 1) {
                        pendingPhoneNumbers = resolved.phoneNumbers
                        selectedPhoneNumberIndex = 0
                    } else if (resolved.phoneNumbers.isNotEmpty()) {
                        phone = resolved.phoneNumbers.first()
                    }
                }
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Could not load contact details", Toast.LENGTH_SHORT).show()
        }
    }

    // Direct in-app contact selection dialog when no third-party contacts app is present
    if (fallbackContactsList != null) {
        val contacts = fallbackContactsList!!
        AlertDialog(
            onDismissRequest = { fallbackContactsList = null },
            title = { Text("Select Contact from Device", fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 350.dp)
                ) {
                    items(contacts.size) { idx ->
                        val item = contacts[idx]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    name = item.first
                                    phone = item.second
                                    errorMessage = null
                                    fallbackContactsList = null
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(item.first, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                if (item.second.isNotBlank()) {
                                    Text(item.second, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { fallbackContactsList = null }) { Text("Cancel") }
            }
        )
    }

    if (showNoContactsAppDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showNoContactsAppDialog = false },
            title = { Text("No Contacts App Found", fontWeight = FontWeight.Bold) },
            text = {
                Text("No contacts app or address book records were found on this system/device. You can enter the contact's name and phone number directly into the form fields.")
            },
            confirmButton = {
                Button(onClick = { showNoContactsAppDialog = false }) {
                    Text("Enter Manually")
                }
            }
        )
    }

    // Dialog for picking between multiple phone numbers
    if (pendingPhoneNumbers != null) {
        val numbers = pendingPhoneNumbers!!
        AlertDialog(
            onDismissRequest = {
                if (numbers.isNotEmpty()) phone = numbers[selectedPhoneNumberIndex]
                pendingPhoneNumbers = null
            },
            title = {
                Text("Select Phone Number", fontWeight = FontWeight.Bold)
            },
            text = {
                Column {
                    Text("Multiple phone numbers found for $name. Choose default:", fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    numbers.forEachIndexed { index, num ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedPhoneNumberIndex == index,
                                onClick = { selectedPhoneNumberIndex = index }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = num, fontSize = 14.sp)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (selectedPhoneNumberIndex in numbers.indices) {
                        phone = numbers[selectedPhoneNumberIndex]
                    }
                    pendingPhoneNumbers = null
                }) {
                    Text("Use Selected")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    if (numbers.isNotEmpty()) phone = numbers.first()
                    pendingPhoneNumbers = null
                }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add Contact", fontWeight = FontWeight.Bold) },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Pick from phone contacts button
            OutlinedButton(
                onClick = {
                    var launched = false
                    try {
                        val intent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
                        contactPickerLauncher.launch(intent)
                        launched = true
                    } catch (_: Exception) {
                        try {
                            val fallbackIntent = Intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI)
                            contactPickerLauncher.launch(fallbackIntent)
                            launched = true
                        } catch (_: Exception) {
                            launched = false
                        }
                    }
                    if (!launched) {
                        val deviceContacts = viewModel.queryAllDeviceContacts()
                        if (deviceContacts.isNotEmpty()) {
                            fallbackContactsList = deviceContacts
                        } else {
                            showNoContactsAppDialog = true
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ContactPhone,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Import from Phonebook Contacts")
            }

            // Name Field
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    errorMessage = null
                },
                label = { Text("Contact Name *") },
                placeholder = { Text("e.g. John Doe") },
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                isError = errorMessage != null,
                supportingText = errorMessage?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                shape = RoundedCornerShape(12.dp)
            )

            // Phone Field
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Phone Number") },
                placeholder = { Text("e.g. +1 555-0123") },
                leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            // Notes / Address Field
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes / Details (Optional)") },
                placeholder = { Text("e.g. Friend from university") },
                leadingIcon = { Icon(Icons.Default.Notes, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 2,
                shape = RoundedCornerShape(12.dp)
            )

            // Folder selector
            if (allFolders.isNotEmpty()) {
                val selectedFolderName = allFolders.find { it.id == selectedFolderId }?.name ?: "No Folder (Root)"
                ExposedDropdownMenuBox(
                    expanded = folderMenuExpanded,
                    onExpandedChange = { folderMenuExpanded = !folderMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedFolderName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Folder") },
                        leadingIcon = { Icon(Icons.Default.Folder, contentDescription = null) },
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
                            onClick = {
                                selectedFolderId = 0L
                                folderMenuExpanded = false
                            }
                        )
                        allFolders.forEach { f ->
                            DropdownMenuItem(
                                text = { Text(f.name) },
                                onClick = {
                                    selectedFolderId = f.id
                                    folderMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Save Button (Adds person without requiring any debt!)
            Button(
                onClick = {
                    val trimmedName = name.trim()
                    if (trimmedName.isBlank()) {
                        errorMessage = "Please enter contact name"
                        return@Button
                    }
                    if (viewModel.isPersonNameDuplicate(trimmedName)) {
                        errorMessage = "A contact with the name '$trimmedName' already exists"
                        return@Button
                    }
                    viewModel.addPerson(
                        name = trimmedName,
                        phone = phone.trim(),
                        address = notes.trim().ifEmpty { null },
                        folderId = selectedFolderId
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
                Text("Save Contact", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
