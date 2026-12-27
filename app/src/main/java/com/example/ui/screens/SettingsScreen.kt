package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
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
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewList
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.DebtViewModel
import com.example.util.CloudBackupItem
import com.example.util.CurrencyHelper
import com.example.util.CurrencyOption
import com.example.util.IouStrings
import com.example.util.SqliteBackupHelper
import com.example.util.ThemeHelper
import com.example.util.WebDavSyncHelper
import com.example.util.str
import kotlinx.coroutines.launch
import java.io.File
import java.util.Date

private fun getFileNameFromUri(context: Context, uri: Uri): String {
    var result: String? = null
    try {
        if (uri.scheme == "content") {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && cursor.moveToFirst()) {
                    result = cursor.getString(nameIndex)
                }
            }
        }
    } catch (_: Exception) {}
    if (result.isNullOrBlank()) {
        result = uri.lastPathSegment?.substringAfterLast('/')
    }
    return result?.ifBlank { null } ?: "Selected Backup File"
}

private fun openFolderWithFileManager(context: Context, targetDir: File, fallbackLabel: String, hiddenHint: Boolean = false) {
    try {
        if (!targetDir.exists()) targetDir.mkdirs()

        // Relax StrictMode to allow external file managers (e.g. MiXplorer) to open file:// paths
        val builder = android.os.StrictMode.VmPolicy.Builder()
        android.os.StrictMode.setVmPolicy(builder.build())

        val fileUri = Uri.fromFile(targetDir)
        val pm = context.packageManager

        val knownPackages = listOf(
            "com.mixplorer",
            "com.mixplorer.silver",
            "com.mixplorer.beta",
            "pl.solidexplorer2",
            "com.ghisler.android.TotalCommander",
            "nextapp.fx",
            "com.cxinventor.file.explorer",
            "com.google.android.apps.nbu.files",
            "com.sec.android.app.myfiles",
            "com.mi.android.globalFileexplorer",
            "com.coloros.filemanager"
        )

        for (pkg in knownPackages) {
            try {
                pm.getPackageInfo(pkg, 0)
                val directIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(fileUri, "resource/folder")
                    setPackage(pkg)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(directIntent)
                return
            } catch (_: Exception) {}
        }

        val folderIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(fileUri, "resource/folder")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (pm.queryIntentActivities(folderIntent, 0).isNotEmpty()) {
            val chooser = Intent.createChooser(folderIntent, "Open $fallbackLabel")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            return
        }

        val inodeIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(fileUri, "inode/directory")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (pm.queryIntentActivities(inodeIntent, 0).isNotEmpty()) {
            val chooser = Intent.createChooser(inodeIntent, "Open $fallbackLabel")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            return
        }

        val extRoot = android.os.Environment.getExternalStorageDirectory().absolutePath
        val relPath = targetDir.absolutePath
            .removePrefix(extRoot)
            .trimStart('/')
            .ifBlank { "Documents/IOU_Backups" }
        val encodedRel = Uri.encode(relPath)
        val contentUri = Uri.parse("content://com.android.externalstorage.documents/document/primary%3A$encodedRel")
        val safIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, "vnd.android.document/directory")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(safIntent)
    } catch (_: Exception) {
        val extra = if (hiddenHint) " (enable 'Show hidden files' if needed)" else ""
        Toast.makeText(context, "$fallbackLabel: ${targetDir.absolutePath}$extra", Toast.LENGTH_LONG).show()
    }
}

private fun openBackupFolderWithFileManager(context: Context) {
    openFolderWithFileManager(
        context = context,
        targetDir = SqliteBackupHelper.getBackupDirectory(context),
        fallbackLabel = "Backup folder"
    )
}

private fun openBackupRecycleBinWithFileManager(context: Context) {
    openFolderWithFileManager(
        context = context,
        targetDir = SqliteBackupHelper.getLocalRecycleBinDirectory(context),
        fallbackLabel = "Backup recycle bin",
        hiddenHint = true
    )
}

private fun shareApp(context: Context) {
    try {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "IOU Ledger")
            putExtra(Intent.EXTRA_TEXT, "Manage debts, receivables, and loans offline with secure backups using IOU Ledger.")
        }
        val chooser = Intent.createChooser(sendIntent, "Share IOU Ledger")
        context.startActivity(chooser)
    } catch (_: Exception) {}
}

private fun openSponsorPage(context: Context) {
    try {
        val sponsorIntent = Intent(Intent.ACTION_VIEW, Uri.parse(IouStrings.SPONSOR_URL))
        context.startActivity(sponsorIntent)
    } catch (_: Exception) {
        Toast.makeText(context, IouStrings.SPONSOR_URL, Toast.LENGTH_LONG).show()
    }
}

@Composable
fun SettingsCategoryHeader(title: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp, bottom = 4.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 15.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), thickness = 1.dp)
    }
}

