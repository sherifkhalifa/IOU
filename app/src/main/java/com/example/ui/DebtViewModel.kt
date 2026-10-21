package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.model.DebtPaybackEntity
import com.example.data.model.FolderEntity
import com.example.data.model.PersonEntity
import com.example.data.model.PersonSummary
import com.example.data.repository.DebtRepository
import com.example.util.AppThemeOption
import com.example.util.BackupFileInfo
import com.example.util.CloudBackupItem
import com.example.util.CurrencyHelper
import com.example.util.CurrencyOption
import com.example.util.GoogleDriveSyncHelper
import com.example.util.PdfStatementGenerator
import com.example.util.SqliteBackupHelper
import com.example.util.SyncStatus
import com.example.util.ThemeHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

enum class IouTab {
    THEIR_DEBTS,
    MY_DEBTS,
    CONTACTS
}

data class IouTotals(
    val totalTheyOwe: Double = 0.0,
    val totalIOwe: Double = 0.0,
    val netBalance: Double = 0.0
)

class DebtViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getInstance(application)
    private val repository = DebtRepository(database, application)

    // Currency
    val currency = MutableStateFlow(CurrencyHelper.getSelectedCurrency(application))

    // Navigation & Tabs
    val selectedTab = MutableStateFlow(IouTab.CONTACTS)
    val searchQuery = MutableStateFlow("")

    // Current Folder navigation (null = root)
    val currentFolderId = MutableStateFlow<Long?>(null)

    // View Mode (Square, Dialer, List)
    val viewMode = MutableStateFlow(ThemeHelper.getViewMode(application))

    // Theme Color & Dark Mode
    val themeOption = MutableStateFlow(ThemeHelper.getSelectedThemeColor(application))
    val darkMode = MutableStateFlow(ThemeHelper.getDarkMode(application))
    val defaultDebtType = MutableStateFlow(ThemeHelper.getDefaultDebtType(application))
    val showBalanceSummary = MutableStateFlow(ThemeHelper.getShowBalanceSummary(application))

    // Multi-Select
    val isMultiSelectMode = MutableStateFlow(false)
    val selectedPersonIds = MutableStateFlow<Set<Long>>(emptySet())

    // Clipboard for copy & move: Pair(type: "PERSON"|"FOLDER", id: Long)
    val copiedItem = MutableStateFlow<Pair<String, Long>?>(null)

    // Backups
    val localBackups = MutableStateFlow<List<BackupFileInfo>>(emptyList())
    val cloudBackups = MutableStateFlow<List<CloudBackupItem>>(GoogleDriveSyncHelper.getCloudBackups(application))
    val lastDriveSyncTime = MutableStateFlow(GoogleDriveSyncHelper.getLastSyncTimeString(application))
    val relativeSyncDuration = MutableStateFlow(GoogleDriveSyncHelper.getRelativeSyncDuration(application))
    val syncStatus = MutableStateFlow(GoogleDriveSyncHelper.getSyncStatus(application))

    // Transient message
    val snackbarMessage = MutableStateFlow<String?>(null)

    val personSummaries: StateFlow<List<PersonSummary>> = repository.personSummariesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allItems: StateFlow<List<DebtPaybackEntity>> = repository.allItemsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allFolders: StateFlow<List<FolderEntity>> = repository.allFoldersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Totals
    val totals: StateFlow<IouTotals> = personSummaries.combine(allItems) { summaries, _ ->
        var theyOwe = 0.0
        var iOwe = 0.0
        summaries.forEach { s ->
            if (s.netBalance > 0) theyOwe += s.netBalance
            else if (s.netBalance < 0) iOwe += -s.netBalance
        }
        IouTotals(
            totalTheyOwe = theyOwe,
            totalIOwe = iOwe,
            netBalance = theyOwe - iOwe
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), IouTotals())

    // Filtered lists for the active Tab & Search & Current Folder
    val filteredSummaries: StateFlow<List<PersonSummary>> = combine(
        personSummaries,
        selectedTab,
        searchQuery,
        currentFolderId
    ) { summaries, tab, query, folderId ->
        val q = query.trim().lowercase()
        summaries.filter { s ->
            // Folder condition
            if (folderId != null) {
                if (s.person.folderId != folderId) return@filter false
            }

            // Tab condition
            val matchesTab = when (tab) {
                IouTab.THEIR_DEBTS -> s.netBalance > 0
                IouTab.MY_DEBTS -> s.netBalance < 0
                IouTab.CONTACTS -> true
            }
            if (!matchesTab) return@filter false

            if (q.isEmpty()) return@filter true

            val nameMatch = s.person.name.lowercase().contains(q)
            val phoneMatch = s.person.phone?.lowercase()?.contains(q) ?: false
            val noteMatch = s.items.any { it.note?.lowercase()?.contains(q) == true || it.amount.toString().contains(q) }
            nameMatch || phoneMatch || noteMatch
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        refreshBackups()
    }

    fun setTab(tab: IouTab) {
        selectedTab.value = tab
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setCurrentFolder(folderId: Long?) {
        currentFolderId.value = folderId
    }

    fun cycleViewMode() {
        val next = when (viewMode.value) {
            ThemeHelper.VIEW_MODE_SQUARE -> ThemeHelper.VIEW_MODE_DIALER
            ThemeHelper.VIEW_MODE_DIALER -> ThemeHelper.VIEW_MODE_LIST
            else -> ThemeHelper.VIEW_MODE_SQUARE
        }
        viewMode.value = next
        ThemeHelper.setViewMode(getApplication(), next)
    }

    fun setViewMode(mode: String) {
        viewMode.value = mode
        ThemeHelper.setViewMode(getApplication(), mode)
    }

    // --- Multi-Select ---
    fun enterMultiSelectMode(initialId: Long? = null) {
        isMultiSelectMode.value = true
        selectedPersonIds.value = if (initialId != null) setOf(initialId) else emptySet()
    }

    fun exitMultiSelectMode() {
        isMultiSelectMode.value = false
        selectedPersonIds.value = emptySet()
    }

    fun toggleSelectPerson(personId: Long) {
        val current = selectedPersonIds.value.toMutableSet()
        if (current.contains(personId)) {
            current.remove(personId)
            if (current.isEmpty()) isMultiSelectMode.value = false
        } else {
            current.add(personId)
        }
        selectedPersonIds.value = current
    }

    fun selectAllPersons() {
        val allIds = filteredSummaries.value.map { it.person.id }.toSet()
        selectedPersonIds.value = allIds
        if (allIds.isNotEmpty()) isMultiSelectMode.value = true
    }

    fun deleteSelectedPersons() {
        val ids = selectedPersonIds.value.toList()
        viewModelScope.launch {
            repository.deletePersonsByIds(ids)
            exitMultiSelectMode()
            snackbarMessage.value = "Deleted ${ids.size} contact(s)"
        }
    }

    // --- Folders ---
    fun createFolder(name: String, colorIndex: Int = 0) {
        viewModelScope.launch {
            repository.createFolder(name, colorIndex)
            snackbarMessage.value = "Folder created: $name"
        }
    }

    fun renameFolder(folder: FolderEntity, newName: String) {
        viewModelScope.launch {
            repository.updateFolder(folder.copy(name = newName.trim()))
            snackbarMessage.value = "Folder renamed to $newName"
        }
    }

    fun deleteFolder(id: Long) {
        viewModelScope.launch {
            repository.deleteFolder(id)
            if (currentFolderId.value == id) {
                currentFolderId.value = null
            }
            snackbarMessage.value = "Folder deleted"
        }
    }

    fun movePersonToFolder(personId: Long, folderId: Long) {
        viewModelScope.launch {
            repository.setPersonFolder(personId, folderId)
            snackbarMessage.value = "Contact moved to folder"
        }
    }

    // --- Copy / Move / Paste ---
    fun copyItem(type: String, id: Long) {
        copiedItem.value = Pair(type, id)
        snackbarMessage.value = "$type copied. Open destination and tap 'Paste Here'."
    }

    fun clearCopiedItem() {
        copiedItem.value = null
    }

    fun pasteCopiedItem(destinationFolderId: Long = 0L) {
        val item = copiedItem.value ?: return
        viewModelScope.launch {
            if (item.first == "PERSON") {
                repository.setPersonFolder(item.second, destinationFolderId)
                snackbarMessage.value = "Contact pasted successfully"
            } else if (item.first == "FOLDER") {
                val folder = repository.allFoldersFlow.stateIn(viewModelScope).value.find { it.id == item.second }
                if (folder != null) {
                    repository.createFolder("${folder.name} (Copy)", folder.colorIndex)
                    snackbarMessage.value = "Folder copied"
                }
            }
            copiedItem.value = null
        }
    }

    // --- Settings & Themes ---
    fun setCurrency(newCurrency: CurrencyOption) {
        CurrencyHelper.setCurrency(getApplication(), newCurrency)
        currency.value = newCurrency
    }

    fun setThemeColor(theme: AppThemeOption) {
        ThemeHelper.setSelectedThemeColor(getApplication(), theme)
        themeOption.value = theme
    }

    fun setDarkMode(mode: String) {
        ThemeHelper.setDarkMode(getApplication(), mode)
        darkMode.value = mode
    }

    fun setDefaultDebtType(type: String) {
        ThemeHelper.setDefaultDebtType(getApplication(), type)
        defaultDebtType.value = type
    }

    fun setShowBalanceSummary(show: Boolean) {
        ThemeHelper.setShowBalanceSummary(getApplication(), show)
        showBalanceSummary.value = show
    }

    // --- Add & Edit ---
    fun addPerson(name: String, phone: String = "", address: String? = null, colorIndex: Int = 0, onComplete: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val targetFolder = currentFolderId.value ?: 0L
            val id = repository.addPerson(name, phone, address, colorIndex)
            if (targetFolder > 0) {
                repository.setPersonFolder(id, targetFolder)
            }
            snackbarMessage.value = "Added $name"
            onComplete(id)
        }
    }

    fun addDebt(
        personId: Long,
        amount: Double,
        isIOwe: Boolean,
        note: String?,
        date: Long = System.currentTimeMillis(),
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.addDebt(personId, amount, isIOwe, note, date)
            snackbarMessage.value = "Debt recorded"
            onComplete()
        }
    }

    fun addPayment(personId: Long, amount: Double, note: String = "Payment", onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.addPayment(personId, amount, note)
            snackbarMessage.value = "Payment recorded"
            onComplete()
        }
    }

    fun addPaymentForDebt(personId: Long, debtId: Long, amount: Double, note: String = "Payment", onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            val paymentNote = if (note.isBlank()) "[ref:$debtId]" else "$note [ref:$debtId]"
            repository.addPayment(personId, amount, paymentNote)
            snackbarMessage.value = "Payment recorded for debt"
            onComplete()
        }
    }

    fun settleAll(personId: Long) {
        viewModelScope.launch {
            repository.settleAll(personId)
            snackbarMessage.value = "Balance settled to 0"
        }
    }

    fun separatePaymentsToNormalEntries(personId: Long) {
        viewModelScope.launch {
            repository.separatePaymentsToNormalEntries(personId)
            snackbarMessage.value = "Payments separated to standard entries"
        }
    }

    fun updateDebt(item: DebtPaybackEntity) {
        viewModelScope.launch {
            repository.updateDebt(item)
            snackbarMessage.value = "Entry updated"
        }
    }

    fun updateDebt(
        item: DebtPaybackEntity,
        amount: Double,
        isIOwe: Boolean,
        note: String?,
        date: Long
    ) {
        viewModelScope.launch {
            val finalAmount = if (isIOwe) -kotlin.math.abs(amount) else kotlin.math.abs(amount)
            repository.updateDebt(
                item.copy(
                    amount = finalAmount,
                    note = note,
                    date = date
                )
            )
            snackbarMessage.value = "Entry updated"
        }
    }

    fun deleteItem(item: DebtPaybackEntity) {
        viewModelScope.launch {
            repository.deleteItem(item)
            snackbarMessage.value = "Deleted entry"
        }
    }

    fun deleteDebtsByIds(ids: List<Long>, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteDebtsByIds(ids)
            snackbarMessage.value = "Deleted ${ids.size} entries"
            onComplete()
        }
    }

    fun resolveContactFromUri(uri: Uri): Pair<String, String>? {
        return repository.resolveContactFromUri(uri)
    }

    fun updateAvatar(personId: Long, colorIndex: Int, customInitials: String?) {
        viewModelScope.launch {
            repository.updateAvatar(personId, colorIndex, customInitials)
            snackbarMessage.value = "Avatar updated"
        }
    }

    fun updatePersonAvatar(personId: Long, colorIndex: Int, customInitials: String?) {
        updateAvatar(personId, colorIndex, customInitials)
    }

    fun updateCurrency(option: CurrencyOption) {
        viewModelScope.launch {
            CurrencyHelper.setCurrency(getApplication(), option)
            currency.value = option
            snackbarMessage.value = "Currency updated to ${option.name}"
        }
    }

    fun updateThemeOption(theme: AppThemeOption) {
        ThemeHelper.setSelectedThemeColor(getApplication(), theme)
        themeOption.value = theme
    }

    fun deletePerson(person: PersonEntity) {
        viewModelScope.launch {
            repository.deletePerson(person)
            snackbarMessage.value = "Deleted ${person.name}"
        }
    }

    fun exportPdfForPerson(person: PersonEntity, items: List<DebtPaybackEntity>) {
        viewModelScope.launch {
            try {
                val pdfFile = com.example.util.PdfStatementGenerator.generateContactStatementPdf(
                    context = getApplication(),
                    person = person,
                    items = items,
                    currency = currency.value
                )
                com.example.util.PdfStatementGenerator.sharePdfFile(getApplication(), pdfFile)
            } catch (e: Exception) {
                snackbarMessage.value = "Error creating PDF: ${e.message}"
            }
        }
    }

    // --- Local & Google Drive Backups ---
    fun refreshBackups() {
        viewModelScope.launch {
            localBackups.value = SqliteBackupHelper.getLocalBackups(getApplication())
            cloudBackups.value = GoogleDriveSyncHelper.getCloudBackups(getApplication())
            lastDriveSyncTime.value = GoogleDriveSyncHelper.getLastSyncTimeString(getApplication())
            relativeSyncDuration.value = GoogleDriveSyncHelper.getRelativeSyncDuration(getApplication())
            syncStatus.value = GoogleDriveSyncHelper.getSyncStatus(getApplication())
        }
    }

    fun createLocalBackupNow() {
        viewModelScope.launch {
            try {
                val file = SqliteBackupHelper.createBackup(getApplication())
                refreshBackups()
                snackbarMessage.value = "Created backup: ${file.name}"
            } catch (e: Exception) {
                snackbarMessage.value = "Error creating backup: ${e.message}"
            }
        }
    }

    fun restoreFromSqliteFile(file: File, merge: Boolean = false, restoreSettings: Boolean = true) {
        viewModelScope.launch {
            try {
                val success = SqliteBackupHelper.restoreFromSqliteFile(getApplication(), file, merge = merge, restoreSettings = restoreSettings)
                if (success) {
                    refreshBackups()
                    val modeText = if (merge) "merged" else "replaced"
                    snackbarMessage.value = "Restored database ($modeText) from ${file.name}"
                } else {
                    snackbarMessage.value = "Failed to restore backup"
                }
            } catch (e: Exception) {
                snackbarMessage.value = "Error: ${e.message}"
            }
        }
    }

    fun restoreFromFile(file: File, merge: Boolean = false, restoreSettings: Boolean = true) {
        restoreFromSqliteFile(file, merge, restoreSettings)
    }

    fun restoreFromUri(uri: Uri, merge: Boolean = false, restoreSettings: Boolean = true) {
        viewModelScope.launch {
            try {
                val success = SqliteBackupHelper.restoreFromAnyUri(getApplication(), uri, merge = merge, restoreSettings = restoreSettings)
                if (success) {
                    refreshBackups()
                    GoogleDriveSyncHelper.recordSyncCompleted(getApplication())
                    val modeText = if (merge) "merged" else "replaced"
                    snackbarMessage.value = "Database restored ($modeText) successfully"
                } else {
                    snackbarMessage.value = "Failed to restore database"
                }
            } catch (e: Exception) {
                snackbarMessage.value = "Error reading backup: ${e.message}"
            }
        }
    }

    // Google Drive direct cloud backup
    fun backupToGoogleDriveDirect() {
        viewModelScope.launch {
            try {
                val json = SqliteBackupHelper.exportToJsonString(getApplication())
                val cloudItem = GoogleDriveSyncHelper.saveCloudBackup(getApplication(), json)
                GoogleDriveSyncHelper.recordSyncCompleted(getApplication())
                refreshBackups()
                snackbarMessage.value = "Cloud backup saved to Google Drive: ${cloudItem.name}"
            } catch (e: Exception) {
                snackbarMessage.value = "Error syncing to Google Drive: ${e.message}"
            }
        }
    }

    // Google Drive direct cloud restore
    fun restoreFromGoogleDriveDirect(backupItem: CloudBackupItem, merge: Boolean = false) {
        viewModelScope.launch {
            try {
                val success = SqliteBackupHelper.restoreFromJsonString(getApplication(), backupItem.contentJson, merge = merge)
                if (success) {
                    refreshBackups()
                    GoogleDriveSyncHelper.recordSyncCompleted(getApplication())
                    val modeText = if (merge) "merged" else "replaced"
                    snackbarMessage.value = "Cloud backup restored ($modeText) from Google Drive"
                } else {
                    snackbarMessage.value = "Failed to restore cloud backup"
                }
            } catch (e: Exception) {
                snackbarMessage.value = "Error: ${e.message}"
            }
        }
    }

    fun exportToUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val tempBackup = SqliteBackupHelper.createBackup(getApplication())
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { output ->
                    java.io.FileInputStream(tempBackup).use { input ->
                        input.copyTo(output)
                    }
                }
                GoogleDriveSyncHelper.recordSyncCompleted(getApplication())
                refreshBackups()
                snackbarMessage.value = "Backup exported to chosen file"
            } catch (e: Exception) {
                snackbarMessage.value = "Error exporting backup: ${e.message}"
            }
        }
    }

    fun clearSnackbar() {
        snackbarMessage.value = null
    }
}
