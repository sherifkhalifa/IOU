package com.example.ui.screens

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalContext
import android.provider.ContactsContract
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.text.style.TextOverflow
import com.example.util.AvatarColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.util.IouStrings
import com.example.util.str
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
    onNavigateBack: () -> Unit,
    onPersonCreated: (Long) -> Unit = { onNavigateBack() }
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
    var fallbackSearchQuery by remember { mutableStateOf("") }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var isLoadingContact by remember { mutableStateOf(false) }

    var showContactPickerDialog by remember { mutableStateOf(false) }
    var inAppContactsList by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var inAppSearchQuery by remember { mutableStateOf("") }
    var showPermissionExplanationDialog by remember { mutableStateOf(false) }
    var hasLaunchedPermissionFlow by remember { mutableStateOf(false) }

    fun normalizeForSearch(text: String): String {
        return text.lowercase(Locale.ROOT)
            .replace("[\\p{M}]".toRegex(), "") // remove Arabic accents / harakat
            .replace("[إأآٱ]".toRegex(), "ا")  // normalize all forms of Arabic Alef
            .replace("ة", "ه")                 // normalize taa marbuta
            .replace("ى", "ي")                 // normalize alif maqsura
            .trim()
    }

    fun loadInAppContacts() {
        isLoadingContact = true
        coroutineScope.launch {
            try {
                val list = withContext(Dispatchers.IO) {
                    viewModel.queryAllDeviceContacts()
                }
                inAppContactsList = list
                if (list.isEmpty()) {
                    Toast.makeText(context, "No contacts found on device. You can enter details manually.", Toast.LENGTH_LONG).show()
                }
            } catch (e: Throwable) {
                Toast.makeText(context, "Could not load contacts: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                isLoadingContact = false
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            hasLaunchedPermissionFlow = false
            inAppSearchQuery = ""
            showContactPickerDialog = true
            loadInAppContacts()
        } else {
            showPermissionExplanationDialog = true
        }
    }

    fun onImportContactsClicked() {
        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
            inAppSearchQuery = ""
            showContactPickerDialog = true
            loadInAppContacts()
        } else {
            hasLaunchedPermissionFlow = true
            permissionLauncher.launch(android.Manifest.permission.READ_CONTACTS)
        }
    }

    // Only observe app resume if the user specifically clicked import contacts and was sent to Settings
    androidx.compose.runtime.DisposableEffect(context) {
        val lifecycleOwner = context as? androidx.lifecycle.LifecycleOwner
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                if (hasLaunchedPermissionFlow && ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
                    hasLaunchedPermissionFlow = false
                    showPermissionExplanationDialog = false
                    inAppSearchQuery = ""
                    showContactPickerDialog = true
                    loadInAppContacts()
                }
            }
        }
        lifecycleOwner?.lifecycle?.addObserver(observer)
        onDispose {
            lifecycleOwner?.lifecycle?.removeObserver(observer)
        }
    }

    // Direct in-app contact selection dialog (ONLY opens when user clicks "Import from phonebook")
    if (showContactPickerDialog) {
        val contacts = inAppContactsList
        val filtered = remember(contacts, inAppSearchQuery) {
            val q = normalizeForSearch(inAppSearchQuery)
            if (q.isEmpty()) {
                contacts
            } else {
                val tokens = q.split("\\s+".toRegex()).filter { it.isNotEmpty() }
                contacts.filter { contact ->
                    val normName = normalizeForSearch(contact.first)
                    val normPhone = contact.second.filter { it.isDigit() || it == '+' }
                    val nameWords = normName.split("[\\s_\\-.,/]+".toRegex()).filter { it.isNotEmpty() }

                    tokens.all { token ->
                        // 1. Prefix match on any word (e.g. "ah" matches "Ahmed", "mo" matches "Mohamed")
                        nameWords.any { word -> word.startsWith(token) } ||
                        // 2. Substring match on full name
                        normName.contains(token) ||
                        // 3. Match on phone
                        normPhone.contains(token) ||
                        contact.second.contains(token, ignoreCase = true)
                    }
                }
            }
        }
        Dialog(
            onDismissRequest = {
                showContactPickerDialog = false
                inAppSearchQuery = ""
            },
            properties = DialogProperties(
                usePlatformDefaultWidth = false
            )
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .heightIn(min = 360.dp, max = 560.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.ContactPhone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${str("Contacts", "جهات الاتصال", "Contacts", "Contactos", "Kontakte")} (${filtered.size})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp
                            )
                        }
                        IconButton(
                            onClick = {
                                showContactPickerDialog = false
                                inAppSearchQuery = ""
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close", modifier = Modifier.size(20.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = inAppSearchQuery,
                        onValueChange = { inAppSearchQuery = it },
                        placeholder = { Text(str("Search contacts...", "بحث في جهات الاتصال...", "Rechercher...", "Buscar...", "Suchen...")) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (inAppSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { inAppSearchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    if (isLoadingContact && contacts.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(32.dp), strokeWidth = 2.5.dp)
                        }
                    } else if (filtered.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (inAppSearchQuery.isNotBlank()) str("No contacts found", "لا توجد نتائج مطابقة", "Aucun contact trouvé", "No se encontraron contactos", "Keine Kontakte gefunden") else str("No contacts on device", "لا توجد جهات اتصال على الجهاز", "Aucun contact", "Sin contactos", "Keine Kontakte"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 14.sp
                                )
                                if (inAppSearchQuery.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TextButton(onClick = { inAppSearchQuery = "" }) {
                                        Text(str("Clear search", "مسح البحث", "Effacer la recherche", "Borrar búsqueda", "Suche löschen"))
                                    }
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            items(items = filtered, key = { "${it.first}_${it.second}" }) { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            name = item.first
                                            phone = item.second
                                            errorMessage = null
                                            showContactPickerDialog = false
                                            inAppSearchQuery = ""
                                            Toast.makeText(context, item.first, Toast.LENGTH_SHORT).show()
                                        }
                                        .padding(vertical = 10.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .background(AvatarColors.getColor(item.first.hashCode()), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = AvatarColors.getInitials(item.first),
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.first,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (item.second.isNotBlank()) {
                                            Text(
                                                text = item.second,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (name.isNotBlank() && name == item.first) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                                    modifier = Modifier.padding(start = 50.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = {
                            showContactPickerDialog = false
                            inAppSearchQuery = ""
                        }) {
                            Text(str("Close", "إغلاق", "Fermer", "Cerrar", "Schließen"))
                        }
                    }
                }
            }
        }
    }

    if (showPermissionExplanationDialog) {
        AlertDialog(
            onDismissRequest = { showPermissionExplanationDialog = false },
            icon = { Icon(Icons.Default.ContactPhone, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text(str("Contacts Permission Needed", "إذن جهات الاتصال مطلوب", "Permission contacts requise", "Permiso de contactos requerido", "Kontaktberechtigung erforderlich"), fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    str(
                        "To display your contacts list directly inside the app, IOU requires Contacts permission.\n\nPlease tap 'Open App Settings' to enable it in app permissions.",
                        "لعرض جهات الاتصال مباشرة داخل التطبيق، يحتاج التطبيق لإذن جهات الاتصال.\n\nيرجى الضغط على 'فتح إعدادات التطبيق' لتفعيل الإذن.",
                        "Pour afficher vos contacts directement dans l'application, l'accès aux contacts est requis.\n\nVeuillez appuyer sur 'Ouvrir les paramètres' pour l'activer.",
                        "Para mostrar sus contactos directamente en la aplicación, se requiere permiso de contactos.\n\nToque 'Abrir ajustes' para habilitarlo.",
                        "Um Ihre Kontakte direkt in der App anzuzeigen, ist die Kontaktberechtigung erforderlich.\n\nBitte tippen Sie auf 'App-Einstellungen öffnen'."
                    )
                )
            },
            confirmButton = {
                Button(onClick = {
                    showPermissionExplanationDialog = false
                    try {
                        val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        permissionLauncher.launch(android.Manifest.permission.READ_CONTACTS)
                    }
                }) {
                    Text(str("Open App Settings", "فتح إعدادات التطبيق", "Ouvrir les paramètres", "Abrir ajustes", "App-Einstellungen öffnen"))
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        showPermissionExplanationDialog = false
                        permissionLauncher.launch(android.Manifest.permission.READ_CONTACTS)
                    }) {
                        Text(str("Try Prompt", "محاولة مجدداً", "Réessayer", "Reintentar", "Erneut versuchen"))
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    TextButton(onClick = { showPermissionExplanationDialog = false }) {
                        Text(str("Enter Manually", "إدخال يدوي", "Saisir manuellement", "Ingresar manualmente", "Manuell eingeben"))
                    }
                }
            }
        )
    }

    // Dialog for picking between multiple phone numbers
    if (pendingPhoneNumbers != null) {
        val numbers = pendingPhoneNumbers!!
        AlertDialog(
            onDismissRequest = {
                val chosen = numbers.getOrNull(selectedPhoneNumberIndex) ?: numbers.firstOrNull() ?: ""
                if (chosen.isNotBlank()) phone = chosen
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
                                .clickable { selectedPhoneNumberIndex = index }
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
                    val chosen = numbers.getOrNull(selectedPhoneNumberIndex) ?: numbers.firstOrNull() ?: ""
                    if (chosen.isNotBlank()) phone = chosen
                    pendingPhoneNumbers = null
                }) {
                    Text("Use Selected")
                }
            },
            dismissButton = {
                TextButton(onClick = {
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
                title = { Text(IouStrings.addPerson(), fontWeight = FontWeight.Bold) },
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
                onClick = { onImportContactsClicked() },
                enabled = !isLoadingContact,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isLoadingContact) {
                    androidx.compose.material3.CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Loading Contact...")
                } else {
                    Icon(
                        imageVector = Icons.Default.ContactPhone,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(IouStrings.importFromPhonebook())
                }
            }

            // Name Field
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    errorMessage = null
                },
                label = { Text(IouStrings.contactName()) },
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
                label = { Text(IouStrings.phoneNumber()) },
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
                label = { Text(IouStrings.notesDetails()) },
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
                    ) { newId ->
                        onPersonCreated(newId)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(IouStrings.saveContact(), fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