@Composable
fun SettingsItemRow(
    icon: ImageVector,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    title: String,
    subtitle: String,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        color = Color.Transparent,
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 11.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconTint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.5.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (trailingContent != null) {
                trailingContent()
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: DebtViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToRecycleBin: (() -> Unit)? = null
) {
    BackHandler { onNavigateBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val currency by viewModel.currency.collectAsState()
    val localBackups by viewModel.localBackups.collectAsState()
    val lastLocalBackupTime by viewModel.lastLocalBackupTime.collectAsState()
    val lastWebDavSyncTime by viewModel.lastWebDavSyncTime.collectAsState()
    val lastWebDavSyncStatus by viewModel.lastWebDavSyncStatus.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()
    val currentBackupFolderDisplay by viewModel.currentBackupFolderDisplay.collectAsState()
    val maxRetainedBackups by viewModel.maxRetainedBackups.collectAsState()
    val backupRecycleBinDays by viewModel.backupRecycleBinDays.collectAsState()
    val backupRecycleDailyLimitEnabled by viewModel.backupRecycleDailyLimitEnabled.collectAsState()
    val backupRecycleMaxPerDay by viewModel.backupRecycleMaxPerDay.collectAsState()
    val recycledLocalBackups by viewModel.recycledLocalBackups.collectAsState()
    val recycledRemoteBackups by viewModel.recycledRemoteBackups.collectAsState()
    val isLoadingRecycledRemote by viewModel.isLoadingRecycledRemote.collectAsState()
    val showBalanceSummary by viewModel.showBalanceSummary.collectAsState()
    val swipeActionsEnabled by viewModel.swipeActionsEnabled.collectAsState()
    val currentThemeOption by viewModel.themeOption.collectAsState()
    val currentViewMode by viewModel.viewMode.collectAsState()
    val appLanguage by viewModel.appLanguage.collectAsState()
    val currentDateFormat by viewModel.dateFormat.collectAsState()
    val defaultStartTab by viewModel.defaultStartTab.collectAsState()
    val currentFolderPosition by viewModel.folderPosition.collectAsState()

    var lateCustomerDays by remember { mutableStateOf(ThemeHelper.getLateCustomerDays(context)) }
    var pdfIncludeBalance by remember { mutableStateOf(ThemeHelper.isPdfIncludeBalance(context)) }
    var pdfIncludeHeaderFooter by remember { mutableStateOf(ThemeHelper.isPdfIncludeHeaderFooter(context)) }

    var darkModeSetting by remember { mutableStateOf(ThemeHelper.getDarkMode(context)) }
    var isAppLockEnabled by remember { mutableStateOf(ThemeHelper.isAppLockEnabled(context)) }
    var isBiometricEnabled by remember { mutableStateOf(ThemeHelper.isBiometricEnabled(context)) }

    var webDavEnabled by remember { mutableStateOf(WebDavSyncHelper.isWebDavEnabled(context)) }
    var webDavUrl by remember { mutableStateOf(WebDavSyncHelper.getServerUrl(context)) }
    var webDavUser by remember { mutableStateOf(WebDavSyncHelper.getUsername(context)) }
    var webDavPass by remember { mutableStateOf(WebDavSyncHelper.getPassword(context)) }
    var webDavFolder by remember { mutableStateOf(WebDavSyncHelper.getRemoteFolder(context)) }
    var webDavPassVisible by remember { mutableStateOf(false) }
    var isTestingWebDav by remember { mutableStateOf(false) }

    var syncFrequency by remember { mutableStateOf(ThemeHelper.getSyncFrequency(context)) }
    var includeSettingsInBackup by remember { mutableStateOf(ThemeHelper.isIncludeSettingsInBackup(context)) }

    val settingsVersion by viewModel.settingsVersion.collectAsState()
    LaunchedEffect(settingsVersion) {
        lateCustomerDays = ThemeHelper.getLateCustomerDays(context)
        pdfIncludeBalance = ThemeHelper.isPdfIncludeBalance(context)
        pdfIncludeHeaderFooter = ThemeHelper.isPdfIncludeHeaderFooter(context)
        darkModeSetting = ThemeHelper.getDarkMode(context)
        isAppLockEnabled = ThemeHelper.isAppLockEnabled(context)
        isBiometricEnabled = ThemeHelper.isBiometricEnabled(context)
        webDavEnabled = WebDavSyncHelper.isWebDavEnabled(context)
        webDavUrl = WebDavSyncHelper.getServerUrl(context)
        webDavUser = WebDavSyncHelper.getUsername(context)
        webDavPass = WebDavSyncHelper.getPassword(context)
        webDavFolder = WebDavSyncHelper.getRemoteFolder(context)
        syncFrequency = ThemeHelper.getSyncFrequency(context)
        includeSettingsInBackup = ThemeHelper.isIncludeSettingsInBackup(context)
    }

    // Dialog Visibility States
    var showPdfFormatDialog by remember { mutableStateOf(false) }
    var showCurrencyDialog by remember { mutableStateOf(false) }
    var showLateCustomerDialog by remember { mutableStateOf(false) }
    var showBackupRestoreDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showContactViewDialog by remember { mutableStateOf(false) }
    var showDefaultStartTabDialog by remember { mutableStateOf(false) }
    var showDisplayGesturesDialog by remember { mutableStateOf(false) }
    var showSecurityDialog by remember { mutableStateOf(false) }
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showWebDavDialog by remember { mutableStateOf(false) }
    var showWebDavHelpDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showChangeFolderDialog by remember { mutableStateOf(false) }
    var showBackupRecycleBinDialog by remember { mutableStateOf(false) }
    var showCustomRecycleDaysDialog by remember { mutableStateOf(false) }
    var showCustomRecycleMaxPerDayDialog by remember { mutableStateOf(false) }
    var showDebtRecordWarningDialog by remember { mutableStateOf(false) }
    var debtRecordHasMultiCurrency by remember { mutableStateOf(false) }
    var pendingFolderChange by remember { mutableStateOf<Triple<String, String, Int>?>(null) }
    var pendingFolderOldPath by remember { mutableStateOf<String?>(null) }
    var isBackingUpNow by remember { mutableStateOf(false) }
    var isRestoringNow by remember { mutableStateOf(false) }
    var restoreResultDialogMessage by remember { mutableStateOf<String?>(null) }

    // Restore state
    var pendingRestoreFile by remember { mutableStateOf<File?>(null) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var pendingRestoreCloudItem by remember { mutableStateOf<CloudBackupItem?>(null) }

    val restoreAnyFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            pendingRestoreUri = uri
        }
    }

    val getContentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            pendingRestoreUri = uri
        }
    }

    val exportCustomBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/x-sqlite3")
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.exportToUri(uri)
        }
    }

    val exportDebtRecordLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/x-sqlite3")
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.exportDebtRecordToUri(uri)
        }
    }

    fun launchFilePicker() {
        try {
            restoreAnyFileLauncher.launch(arrayOf("*/*"))
        } catch (_: Exception) {
            try {
                getContentLauncher.launch("*/*")
            } catch (e2: Exception) {
                Toast.makeText(context, "Cannot open file picker: ${e2.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val buttonCornerShape = RoundedCornerShape(12.dp)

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
            Spacer(modifier = Modifier.height(4.dp))

            // ==========================================
            // 1. GENERAL SETTINGS
            // ==========================================
            SettingsCategoryHeader(title = str("General Settings", "الإعدادات العامة", "Paramètres généraux", "Ajustes generales", "Allgemeine Einstellungen"))

            SettingsItemRow(
                icon = Icons.Default.Description,
                iconTint = Color(0xFF0284C7),
                title = str("PDF Format", "تنسيق PDF", "Format PDF", "Formato PDF", "PDF-Format"),
                subtitle = str("Customize PDF header & footer, include balance in PDF", "تخصيص ترويسة وتذييل ملف PDF وتضمين الرصيد", "Personnaliser en-tête et pied de page PDF", "Personalizar encabezado y pie de PDF", "PDF-Kopf- und Fußzeile anpassen"),
                onClick = { showPdfFormatDialog = true }
            )

            SettingsItemRow(
                icon = Icons.Default.Payments,
                iconTint = Color(0xFF0D9488),
                title = IouStrings.defaultCurrency(),
                subtitle = "Currency - ${currency.code} (${currency.symbol})",
                onClick = { showCurrencyDialog = true }
            )

            SettingsItemRow(
                icon = Icons.Default.AccessTime,
                iconTint = Color(0xFFEA580C),
                title = str("Late customer after", "العميل المتأخر بعد", "Client en retard après", "Cliente moroso tras", "Überfällig nach"),
                subtitle = if (lateCustomerDays > 0) "$lateCustomerDays days" else "Disabled",
                onClick = { showLateCustomerDialog = true }
            )

            // ==========================================
            // 2. DISPLAY
            // ==========================================
            SettingsCategoryHeader(title = str("Display", "العرض والمظهر", "Affichage", "Pantalla", "Anzeige"))

            SettingsItemRow(
                icon = Icons.Default.Palette,
                iconTint = currentThemeOption.primaryColor,
                title = str("Theme", "المظهر واللون", "Thème", "Tema", "Design"),
                subtitle = "${currentThemeOption.name} • ${if (darkModeSetting == "DARK") "Dark" else if (darkModeSetting == "SYSTEM") "System" else "Light"}",
                onClick = { showThemeDialog = true }
            )

            val currentLangObj = IouStrings.SUPPORTED_LANGUAGES.find { it.code == appLanguage }
            SettingsItemRow(
                icon = Icons.Default.Language,
                iconTint = Color(0xFF6366F1),
                title = IouStrings.languageAndDirection(),
                subtitle = currentLangObj?.displayName ?: "English",
                onClick = { showLanguageDialog = true }
            )

            val viewModeLabel = when (currentViewMode) {
                ThemeHelper.VIEW_MODE_LIST -> "List View"
                ThemeHelper.VIEW_MODE_SQUARE -> "Square Grid"
                else -> "Dialer Modern"
            }
            SettingsItemRow(
                icon = Icons.Default.ViewList,
                iconTint = Color(0xFF8B5CF6),
                title = str("Default Contact View", "طريقة العرض الافتراضية", "Vue des contacts par défaut", "Vista de contactos", "Kontaktansicht"),
                subtitle = viewModeLabel,
                onClick = { showContactViewDialog = true }
            )

            val startTabLabel = when (defaultStartTab) {
                0 -> IouStrings.favoritesTab()
                2 -> IouStrings.debtsTab()
                else -> "People"
            }
            SettingsItemRow(
                icon = Icons.Default.Tab,
                iconTint = Color(0xFFEC4899),
                title = IouStrings.defaultStartTabLabel(),
                subtitle = startTabLabel,
                onClick = { showDefaultStartTabDialog = true }
            )

            SettingsItemRow(
                icon = Icons.Default.Tune,
                iconTint = Color(0xFF14B8A6),
                title = str("Display & Gestures", "التفضيلات والحركات", "Affichage & Gestes", "Visualización y Gestos", "Anzeige & Gesten"),
                subtitle = str("Swipe actions, balance card, folder order", "السحب السريع، بطاقة الرصيد، ترتيب المجلدات", "Glisser, solde, ordre des dossiers", "Deslizar, saldo, orden carpetas", "Wischaktionen, Saldo, Ordner"),
                onClick = { showDisplayGesturesDialog = true }
            )

            // ==========================================
            // 3. SECURITY & APP LOCK
            // ==========================================
            SettingsCategoryHeader(title = str("Security & App Lock", "الأمان وقفل التطبيق", "Sécurité & Verrouillage", "Seguridad y Bloqueo", "Sicherheit & Sperre"))

            SettingsItemRow(
                icon = Icons.Default.Security,
                iconTint = Color(0xFF0284C7),
                title = str("App Lock & PIN", "قفل التطبيق برمز PIN", "Code PIN de l'application", "Bloqueo por PIN", "App-Sperre & PIN"),
                subtitle = if (isAppLockEnabled) str("PIN Protected • Biometric active", "محمي برمز PIN • البصمة مفعلة", "Protégé par code PIN", "Protegido por PIN", "PIN-geschützt") else str("Disabled", "معطل", "Désactivé", "Desactivado", "Deaktiviert"),
                onClick = { showSecurityDialog = true }
            )

            // ==========================================
            // 4. BACKUP & SYNC (GROUPED TOGETHER)
            // ==========================================
            SettingsCategoryHeader(title = str("Backup & Sync", "النسخ الاحتياطي والمزامنة", "Sauvegarde & Synchronisation", "Copia y Sincronización", "Sicherung & Synchronisation"))

            SettingsItemRow(
                icon = Icons.Default.CloudDone,
                iconTint = Color(0xFF16A34A),
                title = str("Backup & Restore", "النسخ الاحتياطي والاسترجاع", "Sauvegarde & Restauration", "Copia y Restauración", "Sicherung & Wiederherstellung"),
                subtitle = str(
                    "Local & Cloud • Keep ${if (maxRetainedBackups > 0) maxRetainedBackups else "∞"} • Bin ${backupRecycleBinDays}d${if (backupRecycleDailyLimitEnabled) " (${backupRecycleMaxPerDay}/d)" else ""}",
                    "محلي وسحابي • حفظ ${if (maxRetainedBackups > 0) maxRetainedBackups else "∞"} • السلة ${backupRecycleBinDays} يوم${if (backupRecycleDailyLimitEnabled) " (${backupRecycleMaxPerDay}/يوم)" else ""}",
                    "Local & Cloud • Max ${if (maxRetainedBackups > 0) maxRetainedBackups else "∞"} • Corbeille ${backupRecycleBinDays}j${if (backupRecycleDailyLimitEnabled) " (${backupRecycleMaxPerDay}/j)" else ""}",
                    "Local y Nube • Max ${if (maxRetainedBackups > 0) maxRetainedBackups else "∞"} • Papelera ${backupRecycleBinDays}d${if (backupRecycleDailyLimitEnabled) " (${backupRecycleMaxPerDay}/d)" else ""}",
                    "Lokal & Cloud • Max ${if (maxRetainedBackups > 0) maxRetainedBackups else "∞"} • Papierkorb ${backupRecycleBinDays}T${if (backupRecycleDailyLimitEnabled) " (${backupRecycleMaxPerDay}/T)" else ""}"
                ),
                onClick = { showBackupRestoreDialog = true }
            )

            SettingsItemRow(
                icon = Icons.Default.DriveFileMove,
                iconTint = Color(0xFF0D9488),
                title = str("Save Backup to Custom Location", "حفظ نسخة كاملة في مكان مخصص", "Sauvegarder à un autre emplacement", "Guardar copia en ubicación personalizada", "Backup an eigenem Ort speichern"),
                subtitle = str(
                    "One-time full copy outside your backup folder (never modified or deleted)",
                    "نسخة كاملة لمرة واحدة خارج مجلد النسخ (لا يتم تعديلها أو حذفها أبداً)",
                    "Copie unique hors du dossier de sauvegarde (jamais supprimée)",
                    "Copia única fuera de la carpeta (la app nunca la toca)",
                    "Einmalige Kopie außerhalb des Backup-Ordners (nie verändert)"
                ),
                onClick = {
                    val ts = java.text.SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", java.util.Locale.US).format(java.util.Date())
                    exportCustomBackupLauncher.launch("${SqliteBackupHelper.BACKUP_FILE_PREFIX}$ts.sqlite")
                }
            )

            SettingsItemRow(
                icon = Icons.Default.Description,
                iconTint = Color(0xFFD97706),
                title = str("Export Legacy Backup (DebtRecord)", "تصدير نسخة قديمة متوافقة مع DebtRecord", "Exporter pour DebtRecord (ancien)", "Exportar copia heredada (DebtRecord)", "Legacy-Export (DebtRecord)"),
                subtitle = str(
                    "Single-currency contacts & debts only (shows omitted features warning)",
                    "جهات الاتصال والديون فقط بعملة واحدة (مع تحذير بكل العناصر غير المضمنة)",
                    "Contacts et dettes uniquement, devise unique",
                    "Solo contactos y deudas, una sola moneda",
                    "Nur Kontakte & Schulden, eine Währung"
                ),
                onClick = {
                    scope.launch {
                        debtRecordHasMultiCurrency = SqliteBackupHelper.hasMultipleCurrencies(context)
                        showDebtRecordWarningDialog = true
                    }
                }
            )

            SettingsItemRow(
                icon = Icons.Default.CloudUpload,
                iconTint = if (webDavEnabled && lastWebDavSyncStatus.startsWith("Error")) MaterialTheme.colorScheme.error else Color(0xFF2563EB),
                title = str("WebDAV Cloud Sync", "مزامنة سحابية WebDAV", "Synchronisation WebDAV", "Sincronización WebDAV", "WebDAV-Sync"),
                subtitle = if (webDavEnabled) {
                    "$lastWebDavSyncTime • $lastWebDavSyncStatus"
                } else {
                    str("Sync database with remote Nextcloud/WebDAV", "مزامنة قاعدة البيانات مع خادم سحابي", "Synchroniser avec un serveur distant", "Sincronizar con servidor remoto", "Mit Remoteserver synchronisieren")
                },
                onClick = { showWebDavDialog = true }
            )

            // ==========================================
            // 5. DATA MANAGEMENT & TOOLS
            // ==========================================
            SettingsCategoryHeader(title = str("Data Management & Tools", "إدارة البيانات والأدوات", "Gestion des données & Outils", "Gestión de datos y Herramientas", "Datenverwaltung & Werkzeuge"))

            SettingsItemRow(
                icon = Icons.Default.Delete,
                iconTint = Color(0xFFDC2626),
                title = str("Recycle Bin", "سلة المحذوفات", "Corbeille", "Papelera de reciclaje", "Papierkorb"),
                subtitle = str("View and restore deleted contacts or debts", "استعراض واسترجاع جهات الاتصال أو المعاملات المحذوفة", "Voir et restaurer les éléments supprimés", "Ver y restaurar elementos eliminados", "Gelöschte Einträge wiederherstellen"),
                onClick = {
                    if (onNavigateToRecycleBin != null) {
                        onNavigateToRecycleBin()
                    } else {
                        Toast.makeText(context, "Open Recycle Bin from menu", Toast.LENGTH_SHORT).show()
                    }
                }
            )

            // ==========================================
            // 6. SUPPORT US
            // ==========================================
            SettingsCategoryHeader(title = str("Support Us", "الدعم والمعلومات", "Soutien & Infos", "Soporte e Información", "Unterstützung & Info"))

            SettingsItemRow(
                icon = Icons.Default.Favorite,
                iconTint = Color(0xFFDB61A2),
                title = IouStrings.sponsorLabel(),
                subtitle = IouStrings.sponsorSubtitle(),
                trailingContent = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = str("Opens external website", "يفتح موقعاً خارجياً", "Ouvre un site externe", "Abre sitio externo", "Öffnet externe Website"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                },
                onClick = { openSponsorPage(context) }
            )

            SettingsItemRow(
                icon = Icons.Default.Share,
                iconTint = Color(0xFF0D9488),
                title = str("Share App", "مشاركة التطبيق", "Partager l'application", "Compartir aplicación", "App teilen"),
                subtitle = str("Share this app with friends", "شارك هذا التطبيق مع الأصدقاء والمعارف", "Partagez cette application avec vos proches", "Comparte esta app con amigos", "Teilen Sie diese App mit Freunden"),
                onClick = { shareApp(context) }
            )

            SettingsItemRow(
                icon = Icons.Default.Info,
                iconTint = currentThemeOption.primaryColor,
                title = str("About IOU Ledger", "حول تطبيق دفتر الحسابات", "À propos d'IOU Ledger", "Acerca de IOU Ledger", "Über IOU Ledger"),
                subtitle = "v${com.example.BuildConfig.VERSION_NAME} • Native Android • Safe Backups",
                onClick = { showAboutDialog = true }
            )

            Spacer(modifier = Modifier.height(28.dp))
        }
    }

    // =========================================================================
    // DIALOGS & PANELS (RETAINING 100% OF EXISTING CAPABILITIES & LOGIC)
    // =========================================================================

    // 1. PDF Format Dialog
    if (showPdfFormatDialog) {
        AlertDialog(
            onDismissRequest = { showPdfFormatDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = Color(0xFF0284C7))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(str("PDF Statement Format", "تنسيق كشف الحساب PDF", "Format d'état PDF", "Formato PDF", "PDF-Format"), fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column {
                    Text(
                        text = str("Customize statements exported as PDF files:", "تخصيص شكل ومحتوى كشوف الحسابات المصدرة بصيغة PDF:", "Personnalisez les relevés PDF:", "Personaliza los extractos PDF:", "Passen Sie PDF-Kontoauszüge an:"),
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(str("Include Balance Summary", "تضمين ملخص الرصيد في الأعلى", "Inclure le solde", "Incluir saldo", "Saldo einschließen"), fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                            Text(str("Shows total debt, paid, and net balance box", "إظهار مربع إجمالي المطلوب والمدفوع والصافي", "Affiche le récapitulatif du solde", "Muestra resumen de saldo", "Zeigt Saldobox an"), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = pdfIncludeBalance,
                            onCheckedChange = {
                                pdfIncludeBalance = it
                                ThemeHelper.setPdfIncludeBalance(context, it)
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(str("Include Header & Footer", "تضمين الترويسة والتذييل", "Inclure en-tête et pied de page", "Incluir encabezado y pie", "Kopf- & Fußzeile"), fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                            Text(str("Shows statement date, contact phone, and page numbers", "إظهار تاريخ الاستخراج ورقم الهاتف والترقيم", "Affiche date et numéro", "Muestra fecha y teléfono", "Zeigt Datum & Telefon"), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = pdfIncludeHeaderFooter,
                            onCheckedChange = {
                                pdfIncludeHeaderFooter = it
                                ThemeHelper.setPdfIncludeHeaderFooter(context, it)
                            }
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showPdfFormatDialog = false }, shape = buttonCornerShape) {
                    Text(str("Done", "تم", "Terminé", "Listo", "Fertig"))
                }
            }
        )
    }

    // 2. Late Customer Dialog
    if (showLateCustomerDialog) {
        val daysOptions = listOf(0, 15, 30, 45, 60, 90)
        AlertDialog(
            onDismissRequest = { showLateCustomerDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AccessTime, contentDescription = null, tint = Color(0xFFEA580C))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(str("Late customer after", "العميل المتأخر بعد", "Client en retard après", "Cliente moroso tras", "Überfällig nach"), fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column {
                    Text(
                        text = str("Highlight unpaid transactions after the specified duration:", "تمييز المعاملات غير المسددة بعلامة تنبيه بعد مرور هذه الفترة:", "Alerter après cette durée d'impayé:", "Alertar tras este tiempo impagado:", "Warnung nach dieser Frist:"),
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    daysOptions.forEach { days ->
                        val isSelected = lateCustomerDays == days
                        val label = if (days > 0) "$days days" else str("Never (Disabled)", "تعطيل التنبيه", "Désactivé", "Desactivado", "Deaktiviert")
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(buttonCornerShape)
                                .clickable {
                                    lateCustomerDays = days
                                    ThemeHelper.setLateCustomerDays(context, days)
                                    showLateCustomerDialog = false
                                },
                            shape = buttonCornerShape,
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = isSelected, onClick = {
                                    lateCustomerDays = days
                                    ThemeHelper.setLateCustomerDays(context, days)
                                    showLateCustomerDialog = false
                                })
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(label, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal, fontSize = 14.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showLateCustomerDialog = false }) {
                    Text(str("Cancel", "إلغاء", "Annuler", "Cancelar", "Abbrechen"))
                }
            }
        )
    }

    // 3. Backup & Restore Dialog
    if (showBackupRestoreDialog) {
        AlertDialog(
            onDismissRequest = { showBackupRestoreDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CloudDone, contentDescription = null, tint = Color(0xFF0D9488))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(str("Backup & Restore", "النسخ الاحتياطي والاسترجاع", "Sauvegarde & Restauration", "Copia y Restauración", "Sicherung & Wiederherstellung"), fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    Text(
                        text = str(
                            "Full SQLite database snapshots saved on your device. Easily create new backups, or browse and restore existing files anytime.",
                            "نسخ كاملة من قاعدة البيانات تحفظ بأمان على جهازك. يمكنك أخذ نسخة الآن أو استعراض واسترجاع أي ملف احتياطي في أي وقت.",
                            "Sauvegardes complètes SQLite enregistrées sur votre appareil.",
                            "Copias SQLite completas guardadas en tu dispositivo.",
                            "Vollständige SQLite-Backups auf Ihrem Gerät."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // ACTION 1: BACKUP NOW
                    Button(
                        onClick = {
                            if (!isBackingUpNow) {
                                isBackingUpNow = true
                                val startingMsg = IouStrings.get(appLanguage, "Creating local backup...", "جارٍ إنشاء النسخة الاحتياطية...", "Création de la sauvegarde...", "Creando copia...", "Sicherung wird erstellt...")
                                Toast.makeText(context, startingMsg, Toast.LENGTH_SHORT).show()
                                viewModel.createLocalBackupNow { res ->
                                    isBackingUpNow = false
                                    res.onSuccess { file ->
                                        val successPrefix = IouStrings.get(appLanguage, "Backup created", "تم إنشاء النسخة بنجاح", "Sauvegarde créée", "Copia creada", "Sicherung erstellt")
                                        Toast.makeText(context, "✓ $successPrefix: ${file.name} (${file.length() / 1024} KB)", Toast.LENGTH_LONG).show()
                                    }.onFailure { err ->
                                        val failPrefix = IouStrings.get(appLanguage, "Backup failed", "فشل النسخ الاحتياطي", "Échec de sauvegarde", "Error al crear copia", "Fehler")
                                        Toast.makeText(context, "✗ $failPrefix: ${err.message}", Toast.LENGTH_LONG).show()
                                    }
                                }
                            }
                        },
                        enabled = !isBackingUpNow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = buttonCornerShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0D9488))
                    ) {
                        if (isBackingUpNow) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(str("Creating Backup...", "جارٍ الحفظ...", "Création...", "Creando copia...", "Erstellen..."), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        } else {
                            Icon(imageVector = Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(str("Backup Now", "نسخ احتياطي الآن", "Sauvegarder maintenant", "Hacer copia ahora", "Jetzt sichern"), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // ACTION 2: RESTORE FROM FILE / RESTORE FROM LIVE DATABASE
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { launchFilePicker() },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = buttonCornerShape,
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                        ) {
                            Icon(imageVector = Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                str("Restore File", "استرجاع ملف", "Depuis fichier", "Desde archivo", "Aus Datei"),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }

                        val missingLiveDbMsg = str(
                            "No auto-saved database found yet at database/${SqliteBackupHelper.LIVE_DB_FILE_NAME}",
                            "لم يتم العثور على ملف قاعدة البيانات التلقائية بعد في database/${SqliteBackupHelper.LIVE_DB_FILE_NAME}",
                            "Aucune base auto-enregistrée trouvée",
                            "Aún no existe base guardada automáticamente",
                            "Noch keine automatisch gespeicherte Datenbank gefunden"
                        )
                        Button(
                            onClick = {
                                val liveDb = SqliteBackupHelper.getLiveDatabaseFile(context)
                                if (liveDb.exists() && liveDb.length() > 0L) {
                                    pendingRestoreFile = liveDb
                                } else {
                                    Toast.makeText(context, missingLiveDbMsg, Toast.LENGTH_LONG).show()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = buttonCornerShape,
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0D9488))
                        ) {
                            Icon(imageVector = Icons.Default.Storage, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                str("Restore DB", "استرجاع قاعدة", "Depuis base", "Desde BD", "Aus DB"),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                    Text(
                        str(
                            "Live auto-saved database (survives uninstall): ${SqliteBackupHelper.LIVE_DB_DIR_NAME}/${SqliteBackupHelper.LIVE_DB_FILE_NAME} — updates on every change & setting.",
                            "قاعدة بيانات محلية تُحفظ تلقائياً مع كل تغيير وإعداد (تبقى بعد حذف التطبيق): ${SqliteBackupHelper.LIVE_DB_DIR_NAME}/${SqliteBackupHelper.LIVE_DB_FILE_NAME}",
                            "Base enregistrée en direct (survit à la désinstallation) : ${SqliteBackupHelper.LIVE_DB_DIR_NAME}/${SqliteBackupHelper.LIVE_DB_FILE_NAME}",
                            "Base guardada automáticamente (sobrevive a desinstalar): ${SqliteBackupHelper.LIVE_DB_DIR_NAME}/${SqliteBackupHelper.LIVE_DB_FILE_NAME}",
                            "Automatisch gespeicherte Datenbank (bleibt nach Deinstallation): ${SqliteBackupHelper.LIVE_DB_DIR_NAME}/${SqliteBackupHelper.LIVE_DB_FILE_NAME}"
                        ),
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp, start = 2.dp),
                        lineHeight = 14.sp
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // ACTION 3: ON-DEMAND FULL BACKUP TO CUSTOM LOCATION (app never touches it afterwards)
                    OutlinedButton(
                        onClick = {
                            val ts = java.text.SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", java.util.Locale.US).format(java.util.Date())
                            exportCustomBackupLauncher.launch("${SqliteBackupHelper.BACKUP_FILE_PREFIX}$ts.sqlite")
                        },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        shape = buttonCornerShape
                    ) {
                        Icon(imageVector = Icons.Default.DriveFileMove, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            str("Save Full Backup to Custom Location", "حفظ نسخة كاملة في مكان مخصص", "Enregistrer à un emplacement personnalisé", "Guardar copia en ubicación personalizada", "Vollbackup an eigenem Ort speichern"),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            maxLines = 2
                        )
                    }
                    Text(
                        str(
                            "One-time copy outside your backup folder. The app never modifies or deletes files there.",
                            "نسخة لمرة واحدة خارج مجلد النسخ. لا يقوم التطبيق بتعديلها أو حذفها أبداً.",
                            "Copie unique hors du dossier de sauvegarde. Jamais modifiée ni supprimée.",
                            "Copia única fuera de la carpeta. La app nunca la modifica ni borra.",
                            "Einmalige Kopie außerhalb des Backup-Ordners. Wird nie verändert oder gelöscht."
                        ),
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 3.dp, start = 2.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // ACTION 4: ON-DEMAND EXPORT FOR DEBTRECORD (LEGACY COMPATIBLE)
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                debtRecordHasMultiCurrency = SqliteBackupHelper.hasMultipleCurrencies(context)
                                showDebtRecordWarningDialog = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        shape = buttonCornerShape
                    ) {
                        Icon(imageVector = Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            str("Export for DebtRecord (Legacy)", "تصدير متوافق مع DebtRecord", "Exporter pour DebtRecord", "Exportar para DebtRecord", "Für DebtRecord exportieren"),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            maxLines = 2
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Current Folder Box
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Folder, contentDescription = null, tint = Color(0xFF0D9488), modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(str("Current Backup Folder", "مجلد النسخ الحالي", "Dossier actuel", "Carpeta actual", "Aktueller Ordner"), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(currentBackupFolderDisplay, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 2)
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showChangeFolderDialog = true },
                                    modifier = Modifier.weight(1f).height(40.dp),
                                    shape = buttonCornerShape
                                ) {
                                    Icon(Icons.Default.DriveFileMove, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(str("Change", "تغيير", "Changer", "Cambiar", "Ändern"), fontSize = 12.sp)
                                }

                                Button(
                                    onClick = { openBackupFolderWithFileManager(context) },
                                    modifier = Modifier.weight(1.2f).height(40.dp),
                                    shape = buttonCornerShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                                ) {
                                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(str("Open Folder", "فتح المجلد", "Ouvrir", "Abrir", "Öffnen"), fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Retention Limit
                    Text(IouStrings.maxRetainedBackups(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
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
                                label = { Text(label, fontSize = 12.sp, maxLines = 1) },
                                shape = buttonCornerShape
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedButton(
                        onClick = { viewModel.pruneOldBackupsManually() },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = buttonCornerShape
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            str("Move Old Backups to Recycle Bin Now", "نقل النسخ الزائدة إلى سلة النسخ الآن", "Déplacer les anciennes sauvegardes", "Mover copias antiguas a papelera", "Alte Backups in Papierkorb verschieben"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Backup Recycle Bin Retention (Local & WebDAV)
                    Text(
                        str(
                            "Backup Recycle Bin Retention (Local & WebDAV)",
                            "مدة الاحتفاظ بسلة النسخ الاحتياطية (محلي وسحابي)",
                            "Rétention corbeille sauvegardes",
                            "Retención de papelera de copias",
                            "Backup-Papierkorb Aufbewahrung"
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(7, 14, 30, 60, 90).forEach { days ->
                            FilterChip(
                                selected = backupRecycleBinDays == days,
                                onClick = { viewModel.setBackupRecycleBinDays(days) },
                                label = { Text(if (days == 30) "30d (Default)" else "${days}d", fontSize = 12.sp, maxLines = 1) },
                                shape = buttonCornerShape
                            )
                        }
                        FilterChip(
                            selected = backupRecycleBinDays !in listOf(7, 14, 30, 60, 90),
                            onClick = { showCustomRecycleDaysDialog = true },
                            label = {
                                Text(
                                    if (backupRecycleBinDays !in listOf(7, 14, 30, 60, 90)) "${backupRecycleBinDays}d" else str("Custom", "مخصص", "Perso", "Otro", "Eigen"),
                                    fontSize = 12.sp,
                                    maxLines = 1
                                )
                            },
                            shape = buttonCornerShape
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    // Backup Recycle Bin Daily Cap (default: enabled, 2/day => 60 max for 30 days)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { viewModel.setBackupRecycleDailyLimitEnabled(!backupRecycleDailyLimitEnabled) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = backupRecycleDailyLimitEnabled,
                            onCheckedChange = { viewModel.setBackupRecycleDailyLimitEnabled(it) }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = str(
                                    "Limit backups per day in Recycle Bin",
                                    "تحديد الحد الأقصى للنسخ يومياً في السلة",
                                    "Limiter les sauvegardes par jour dans la corbeille",
                                    "Limitar copias por día en la papelera",
                                    "Backups pro Tag im Papierkorb begrenzen"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (backupRecycleDailyLimitEnabled) {
                                    val maxTotal = backupRecycleBinDays * backupRecycleMaxPerDay
                                    str(
                                        "Max $maxTotal backups ($backupRecycleMaxPerDay/day × ${backupRecycleBinDays}d). Extras are permanently deleted.",
                                        "الحد الأقصى $maxTotal نسخة ($backupRecycleMaxPerDay/يوم × ${backupRecycleBinDays} يوم). الزائد يُحذف نهائياً.",
                                        "Max $maxTotal copies ($backupRecycleMaxPerDay/j × ${backupRecycleBinDays}j). Le surplus est supprimé.",
                                        "Máx $maxTotal copias ($backupRecycleMaxPerDay/d × ${backupRecycleBinDays}d). El exceso se borra.",
                                        "Max $maxTotal Backups ($backupRecycleMaxPerDay/T × ${backupRecycleBinDays}T). Überschuss wird gelöscht."
                                    )
                                } else {
                                    str(
                                        "No daily cap — all recycled backups kept for $backupRecycleBinDays days.",
                                        "بدون حد يومي — كل النسخ تُحفظ لمدة $backupRecycleBinDays يوماً.",
                                        "Aucune limite quotidienne.",
                                        "Sin límite diario.",
                                        "Kein Tageslimit."
                                    )
                                },
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 14.sp
                            )
                        }
                    }

                    AnimatedVisibility(visible = backupRecycleDailyLimitEnabled) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, top = 4.dp, bottom = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(1, 2, 3, 5).forEach { count ->
                                FilterChip(
                                    selected = backupRecycleMaxPerDay == count,
                                    onClick = { viewModel.setBackupRecycleMaxPerDay(count) },
                                    label = {
                                        Text(
                                            if (count == 2) "2/day (Default)" else "$count/day",
                                            fontSize = 12.sp,
                                            maxLines = 1
                                        )
                                    },
                                    shape = buttonCornerShape
                                )
                            }
                            FilterChip(
                                selected = backupRecycleMaxPerDay !in listOf(1, 2, 3, 5),
                                onClick = { showCustomRecycleMaxPerDayDialog = true },
                                label = {
                                    Text(
                                        if (backupRecycleMaxPerDay !in listOf(1, 2, 3, 5)) "$backupRecycleMaxPerDay/day" else str("Custom", "مخصص", "Perso", "Otro", "Eigen"),
                                        fontSize = 12.sp,
                                        maxLines = 1
                                    )
                                },
                                shape = buttonCornerShape
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            viewModel.refreshRecycledBackups(includeRemote = true)
                            showBackupRecycleBinDialog = true
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = buttonCornerShape
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            str(
                                "Open Backup Recycle Bin (${recycledLocalBackups.size} local)",
                                "فتح سلة النسخ الاحتياطية (${recycledLocalBackups.size} محلي)",
                                "Ouvrir la corbeille des sauvegardes (${recycledLocalBackups.size})",
                                "Abrir papelera de copias (${recycledLocalBackups.size})",
                                "Backup-Papierkorb öffnen (${recycledLocalBackups.size})"
                            ),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R && !android.os.Environment.isExternalStorageManager()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        str("Storage Permission Required to Delete Files", "إذن التخزين مطلوب لحذف النسخ القديمة", "Permission requise pour supprimer les fichiers", "Permiso necesario para eliminar archivos", "Berechtigung zum Löschen erforderlich"),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    str(
                                        "Android Scoped Storage prevents deleting backups created by previous app installs or cloner apps (Multi Cloner) unless 'All Files Access' is granted.",
                                        "يمنع نظام أندرويد حذف النسخ الاحتياطية المنشأة بواسطة تثبيتات سابقة أو تطبيقات استنساخ بدون إذن 'الوصول إلى جميع الملفات'.",
                                        "Android empêche la suppression des sauvegardes créées par d'autres applications sans l'accès à tous les fichiers.",
                                        "Android impide borrar copias creadas por otras aplicaciones sin el permiso de acceso a todos los archivos.",
                                        "Android verhindert das Löschen von Backups ohne 'Zugriff auf alle Dateien'."
                                    ),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        try {
                                            val intent = Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                                                data = Uri.parse("package:${context.packageName}")
                                            }
                                            context.startActivity(intent)
                                        } catch (_: Exception) {
                                            try {
                                                val intent = Intent(android.provider.Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                                                context.startActivity(intent)
                                            } catch (_: Exception) {}
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().height(36.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                                ) {
                                    Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        str("Grant 'All Files Access' Permission", "منح إذن الوصول إلى جميع الملفات", "Accorder l'accès à tous les fichiers", "Conceder permiso de acceso", "Berechtigung erteilen"),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Auto Backup Frequency
                    Text(IouStrings.autoBackupFrequency(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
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
                                label = { Text(label, fontSize = 12.sp, maxLines = 1) },
                                shape = buttonCornerShape
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Include Settings in Backup
                    Row(
                        modifier = Modifier.fillMaxWidth(),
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
                            Text(str("Include App Settings in Backup", "تضمين إعدادات التطبيق في النسخ", "Inclure les paramètres", "Incluir ajustes", "App-Einstellungen einschließen"), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(str("Backs up themes, currency, view styles & preferences.", "يحفظ المظهر، العملة، شكل القوائم والتفضيلات مع المعاملات.", "Sauvegarde les préférences.", "Guarda temas y preferencias.", "Sichert Designs und Einstellungen."), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Recent Backups List
                    Text(
                        text = "${str("Recent Backups", "أحدث النسخ المحفوظة", "Sauvegardes récentes", "Copias recientes", "Aktuelle Sicherungen")} (${localBackups.size}/${if (maxRetainedBackups > 0) maxRetainedBackups.toString() else "∞"}):",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    if (localBackups.isEmpty()) {
                        Text(str("No local backups created yet.", "لم يتم إنشاء نسخ بعد.", "Aucune sauvegarde.", "Sin copias.", "Keine Backups."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        localBackups.take(4).forEach { backup ->
                            Surface(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(backup.formattedDate, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                                        Text("${backup.sizeBytes / 1024} KB • ${backup.name}", fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { SqliteBackupHelper.shareBackupFile(context, backup.file) }, modifier = Modifier.size(34.dp)) {
                                            Icon(Icons.Default.Share, contentDescription = "Share", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                        }
                                        OutlinedButton(
                                            onClick = { pendingRestoreFile = backup.file },
                                            shape = buttonCornerShape,
                                            modifier = Modifier.height(32.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                        ) {
                                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(13.dp))
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(str("Restore", "استرجاع", "Restaurer", "Restaurar", "Restore"), fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showBackupRestoreDialog = false }, shape = buttonCornerShape) {
                    Text(str("Close", "إغلاق", "Fermer", "Cerrar", "Schließen"))
                }
            }
        )
    }

    // 4. Theme & Appearance Dialog
    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Palette, contentDescription = null, tint = currentThemeOption.primaryColor)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(str("Theme & Colors", "المظهر والألوان", "Thème & Couleurs", "Tema y Colores", "Design & Farben"), fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    Text(IouStrings.appThemeColor(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ThemeHelper.ALL_THEMES.forEach { theme ->
                            val isSelected = theme.hexString == currentThemeOption.hexString
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clickable { viewModel.updateThemeOption(theme) }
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
                                        Icon(Icons.Default.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(theme.name.split(" ").first(), fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(str("Dark Mode", "الوضع الليلي", "Mode sombre", "Modo oscuro", "Dunkelmodus"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                label = { Text(label, fontSize = 12.sp) },
                                shape = buttonCornerShape
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showThemeDialog = false }, shape = buttonCornerShape) {
                    Text(str("Done", "تم", "Terminé", "Listo", "Fertig"))
                }
            }
        )
    }

    // 5. Language Dialog
    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Language, contentDescription = null, tint = Color(0xFF6366F1))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(IouStrings.languageAndDirection(), fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    IouStrings.SUPPORTED_LANGUAGES.forEach { lang ->
                        val isSelected = appLanguage == lang.code
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(buttonCornerShape)
                                .clickable {
                                    viewModel.setAppLanguage(lang.code)
                                    showLanguageDialog = false
                                },
                            shape = buttonCornerShape,
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = isSelected, onClick = {
                                    viewModel.setAppLanguage(lang.code)
                                    showLanguageDialog = false
                                })
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(lang.nativeName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(lang.displayName, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showLanguageDialog = false }) {
                    Text(str("Cancel", "إلغاء", "Annuler", "Cancelar", "Abbrechen"))
                }
            }
        )
    }

    // 6. Default Contact View Dialog
    if (showContactViewDialog) {
        AlertDialog(
            onDismissRequest = { showContactViewDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.ViewList, contentDescription = null, tint = Color(0xFF8B5CF6))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(str("Default Contact View", "طريقة العرض الافتراضية", "Vue des contacts", "Vista de contactos", "Kontaktansicht"), fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column {
                    listOf(
                        ThemeHelper.VIEW_MODE_DIALER to str("Dialer Modern (Clean rounded cards)", "حديث (بطاقات مستديرة عصرية)", "Moderne (Cartes arrondies)", "Moderno (Tarjetas redondeadas)", "Modern (Abgerundete Karten)"),
                        ThemeHelper.VIEW_MODE_LIST to str("List View (Compact row list)", "قائمة (أسطر مضغوطة)", "Liste compacte", "Lista compacta", "Kompakte Liste"),
                        ThemeHelper.VIEW_MODE_SQUARE to str("Square Grid (2-column cards)", "شبكة مربعة (عمودين)", "Grille carrée (2 colonnes)", "Cuadrícula cuadrada (2 columnas)", "Quadratisches Gitter (2 Spalten)")
                    ).forEach { (mode, label) ->
                        val isSelected = currentViewMode == mode
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(buttonCornerShape)
                                .clickable {
                                    viewModel.setViewMode(mode)
                                    showContactViewDialog = false
                                },
                            shape = buttonCornerShape,
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = isSelected, onClick = {
                                    viewModel.setViewMode(mode)
                                    showContactViewDialog = false
                                })
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(label, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal, fontSize = 13.5.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showContactViewDialog = false }) {
                    Text(str("Cancel", "إلغاء", "Annuler", "Cancelar", "Abbrechen"))
                }
            }
        )
    }

    // 7. Default Start Tab Dialog
    if (showDefaultStartTabDialog) {
        AlertDialog(
            onDismissRequest = { showDefaultStartTabDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Tab, contentDescription = null, tint = Color(0xFFEC4899))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(IouStrings.defaultStartTabLabel(), fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column {
                    listOf(
                        0 to IouStrings.favoritesTab(),
                        1 to str("People Tab (Default)", "تبويب الأشخاص (الافتراضي)", "Personnes (Défaut)", "Personas (Por defecto)", "Personen (Standard)"),
                        2 to IouStrings.debtsTab()
                    ).forEach { (tabIdx, label) ->
                        val isSelected = defaultStartTab == tabIdx
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(buttonCornerShape)
                                .clickable {
                                    viewModel.setDefaultStartTab(tabIdx)
                                    showDefaultStartTabDialog = false
                                },
                            shape = buttonCornerShape,
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = isSelected, onClick = {
                                    viewModel.setDefaultStartTab(tabIdx)
                                    showDefaultStartTabDialog = false
                                })
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(label, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal, fontSize = 14.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showDefaultStartTabDialog = false }) {
                    Text(str("Cancel", "إلغاء", "Annuler", "Cancelar", "Abbrechen"))
                }
            }
        )
    }

    // 8. Display & Gestures Dialog
    if (showDisplayGesturesDialog) {
        AlertDialog(
            onDismissRequest = { showDisplayGesturesDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Tune, contentDescription = null, tint = Color(0xFF14B8A6))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(str("Display & Gestures", "التفضيلات والحركات", "Affichage & Gestes", "Visualización y Gestos", "Anzeige & Gesten"), fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    Text(str("Folder Position in List", "موضع المجلدات في القائمة", "Position des dossiers", "Posición de carpetas", "Ordnerposition"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            ThemeHelper.FOLDER_POS_AFTER_PINNED to str("After Pinned", "بعد المثبت", "Après épinglés", "Tras fijados", "Nach Angehefteten"),
                            ThemeHelper.FOLDER_POS_VERY_TOP to str("At Very Top", "في أعلى القائمة", "Tout en haut", "En la parte superior", "Ganz oben"),
                            ThemeHelper.FOLDER_POS_MIXED to str("Mixed", "مدمجة أبجدياً", "Mixte", "Mezclado", "Gemischt")
                        ).forEach { (pos, label) ->
                            FilterChip(
                                selected = currentFolderPosition == pos,
                                onClick = { viewModel.setFolderPosition(pos) },
                                label = { Text(label, fontSize = 12.sp, maxLines = 1) },
                                shape = buttonCornerShape
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(str("Show Balance Summary Card", "إظهار بطاقة ملخص الحساب في الرئيسية", "Afficher la carte de solde", "Mostrar tarjeta de saldo", "Saldokarte anzeigen"), fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                            Text(str("Displays total debts, receivables, and net balance on home screen.", "عرض إجمالي اللي ليك واللي عليك وصافي الحساب في الشاشة الرئيسية.", "Affiche le total des dettes et créances.", "Muestra el total de deudas y cobros.", "Zeigt Gesamtbeträge und Saldo an."), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = showBalanceSummary,
                            onCheckedChange = { viewModel.setShowBalanceSummary(it) }
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(str("Swipe Actions on Cards", "السحب السريع على البطاقات", "Glisser sur les cartes", "Deslizar tarjetas", "Wischaktionen"), fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                            Text(str("Swipe right to edit, swipe left to delete with confirmation", "اسحب يميناً للتعديل ويساراً للحذف بعد التأكيد", "Glisser à droite pour modifier, à gauche pour supprimer", "Desliza a la derecha para editar, a la izquierda para eliminar", "Nach rechts wischen zum Bearbeiten, nach links zum Löschen"), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = swipeActionsEnabled,
                            onCheckedChange = { viewModel.setSwipeActionsEnabled(it) }
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showDisplayGesturesDialog = false }, shape = buttonCornerShape) {
                    Text(str("Done", "تم", "Terminé", "Listo", "Fertig"))
                }
            }
        )
    }

    // 9. Security & App Lock Dialog
    if (showSecurityDialog) {
        AlertDialog(
            onDismissRequest = { showSecurityDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = Color(0xFF0284C7))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(str("Security & App Lock", "الأمان وقفل التطبيق", "Sécurité & Verrouillage", "Seguridad y Bloqueo", "Sicherheit & App-Sperre"), fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(str("Enable 4-Digit PIN Lock", "تفعيل القفل برمز PIN", "Activer verrouillage PIN", "Activar bloqueo por PIN", "PIN-Sperre aktivieren"), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(str("Locks app and requires 4 digits upon opening", "يطلب الرمز فور فتح التطبيق لحماية الحسابات", "Demande 4 chiffres à l'ouverture", "Pide 4 dígitos al abrir", "Erfordert 4 Ziffern beim Öffnen"), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = isAppLockEnabled,
                            onCheckedChange = { enabled ->
                                isAppLockEnabled = enabled
                                ThemeHelper.setAppLockEnabled(context, enabled)
                                if (enabled) {
                                    Toast.makeText(context, "${IouStrings.get(appLanguage, "PIN Lock active", "تم تفعيل القفل برمز", "Verrouillage PIN actif", "Bloqueo por PIN activo", "PIN-Sperre aktiv")}: ${ThemeHelper.getAppLockPin(context)}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    }

                    if (isAppLockEnabled) {
                        Spacer(modifier = Modifier.height(14.dp))
                        OutlinedButton(
                            onClick = { showPinSetupDialog = true },
                            shape = buttonCornerShape,
                            modifier = Modifier.fillMaxWidth().height(44.dp)
                        ) {
                            Text(str("Change 4-Digit PIN", "تغيير رمز PIN", "Changer le code PIN", "Cambiar PIN", "PIN ändern"), fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.Fingerprint, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(str("Biometric Unlock", "فتح ببصمة الإصبع", "Déverrouillage biométrique", "Desbloqueo biométrico", "Biometrische Entsperrung"), fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                                    Text(str("Use fingerprint or face sensor", "استخدام بصمة الإصبع أو الوجه", "Utiliser l'empreinte", "Usar huella", "Fingerabdruck nutzen"), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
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
            },
            confirmButton = {
                Button(onClick = { showSecurityDialog = false }, shape = buttonCornerShape) {
                    Text(str("Done", "تم", "Terminé", "Listo", "Fertig"))
                }
            }
        )
    }

    // 10. WebDAV Cloud Sync Dialog (NO "Optional" BADGE)
    if (showWebDavDialog) {
        AlertDialog(
            onDismissRequest = { showWebDavDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CloudUpload, contentDescription = null, tint = Color(0xFF2563EB))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(str("WebDAV Cloud Sync", "مزامنة سحابية WebDAV", "Synchronisation WebDAV", "Sincronización WebDAV", "WebDAV-Sync"), fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(str("Enable WebDAV Sync", "تفعيل المزامنة السحابية", "Activer WebDAV", "Activar WebDAV", "WebDAV aktivieren"), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(str("Sync backups to Nextcloud or WebDAV server", "مزامنة النسخ مع خادمك السحابي الخاص", "Synchroniser avec Nextcloud ou WebDAV", "Sincronizar con Nextcloud o WebDAV", "Mit Nextcloud oder WebDAV synchronisieren"), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                            }
                        )
                    }

                    if (webDavEnabled) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = str("WebDAV Credentials", "بيانات اتصال WebDAV", "Identifiants WebDAV", "Credenciales WebDAV", "WebDAV-Zugangsdaten"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = { showWebDavHelpDialog = true }
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                    contentDescription = str("Free WebDAV provider examples", "أمثلة مواقع WebDAV مجانية", "Exemples WebDAV gratuits", "Ejemplos WebDAV gratis", "Kostenlose WebDAV-Anbieter"),
                                    tint = Color(0xFF2563EB),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        OutlinedTextField(
                            value = webDavUrl,
                            onValueChange = {
                                webDavUrl = it
                                WebDavSyncHelper.setServerUrl(context, it)
                            },
                            label = { Text(str("Server URL", "رابط الخادم", "URL du serveur", "URL servidor", "Server-URL")) },
                            placeholder = { Text("https://cloud.example.com/remote.php/dav/files/user/") },
                            singleLine = true,
                            shape = buttonCornerShape,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = webDavUser,
                            onValueChange = {
                                webDavUser = it
                                WebDavSyncHelper.setUsername(context, it)
                            },
                            label = { Text(str("Username", "اسم المستخدم", "Nom d'utilisateur", "Usuario", "Benutzername")) },
                            singleLine = true,
                            shape = buttonCornerShape,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = webDavPass,
                            onValueChange = {
                                webDavPass = it
                                WebDavSyncHelper.setPassword(context, it)
                            },
                            label = { Text(str("App Password / Token", "كلمة سر التطبيق / الرمز", "Mot de passe", "Contraseña", "Passwort / Token")) },
                            singleLine = true,
                            shape = buttonCornerShape,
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

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = webDavFolder,
                            onValueChange = {
                                webDavFolder = it
                                WebDavSyncHelper.setRemoteFolder(context, it)
                            },
                            label = { Text(str("Remote Folder", "المجلد على الخادم", "Dossier distant", "Carpeta remota", "Remote-Ordner")) },
                            placeholder = { Text("IOU_Backups") },
                            singleLine = true,
                            shape = buttonCornerShape,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = str(
                                "Auto Sync Frequency (Local & Cloud)",
                                "تكرار المزامنة التلقائية (محلي وسحابي)",
                                "Fréquence de synchronisation auto",
                                "Frecuencia de sincronización auto",
                                "Auto-Sync-Intervall (Lokal & Cloud)"
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                "EVERYDAY" to str("Every 24h (Default)", "كل 24 ساعة (افتراضي)", "Toutes les 24h", "Cada 24h", "Alle 24h"),
                                "12_HOURS" to IouStrings.every12Hours(),
                                "APP_OPEN" to IouStrings.onAppOpen(),
                                "DAILY_AND_APP_OPEN" to str("24h & App Start", "كل 24س وعند الفتح", "24h & démarrage", "24h y al abrir", "24h & Start"),
                                "MANUAL" to str("Manual Only", "يدوي فقط", "Manuel", "Solo manual", "Nur manuell")
                            ).forEach { (freqKey, label) ->
                                FilterChip(
                                    selected = syncFrequency == freqKey,
                                    onClick = {
                                        syncFrequency = freqKey
                                        ThemeHelper.setSyncFrequency(context, freqKey)
                                    },
                                    label = { Text(label, fontSize = 11.5.sp, maxLines = 1) },
                                    shape = buttonCornerShape
                                )
                            }
                        }
                        Text(
                            text = str(
                                "Runs automatically when you open or return to the app after the interval passes. Red ! appears if local or cloud is over 24h old.",
                                "تعمل تلقائياً عند فتح التطبيق أو العودة إليه بعد مرور المدة. تظهر علامة ! الحمراء إذا تجاوز المحلي أو السحابي 24 ساعة.",
                                "S'exécute à l'ouverture après l'intervalle. ! rouge si > 24h.",
                                "Se ejecuta al abrir tras el intervalo. ! rojo si > 24h.",
                                "Läuft beim Öffnen nach Ablauf des Intervalls. Rotes ! bei > 24h."
                            ),
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 14.sp
                        )

                        Spacer(modifier = Modifier.height(14.dp))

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
                                modifier = Modifier.weight(1f).height(44.dp),
                                shape = buttonCornerShape,
                                enabled = !isTestingWebDav
                            ) {
                                Text(if (isTestingWebDav) "Testing..." else str("Test Connection", "اختبار الاتصال", "Tester", "Probar", "Testen"), fontSize = 12.sp)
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
                                    Toast.makeText(context, "Syncing to WebDAV...", Toast.LENGTH_SHORT).show()
                                    viewModel.syncWebDavNow { res ->
                                        res.onSuccess { msg ->
                                            Toast.makeText(context, "✓ $msg", Toast.LENGTH_LONG).show()
                                        }.onFailure { err ->
                                            Toast.makeText(context, "✗ ${err.message}", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f).height(44.dp),
                                shape = buttonCornerShape,
                                enabled = !isSyncing,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                            ) {
                                Text(str("Sync Now", "مزامنة الآن", "Synchroniser", "Sincronizar", "Jetzt synchronisieren"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        val isWebDavErr = lastWebDavSyncStatus.startsWith("Error", ignoreCase = true)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = if (isWebDavErr) {
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            }
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "${str("Last Sync", "آخر مزامنة", "Dernière sync", "Última sync", "Letzte Sync")}: $lastWebDavSyncTime",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = lastWebDavSyncStatus,
                                    fontSize = 11.sp,
                                    color = if (isWebDavErr) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = str(
                                        "Old cloud backups move to recycle_bin/ and are kept for $backupRecycleBinDays days.",
                                        "النسخ السحابية القديمة تُنقل إلى مجلد recycle_bin وتُحفظ لمدة $backupRecycleBinDays يوماً.",
                                        "Les anciennes copies vont dans recycle_bin/ pendant $backupRecycleBinDays jours.",
                                        "Las copias antiguas se mueven a recycle_bin/ por $backupRecycleBinDays días.",
                                        "Alte Backups werden für $backupRecycleBinDays Tage in recycle_bin/ verschoben."
                                    ),
                                    fontSize = 10.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        var isPruningRetrograde by remember { mutableStateOf(false) }
                        OutlinedButton(
                            onClick = {
                                if (!isPruningRetrograde) {
                                    isPruningRetrograde = true
                                    viewModel.pruneBackupsRetroactive { localCount, remoteCount ->
                                        isPruningRetrograde = false
                                        Toast.makeText(context, "Moved/cleaned: $localCount local, $remoteCount WebDAV backup(s)", Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = buttonCornerShape
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFF2563EB))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isPruningRetrograde) "Processing backups..." else "Move Old Backups to Recycle Bin", fontSize = 12.sp, color = Color(0xFF2563EB))
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showWebDavDialog = false }, shape = buttonCornerShape) {
                    Text(str("Done", "تم", "Terminé", "Listo", "Fertig"))
                }
            }
        )
    }


    // 12. About App Dialog
    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = currentThemeOption.primaryColor)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("IOU Ledger v${com.example.BuildConfig.VERSION_NAME}", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column {
                    Text("Native Android Financial Ledger", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "• 100% Offline-First with safe SQLite snapshots\n" +
                        "• WebDAV & Nextcloud cloud synchronization\n" +
                        "• Full statement export in PDF\n" +
                        "• Built with Kotlin & Jetpack Compose",
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 18.sp
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { openSponsorPage(context) }) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = null,
                        tint = Color(0xFFDB61A2),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(str("Sponsor", "ادعمنا", "Soutenir", "Patrocinar", "Unterstützen"), color = Color(0xFFDB61A2))
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = str("Opens external website", "يفتح موقعاً خارجياً", "Ouvre un site externe", "Abre sitio externo", "Öffnet externe Website"),
                        tint = Color(0xFFDB61A2),
                        modifier = Modifier.size(14.dp)
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showAboutDialog = false }, shape = buttonCornerShape) {
                    Text("OK")
                }
            }
        )
    }

    // 12b. Free WebDAV Providers Help Overlay
    if (showWebDavHelpDialog) {
        val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
        val openBrowser: (String) -> Unit = { targetUrl ->
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)))
            } catch (_: Exception) {
                Toast.makeText(context, targetUrl, Toast.LENGTH_LONG).show()
            }
        }
        val signUpLabel = str("Register / Sign Up", "إنشاء حساب جديد", "S'inscrire", "Registrarse", "Registrieren")
        val providers = remember {
            listOf(
                WebDavProviderInfo(
                    tag = "koofr",
                    name = "Koofr (10 GB free)",
                    webDavUrl = "https://app.koofr.net/dav/Koofr",
                    signupUrl = "https://app.koofr.net/",
                    note = "Use your email + generate an App Password in Preferences → Password."
                ),
                WebDavProviderInfo(
                    tag = "infinicloud",
                    name = "InfiniCLOUD (~20 GB free)",
                    webDavUrl = "https://<your-id>.teracloud.jp/dav/",
                    signupUrl = "https://infini-cloud.net/en/support_service_signup.html",
                    note = "Find your unique URL & User ID on My Page → Apps Connection, then enable & create an App Password. New signups use a waitlist."
                ),
                WebDavProviderInfo(
                    tag = "disroot",
                    name = "Disroot (~2–5 GB free, Nextcloud)",
                    webDavUrl = "https://cloud.disroot.org/remote.php/webdav/",
                    signupUrl = "https://user.disroot.org/",
                    note = "Use your Disroot username & password (or an App Password if 2FA is enabled). Registrations may occasionally pause."
                ),
                WebDavProviderInfo(
                    tag = "adminforge",
                    name = "adminForge (3 GB free, Nextcloud)",
                    webDavUrl = "https://my.adminforge.de/remote.php/dav/files/USERNAME/",
                    signupUrl = "https://account.adminforge.de/",
                    note = "Replace USERNAME with yours; create an App Password under Settings → Security."
                ),
                WebDavProviderInfo(
                    tag = "nextcloud",
                    name = "Nextcloud (Self-hosted / Free hosts)",
                    webDavUrl = "https://your-server/remote.php/dav/files/USERNAME/",
                    signupUrl = "https://nextcloud.com/signup",
                    note = "Works with any Nextcloud host (App Password recommended)."
                )
            )
        }
        AlertDialog(
            onDismissRequest = { showWebDavHelpDialog = false },
            icon = { Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null, tint = Color(0xFF2563EB)) },
            title = {
                Text(
                    str("Free WebDAV Providers", "مواقع WebDAV مجانية", "Fournisseurs WebDAV gratuits", "Proveedores WebDAV gratuitos", "Kostenlose WebDAV-Anbieter"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        str(
                            "Tap Copy for the Server URL, or Register to open the signup page in your browser:",
                            "اضغط نسخ لرابط الخادم، أو إنشاء حساب لفتح صفحة التسجيل في المتصفح:",
                            "Touchez Copier pour l'URL ou S'inscrire pour ouvrir la page d'inscription :",
                            "Toca Copiar para la URL o Registrarse para abrir el registro en tu navegador:",
                            "Tippe auf Kopieren für die URL oder Registrieren für die Anmeldeseite:"
                        ),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    providers.forEach { provider ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(provider.name, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, modifier = Modifier.weight(1f))
                                    IconButton(
                                        onClick = {
                                            clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(provider.webDavUrl))
                                            Toast.makeText(context, "Copied URL", Toast.LENGTH_SHORT).show()
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = "Copy ${provider.name} URL",
                                            tint = Color(0xFF2563EB),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(provider.webDavUrl, fontSize = 11.sp, color = Color(0xFF2563EB), lineHeight = 14.sp)
                                Text(provider.note, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 14.sp)
                                TextButton(
                                    onClick = { openBrowser(provider.signupUrl) },
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                    modifier = Modifier.testTag("webdav_register_${provider.tag}_button")
                                ) {
                                    Text(
                                        text = signUpLabel,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF2563EB)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = "Open ${provider.name} registration page",
                                        tint = Color(0xFF2563EB),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showWebDavHelpDialog = false }, shape = buttonCornerShape) {
                    Text(str("Close", "إغلاق", "Fermer", "Cerrar", "Schließen"))
                }
            }
        )
    }

    // 13. Restore Confirmation Dialog
    val restoreFile = pendingRestoreFile
    val restoreUri = pendingRestoreUri
    val restoreCloud = pendingRestoreCloudItem

    if (restoreFile != null || restoreUri != null || restoreCloud != null) {
        val restoreKey = restoreFile?.absolutePath ?: restoreUri?.toString() ?: restoreCloud?.id ?: ""
        val fileName = when {
            restoreFile != null -> restoreFile.name
            restoreUri != null -> getFileNameFromUri(context, restoreUri)
            restoreCloud != null -> restoreCloud.name
            else -> "Selected Backup File"
        }
        var selectedMode by remember(restoreKey) { mutableStateOf("REPLACE") }
        var restoreSettingsOption by remember(restoreKey) { mutableStateOf(true) }
        var inspection by remember(restoreKey) { mutableStateOf<com.example.util.BackupInspection?>(null) }
        var isInspecting by remember(restoreKey) { mutableStateOf(true) }

        LaunchedEffect(restoreKey) {
            isInspecting = true
            inspection = when {
                restoreFile != null -> SqliteBackupHelper.inspectBackupFile(restoreFile)
                restoreUri != null -> SqliteBackupHelper.inspectBackupUri(context, restoreUri)
                restoreCloud != null -> {
                    val f = File(SqliteBackupHelper.getBackupDirectory(context), restoreCloud.id)
                    SqliteBackupHelper.inspectBackupFile(f)
                }
                else -> null
            }
            if (inspection?.settingsCount == 0) {
                restoreSettingsOption = false
            }
            isInspecting = false
        }

        val canProceed = !isInspecting && (inspection?.isValid == true)

        AlertDialog(
            onDismissRequest = {
                if (!isRestoringNow) {
                    pendingRestoreFile = null
                    pendingRestoreUri = null
                    pendingRestoreCloudItem = null
                }
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Restore, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(str("Restore Backup", "استرجاع النسخة الاحتياطية", "Restaurer la sauvegarde", "Restaurar copia", "Sicherung wiederherstellen"), fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = fileName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Backup Inspection & Verification Preview
                    if (isInspecting) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(str("Verifying backup integrity...", "جاري التحقق من سلامة النسخة...", "Vérification de l'intégrité...", "Verificando integridad...", "Integrität wird geprüft..."), fontSize = 12.sp)
                        }
                    } else if (inspection != null) {
                        val info = inspection!!
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = if (info.isValid) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                            } else {
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (info.isValid) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                else MaterialTheme.colorScheme.error
                            )
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                if (!info.isValid) {
                                    Text(
                                        text = info.errorMessage ?: "Invalid backup file",
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                } else {
                                    val isDebtRecord = info.format == "SQLITE_DEBTRECORD"
                                    Text(
                                        text = when {
                                            info.hasFullSchema -> str("✓ Verified Full Backup", "✓ نسخة كاملة تم التحقق منها", "✓ Sauvegarde complète vérifiée", "✓ Copia completa verificada", "✓ Vollständige Sicherung geprüft")
                                            isDebtRecord -> str("✓ DebtRecord Compatible Backup", "✓ نسخة متوافقة مع DebtRecord", "✓ Sauvegarde compatible DebtRecord", "✓ Copia compatible con DebtRecord", "✓ DebtRecord-kompatible Sicherung")
                                            else -> str("⚠ Verified Legacy Backup", "⚠ نسخة قديمة (غير مكتملة الحقول)", "⚠ Ancienne sauvegarde vérifiée", "⚠ Copia antigua verificada", "⚠ Ältere Sicherung geprüft")
                                        },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = if (info.hasFullSchema || isDebtRecord) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${info.personCount} contacts · ${info.folderCount} folders · ${info.debtCount} items · ${info.recurringCount} recurring",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${info.archivedCount} archived · ${info.recycleBinCount} in Recycle Bin · ${info.settingsCount} settings",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    info.warnings.forEach { warn ->
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "• $warn",
                                            fontSize = 11.sp,
                                            color = if (isDebtRecord) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(str("Choose restore mode:", "اختر طريقة الاسترجاع:", "Mode de restauration:", "Modo de restauración:", "Wiederherstellungsmodus:"), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(6.dp))

                    // Option 1: Replace Database
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedMode = "REPLACE" }
                            .padding(vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = if (selectedMode == "REPLACE") MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (selectedMode == "REPLACE") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = selectedMode == "REPLACE", onClick = { selectedMode = "REPLACE" })
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(str("Replace Database (Exact Restore)", "استبدال قاعدة البيانات (استرجاع مطابق)", "Remplacer la base", "Reemplazar base de datos", "Datenbank ersetzen"), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(str("Saves a safety snapshot first, then restores exact state.", "يحفظ نسخة أمان تلقائية أولاً ثم يسترجع الحالة بالكامل.", "Sauvegarde de sécurité puis restauration exacte.", "Crea copia de seguridad y restaura exacto.", "Erstellt Sicherheitskopie und stellt exakt wieder her."), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    // Option 2: Merge Database
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedMode = "MERGE" }
                            .padding(vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = if (selectedMode == "MERGE") MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (selectedMode == "MERGE") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = selectedMode == "MERGE", onClick = { selectedMode = "MERGE" })
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(str("Merge with Existing Data", "دمج مع البيانات الحالية", "Fusionner les données", "Fusionar con datos existentes", "Mit vorhandenen Daten zusammenführen"), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(str("Keeps existing contacts and debts, adding new ones.", "يحتفظ ببياناتك ويضيف جهات الاتصال والمعاملات الجديدة.", "Conserve les données actuelles.", "Mantiene los datos actuales.", "Behält vorhandene Daten bei."), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    if ((inspection?.settingsCount ?: 0) > 0) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { restoreSettingsOption = !restoreSettingsOption }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = restoreSettingsOption,
                                onCheckedChange = { restoreSettingsOption = it }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(str("Restore App Settings (${inspection?.settingsCount ?: 0})", "استرجاع إعدادات التطبيق (${inspection?.settingsCount ?: 0})", "Restaurer les paramètres", "Restaurar ajustes", "Einstellungen wiederherstellen"), fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                Text(str("Includes theme, currency, language, lock, view & sync settings.", "يشمل المظهر، العملة، اللغة، القفل، العرض وإعدادات المزامنة.", "Inclut thème, devise, langue et synchronisation.", "Incluye tema, moneda, idioma y sincronización.", "Enthält Design, Währung, Sprache & Sync."), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = canProceed,
                    onClick = {
                        val isMerge = selectedMode == "MERGE"
                        val shouldRestoreSettings = restoreSettingsOption && (inspection?.settingsCount ?: 0) > 0
                        isRestoringNow = true
                        val onDone: (Result<com.example.util.RestoreReport>) -> Unit = { res ->
                            isRestoringNow = false
                            pendingRestoreFile = null
                            pendingRestoreUri = null
                            pendingRestoreCloudItem = null
                            res.onSuccess { report ->
                                val base = if (isMerge) {
                                    "✓ Merged successfully!\n${report.personCount} contacts · ${report.folderCount} folders · ${report.debtCount} items · ${report.recurringCount} recurring"
                                } else {
                                    "✓ Restored successfully!\n${report.personCount} contacts · ${report.folderCount} folders · ${report.debtCount} items · ${report.recurringCount} recurring"
                                }
                                val settingsLine = if (report.settingsRestoredCount > 0) {
                                    "\n${report.settingsRestoredCount} app settings restored."
                                } else ""
                                val warningsLine = if (report.warnings.isNotEmpty()) {
                                    "\n\nNotes:\n" + report.warnings.joinToString("\n") { "• $it" }
                                } else ""
                                val msg = base + settingsLine + warningsLine
                                restoreResultDialogMessage = msg
                                Toast.makeText(context, if (isMerge) "Merge complete" else "Restore complete", Toast.LENGTH_LONG).show()
                            }.onFailure { err ->
                                val failMsg = "✗ Restore failed (live data unchanged):\n${err.message ?: "Unknown error"}"
                                restoreResultDialogMessage = failMsg
                                Toast.makeText(context, failMsg, Toast.LENGTH_LONG).show()
                            }
                        }

                        if (restoreFile != null) {
                            viewModel.restoreFromFile(file = restoreFile, merge = isMerge, restoreSettings = shouldRestoreSettings, onComplete = onDone)
                        } else if (restoreUri != null) {
                            viewModel.restoreFromUri(uri = restoreUri, merge = isMerge, restoreSettings = shouldRestoreSettings, onComplete = onDone)
                        } else if (restoreCloud != null) {
                            viewModel.restoreFromGoogleDriveDirect(item = restoreCloud, merge = isMerge, restoreSettings = shouldRestoreSettings, onComplete = onDone)
                        }
                    },
                    shape = buttonCornerShape,
                    modifier = Modifier.height(42.dp)
                ) {
                    Text(if (selectedMode == "MERGE") str("Proceed Merge", "بدء الدمج", "Fusionner", "Fusionar", "Zusammenführen") else str("Proceed Restore", "بدء الاسترجاع", "Restaurer", "Restaurar", "Wiederherstellen"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        pendingRestoreFile = null
                        pendingRestoreUri = null
                        pendingRestoreCloudItem = null
                    },
                    shape = buttonCornerShape,
                    modifier = Modifier.height(42.dp)
                ) {
                    Text(str("Cancel", "إلغاء", "Annuler", "Cancelar", "Abbrechen"))
                }
            }
        )
    }

    // Restore Progress Loading Dialog
    if (isRestoringNow) {
        AlertDialog(
            onDismissRequest = {},
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(str("Restoring Database...", "جارٍ استرجاع قاعدة البيانات...", "Restauration...", "Restaurando...", "Wiederherstellung..."), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            },
            text = {
                Text(
                    str("Please wait while database records are being verified, imported, and synchronized.",
                        "يرجى الانتظار، جارٍ قراءة السجلات واستعادتها وتحديث الحسابات بأمان.",
                        "Veuillez patienter pendant l'importation.",
                        "Por favor, espera mientras se importan los datos.",
                        "Bitte warten, während die Daten importiert werden."),
                    fontSize = 13.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {}
        )
    }

    // Restore Result Completion Dialog
    restoreResultDialogMessage?.let { resultMsg ->
        AlertDialog(
            onDismissRequest = { restoreResultDialogMessage = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val isSuccess = resultMsg.startsWith("✓")
                    Icon(
                        imageVector = if (isSuccess) Icons.Default.CheckCircle else Icons.Default.Warning,
                        contentDescription = null,
                        tint = if (isSuccess) Color(0xFF16A34A) else MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isSuccess) str("Restore Finished", "اكتمل الاسترجاع", "Restauration terminée", "Restauración finalizada", "Wiederherstellung abgeschlossen") else str("Restore Result", "نتيجة الاسترجاع", "Résultat", "Resultado", "Ergebnis"), fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Text(resultMsg, fontSize = 14.sp)
            },
            confirmButton = {
                Button(
                    onClick = { restoreResultDialogMessage = null },
                    shape = buttonCornerShape
                ) {
                    Text(str("OK", "حسناً", "OK", "Aceptar", "OK"), fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // 14. Keypad PIN Setup Dialog
    if (showPinSetupDialog) {
        var newPin by remember { mutableStateOf("") }
        var confirmPin by remember { mutableStateOf("") }
        var isConfirming by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showPinSetupDialog = false },
            title = {
                Text(
                    text = if (isConfirming) str("Confirm 4-Digit PIN", "تأكيد رمز PIN", "Confirmer le code PIN", "Confirmar PIN", "PIN bestätigen") else str("Set New 4-Digit PIN", "تعيين رمز PIN جديد", "Nouveau code PIN", "Nuevo PIN", "Neue PIN festlegen"),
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
                                        shape = buttonCornerShape,
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(text = key, fontWeight = FontWeight.Bold, fontSize = 18.sp)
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

    // 15. Currency Selection Dialog
    if (showCurrencyDialog) {
        var customCode by remember { mutableStateOf("") }
        var customSymbol by remember { mutableStateOf("") }
        var showCustomInput by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showCurrencyDialog = false },
            title = { Text(IouStrings.defaultCurrency(), fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    CurrencyHelper.POPULAR_CURRENCIES.forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    viewModel.updateCurrency(option)
                                    showCurrencyDialog = false
                                }
                                .padding(vertical = 10.dp, horizontal = 6.dp),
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

                    Spacer(modifier = Modifier.height(10.dp))

                    if (!showCustomInput) {
                        OutlinedButton(
                            onClick = { showCustomInput = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = buttonCornerShape
                        ) {
                            Text("Add Custom Currency")
                        }
                    } else {
                        OutlinedTextField(
                            value = customCode,
                            onValueChange = { customCode = it.uppercase() },
                            label = { Text("Code (e.g. CAD, JPY)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = buttonCornerShape
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = customSymbol,
                            onValueChange = { customSymbol = it },
                            label = { Text("Symbol (e.g. $, ¥)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = buttonCornerShape
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                if (customCode.isNotBlank()) {
                                    val sym = if (customSymbol.isNotBlank()) customSymbol else customCode
                                    viewModel.updateCurrency(CurrencyOption(customCode, sym, customCode))
                                    showCurrencyDialog = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = buttonCornerShape
                        ) {
                            Text("Apply Custom Currency")
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                OutlinedButton(onClick = { showCurrencyDialog = false }, shape = buttonCornerShape) {
                    Text("Close")
                }
            }
        )
    }

    // 16. Choose Backup Folder Dialog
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
                    Text("Choose Backup Folder", fontWeight = FontWeight.Bold)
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
                                .clip(buttonCornerShape)
                                .clickable {
                                    if (currentPath == path) {
                                        showChangeFolderDialog = false
                                    } else {
                                        val dir = File(path)
                                        if (!dir.exists()) dir.mkdirs()
                                        val oldCount = SqliteBackupHelper.countAppBackupsInFolder(currentPath)
                                        showChangeFolderDialog = false
                                        if (oldCount > 0) {
                                            pendingFolderOldPath = currentPath
                                            pendingFolderChange = Triple(label, path, oldCount)
                                        } else {
                                            viewModel.setBackupFolder(path, deleteOldBackups = false)
                                            Toast.makeText(context, "Backup folder set to $label", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                            shape = buttonCornerShape,
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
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
                OutlinedButton(onClick = { showChangeFolderDialog = false }, shape = buttonCornerShape) {
                    Text("Close")
                }
            }
        )
    }

    // 17. Keep or Delete Old Backups Confirmation (when changing backup folder)
    pendingFolderChange?.let { (label, newPath, oldCount) ->
        val oldPath = pendingFolderOldPath
        AlertDialog(
            onDismissRequest = {
                pendingFolderChange = null
                pendingFolderOldPath = null
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.DriveFileMove, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(str("Old Backup Folder", "مجلد النسخ القديم", "Ancien dossier", "Carpeta anterior", "Alter Ordner"), fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Text(
                    str(
                        "You are switching backups to \"$label\". Your previous folder still contains $oldCount app backup file(s).\n\nWhat should we do with the old backups? (Unrelated files are never touched.)",
                        "سيتم تغيير مجلد النسخ إلى \"$label\". يحتوي المجلد السابق على $oldCount نسخة احتياطية.\n\nهل تريد الاحتفاظ بها أم حذفها؟ (لا يتم المساس بأي ملفات أخرى.)",
                        "L'ancien dossier contient $oldCount sauvegarde(s). Conserver ou supprimer ?",
                        "La carpeta anterior contiene $oldCount copia(s). ¿Conservar o eliminar?",
                        "Der alte Ordner enthält $oldCount Sicherung(en). Behalten oder löschen?"
                    ),
                    fontSize = 13.5.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.setBackupFolder(newPath, deleteOldBackups = false, oldFolderPath = oldPath)
                        pendingFolderChange = null
                        pendingFolderOldPath = null
                        Toast.makeText(context, "Switched to $label (old backups kept)", Toast.LENGTH_SHORT).show()
                    },
                    shape = buttonCornerShape
                ) {
                    Text(str("Keep Old Backups", "الاحتفاظ بالقديمة", "Conserver", "Conservar", "Behalten"))
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        viewModel.setBackupFolder(newPath, deleteOldBackups = true, oldFolderPath = oldPath)
                        pendingFolderChange = null
                        pendingFolderOldPath = null
                        Toast.makeText(context, "Switched to $label (old backups deleted)", Toast.LENGTH_SHORT).show()
                    },
                    shape = buttonCornerShape,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(str("Delete Old Backups", "حذف القديمة", "Supprimer", "Eliminar", "Löschen"))
                }
            }
        )
    }

    // 18. DebtRecord Legacy Export Warning Dialog (lists EVERY omitted feature)
    if (showDebtRecordWarningDialog) {
        val omittedItems = remember(debtRecordHasMultiCurrency) {
            SqliteBackupHelper.getDebtRecordExportWarningList(debtRecordHasMultiCurrency)
        }
        AlertDialog(
            onDismissRequest = { showDebtRecordWarningDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(str("DebtRecord Export Warning", "تحذير تصدير DebtRecord", "Avertissement DebtRecord", "Aviso DebtRecord", "DebtRecord-Warnung"), fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    Text(
                        str(
                            "This creates a single-currency file compatible with DebtRecord containing ONLY contacts (name, color, phone, address) and debts/payments (amount, date, type, note).",
                            "سيُنشئ هذا ملفاً بعملة واحدة متوافقاً مع DebtRecord يحتوي فقط على جهات الاتصال (الاسم، اللون، الهاتف، العنوان) والديون/المدفوعات (المبلغ، التاريخ، النوع، الملاحظة).",
                            "Ce fichier compatible DebtRecord ne contient que les contacts et dettes/paiements.",
                            "Este archivo compatible con DebtRecord solo contiene contactos y deudas/pagos.",
                            "Diese DebtRecord-kompatible Datei enthält nur Kontakte und Schulden/Zahlungen."
                        ),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        str("The following items will NOT be included:", "العناصر التالية لن يتم تضمينها:", "Éléments non inclus:", "Elementos no incluidos:", "Nicht enthalten:"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    omittedItems.forEach { item ->
                        Text(
                            text = "• $item",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        str(
                            "Your live data and full backups are untouched. This file is saved once to your chosen location.",
                            "لن تتأثر بياناتك أو نسخك الكاملة. يُحفظ هذا الملف لمرة واحدة في المكان الذي تختاره.",
                            "Vos données restent intactes.",
                            "Tus datos actuales no se modifican.",
                            "Deine Live-Daten bleiben unverändert."
                        ),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDebtRecordWarningDialog = false
                        exportDebtRecordLauncher.launch(SqliteBackupHelper.suggestDebtRecordBackupFileName())
                    },
                    shape = buttonCornerShape
                ) {
                    Text(str("Export Anyway", "متابعة التصدير", "Exporter", "Exportar", "Exportieren"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showDebtRecordWarningDialog = false },
                    shape = buttonCornerShape
                ) {
                    Text(str("Cancel", "إلغاء", "Annuler", "Cancelar", "Abbrechen"))
                }
            }
        )
    }

    // 19. Custom Backup Recycle Bin Retention Days Dialog
    if (showCustomRecycleDaysDialog) {
        var daysInput by remember { mutableStateOf(backupRecycleBinDays.toString()) }
        AlertDialog(
            onDismissRequest = { showCustomRecycleDaysDialog = false },
            title = { Text(str("Backup Recycle Bin Days", "أيام حفظ سلة النسخ", "Jours de rétention", "Días de retención", "Aufbewahrungstage"), fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        str(
                            "Number of days recycled backups are kept locally and on WebDAV before permanent deletion:",
                            "عدد الأيام التي تُحفظ فيها النسخ المحذوفة محلياً وعلى WebDAV قبل الحذف النهائي:",
                            "Nombre de jours avant suppression définitive:",
                            "Días antes de eliminación permanente:",
                            "Tage bis zur endgültigen Löschung:"
                        ),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = daysInput,
                        onValueChange = { input -> daysInput = input.filter { it.isDigit() }.take(4) },
                        label = { Text(str("Days (min 1)", "الأيام (أقل شيء 1)", "Jours", "Días", "Tage")) },
                        singleLine = true,
                        shape = buttonCornerShape,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = daysInput.toIntOrNull()?.coerceAtLeast(1) ?: 30
                        viewModel.setBackupRecycleBinDays(parsed)
                        showCustomRecycleDaysDialog = false
                    },
                    shape = buttonCornerShape
                ) {
                    Text(str("Save", "حفظ", "Enregistrer", "Guardar", "Speichern"))
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showCustomRecycleDaysDialog = false }, shape = buttonCornerShape) {
                    Text(str("Cancel", "إلغاء", "Annuler", "Cancelar", "Abbrechen"))
                }
            }
        )
    }

    // 19b. Custom Backup Recycle Bin Max Backups Per Day Dialog
    if (showCustomRecycleMaxPerDayDialog) {
        var maxInput by remember { mutableStateOf(backupRecycleMaxPerDay.toString()) }
        AlertDialog(
            onDismissRequest = { showCustomRecycleMaxPerDayDialog = false },
            title = {
                Text(
                    str(
                        "Max Recycled Backups Per Day",
                        "الحد الأقصى للنسخ يومياً في السلة",
                        "Max sauvegardes par jour",
                        "Máx copias por día",
                        "Max Backups pro Tag"
                    ),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text(
                        str(
                            "Keep only the newest N recycled backups per day (local & WebDAV). Extra backups beyond this limit are permanently deleted.",
                            "الاحتفاظ بأحدث N نسخ محذوفة يومياً فقط (محلياً وعلى WebDAV). النسخ الزائدة تُحذف نهائياً.",
                            "Conserver uniquement les N plus récentes par jour. Le surplus est supprimé définitivement.",
                            "Conservar solo las N más recientes por día. El exceso se elimina permanentemente.",
                            "Nur die neuesten N pro Tag behalten. Überschuss wird endgültig gelöscht."
                        ),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = maxInput,
                        onValueChange = { input -> maxInput = input.filter { it.isDigit() }.take(3) },
                        label = { Text(str("Per day (min 1)", "يومياً (أقل شيء 1)", "Par jour", "Por día", "Pro Tag")) },
                        singleLine = true,
                        shape = buttonCornerShape,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = maxInput.toIntOrNull()?.coerceAtLeast(1) ?: 2
                        viewModel.setBackupRecycleMaxPerDay(parsed)
                        showCustomRecycleMaxPerDayDialog = false
                    },
                    shape = buttonCornerShape
                ) {
                    Text(str("Save", "حفظ", "Enregistrer", "Guardar", "Speichern"))
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showCustomRecycleMaxPerDayDialog = false }, shape = buttonCornerShape) {
                    Text(str("Cancel", "إلغاء", "Annuler", "Cancelar", "Abbrechen"))
                }
            }
        )
    }

    // 20. Backup Recycle Bin Viewer Dialog (Local & WebDAV)
    if (showBackupRecycleBinDialog) {
        var activeBinTab by remember { mutableStateOf(0) } // 0 = Local, 1 = WebDAV
        val currentList = if (activeBinTab == 0) recycledLocalBackups else recycledRemoteBackups
        val dateFmt = remember { java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", java.util.Locale.getDefault()) }

        AlertDialog(
            onDismissRequest = { showBackupRecycleBinDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(str("Backup Recycle Bin ($backupRecycleBinDays d)", "سلة النسخ الاحتياطية ($backupRecycleBinDays يوم)", "Corbeille sauvegardes", "Papelera de copias", "Backup-Papierkorb"), fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = activeBinTab == 0,
                            onClick = { activeBinTab = 0 },
                            label = { Text("Local (${recycledLocalBackups.size})", fontSize = 12.sp) },
                            modifier = Modifier.weight(1f),
                            shape = buttonCornerShape
                        )
                        FilterChip(
                            selected = activeBinTab == 1,
                            onClick = {
                                activeBinTab = 1
                                viewModel.refreshRecycledBackups(includeRemote = true)
                            },
                            label = { Text("WebDAV (${recycledRemoteBackups.size})", fontSize = 12.sp) },
                            modifier = Modifier.weight(1f),
                            shape = buttonCornerShape
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Location info & Open Folder button for Recycle Bin
                    val localBinDisplay = "$currentBackupFolderDisplay / ${SqliteBackupHelper.LOCAL_RECYCLE_BIN_DIR}"
                    val remoteBinDisplay = "${webDavFolder.trim().trim('/')}/${WebDavSyncHelper.RECYCLE_BIN_SUBFOLDER}/"
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (activeBinTab == 0) Icons.Default.Folder else Icons.Default.CloudDone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (activeBinTab == 0) {
                                        str("Local recycle bin folder", "مجلد سلة النسخ المحلية", "Dossier corbeille locale", "Carpeta papelera local", "Lokaler Papierkorb-Ordner")
                                    } else {
                                        str("WebDAV recycle bin folder", "مجلد سلة النسخ على WebDAV", "Dossier corbeille WebDAV", "Carpeta papelera WebDAV", "WebDAV Papierkorb-Ordner")
                                    },
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (activeBinTab == 0) localBinDisplay else remoteBinDisplay,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            if (activeBinTab == 0) {
                                Spacer(modifier = Modifier.width(6.dp))
                                OutlinedButton(
                                    onClick = { openBackupRecycleBinWithFileManager(context) },
                                    shape = buttonCornerShape,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Default.FolderOpen, contentDescription = "Open Recycle Bin Folder", modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(str("Open", "فتح", "Ouvrir", "Abrir", "Öffnen"), fontSize = 11.5.sp)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (activeBinTab == 1 && isLoadingRecycledRemote) {
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(str("Loading WebDAV recycle bin...", "جارٍ تحميل سلة WebDAV...", "Chargement...", "Cargando...", "Laden..."), fontSize = 12.sp)
                        }
                    } else if (activeBinTab == 1 && !webDavEnabled) {
                        Text(
                            str("WebDAV cloud sync is disabled.", "المزامنة السحابية WebDAV غير مفعلة.", "WebDAV désactivé.", "WebDAV desactivado.", "WebDAV deaktiviert."),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (currentList.isEmpty()) {
                        val capHint = if (backupRecycleDailyLimitEnabled) {
                            " (max $backupRecycleMaxPerDay/day, ${backupRecycleBinDays * backupRecycleMaxPerDay} total)"
                        } else ""
                        Text(
                            str(
                                "No recycled backups here. Backups older than your limit stay here for $backupRecycleBinDays days$capHint before permanent deletion.",
                                "لا توجد نسخ في السلة. النسخ الأقدم من الحد تبقى هنا لمدة $backupRecycleBinDays يوماً${if (backupRecycleDailyLimitEnabled) " (حد أقصى $backupRecycleMaxPerDay/يوم)" else ""} قبل الحذف النهائي.",
                                "Corbeille vide.",
                                "Papelera vacía.",
                                "Papierkorb ist leer."
                            ),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        currentList.forEach { info ->
                            val expiresAt = info.recycledAtMillis + backupRecycleBinDays.toLong() * 86_400_000L
                            val daysLeft = ((expiresAt - System.currentTimeMillis()) / 86_400_000L).coerceAtLeast(0L)
                            val formattedRecycledDate = com.example.util.IouDatePickerDefaults.sanitizeMonthText(
                                dateFmt.format(java.util.Date(info.recycledAtMillis))
                            )
                            Surface(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = info.originalName,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 11.5.sp,
                                            lineHeight = 14.5.sp,
                                            maxLines = 2
                                        )
                                        Text(
                                            "${info.sizeText} • $formattedRecycledDate",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            str("Auto-deletes in $daysLeft day(s)", "يُحذف تلقائياً خلال $daysLeft يوم", "Suppression dans $daysLeft j", "Se elimina en $daysLeft d", "Löschung in $daysLeft T."),
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            if (info.isRemote) viewModel.restoreRecycledRemoteBackup(info)
                                            else viewModel.restoreRecycledLocalBackup(info)
                                        }
                                    ) {
                                        Icon(Icons.Default.Restore, contentDescription = "Restore backup", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            if (info.isRemote) viewModel.deleteRecycledRemoteBackup(info)
                                            else viewModel.deleteRecycledLocalBackup(info)
                                        }
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete permanently", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                if (activeBinTab == 0) viewModel.emptyLocalBackupRecycleBin()
                                else viewModel.emptyRemoteBackupRecycleBin()
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = buttonCornerShape,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text(
                                if (activeBinTab == 0) str("Empty Local Backup Bin", "تفريغ سلة النسخ المحلية", "Vider corbeille locale", "Vaciar papelera local", "Lokalen Papierkorb leeren")
                                else str("Empty WebDAV Backup Bin", "تفريغ سلة WebDAV", "Vider corbeille WebDAV", "Vaciar papelera WebDAV", "WebDAV-Papierkorb leeren"),
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showBackupRecycleBinDialog = false }, shape = buttonCornerShape) {
                    Text(str("Close", "إغلاق", "Fermer", "Cerrar", "Schließen"))
                }
            }
        )
    }
}

private data class WebDavProviderInfo(
    val tag: String,
    val name: String,
    val webDavUrl: String,
    val signupUrl: String,
    val note: String
)
