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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Folder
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
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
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
import com.example.util.WebDavSyncHelper
import com.example.util.IouStrings
import com.example.util.str
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: DebtViewModel,
    onNavigateBack: () -> Unit
) {
    BackHandler { onNavigateBack() }

    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    val currency by viewModel.currency.collectAsState()
    val localBackups by viewModel.localBackups.collectAsState()
    val lastLocalBackupTime by viewModel.lastLocalBackupTime.collectAsState()
    val lastWebDavSyncTime by viewModel.lastWebDavSyncTime.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()
    val currentBackupFolderDisplay by viewModel.currentBackupFolderDisplay.collectAsState()
    val maxRetainedBackups by viewModel.maxRetainedBackups.collectAsState()
    val showBalanceSummary by viewModel.showBalanceSummary.collectAsState()
    val currentThemeOption by viewModel.themeOption.collectAsState()
    val currentViewMode by viewModel.viewMode.collectAsState()
    val appLanguage by viewModel.appLanguage.collectAsState()
    val currentDateFormat by viewModel.dateFormat.collectAsState()
    val isSyncOver24Hours by viewModel.isSyncOver24Hours.collectAsState()

    // State toggles
    var darkModeSetting by remember { mutableStateOf(ThemeHelper.getDarkMode(context)) }
    var isAppLockEnabled by remember { mutableStateOf(ThemeHelper.isAppLockEnabled(context)) }
    var isBiometricEnabled by remember { mutableStateOf(ThemeHelper.isBiometricEnabled(context)) }
    var syncFrequency by remember { mutableStateOf(ThemeHelper.getSyncFrequency(context)) }
    var includeSettingsInBackup by remember { mutableStateOf(ThemeHelper.isIncludeSettingsInBackup(context)) }
    var customBackupUri by remember { mutableStateOf(ThemeHelper.getCustomBackupUri(context)) }
    val swipeActionsEnabled by viewModel.swipeActionsEnabled.collectAsState()

    // WebDAV State
    var webDavEnabled by remember { mutableStateOf(WebDavSyncHelper.isWebDavEnabled(context)) }
    var webDavUrl by remember { mutableStateOf(WebDavSyncHelper.getServerUrl(context)) }
    var webDavUser by remember { mutableStateOf(WebDavSyncHelper.getUsername(context)) }
    var webDavPass by remember { mutableStateOf(WebDavSyncHelper.getPassword(context)) }
    var webDavFolder by remember { mutableStateOf(WebDavSyncHelper.getRemoteFolder(context)) }
    var webDavPassVisible by remember { mutableStateOf(false) }
    var isTestingWebDav by remember { mutableStateOf(false) }

    // Dialog states
    var showCurrencyDialog by remember { mutableStateOf(false) }
    var showDateFormatDialog by remember { mutableStateOf(false) }
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showBackupFileManagerDialog by remember { mutableStateOf(false) }
    var showChangeFolderDialog by remember { mutableStateOf(false) }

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
                title = { Text(IouStrings.settingsTitle(), fontWeight = FontWeight.Bold) },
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
                        Text(str("Themes & Appearance", "المظهر والألوان", "Thèmes & Apparence", "Temas y Apariencia", "Designs & Erscheinungsbild"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(IouStrings.appThemeColor(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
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
                    Text(str("Dark Mode", "الوضع الليلي", "Mode sombre", "Modo oscuro", "Dunkelmodus"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "LIGHT" to str("Light", "فاتح", "Clair", "Claro", "Hell"),
                            "DARK" to str("Dark", "داكن", "Sombre", "Oscuro", "Dunkel"),
                            "SYSTEM" to str("System", "تلقائي", "Système", "Sistema", "System")
                        ).forEach { (mode, label) ->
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
                    Text(str("Default Contact View", "طريقة العرض الافتراضية", "Vue par défaut", "Vista predeterminada", "Standard-Kontaktansicht"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = currentViewMode == ThemeHelper.VIEW_MODE_DIALER,
                            onClick = { viewModel.setViewMode(ThemeHelper.VIEW_MODE_DIALER) },
                            label = { Text(str("Dialer Modern", "حديث (هاتف)", "Moderne", "Moderno", "Modern"), maxLines = 1, softWrap = false) }
                        )
                        FilterChip(
                            selected = currentViewMode == ThemeHelper.VIEW_MODE_LIST,
                            onClick = { viewModel.setViewMode(ThemeHelper.VIEW_MODE_LIST) },
                            label = { Text(str("List View", "قائمة", "Liste", "Lista", "Liste"), maxLines = 1, softWrap = false) }
                        )
                        FilterChip(
                            selected = currentViewMode == ThemeHelper.VIEW_MODE_SQUARE,
                            onClick = { viewModel.setViewMode(ThemeHelper.VIEW_MODE_SQUARE) },
                            label = { Text(str("Square Grid", "شبكة مربعة", "Grille carrée", "Cuadrícula", "Gitter"), maxLines = 1, softWrap = false) },
                            leadingIcon = { Icon(Icons.Default.GridView, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(IouStrings.defaultStartTabLabel(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))

                    val defaultStartTab by viewModel.defaultStartTab.collectAsState()
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = defaultStartTab == 0,
                            onClick = { viewModel.setDefaultStartTab(0) },
                            label = { Text(str("People (Default)", "الناس (افتراضي)", "Personnes (Défaut)", "Personas (Por defecto)", "Personen (Standard)"), maxLines = 1, softWrap = false) }
                        )
                        FilterChip(
                            selected = defaultStartTab == 1,
                            onClick = { viewModel.setDefaultStartTab(1) },
                            label = { Text(IouStrings.favoritesTab(), maxLines = 1, softWrap = false) }
                        )
                        FilterChip(
                            selected = defaultStartTab == 2,
                            onClick = { viewModel.setDefaultStartTab(2) },
                            label = { Text(IouStrings.debtsTab(), maxLines = 1, softWrap = false) }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(str("Folder Position in List", "موضع المجلدات في القائمة", "Position des dossiers", "Posición de carpetas", "Ordnerposition"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text(str("Choose where folders appear relative to contacts", "حدد أين تظهر المجلدات بالنسبة للأسماء", "Choisissez où apparaissent les dossiers", "Elija dónde aparecen las carpetas", "Wählen Sie die Position von Ordnern"), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(4.dp))

                    val currentFolderPosition by viewModel.folderPosition.collectAsState()
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = currentFolderPosition == ThemeHelper.FOLDER_POS_AFTER_PINNED,
                            onClick = { viewModel.setFolderPosition(ThemeHelper.FOLDER_POS_AFTER_PINNED) },
                            label = { Text(str("After Pinned", "بعد المثبت", "Après épinglés", "Tras fijados", "Nach Angehefteten"), maxLines = 1, softWrap = false) }
                        )
                        FilterChip(
                            selected = currentFolderPosition == ThemeHelper.FOLDER_POS_VERY_TOP,
                            onClick = { viewModel.setFolderPosition(ThemeHelper.FOLDER_POS_VERY_TOP) },
                            label = { Text(str("At Very Top", "في أعلى القائمة", "Tout en haut", "En la parte superior", "Ganz oben"), maxLines = 1, softWrap = false) }
                        )
                        FilterChip(
                            selected = currentFolderPosition == ThemeHelper.FOLDER_POS_MIXED,
                            onClick = { viewModel.setFolderPosition(ThemeHelper.FOLDER_POS_MIXED) },
                            label = { Text(str("Mixed", "مدمجة أبجدياً", "Mixte", "Mezclado", "Gemischt"), maxLines = 1, softWrap = false) }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(IouStrings.languageAndDirection(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text(IouStrings.languageSelectDesc(), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(4.dp))

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IouStrings.SUPPORTED_LANGUAGES.forEach { lang ->
                            FilterChip(
                                selected = appLanguage == lang.code,
                                onClick = { viewModel.setAppLanguage(lang.code) },
                                label = {
                                    Text(
                                        text = "${lang.nativeName} (${lang.displayName})",
                                        fontWeight = if (appLanguage == lang.code) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            )
                        }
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
                            Text(str("Swipe Actions on Cards", "السحب السريع على البطاقات", "Glisser sur les cartes", "Deslizar tarjetas", "Wischaktionen"), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(str("Swipe right to edit, swipe left to delete with confirmation", "اسحب يميناً للتعديل ويساراً للحذف بعد التأكيد", "Glisser à droite pour modifier, à gauche pour supprimer", "Desliza a la derecha para editar, a la izquierda para eliminar", "Nach rechts wischen zum Bearbeiten, nach links zum Löschen"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                            Text(str("Security & App Lock", "الأمان وقفل التطبيق", "Sécurité & Verrouillage", "Seguridad y Bloqueo", "Sicherheit & App-Sperre"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Switch(
                            checked = isAppLockEnabled,
                            onCheckedChange = { enabled ->
                                isAppLockEnabled = enabled
                                ThemeHelper.setAppLockEnabled(context, enabled)
                                if (enabled) {
                                    Toast.makeText(context, "${IouStrings.get(appLanguage, "App lock enabled with PIN", "تم تفعيل القفل برمز", "Verrouillage activé avec code", "Bloqueo activado con PIN", "Sperre aktiviert mit PIN")}: ${ThemeHelper.getAppLockPin(context)}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = str("Protect your financial ledger. Unlocks immediately when you enter the correct 4-digit PIN on the screen without pressing OK.", "حماية دفتر حساباتك. يفتح فور إدخال الرمز المكون من 4 أرقام بدون الحاجة للضغط على زر تأكيد.", "Protégez votre grand livre financier. Se déverrouille dès la saisie du code à 4 chiffres.", "Protege tu libro de deudas. Se desbloquea al instante tras marcar el PIN de 4 dígitos.", "Schützen Sie Ihre Finanzdaten. Entsperrt sofort nach Eingabe der 4-stelligen PIN."),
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
                                    Text(str("Change 4-Digit PIN", "تغيير رمز PIN المكون من 4 أرقام", "Changer le code PIN", "Cambiar PIN de 4 dígitos", "4-stellige PIN ändern"), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    Text(str("Current PIN: ••••", "الرمز الحالي: ••••", "Code actuel: ••••", "PIN actual: ••••", "Aktuelle PIN: ••••"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                OutlinedButton(onClick = { showPinSetupDialog = true }) {
                                    Text(str("Change PIN", "تغيير الرمز", "Changer le code", "Cambiar PIN", "PIN ändern"))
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
                                    Text(str("Biometric Unlock", "فتح ببصمة الإصبع", "Déverrouillage biométrique", "Desbloqueo biométrico", "Biometrische Entsperrung"), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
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
            // 3. WEBDAV CLOUD SYNC (OPTIONAL)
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
                            Icon(imageVector = Icons.Default.CloudUpload, contentDescription = null, tint = Color(0xFF2563EB))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(str("WebDAV Cloud Sync", "مزامنة سحابية WebDAV", "Synchronisation WebDAV", "Sincronización WebDAV", "WebDAV-Cloud-Sync"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                    ) {
                                        Text(str("Optional", "اختياري", "Facultatif", "Opcional", "Optional"), modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        Switch(
                            checked = webDavEnabled,
                            onCheckedChange = { enabled ->
                                webDavEnabled = enabled
                                WebDavSyncHelper.setWebDavEnabled(context, enabled)
                                if (enabled) {
                                    WebDavSyncHelper.setServerUrl(context, webDavUrl)
                                    WebDavSyncHelper.setUsername(context, webDavUser)
                                    WebDavSyncHelper.setPassword(context, webDavPass)
                                    WebDavSyncHelper.setRemoteFolder(context, webDavFolder)
                                }
                                val msg = if (enabled) {
                                    IouStrings.get(appLanguage, "WebDAV sync enabled", "تم تفعيل مزامنة WebDAV", "Synchronisation WebDAV activée", "Sincronización WebDAV activada", "WebDAV-Sync aktiviert")
                                } else {
                                    IouStrings.get(appLanguage, "WebDAV sync disabled", "تم تعطيل مزامنة WebDAV", "Synchronisation WebDAV désactivée", "Sincronización WebDAV desactivada", "WebDAV-Sync deaktiviert")
                                }
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = str("Sync backups to Nextcloud, ownCloud, or any WebDAV host without heavy SDKs. Disabled by default; primary sync remains local.", "مزامنة النسخ مع Nextcloud أو ownCloud أو أي خادم WebDAV. معطل افتراضياً والمزامنة الأساسية محلية.", "Synchronisez les sauvegardes vers Nextcloud, ownCloud ou un hôte WebDAV. Désactivé par défaut.", "Sincroniza copias de seguridad con Nextcloud, ownCloud o WebDAV. Desactivado por defecto.", "Backups mit Nextcloud, ownCloud oder WebDAV synchronisieren. Standardmäßig deaktiviert."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Backup, contentDescription = null, tint = Color(0xFF0D9488), modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("${str("Last Local Backup", "آخر نسخ محلي", "Dernière sauvegarde locale", "Última copia local", "Letzte lokale Sicherung")}: $lastLocalBackupTime", fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CloudDone, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("${str("Last Cloud Sync", "آخر مزامنة سحابية", "Dernière synchronisation cloud", "Última sincronización en la nube", "Letzter Cloud-Sync")}: $lastWebDavSyncTime", fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                Spacer(modifier = Modifier.width(8.dp))
                                if (isSyncOver24Hours) {
                                    Box(
                                        modifier = Modifier
                                            .size(13.dp)
                                            .clip(CircleShape)
                                            .background(Color.White)
                                            .border(1.dp, Color(0xFFDC2626), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "!",
                                            color = Color(0xFFDC2626),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black,
                                            lineHeight = 9.sp
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF4ADE80))
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = webDavEnabled) {
                        Column(modifier = Modifier.padding(top = 12.dp)) {
                            OutlinedTextField(
                                value = webDavUrl,
                                onValueChange = {
                                    webDavUrl = it
                                    WebDavSyncHelper.setServerUrl(context, it)
                                },
                                label = { Text(str("Server URL (Nextcloud / WebDAV)", "رابط الخادم (Nextcloud / WebDAV)", "URL du serveur (Nextcloud / WebDAV)", "URL del servidor (Nextcloud / WebDAV)", "Server-URL (Nextcloud / WebDAV)")) },
                                placeholder = { Text("https://cloud.example.com/remote.php/dav/files/user/") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            OutlinedTextField(
                                value = webDavUser,
                                onValueChange = {
                                    webDavUser = it
                                    WebDavSyncHelper.setUsername(context, it)
                                },
                                label = { Text(str("Username", "اسم المستخدم", "Nom d'utilisateur", "Usuario", "Benutzername")) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            OutlinedTextField(
                                value = webDavPass,
                                onValueChange = {
                                    webDavPass = it
                                    WebDavSyncHelper.setPassword(context, it)
                                },
                                label = { Text(str("App Password / Token", "كلمة سر التطبيق / الرمز", "Mot de passe de l'application / Jeton", "Contraseña de aplicación / Token", "App-Passwort / Token")) },
                                singleLine = true,
                                visualTransformation = if (webDavPassVisible) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { webDavPassVisible = !webDavPassVisible }) {
                                        Icon(
                                            imageVector = if (webDavPassVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                            contentDescription = "Toggle password visibility"
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            OutlinedTextField(
                                value = webDavFolder,
                                onValueChange = {
                                    webDavFolder = it
                                    WebDavSyncHelper.setRemoteFolder(context, it)
                                },
                                label = { Text(str("Remote Folder", "المجلد على الخادم", "Dossier distant", "Carpeta remota", "Remote-Ordner")) },
                                placeholder = { Text("IOU_Backups") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val cleanUrl = WebDavSyncHelper.normalizeUrl(webDavUrl)
                                        webDavUrl = cleanUrl
                                        WebDavSyncHelper.setServerUrl(context, cleanUrl)
                                        WebDavSyncHelper.setUsername(context, webDavUser.trim())
                                        WebDavSyncHelper.setPassword(context, webDavPass.trim())
                                        WebDavSyncHelper.setRemoteFolder(context, webDavFolder.trim())
                                        isTestingWebDav = true
                                        scope.launch {
                                            val res = WebDavSyncHelper.testConnection(cleanUrl, webDavUser.trim(), webDavPass.trim(), webDavFolder.trim())
                                            isTestingWebDav = false
                                            res.onSuccess { msg ->
                                                WebDavSyncHelper.setWebDavEnabled(context, true)
                                                webDavEnabled = true
                                                Toast.makeText(context, "✓ $msg", Toast.LENGTH_LONG).show()
                                            }.onFailure { err ->
                                                Toast.makeText(context, "✗ ${err.message}", Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    enabled = !isTestingWebDav && !isSyncing
                                ) {
                                    Text(
                                        if (isTestingWebDav) str("Testing...", "جارٍ الاختبار...", "Test en cours...", "Probando...", "Testen...") else IouStrings.testConnection(),
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                Button(
                                    onClick = {
                                        val cleanUrl = WebDavSyncHelper.normalizeUrl(webDavUrl)
                                        webDavUrl = cleanUrl
                                        WebDavSyncHelper.setWebDavEnabled(context, true)
                                        WebDavSyncHelper.setServerUrl(context, cleanUrl)
                                        WebDavSyncHelper.setUsername(context, webDavUser.trim())
                                        WebDavSyncHelper.setPassword(context, webDavPass.trim())
                                        WebDavSyncHelper.setRemoteFolder(context, webDavFolder.trim())
                                        webDavEnabled = true
                                        Toast.makeText(context, IouStrings.get(appLanguage, "Syncing to WebDAV...", "جارٍ المزامنة مع WebDAV...", "Synchronisation avec WebDAV...", "Sincronizando con WebDAV...", "Synchronisiere mit WebDAV..."), Toast.LENGTH_SHORT).show()
                                        viewModel.syncWebDavNow { res ->
                                            res.onSuccess { msg ->
                                                Toast.makeText(context, "✓ $msg", Toast.LENGTH_LONG).show()
                                            }.onFailure { err ->
                                                Toast.makeText(context, "✗ ${err.message}", Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    enabled = !isSyncing,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                                ) {
                                    if (isSyncing) {
                                        CircularProgressIndicator(
                                            color = Color.White,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(str("Syncing...", "جارٍ المزامنة...", "Synchronisation...", "Sincronizando...", "Synchronisieren..."), fontSize = 11.5.sp, maxLines = 1, softWrap = false)
                                    } else {
                                        Icon(imageVector = Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(IouStrings.syncWebDav(), fontSize = 11.5.sp, maxLines = 1, softWrap = false)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            var isPruningRetrograde by remember { mutableStateOf(false) }
                            OutlinedButton(
                                onClick = {
                                    if (!isPruningRetrograde) {
                                        isPruningRetrograde = true
                                        viewModel.pruneBackupsRetroactive { localCount, remoteCount ->
                                            isPruningRetrograde = false
                                            Toast.makeText(context, "Retroactive cleanup complete: Deleted $localCount local, $remoteCount WebDAV old backup(s)", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(36.dp),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color(0xFF2563EB))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isPruningRetrograde) "Cleaning old backups..." else "Clean Old Backups Retroactively (Local & Cloud)",
                                    fontSize = 11.5.sp,
                                    color = Color(0xFF2563EB)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ==========================================
            // 4. LOCAL STORAGE BACKUP (PRIMARY & DEFAULT)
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
                            Text(str("Local Storage Backup", "النسخ الاحتياطي المحلي", "Sauvegarde locale", "Copia de seguridad local", "Lokale Sicherung"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF0D9488).copy(alpha = 0.15f)
                            ) {
                                Text(str("Default", "افتراضي", "Par défaut", "Predeterminado", "Standard"), modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0D9488))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = str("Full SQLite ledger snapshots stored in your accessible public documents directory.", "نسخ كاملة من قاعدة بيانات المعاملات تُحفظ في مجلد المستندات الخاص بك.", "Sauvegardes SQLite complètes enregistrées dans votre dossier Documents.", "Copias completas de la base SQLite guardadas en Documentos.", "Vollständige SQLite-Backups im Dokumentenordner gespeichert."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Location Display & Quick Folder Actions
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Folder, contentDescription = null, tint = Color(0xFF0D9488), modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(str("Current Folder", "المجلد الحالي", "Dossier actuel", "Carpeta actual", "Aktueller Ordner"), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(currentBackupFolderDisplay, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showChangeFolderDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(Icons.Default.DriveFileMove, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(IouStrings.changeFolder(), fontSize = 11.5.sp, maxLines = 1, softWrap = false)
                                }

                                Button(
                                    onClick = { showBackupFileManagerDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                                ) {
                                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(IouStrings.openFolder(), fontSize = 11.5.sp, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Retention Limit: Maximum Backups (Default: 3)
                    Text(IouStrings.maxRetainedBackups(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            3 to str("3 (Default)", "3 (افتراضي)", "3 (Défaut)", "3 (Por defecto)", "3 (Standard)"),
                            5 to str("5 Backups", "5 نسخ", "5 sauvegardes", "5 copias", "5 Backups"),
                            10 to str("10 Backups", "10 نسخ", "10 sauvegardes", "10 copias", "10 Backups"),
                            0 to str("Unlimited", "غير محدود", "Illimité", "Ilimitado", "Unbegrenzt")
                        ).forEach { (count, label) ->
                            FilterChip(
                                selected = maxRetainedBackups == count,
                                onClick = { viewModel.setMaxRetainedBackups(count) },
                                label = { Text(label, fontSize = 12.sp, maxLines = 1, softWrap = false) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Auto Backup Frequency
                    Text(IouStrings.autoBackupFrequency(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            "DAILY_AND_APP_OPEN" to str("Everyday & App Start", "يومياً وعند فتح التطبيق", "Tous les jours & au démarrage", "Diario y al abrir", "Täglich & beim App-Start"),
                            "APP_OPEN" to IouStrings.onAppOpen(),
                            "EVERYDAY" to IouStrings.everyday(),
                            "12_HOURS" to IouStrings.every12Hours(),
                            "MANUAL" to str("Manual Only", "يدوي فقط", "Manuel uniquement", "Solo manual", "Nur manuell")
                        ).forEach { (freqKey, label) ->
                            FilterChip(
                                selected = syncFrequency == freqKey,
                                onClick = {
                                    syncFrequency = freqKey
                                    ThemeHelper.setSyncFrequency(context, freqKey)
                                },
                                label = { Text(label, fontSize = 12.sp, maxLines = 1, softWrap = false) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Include Settings Checkbox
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
                                Text(str("Include App Settings in Backup", "تضمين إعدادات التطبيق في النسخ", "Inclure les paramètres dans la sauvegarde", "Incluir ajustes en la copia", "App-Einstellungen in Sicherung einschließen"), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(str("Backs up themes, currency, view styles & preferences alongside debts.", "يحفظ المظهر، العملة، شكل القوائم والتفضيلات مع المعاملات.", "Sauvegarde les thèmes, devises, styles d'affichage et préférences.", "Guarda temas, moneda, estilos de vista y preferencias.", "Sichert Designs, Währung, Ansichten und Einstellungen."), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0D9488))
                        ) {
                            Icon(imageVector = Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(IouStrings.backupNow(), fontSize = 11.5.sp, maxLines = 1, softWrap = false)
                        }

                        OutlinedButton(
                            onClick = {
                                try {
                                    restoreAnyFileLauncher.launch(arrayOf("*/*"))
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Cannot open file picker: ${e.message}", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(IouStrings.restoreFile(), fontSize = 11.5.sp, maxLines = 1, softWrap = false)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "${str("Retained Local Backups", "النسخ المحلية المحفوظة", "Sauvegardes locales conservées", "Copias locales conservadas", "Behaltene lokale Sicherungen")} (${localBackups.size}/${if (maxRetainedBackups > 0) maxRetainedBackups.toString() else "∞"}):",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    if (localBackups.isEmpty()) {
                        Text(
                            text = str("No local backup files created yet. Tap 'Backup Now' above.", "لم يتم إنشاء أي نسخ احتياطية محلية بعد. اضغط 'نسخ احتياطي الآن' أعلاه.", "Aucune sauvegarde locale créée. Appuyez sur 'Sauvegarder'.", "No se han creado copias de seguridad. Pulsa 'Hacer copia'.", "Noch keine Backups erstellt. Tippen Sie oben auf 'Jetzt sichern'."),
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
                                            Text(str("Restore", "استرجاع", "Restaurer", "Restaurar", "Wiederherstellen"), fontSize = 12.sp)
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
                            Text(IouStrings.defaultCurrency(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
                        text = "${str("Current", "الحالية", "Actuelle", "Actual", "Aktuell")}: ${currency.name} • ${str("All debts and payments are formatted in this currency.", "جميع المعاملات والدفعات تُعرض بهذه العملة.", "Toutes les dettes et paiements sont dans cette devise.", "Todas las deudas y pagos se muestran en esta moneda.", "Alle Schulden und Zahlungen werden in dieser Währung angezeigt.")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(10.dp))

                    // Date Format Setting
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.CalendarToday, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(str("Date Format", "تنسيق التاريخ", "Format de date", "Formato de fecha", "Datumsformat"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { showDateFormatDialog = true },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(currentDateFormat)
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${str("Sample", "معاينة", "Exemple", "Ejemplo", "Beispiel")}: ${ThemeHelper.formatDate(System.currentTimeMillis(), currentDateFormat)}",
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
                            Text(str("Show Balance Summary Card", "إظهار بطاقة ملخص الحساب في الرئيسية", "Afficher la carte de solde", "Mostrar tarjeta de saldo", "Saldokarte anzeigen"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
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
                        Text(str("IOU Ledger v1.0", "دفتر الحسابات IOU - الإصدار 1.0", "Grand livre IOU v1.0", "Libro de deudas IOU v1.0", "IOU Schuldenbuch v1.0"), fontWeight = FontWeight.SemiBold)
                        Text(str("Native Android • Offline-First • Safe Backups", "تطبيق أندرويد أصيل • يعمل بدون إنترنت • نسخ احتياطي آمن", "Android natif • Hors ligne • Sauvegardes sécurisées", "Android nativo • Sin conexión • Copias seguras", "Natives Android • Offline-fähig • Sichere Backups"), fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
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
        var refreshTrigger by remember { mutableStateOf(0) }
        val maxRetained = ThemeHelper.getMaxRetainedBackups(context)

        // Automatically prune old backups whenever dialog opens
        LaunchedEffect(showBackupFileManagerDialog) {
            SqliteBackupHelper.pruneOldBackups(context)
            refreshTrigger++
            viewModel.refreshBackups()
        }

        val files: List<File> = remember(showBackupFileManagerDialog, refreshTrigger) {
            val isIouFolder = backupDir.name.equals("IOU_Backups", ignoreCase = true) || backupDir.name.equals("Backups", ignoreCase = true)
            backupDir.listFiles()
                ?.filter {
                    it.isFile && it.name != ".nomedia" && it.length() > 0L && (
                        it.name.endsWith(".db", ignoreCase = true) ||
                        it.name.endsWith(".sqlite", ignoreCase = true) ||
                        it.name.endsWith(".json", ignoreCase = true) ||
                        it.name.endsWith(".bak", ignoreCase = true) ||
                        it.name.contains("iou_backup", ignoreCase = true) ||
                        it.name.contains("backup", ignoreCase = true) ||
                        isIouFolder
                    )
                }
                ?.sortedByDescending { it.lastModified() }
                ?: emptyList()
        }

        val zeroByteCount = remember(showBackupFileManagerDialog, refreshTrigger) {
            SqliteBackupHelper.getZeroByteFiles(context).size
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
                    if (zeroByteCount > 0) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Found $zeroByteCount empty (0-byte) file(s)",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Text(
                                        text = "Remnant empty files from earlier runs.",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Button(
                                    onClick = {
                                        val zFiles = SqliteBackupHelper.getZeroByteFiles(context)
                                        var cleaned = 0
                                        for (zf in zFiles) {
                                            if (SqliteBackupHelper.forceDeleteFile(context, zf)) cleaned++
                                        }
                                        refreshTrigger++
                                        viewModel.refreshBackups()
                                        Toast.makeText(context, "Deleted $cleaned 0-byte file(s)", Toast.LENGTH_SHORT).show()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Text("Purge", fontSize = 11.sp, color = Color.White)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Valid Backups: ${files.size} (Limit: ${if (maxRetained > 0) maxRetained else "All"})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (files.size > maxRetained && maxRetained > 0) {
                            TextButton(
                                onClick = {
                                    val deleted = SqliteBackupHelper.pruneOldBackups(context)
                                    refreshTrigger++
                                    viewModel.refreshBackups()
                                    Toast.makeText(context, "Cleaned $deleted old backup(s)", Toast.LENGTH_SHORT).show()
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Trim to $maxRetained", fontSize = 11.sp)
                            }
                        }
                    }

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
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = {
                                                val deleted = SqliteBackupHelper.forceDeleteFile(context, file)
                                                refreshTrigger++
                                                viewModel.refreshBackups()
                                                if (deleted) {
                                                    Toast.makeText(context, "Deleted ${file.name}", Toast.LENGTH_SHORT).show()
                                                } else {
                                                    Toast.makeText(context, "Could not delete ${file.name}", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                        }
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

                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            val dirPath = backupDir.absolutePath
                            val pm = context.packageManager

                            // 1. Direct launch if a known file manager is installed
                            val mgrPackages = listOf("com.mixplorer", "com.mixplorer.silver", "com.mixplorer.beta")
                            var launchedDirectly = false
                            for (pkg in mgrPackages) {
                                try {
                                    pm.getPackageInfo(pkg, 0)
                                    try {
                                        val builder = android.os.StrictMode.VmPolicy.Builder()
                                        android.os.StrictMode.setVmPolicy(builder.build())
                                    } catch (_: Exception) {}

                                    val mgrIntent = Intent(Intent.ACTION_VIEW).apply {
                                        setPackage(pkg)
                                        setDataAndType(Uri.fromFile(backupDir), "resource/folder")
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                                    }
                                    context.startActivity(mgrIntent)
                                    Toast.makeText(context, "Opening file manager...", Toast.LENGTH_SHORT).show()
                                    launchedDirectly = true
                                    break
                                } catch (_: Exception) {}
                            }

                            if (!launchedDirectly) {
                                // 2. Build multi-candidate chooser for all file managers
                                try {
                                    val targetFile = files.firstOrNull() ?: File(backupDir, "iou_backup_info.txt").apply {
                                        if (!exists()) {
                                            try { writeText("IOU Backup Folder\nLocation: $dirPath") } catch (_: Exception) {}
                                        }
                                    }
                                    val fileUri = androidx.core.content.FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        targetFile
                                    )

                                    val candidateIntents = mutableListOf<Intent>()

                                    try {
                                        val builder = android.os.StrictMode.VmPolicy.Builder()
                                        android.os.StrictMode.setVmPolicy(builder.build())
                                    } catch (_: Exception) {}

                                    candidateIntents.add(Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(Uri.fromFile(backupDir), "resource/folder")
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    })
                                    candidateIntents.add(Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(Uri.fromFile(backupDir), "vnd.android.document/directory")
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    })
                                    candidateIntents.add(Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(fileUri, "*/*")
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    })

                                    val primary = candidateIntents.removeAt(0)
                                    val chooser = Intent.createChooser(primary, "Select File Manager").apply {
                                        putExtra(Intent.EXTRA_INITIAL_INTENTS, candidateIntents.toTypedArray())
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(chooser)
                                } catch (e: Exception) {
                                    // 3. Fallback: Copy path to clipboard and notify
                                    try {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                        clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("IOU Backup Folder", dirPath))
                                        Toast.makeText(context, "Folder path copied to clipboard:\n$dirPath", Toast.LENGTH_LONG).show()
                                    } catch (_: Exception) {
                                        Toast.makeText(context, "Folder: $dirPath", Toast.LENGTH_LONG).show()
                                    }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open with File Manager")
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    TextButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                            clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("IOU Backup Folder", backupDir.absolutePath))
                            Toast.makeText(context, "Folder path copied to clipboard!\n${backupDir.absolutePath}", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy Folder Path to Clipboard", fontSize = 12.sp)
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

    if (showChangeFolderDialog) {
        val options = listOf(
            Pair("Documents / IOU_Backups (Recommended)", File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOCUMENTS), "IOU_Backups").absolutePath),
            Pair("Download / IOU_Backups", File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS), "IOU_Backups").absolutePath),
            Pair("App Storage (Android/data)", context.getExternalFilesDir("Backups")?.absolutePath ?: context.filesDir.absolutePath)
        )
        val currentPath = SqliteBackupHelper.getBackupDirectory(context).absolutePath

        AlertDialog(
            onDismissRequest = { showChangeFolderDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Choose Backup Folder")
                }
            },
            text = {
                Column {
                    Text(
                        "Select an accessible public folder for your SQLite backups. Works directly without relying on system document pickers:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    options.forEach { (label, path) ->
                        val isSelected = currentPath == path
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    val dir = File(path)
                                    if (!dir.exists()) dir.mkdirs()
                                    viewModel.setBackupFolder(path)
                                    showChangeFolderDialog = false
                                    Toast.makeText(context, "Backup folder set to $label", Toast.LENGTH_SHORT).show()
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.Folder,
                                    contentDescription = null,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(label, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text(path, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                OutlinedButton(onClick = { showChangeFolderDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    // ==========================================
    // DIALOG: DATE FORMAT SELECTION
    // ==========================================
    if (showDateFormatDialog) {
        val sampleTime = remember { System.currentTimeMillis() }
        AlertDialog(
            onDismissRequest = { showDateFormatDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.CalendarToday, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(str("Select Date Format", "اختر تنسيق التاريخ", "Choisir le format", "Seleccionar formato", "Datumsformat wählen"), fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    Text(
                        str(
                            "Choose how dates should be displayed across the entire app:",
                            "اختر كيفية عرض التواريخ في جميع شاشات التطبيق:",
                            "Choisissez comment afficher les dates dans l'application:",
                            "Elija cómo mostrar las fechas en toda la aplicación:",
                            "Wählen Sie, wie Daten in der gesamten App angezeigt werden sollen:"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    ThemeHelper.AVAILABLE_DATE_FORMATS.forEach { formatPattern ->
                        val isSelected = currentDateFormat == formatPattern
                        val sampleDate = remember(formatPattern) {
                            ThemeHelper.formatDate(sampleTime, formatPattern)
                        }
                        Surface(
                            onClick = {
                                viewModel.setDateFormat(formatPattern)
                                showDateFormatDialog = false
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = formatPattern,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = sampleDate,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                RadioButton(
                                    selected = isSelected,
                                    onClick = {
                                        viewModel.setDateFormat(formatPattern)
                                        showDateFormatDialog = false
                                    }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDateFormatDialog = false }) {
                    Text(str("Cancel", "إلغاء", "Annuler", "Cancelar", "Abbrechen"))
                }
            }
        )
    }
}
