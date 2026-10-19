package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.model.DebtPaybackEntity
import com.example.data.model.PersonEntity
import com.example.data.model.PersonSummary
import com.example.data.repository.DebtRepository
import com.example.util.AppThemeOption
import com.example.util.BackupFileInfo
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
    THEIR_DEBTS, // Debts where they owe me
    MY_DEBTS,    // Debts where I owe them
    CONTACTS     // All contacts
}

data class IouTotals(
    val totalTheyOwe: Double = 0.0,
    val totalIOwe: Double = 0.0,
    val netBalance: Double = 0.0
)

class DebtViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    val repository = DebtRepository(db, application)

    // Current Tab: THEIR DEBTS | MY DEBTS | CONTACTS (matching screenshot)
    val selectedTab = MutableStateFlow(IouTab.CONTACTS)
    val searchQuery = MutableStateFlow("")
    val currency = MutableStateFlow(CurrencyHelper.getSelectedCurrency(application))

    // Theme Color & Dark Mode
    val themeOption = MutableStateFlow(ThemeHelper.getSelectedThemeColor(application))
    val darkMode = MutableStateFlow(ThemeHelper.getDarkMode(application))
    val defaultDebtType = MutableStateFlow(ThemeHelper.getDefaultDebtType(application))
    val showBalanceSummary = MutableStateFlow(ThemeHelper.getShowBalanceSummary(application))

    // Multi-Select
    val isMultiSelectMode = MutableStateFlow(false)
    val selectedPersonIds = MutableStateFlow<Set<Long>>(emptySet())

    // Backups
    val localBackups = MutableStateFlow<List<BackupFileInfo>>(emptyList())
    val lastDriveSyncTime = MutableStateFlow(GoogleDriveSyncHelper.getLastSyncTimeString(application))
    val syncStatus = MutableStateFlow(GoogleDriveSyncHelper.getSyncStatus(application))

    // Transient message
    val snackbarMessage = MutableStateFlow<String?>(null)

    val personSummaries: StateFlow<List<PersonSummary>> = repository.personSummariesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allItems: StateFlow<List<DebtPaybackEntity>> = repository.allItemsFlow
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

    // Filtered lists for the active Tab & Search
    val filteredSummaries: StateFlow<List<PersonSummary>> = combine(
        personSummaries,
        selectedTab,
        searchQuery
    ) { summaries, tab, query ->
        val q = query.trim().lowercase()
        summaries.filter { s ->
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

    fun selectFirstN(n: Int) {
        val ids = filteredSummaries.value.take(n).map { it.person.id }.toSet()
        selectedPersonIds.value = ids
        if (ids.isNotEmpty()) isMultiSelectMode.value = true
    }

    fun selectLastN(n: Int) {
        val ids = filteredSummaries.value.takeLast(n).map { it.person.id }.toSet()
        selectedPersonIds.value = ids
        if (ids.isNotEmpty()) isMultiSelectMode.value = true
    }

    fun deleteSelectedPersons() {
        val ids = selectedPersonIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.deletePersonsByIds(ids)
            exitMultiSelectMode()
            snackbarMessage.value = "Deleted ${ids.size} contact(s)"
        }
    }

    // --- CRUD ---
    fun addPerson(name: String, phone: String = "", notes: String = "", onResult: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.addPerson(name, phone, notes)
            snackbarMessage.value = "Added $name"
            onResult(id)
        }
    }

    fun updateAvatar(personId: Long, colorIndex: Int, customInitials: String?) {
        viewModelScope.launch {
            repository.updateAvatar(personId, colorIndex, customInitials)
            snackbarMessage.value = "Avatar updated"
        }
    }

    fun deletePerson(person: PersonEntity) {
        viewModelScope.launch {
            repository.deletePerson(person)
            snackbarMessage.value = "Deleted ${person.name}"
        }
    }

    fun addDebt(
        personId: Long,
        amount: Double,
        isIOwe: Boolean,
        note: String?,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.addDebt(personId, amount, isIOwe, note)
            val dirStr = if (isIOwe) "You owe" else "They owe"
            snackbarMessage.value = "$dirStr ${CurrencyHelper.formatAmount(amount, currency.value)}"
            onComplete()
        }
    }

    fun addPayment(
        personId: Long,
        amount: Double,
        note: String = "Payment",
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.addPayment(personId, amount, note)
            snackbarMessage.value = "Payment of ${CurrencyHelper.formatAmount(amount, currency.value)} saved"
            onComplete()
        }
    }

    /**
     * Settle all: creates an entry with the net amount and note "Settlement"
     * Previous debts are left intact!
     */
    fun settleAll(personId: Long) {
        viewModelScope.launch {
            repository.settleAll(personId)
            snackbarMessage.value = "Added settlement entry. Balance settled to 0."
        }
    }

    fun deleteItem(item: DebtPaybackEntity) {
        viewModelScope.launch {
            repository.deleteItem(item)
            snackbarMessage.value = "Deleted entry"
        }
    }

    fun resolveContactFromUri(uri: Uri): Pair<String, String>? {
        return repository.resolveContactFromUri(uri)
    }

    // --- Theme & Settings ---
    fun updateTheme(option: AppThemeOption) {
        themeOption.value = option
        ThemeHelper.setSelectedThemeColor(getApplication(), option)
    }

    fun updateDarkMode(mode: String) {
        darkMode.value = mode
        ThemeHelper.setDarkMode(getApplication(), mode)
    }

    fun updateDefaultDebtType(type: String) {
        defaultDebtType.value = type
        ThemeHelper.setDefaultDebtType(getApplication(), type)
        snackbarMessage.value = "Default debt set to ${if (type == "I_OWE") "I owe them" else "They owe me"}"
    }

    fun updateCurrency(option: CurrencyOption) {
        currency.value = option
        CurrencyHelper.setCurrency(getApplication(), option)
        snackbarMessage.value = "Currency set to ${option.code} (${option.symbol})"
    }

    fun setShowBalanceSummary(show: Boolean) {
        showBalanceSummary.value = show
        ThemeHelper.setShowBalanceSummary(getApplication(), show)
    }

    fun exportPdfForPerson(person: PersonEntity, items: List<DebtPaybackEntity>) {
        val file = PdfStatementGenerator.generateContactStatementPdf(
            context = getApplication(),
            person = person,
            items = items,
            currency = currency.value
        )
        PdfStatementGenerator.sharePdfFile(getApplication(), file)
    }

    // --- SQLite Backup & Restore ---
    fun refreshBackups() {
        localBackups.value = SqliteBackupHelper.getLocalBackups(getApplication())
        lastDriveSyncTime.value = GoogleDriveSyncHelper.getLastSyncTimeString(getApplication())
        syncStatus.value = GoogleDriveSyncHelper.getSyncStatus(getApplication())
    }

    fun createLocalBackupNow() {
        viewModelScope.launch {
            SqliteBackupHelper.createBackup(getApplication())
            refreshBackups()
            snackbarMessage.value = "Backup created (.sqlite format, latest 3 retained)"
        }
    }

    fun restoreFromFile(file: File) {
        viewModelScope.launch {
            try {
                val success = SqliteBackupHelper.restoreFromSqliteFile(getApplication(), file)
                if (success) {
                    refreshBackups()
                    snackbarMessage.value = "Restored database from ${file.name} successfully"
                } else {
                    snackbarMessage.value = "Failed to restore backup"
                }
            } catch (e: Exception) {
                snackbarMessage.value = "Error: ${e.message}"
            }
        }
    }

    fun restoreFromUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val success = SqliteBackupHelper.importFromUri(getApplication(), uri)
                if (success) {
                    refreshBackups()
                    GoogleDriveSyncHelper.recordSyncCompleted(getApplication())
                    snackbarMessage.value = "Restored database from file successfully"
                } else {
                    snackbarMessage.value = "Failed to restore database"
                }
            } catch (e: Exception) {
                snackbarMessage.value = "Error reading backup: ${e.message}"
            }
        }
    }

    fun exportToUri(uri: Uri) {
        viewModelScope.launch {
            try {
                SqliteBackupHelper.exportToUri(getApplication(), uri)
                GoogleDriveSyncHelper.recordSyncCompleted(getApplication())
                refreshBackups()
                snackbarMessage.value = "Backup saved to .sqlite file successfully"
            } catch (e: Exception) {
                snackbarMessage.value = "Error saving backup: ${e.message}"
            }
        }
    }

    fun clearSnackbar() {
        snackbarMessage.value = null
    }
}
