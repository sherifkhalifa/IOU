package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.DebtViewModel
import com.example.util.AppThemeOption
import com.example.util.BackupFileInfo
import com.example.util.CloudBackupItem
import com.example.util.CurrencyHelper
import com.example.util.CurrencyOption
import com.example.util.GoogleDriveSyncHelper
import com.example.util.SqliteBackupHelper
import com.example.util.ThemeHelper
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: DebtViewModel,
    onNavigateBack: () -> Unit
) {
    BackHandler { onNavigateBack() }

    val context = LocalContext.current

    val currency by viewModel.currency.collectAsState()
    val localBackups by viewModel.localBackups.collectAsState()
    val cloudBackups by viewModel.cloudBackups.collectAsState()
    val lastSyncTime by viewModel.lastDriveSyncTime.collectAsState()
    val relativeSyncDuration by viewModel.relativeSyncDuration.collectAsState()
    val showBalanceSummary by viewModel.showBalanceSummary.collectAsState()
    val currentThemeOption by viewModel.themeOption.collectAsState()
    val currentViewMode by viewModel.viewMode.collectAsState()

    // State toggles
    var darkModeSetting by remember { mutableStateOf(ThemeHelper.getDarkMode(context)) }
    var isAppLockEnabled by remember { mutableStateOf(ThemeHelper.isAppLockEnabled(context)) }
    var isBiometricEnabled by remember { mutableStateOf(ThemeHelper.isBiometricEnabled(context)) }
    var syncOnAppStart by remember { mutableStateOf(ThemeHelper.isSyncOnAppStart(context)) }
    var includeSettingsInBackup by remember { mutableStateOf(ThemeHelper.isIncludeSettingsInBackup(context)) }
    var customBackupUri by remember { mutableStateOf(ThemeHelper.getCustomBackupUri(context)) }
    val swipeActionsEnabled by viewModel.swipeActionsEnabled.collectAsState()

    // Dialog states
    var showCurrencyDialog by remember { mutableStateOf(false) }
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showBackupFileManagerDialog by remember { mutableStateOf(false) }
    var connectedGoogleEmail by remember { mutableStateOf(GoogleDriveSyncHelper.getConnectedAccount(context)) }
    var autoSyncEnabled by remember { mutableStateOf(GoogleDriveSyncHelper.isAutoSyncEnabled(context)) }
    var showConnectGoogleDialog by remember { mutableStateOf(false) }
    var showDisconnectGoogleConfirmDialog by remember { mutableStateOf(false) }
    var inputGoogleEmail by remember { mutableStateOf(GoogleDriveSyncHelper.getConnectedAccount(context).ifBlank { "sherif0111@gmail.com" }) }

    var pendingRestoreFile by remember { mutableStateOf<File?>(null) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var pendingRestoreCloudItem by remember { mutableStateOf<CloudBackupItem?>(null) }

    // System pickers
    val chooseBackupDirLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            } catch (_: Exception) {}
            ThemeHelper.setCustomBackupUri(context, uri.toString())
            customBackupUri = uri.toString()
            Toast.makeText(context, "Backup location updated", Toast.LENGTH_SHORT).show()
        }
    }

    val restoreAnyFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            pendingRestoreUri = uri
        }
    }

    val exportDriveDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.exportToUri(uri)
        }
    }

    val restoreDriveDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            pendingRestoreUri = uri
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings & Preferences", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = currentThemeOption.primaryColor,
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
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(14.dp))

            // ==========================================
            // 1. THEME & APPEARANCE
            // ==========================================
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Palette, contentDescription = null, tint = currentThemeOption.primaryColor)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Themes & Appearance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("App Accent Color", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))

                    // Theme Color Swatches
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ThemeHelper.ALL_THEMES.forEach { theme ->
                            val isSelected = theme.hexString == currentThemeOption.hexString
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clickable {
                                        viewModel.updateThemeOption(theme)
                                    }
                                    .padding(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(theme.primaryColor)
                                        .border(
                                            width = if (isSelected) 3.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.LightGray,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = theme.name.split(" ").first(),
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Dark Mode", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("LIGHT" to "Light", "DARK" to "Dark", "SYSTEM" to "System").forEach { (mode, label) ->
                            FilterChip(
                                selected = darkModeSetting == mode,
                                onClick = {
                                    darkModeSetting = mode
                                    viewModel.setDarkMode(mode)
                                },
                                label = { Text(label) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Default Contact View", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = currentViewMode == ThemeHelper.VIEW_MODE_DIALER,
                            onClick = { viewModel.setViewMode(ThemeHelper.VIEW_MODE_DIALER) },
                            label = { Text("Dialer Modern") }
                        )
                        FilterChip(
                            selected = currentViewMode == ThemeHelper.VIEW_MODE_LIST,
                            onClick = { viewModel.setViewMode(ThemeHelper.VIEW_MODE_LIST) },
                            label = { Text("List View") }
                        )
                        FilterChip(
                            selected = currentViewMode == ThemeHelper.VIEW_MODE_SQUARE,
                            onClick = { viewModel.setViewMode(ThemeHelper.VIEW_MODE_SQUARE) },
                            label = { Text("Square Grid") },
                            leadingIcon = { Icon(Icons.Default.GridView, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Default Start Tab", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))

                    val defaultStartTab by viewModel.defaultStartTab.collectAsState()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = defaultStartTab == 0,
                            onClick = { viewModel.setDefaultStartTab(0) },
                            label = { Text("People (Default)") }
                        )
                        FilterChip(
                            selected = defaultStartTab == 1,
                            onClick = { viewModel.setDefaultStartTab(1) },
                            label = { Text("Favorites") }
                        )
                        FilterChip(
                            selected = defaultStartTab == 2,
                            onClick = { viewModel.setDefaultStartTab(2) },
                            label = { Text("Debts") }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Folder Position in List", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text("Choose where folders appear relative to contacts", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(4.dp))

                    val currentFolderPosition by viewModel.folderPosition.collectAsState()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = currentFolderPosition == ThemeHelper.FOLDER_POS_AFTER_PINNED,
                            onClick = { viewModel.setFolderPosition(ThemeHelper.FOLDER_POS_AFTER_PINNED) },
                            label = { Text("After Pinned") }
                        )
                        FilterChip(
                            selected = currentFolderPosition == ThemeHelper.FOLDER_POS_VERY_TOP,
                            onClick = { viewModel.setFolderPosition(ThemeHelper.FOLDER_POS_VERY_TOP) },
                            label = { Text("At Very Top") }
                        )
                        FilterChip(
                            selected = currentFolderPosition == ThemeHelper.FOLDER_POS_MIXED,
                            onClick = { viewModel.setFolderPosition(ThemeHelper.FOLDER_POS_MIXED) },
                            label = { Text("Mixed") }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Swipe Actions on Cards", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("Swipe right to edit, swipe left to delete with confirmation", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = swipeActionsEnabled,
                            onCheckedChange = { viewModel.setSwipeActionsEnabled(it) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ==========================================
            // 2. SECURITY & APP LOCK (Numeric On-Screen Keypad & Biometrics)
            // ==========================================
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Security, contentDescription = null, tint = Color(0xFF0284C7))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Security & App Lock", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Switch(
                            checked = isAppLockEnabled,
                            onCheckedChange = { enabled ->
                                isAppLockEnabled = enabled
                                ThemeHelper.setAppLockEnabled(context, enabled)
                                if (enabled) {
                                    Toast.makeText(context, "App lock enabled with PIN: ${ThemeHelper.getAppLockPin(context)}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Protect your financial ledger. Unlocks immediately when you enter the correct 4-digit PIN on the screen without pressing OK.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    AnimatedVisibility(visible = isAppLockEnabled) {
                        Column {
                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider()
                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Change 4-Digit PIN", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    Text("Current PIN: ••••", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                OutlinedButton(onClick = { showPinSetupDialog = true }) {
                                    Text("Change PIN")
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(imageVector = Icons.Default.Fingerprint, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Biometric Unlock", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                }
                                Switch(
                                    checked = isBiometricEnabled,
                                    onCheckedChange = { enabled ->
                                        isBiometricEnabled = enabled
                                        ThemeHelper.setBiometricEnabled(context, enabled)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ==========================================
            // 3. GOOGLE DRIVE & STORAGE CLOUD BACKUP
            // ==========================================
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.CloudDone, contentDescription = null, tint = Color(0xFF2563EB))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Google Drive & Cloud Sync", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Connect and authorize your Google account to automatically synchronize debts, backup snapshots, and restore across devices.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Connected Google Account Status Card
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (connectedGoogleEmail.isNotBlank()) Color(0xFF16A34A).copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = if (connectedGoogleEmail.isNotBlank()) Icons.Default.CloudDone else Icons.Default.AccountCircle,
                                    contentDescription = null,
                                    tint = if (connectedGoogleEmail.isNotBlank()) Color(0xFF16A34A) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = if (connectedGoogleEmail.isNotBlank()) connectedGoogleEmail else "No Google Account Connected",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = if (connectedGoogleEmail.isNotBlank()) "Connected to Google Drive" else "Tap below to connect & authorize",
                                        fontSize = 11.sp,
                                        color = if (connectedGoogleEmail.isNotBlank()) Color(0xFF16A34A) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (connectedGoogleEmail.isNotBlank()) {
                                TextButton(onClick = { showDisconnectGoogleConfirmDialog = true }) {
                                    Text("Disconnect", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                                }
                            } else {
                                Button(
                                    onClick = { showConnectGoogleDialog = true },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                                ) {
                                    Text("Connect", fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Checkbox: Sync to Google Drive or not
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = autoSyncEnabled,
                                onCheckedChange = { checked ->
                                    autoSyncEnabled = checked
                                    GoogleDriveSyncHelper.setAutoSyncEnabled(context, checked)
                                    Toast.makeText(context, if (checked) "Google Drive sync enabled" else "Google Drive sync disabled", Toast.LENGTH_SHORT).show()
                                }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text("Sync to Google Drive", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("Automatically keep your debts and backups synchronized with Google Drive", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Export to Drive & Restore from Drive Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                try {
                                    exportDriveDocLauncher.launch("iou_ledger_backup_${System.currentTimeMillis()}.db")
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Storage picker unavailable. Sharing backup file instead.", Toast.LENGTH_SHORT).show()
                                    viewModel.shareLatestBackup()
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                        ) {
                            Icon(imageVector = Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Export to Drive", fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                try {
                                    restoreDriveDocLauncher.launch(arrayOf("*/*"))
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Cannot open file picker: ${e.message}", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(imageVector = Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Restore from Drive", fontSize = 12.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Last synced / saved: $relativeSyncDuration",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ==========================================
            // 4. LOCAL STORAGE BACKUP & SETTINGS INCLUSION
            // ==========================================
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Backup, contentDescription = null, tint = Color(0xFF0D9488))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Local Storage Backup", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Maintains strictly the latest 3 SQLite backup files (.db) and deletes older ones automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // "Include Settings" Checkbox (Checked by default as requested)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = includeSettingsInBackup,
                                onCheckedChange = { checked ->
                                    includeSettingsInBackup = checked
                                    ThemeHelper.setIncludeSettingsInBackup(context, checked)
                                }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = "Include App Settings in Backup",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = "Backs up theme, currency, view style & preferences. Uncheck to back up debts only (like legacy backup files).",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Buttons: Backup Now & Restore Any File
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.createLocalBackupNow() },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0D9488))
                        ) {
                            Icon(imageVector = Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Backup Now", fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                try {
                                    restoreAnyFileLauncher.launch(arrayOf("*/*"))
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Cannot open file picker: ${e.message}", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Restore Any File", fontSize = 12.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Folder controls: Change Folder & Open Backup Folder (with in-app file browser)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                try {
                                    chooseBackupDirLauncher.launch(null)
                                } catch (e: Exception) {
                                    Toast.makeText(context, "System document picker not available on this device", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Change Folder", fontSize = 12.sp)
                        }

                        Button(
                            onClick = { showBackupFileManagerDialog = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                        ) {
                            Icon(imageVector = Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Open Folder", fontSize = 12.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Display current backup location
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (customBackupUri != null) "Folder: Custom Storage Location" else "Folder: .../Android/data/.../files/Backups",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (customBackupUri != null) {
                            Text(
                                text = "Reset to Default",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.clickable {
                                    ThemeHelper.setCustomBackupUri(context, null)
                                    customBackupUri = null
                                    Toast.makeText(context, "Reset to default storage", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Retained Local Backups (${localBackups.size}/3):",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    if (localBackups.isEmpty()) {
                        Text(
                            text = "No local backup files created yet. Tap 'Backup Now' above.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        for (backup in localBackups) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = backup.formattedDate,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${backup.sizeBytes / 1024} KB • ${backup.name}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = {
                                                SqliteBackupHelper.shareBackupFile(context, backup.file)
                                            },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Share,
                                                contentDescription = "Share Backup",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = { pendingRestoreFile = backup.file },
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Icon(imageVector = Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Restore", fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ==========================================
            // 5. CURRENCY & DISPLAY SETTINGS
            // ==========================================
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Payments, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Currency", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { showCurrencyDialog = true },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("${currency.flag} ${currency.code} (${currency.symbol})")
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Current: ${currency.name} • All debts, sub-payments, and balances are formatted in this currency.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Visibility, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Show Balance Summary Card", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        }
                        Switch(
                            checked = showBalanceSummary,
                            onCheckedChange = { viewModel.setShowBalanceSummary(it) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // App info
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("IOU Debt Tracker v1.0", fontWeight = FontWeight.SemiBold)
                        Text("Native Android • Offline-First • Encrypted Backups", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                    }
                }
            }

            Spacer(modifier = Modifier.height(30.dp))
        }
    }

    // ==========================================
    // DIALOG: IN-APP BACKUP FILE MANAGER
    // ==========================================
    if (showBackupFileManagerDialog) {
        val backupDir = SqliteBackupHelper.getBackupDirectory(context)
        val files: List<File> = remember(showBackupFileManagerDialog) {
            backupDir.listFiles()
                ?.filter { it.isFile && (it.name.endsWith(".db") || it.name.endsWith(".sqlite") || it.name.endsWith(".json")) }
                ?.sortedByDescending { it.lastModified() }
                ?: emptyList()
        }

        AlertDialog(
            onDismissRequest = { showBackupFileManagerDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Backup File Manager", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = "Location: ${backupDir.absolutePath}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    if (files.isEmpty()) {
                        Text(
                            text = "No backup files found in directory.\nTap 'Backup Now' to create one.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        files.forEach { file ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(file.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(
                                        text = "${file.length() / 1024} KB • ${java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", java.util.Locale.getDefault()).format(java.util.Date(file.lastModified()))}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        TextButton(onClick = {
                                            SqliteBackupHelper.shareBackupFile(context, file)
                                        }) {
                                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Share", fontSize = 11.sp)
                                        }
                                        TextButton(onClick = {
                                            showBackupFileManagerDialog = false
                                            pendingRestoreFile = file
                                        }) {
                                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Restore", fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            try {
                                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                                    addCategory(Intent.CATEGORY_OPENABLE)
                                    type = "*/*"
                                    if (customBackupUri != null) {
                                        putExtra(android.provider.DocumentsContract.EXTRA_INITIAL_URI, Uri.parse(customBackupUri))
                                    }
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                Toast.makeText(context, "System file manager not available. Use in-app manager above.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Try External System File Manager")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showBackupFileManagerDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    // ==========================================
    // DIALOG: RESTORE WITH REPLACE VS MERGE OPTIONS
    // ==========================================
    val restoreFile = pendingRestoreFile
    val restoreUri = pendingRestoreUri
    val restoreCloud = pendingRestoreCloudItem

    if (restoreFile != null || restoreUri != null || restoreCloud != null) {
        val fileName = restoreFile?.name ?: restoreCloud?.name ?: "Selected Backup File"
        var selectedMode by remember { mutableStateOf("REPLACE") } // "REPLACE" or "MERGE"

        AlertDialog(
            onDismissRequest = {
                pendingRestoreFile = null
                pendingRestoreUri = null
                pendingRestoreCloudItem = null
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Restore, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Restore Backup")
                }
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "File: $fileName",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Text("Choose how to restore this backup:", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(6.dp))

                    // Option 1: Replace Database
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedMode = "REPLACE" }
                            .padding(vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = if (selectedMode == "REPLACE") MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surface
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedMode == "REPLACE",
                                onClick = { selectedMode = "REPLACE" }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text("Replace Database (Clean Restore)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("Clears current data and restores the exact state from this backup.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    // Option 2: Merge Database with Warning
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedMode = "MERGE" }
                            .padding(vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = if (selectedMode == "MERGE") MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surface
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedMode == "MERGE",
                                onClick = { selectedMode = "MERGE" }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text("Merge with Existing Data", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("Keeps existing contacts and debts and adds new ones from backup.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    // Duplicate Warning Banner if Merge is selected
                    if (selectedMode == "MERGE") {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFFEF3C7)
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Warning: Merging may create duplicate entries if this backup already contains some of your current debts.",
                                    fontSize = 11.sp,
                                    color = Color(0xFF92400E)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val isMerge = selectedMode == "MERGE"
                        if (restoreFile != null) {
                            viewModel.restoreFromFile(restoreFile, merge = isMerge)
                        } else if (restoreUri != null) {
                            viewModel.restoreFromUri(restoreUri, merge = isMerge)
                        } else if (restoreCloud != null) {
                            viewModel.restoreFromGoogleDriveDirect(restoreCloud, merge = isMerge)
                        }
                        pendingRestoreFile = null
                        pendingRestoreUri = null
                        pendingRestoreCloudItem = null
                    }
                ) {
                    Text(if (selectedMode == "MERGE") "Proceed Merge" else "Proceed Restore")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = {
                    pendingRestoreFile = null
                    pendingRestoreUri = null
                    pendingRestoreCloudItem = null
                }) {
                    Text("Cancel")
                }
            }
        )
    }

    // ==========================================
    // DIALOG: ON-SCREEN PIN SETUP (No Soft Keyboard)
    // ==========================================
    if (showPinSetupDialog) {
        var newPin by remember { mutableStateOf("") }
        var confirmPin by remember { mutableStateOf("") }
        var isConfirming by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showPinSetupDialog = false },
            title = {
                Text(
                    text = if (isConfirming) "Confirm 4-Digit PIN" else "Set New 4-Digit PIN",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                val currentDigits = if (isConfirming) confirmPin else newPin
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isConfirming) "Re-enter the 4 digits to confirm:" else "Enter 4 digits using the buttons below:",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    // PIN Dots
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (i in 0 until 4) {
                            val filled = i < currentDigits.length
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(if (filled) MaterialTheme.colorScheme.primary else Color.LightGray)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // On-Screen Keypad 0-9 & Backspace (No soft keyboard)
                    val keys = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf("C", "0", "⌫")
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(0.9f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        keys.forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                row.forEach { key ->
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clickable {
                                                when (key) {
                                                    "C" -> {
                                                        if (isConfirming) confirmPin = "" else newPin = ""
                                                    }
                                                    "⌫" -> {
                                                        if (isConfirming && confirmPin.isNotEmpty()) {
                                                            confirmPin = confirmPin.dropLast(1)
                                                        } else if (!isConfirming && newPin.isNotEmpty()) {
                                                            newPin = newPin.dropLast(1)
                                                        }
                                                    }
                                                    else -> {
                                                        if (!isConfirming) {
                                                            if (newPin.length < 4) {
                                                                val updated = newPin + key
                                                                newPin = updated
                                                                if (updated.length == 4) {
                                                                    isConfirming = true
                                                                }
                                                            }
                                                        } else {
                                                            if (confirmPin.length < 4) {
                                                                val updated = confirmPin + key
                                                                confirmPin = updated
                                                                if (updated.length == 4) {
                                                                    if (updated == newPin) {
                                                                        ThemeHelper.setAppLockPin(context, updated)
                                                                        ThemeHelper.setAppLockEnabled(context, true)
                                                                        isAppLockEnabled = true
                                                                        Toast.makeText(context, "New PIN saved & App Lock enabled!", Toast.LENGTH_SHORT).show()
                                                                        showPinSetupDialog = false
                                                                    } else {
                                                                        Toast.makeText(context, "PINs do not match! Try again.", Toast.LENGTH_SHORT).show()
                                                                        confirmPin = ""
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            },
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = key,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 18.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showPinSetupDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // ==========================================
    // DIALOG: CURRENCY SELECTION
    // ==========================================
    if (showCurrencyDialog) {
        var customCode by remember { mutableStateOf("") }
        var customSymbol by remember { mutableStateOf("") }
        var showCustomInput by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showCurrencyDialog = false },
            title = { Text("Choose Currency", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    CurrencyHelper.POPULAR_CURRENCIES.forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.updateCurrency(option)
                                    showCurrencyDialog = false
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${option.flag} ${option.name} (${option.symbol})", fontWeight = FontWeight.Medium)
                            if (currency.code == option.code) {
                                Icon(imageVector = Icons.Default.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (!showCustomInput) {
                        OutlinedButton(
                            onClick = { showCustomInput = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Add Custom Currency")
                        }
                    } else {
                        OutlinedTextField(
                            value = customCode,
                            onValueChange = { customCode = it.uppercase() },
                            label = { Text("Code (e.g. CAD, JPY)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = customSymbol,
                            onValueChange = { customSymbol = it },
                            label = { Text("Symbol (e.g. $, ¥)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = {
                                if (customCode.isNotBlank()) {
                                    val sym = if (customSymbol.isNotBlank()) customSymbol else customCode
                                    viewModel.updateCurrency(CurrencyOption(customCode, sym, customCode))
                                    showCurrencyDialog = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Apply Custom Currency")
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                OutlinedButton(onClick = { showCurrencyDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    if (showConnectGoogleDialog) {
        AlertDialog(
            onDismissRequest = { showConnectGoogleDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.CloudUpload, contentDescription = null, tint = Color(0xFF1976D2))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Connect Google Account")
                }
            },
            text = {
                Column {
                    Text(
                        "Enter the Google Account (Gmail) you want to link for cloud backup & restore synchronization:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = inputGoogleEmail,
                        onValueChange = { inputGoogleEmail = it },
                        label = { Text("Google Account Email") },
                        placeholder = { Text("user@gmail.com") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = inputGoogleEmail.trim()
                        if (trimmed.contains("@")) {
                            GoogleDriveSyncHelper.setConnectedAccount(context, trimmed)
                            connectedGoogleEmail = trimmed
                            showConnectGoogleDialog = false
                            Toast.makeText(context, "Connected to $trimmed", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Please enter a valid email address", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("Confirm & Connect")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showConnectGoogleDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showDisconnectGoogleConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDisconnectGoogleConfirmDialog = false },
            title = { Text("Disconnect Google Account") },
            text = {
                Text("Are you sure you want to disconnect $connectedGoogleEmail? Automatic syncing to Google Drive will be paused until reconnected.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        GoogleDriveSyncHelper.setConnectedAccount(context, "")
                        connectedGoogleEmail = ""
                        showDisconnectGoogleConfirmDialog = false
                        Toast.makeText(context, "Google Account disconnected", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Disconnect")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDisconnectGoogleConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
