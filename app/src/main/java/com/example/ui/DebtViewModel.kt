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
import com.example.data.repository.PickedContactData
import com.example.util.AppThemeOption
import com.example.util.BackupFileInfo
import com.example.util.CloudBackupItem
import com.example.util.CurrencyHelper
import com.example.util.CurrencyOption
import com.example.util.GoogleDriveSyncHelper
import com.example.util.PdfStatementGenerator
import com.example.util.PersonIntegrityHelper
import com.example.util.SqliteBackupHelper
import com.example.util.SyncStatus
import com.example.util.ThemeHelper
import com.example.util.WebDavSyncHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.math.abs
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File

enum class MainTab {
    FAVORITES,
    PEOPLE,
    DEBTS
}

enum class DebtSubFilter {
    ALL,
    THEY_OWE,
    I_OWE,
    RECURRING
}

enum class FilterOption {
    ALL,
    THEY_OWE,
    I_OWE,
    WITH_PAYMENTS,
    SETTLED,
    RECURRING
}

enum class SortOption {
    DATE_DESC, // default
    DATE_ASC,
    NAME_ASC,
    NAME_DESC,
    AMOUNT_DESC,
    AMOUNT_ASC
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

    // Navigation & Tabs: Favorites, People, Debts
    val activeTab = MutableStateFlow(MainTab.entries[ThemeHelper.getDefaultStartTab(application).coerceIn(0, 2)])
    val debtSubFilter = MutableStateFlow(DebtSubFilter.ALL)
    val searchQuery = MutableStateFlow("")

    // Filter & Sort
    val filterOption = MutableStateFlow(FilterOption.ALL)
    val sortOption = MutableStateFlow(
        runCatching { SortOption.valueOf(ThemeHelper.getSortOption(application)) }.getOrDefault(SortOption.DATE_DESC)
    )
    val contactSortOption = MutableStateFlow(
        runCatching { SortOption.valueOf(ThemeHelper.getContactSortOption(application)) }.getOrDefault(SortOption.DATE_DESC)
    )

    // Current Folder navigation (null = root)
    val currentFolderId = MutableStateFlow<Long?>(null)

    // View Mode (Dialer, Square, List)
    val viewMode = MutableStateFlow(ThemeHelper.getViewMode(application))

    // Theme Color & Dark Mode
    val themeOption = MutableStateFlow(ThemeHelper.getSelectedThemeColor(application))
    val darkMode = MutableStateFlow(ThemeHelper.getDarkMode(application))
    val defaultDebtType = MutableStateFlow(ThemeHelper.getDefaultDebtType(application))
    val showBalanceSummary = MutableStateFlow(ThemeHelper.getShowBalanceSummary(application))
    val swipeActionsEnabled = MutableStateFlow(ThemeHelper.isSwipeActionsEnabled(application))
    val folderPosition = MutableStateFlow(ThemeHelper.getFolderPosition(application))

    // Multi-Select
    val isMultiSelectMode = MutableStateFlow(false)
    val selectedPersonIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedFolderIds = MutableStateFlow<Set<Long>>(emptySet())
    val lastSelectedPersonIndex = MutableStateFlow<Int?>(null)

    // Per-tab selections so switching tabs remembers each tab's selection
    val activeHomeTab = MutableStateFlow(activeTab.value.ordinal)
    val tab0SelectedPersons = MutableStateFlow<Set<Long>>(emptySet())
    val tab1SelectedPersons = MutableStateFlow<Set<Long>>(emptySet())
    val tab1SelectedFolders = MutableStateFlow<Set<Long>>(emptySet())
    val tab2SelectedDebts = MutableStateFlow<Set<Long>>(emptySet())

    // Clipboard for copy & move
    val copiedItem = MutableStateFlow<Pair<String, Long>?>(null)

    // Backups & Sync
    val localBackups = MutableStateFlow<List<BackupFileInfo>>(emptyList())
    val cloudBackups = MutableStateFlow<List<CloudBackupItem>>(GoogleDriveSyncHelper.getCloudBackups(application))
    val lastDriveSyncTime = MutableStateFlow(GoogleDriveSyncHelper.getLastSyncTimeString(application))
    val lastWebDavSyncTime = MutableStateFlow(WebDavSyncHelper.getLastSyncTimeString(application))
    val lastWebDavSyncStatus = MutableStateFlow(WebDavSyncHelper.getLastSyncStatus(application))
    val lastLocalBackupTime = MutableStateFlow(ThemeHelper.getLastLocalBackupTimeString(application))
    val appLanguage = MutableStateFlow(ThemeHelper.getAppLanguage(application))
    val dateFormat = MutableStateFlow(ThemeHelper.getDateFormat(application))
    val currentBackupFolderDisplay = MutableStateFlow(SqliteBackupHelper.getDisplayFolderPath(application))
    val maxRetainedBackups = MutableStateFlow(ThemeHelper.getMaxRetainedBackups(application))
    val backupRecycleBinDays = MutableStateFlow(ThemeHelper.getBackupRecycleBinDays(application))
    val backupRecycleDailyLimitEnabled = MutableStateFlow(ThemeHelper.isBackupRecycleDailyLimitEnabled(application))
    val backupRecycleMaxPerDay = MutableStateFlow(ThemeHelper.getBackupRecycleMaxPerDay(application))
    val recycledLocalBackups = MutableStateFlow<List<com.example.util.RecycledBackupInfo>>(emptyList())
    val recycledRemoteBackups = MutableStateFlow<List<com.example.util.RecycledBackupInfo>>(emptyList())
    val isLoadingRecycledRemote = MutableStateFlow(false)
    val relativeSyncDuration = MutableStateFlow(GoogleDriveSyncHelper.getRelativeSyncDuration(application))
    val syncStatus = GoogleDriveSyncHelper.getSyncStatus(application).let { MutableStateFlow(it) }
    val isSyncing = MutableStateFlow(false)
    val isSyncOver24Hours = MutableStateFlow(ThemeHelper.isSyncOver24Hours(application))
    val settingsVersion = MutableStateFlow(0)

    // Default Start Tab & Undo / Redo
    val defaultStartTab = MutableStateFlow(ThemeHelper.getDefaultStartTab(application))
    val hasPendingUndo = MutableStateFlow(false)
    val hasPendingRedo = MutableStateFlow(false)

    // Messages & Undo / Redo
    val snackbarMessage = MutableStateFlow<String?>(null)
    var pendingUndoAction: (() -> Unit)? = null
    var pendingRedoAction: (() -> Unit)? = null

    // Room Flows
    val personSummaries: StateFlow<List<PersonSummary>> = repository.personSummariesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteSummaries: StateFlow<List<PersonSummary>> = repository.favoriteSummariesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allItems: StateFlow<List<DebtPaybackEntity>> = repository.allItemsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allFolders: StateFlow<List<FolderEntity>> = repository.allFoldersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Recycle bin flows
    val recycleBinPersons: StateFlow<List<PersonEntity>> = repository.recycleBinPersonsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recycleBinDebts: StateFlow<List<DebtPaybackEntity>> = repository.recycleBinDebtsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPersonsIncludingAll: StateFlow<List<PersonEntity>> = repository.allPersonsIncludingAllFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Archive flows
    val archivedPersons: StateFlow<List<PersonEntity>> = repository.archivedPersonsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val archivedFolders: StateFlow<List<FolderEntity>> = repository.archivedFoldersFlow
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

    private data class FilterState(
        val query: String,
        val folderId: Long?,
        val filter: FilterOption,
        val sort: SortOption
    )

    private val filterStateFlow = combine(
        searchQuery,
        currentFolderId,
        filterOption,
        sortOption
    ) { query, folderId, filter, sort ->
        FilterState(query, folderId, filter, sort)
    }

    private fun filterAndSortSummaries(
        baseList: List<PersonSummary>,
        isPeopleTab: Boolean,
        state: FilterState
    ): List<PersonSummary> {
        val q = state.query.trim().lowercase()

        // 1. Filter by folder
        var list = if (isPeopleTab) {
            if (state.folderId != null) {
                baseList.filter { it.person.folderId == state.folderId }
            } else {
                baseList.filter { it.person.folderId == 0L }
            }
        } else {
            baseList
        }

        // 2. Filter by search query
        if (q.isNotEmpty()) {
            list = list.filter { s ->
                s.person.name.lowercase().contains(q) ||
                (s.person.phone?.lowercase()?.contains(q) ?: false) ||
                s.activeItems.any { it.note?.lowercase()?.contains(q) == true || it.amount.toString().contains(q) }
            }
        }

        // 3. Filter by filter option
        list = when (state.filter) {
            FilterOption.ALL -> list
            FilterOption.THEY_OWE -> list.filter { it.netBalance > 0 }
            FilterOption.I_OWE -> list.filter { it.netBalance < 0 }
            FilterOption.WITH_PAYMENTS -> list.filter { s -> s.activeItems.any { it.isDebt == 0 } }
            FilterOption.SETTLED -> list.filter { it.netBalance == 0.0 }
            FilterOption.RECURRING -> list.filter { s -> s.activeItems.any { it.isRecurring } }
        }

        // 4. Sort (Future-dated debts > end of today do not keep a contact stuck at the top)
        val endOfTodayMillis = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 23)
            set(java.util.Calendar.MINUTE, 59)
            set(java.util.Calendar.SECOND, 59)
            set(java.util.Calendar.MILLISECOND, 999)
        }.timeInMillis

        val comparator = when (state.sort) {
            SortOption.DATE_DESC -> compareBy<PersonSummary> { it.person.isPinnedBottom }
                .thenByDescending { it.person.isPinned }
                .thenByDescending { s ->
                    val latestNonFutureDebt = s.activeItems
                        .filter { it.date <= endOfTodayMillis }
                        .maxOfOrNull { it.date } ?: 0L
                    maxOf(latestNonFutureDebt, s.person.createdAt)
                }
                .thenByDescending { it.person.id }
            SortOption.DATE_ASC -> compareBy<PersonSummary> { it.person.isPinnedBottom }
                .thenByDescending { it.person.isPinned }
                .thenBy { s ->
                    val earliestNonFutureDebt = s.activeItems
                        .filter { it.date <= endOfTodayMillis }
                        .minOfOrNull { it.date }
                    earliestNonFutureDebt ?: s.person.createdAt.takeIf { it > 0L } ?: Long.MAX_VALUE
                }
                .thenBy { it.person.id }
            SortOption.NAME_ASC -> compareBy<PersonSummary> { it.person.isPinnedBottom }
                .thenByDescending { it.person.isPinned }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.person.name }
            SortOption.NAME_DESC -> compareBy<PersonSummary> { it.person.isPinnedBottom }
                .thenByDescending { it.person.isPinned }
                .thenByDescending(String.CASE_INSENSITIVE_ORDER) { it.person.name }
            SortOption.AMOUNT_DESC -> compareBy<PersonSummary> { it.person.isPinnedBottom }
                .thenByDescending { it.person.isPinned }
                .thenByDescending { kotlin.math.abs(it.netBalance) }
            SortOption.AMOUNT_ASC -> compareBy<PersonSummary> { it.person.isPinnedBottom }
                .thenByDescending { it.person.isPinned }
                .thenBy { kotlin.math.abs(it.netBalance) }
        }

        return list.sortedWith(comparator)
    }

    val displayedPeopleSummaries: StateFlow<List<PersonSummary>> = combine(
        personSummaries,
        filterStateFlow
    ) { pSummaries, state ->
        filterAndSortSummaries(pSummaries, isPeopleTab = true, state = state)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val displayedFavoriteSummaries: StateFlow<List<PersonSummary>> = combine(
        favoriteSummaries,
        filterStateFlow
    ) { fSummaries, state ->
        filterAndSortSummaries(fSummaries, isPeopleTab = false, state = state)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Filtered and Sorted summaries for active tab
    val displayedSummaries: StateFlow<List<PersonSummary>> = combine(
        displayedFavoriteSummaries,
        displayedPeopleSummaries,
        activeTab
    ) { fList, pList, tab ->
        if (tab == MainTab.FAVORITES) fList else pList
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // All active debts sorted and filtered for Debts tab
    val displayedAllDebts: StateFlow<List<Pair<DebtPaybackEntity, PersonEntity?>>> = combine(
        allItems,
        personSummaries,
        debtSubFilter,
        searchQuery,
        sortOption
    ) { items, summaries, subFilter, query, sort ->
        val personMap = summaries.associate { it.person.id to it.person }
        val q = query.trim().lowercase()

        var list = items.filter { !it.isDeleted && personMap.containsKey(it.personId) }

        // Sub filter
        list = when (subFilter) {
            DebtSubFilter.ALL -> list
            DebtSubFilter.THEY_OWE -> list.filter { (it.isDebt == 0 && it.amount >= 0) || (it.amount > 0 && it.isDebt != 1) }
            DebtSubFilter.I_OWE -> list.filter { it.isDebt == 1 || it.amount < 0 }
            DebtSubFilter.RECURRING -> list.filter { it.isRecurring }
        }

        // Search
        if (q.isNotEmpty()) {
            list = list.filter { item ->
                val pName = personMap[item.personId]?.name?.lowercase() ?: ""
                val note = item.note?.lowercase() ?: ""
                val amt = item.amount.toString()
                pName.contains(q) || note.contains(q) || amt.contains(q)
            }
        }

        // Map with person
        val mapped = list.map { it to personMap[it.personId] }

        when (sort) {
            SortOption.DATE_DESC -> mapped.sortedWith(
                compareBy<Pair<DebtPaybackEntity, PersonEntity?>> { it.first.isPinnedBottom }
                    .thenByDescending { it.first.isPinned }
                    .thenByDescending { it.first.date }
                    .thenByDescending { it.first.id }
            )
            SortOption.DATE_ASC -> mapped.sortedWith(
                compareBy<Pair<DebtPaybackEntity, PersonEntity?>> { it.first.isPinnedBottom }
                    .thenByDescending { it.first.isPinned }
                    .thenBy { it.first.date }
                    .thenBy { it.first.id }
            )
            SortOption.AMOUNT_DESC -> mapped.sortedWith(
                compareBy<Pair<DebtPaybackEntity, PersonEntity?>> { it.first.isPinnedBottom }
                    .thenByDescending { it.first.isPinned }
                    .thenByDescending { kotlin.math.abs(it.first.amount) }
            )
            SortOption.AMOUNT_ASC -> mapped.sortedWith(
                compareBy<Pair<DebtPaybackEntity, PersonEntity?>> { it.first.isPinnedBottom }
                    .thenByDescending { it.first.isPinned }
                    .thenBy { kotlin.math.abs(it.first.amount) }
            )
            SortOption.NAME_ASC -> mapped.sortedWith(
                compareBy<Pair<DebtPaybackEntity, PersonEntity?>> { it.first.isPinnedBottom }
                    .thenByDescending { it.first.isPinned }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.second?.name ?: "" }
            )
            SortOption.NAME_DESC -> mapped.sortedWith(
                compareBy<Pair<DebtPaybackEntity, PersonEntity?>> { it.first.isPinnedBottom }
                    .thenByDescending { it.first.isPinned }
                    .thenByDescending(String.CASE_INSENSITIVE_ORDER) { it.second?.name ?: "" }
            )
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        SqliteBackupHelper.registerSettingsAutoSaveListener(getApplication())
        viewModelScope.launch(Dispatchers.IO) {
            val repairNotes = repository.repairDatabaseIntegrity()
            if (repairNotes.isNotEmpty()) {
                snackbarMessage.value = repairNotes.first()
            }
            repository.processDueRecurringDebts()
            repository.applyAutoDeleteForAllPersons()
            val localPruned = SqliteBackupHelper.pruneOldBackups(getApplication())
            val webDavPruned = if (WebDavSyncHelper.isWebDavEnabled(getApplication())) {
                WebDavSyncHelper.pruneRemoteBackups(getApplication())
            } else 0
            refreshBackups()
            repository.purgeExpiredRecycleBinItems()
            try {
                SqliteBackupHelper.saveLiveDatabaseNow(getApplication())
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        refreshBackups()
    }

    fun processRecurringDebts() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.processDueRecurringDebts()
        }
    }

    fun pruneBackupsRetroactive(onComplete: ((localCount: Int, remoteCount: Int) -> Unit)? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val localPruned = SqliteBackupHelper.pruneOldBackups(getApplication())
            val remotePruned = if (WebDavSyncHelper.isWebDavEnabled(getApplication())) {
                WebDavSyncHelper.pruneRemoteBackups(getApplication())
            } else 0
            refreshBackups()
            kotlinx.coroutines.withContext(Dispatchers.Main) {
                snackbarMessage.value = "Retroactive cleanup: Deleted $localPruned local, $remotePruned WebDAV backup(s)"
                onComplete?.invoke(localPruned, remotePruned)
            }
        }
    }

    fun setActiveTab(tab: MainTab) {
        activeTab.value = tab
    }

    fun setDebtSubFilter(filter: DebtSubFilter) {
        debtSubFilter.value = filter
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setFilterOption(option: FilterOption) {
        filterOption.value = option
    }

    fun setSortOption(option: SortOption) {
        sortOption.value = option
        ThemeHelper.setSortOption(getApplication(), option.name)
    }

    fun setContactSortOption(option: SortOption) {
        contactSortOption.value = option
        ThemeHelper.setContactSortOption(getApplication(), option.name)
    }

    fun setCurrentFolder(folderId: Long?) {
        currentFolderId.value = folderId
    }

    fun cycleViewMode() {
        val next = when (viewMode.value) {
            ThemeHelper.VIEW_MODE_DIALER -> ThemeHelper.VIEW_MODE_LIST
            ThemeHelper.VIEW_MODE_LIST -> ThemeHelper.VIEW_MODE_SQUARE
            else -> ThemeHelper.VIEW_MODE_DIALER
        }
        viewMode.value = next
        ThemeHelper.setViewMode(getApplication(), next)
    }

    fun setViewMode(mode: String) {
        viewMode.value = mode
        ThemeHelper.setViewMode(getApplication(), mode)
    }

    fun setDarkMode(mode: String) {
        ThemeHelper.setDarkMode(getApplication(), mode)
        darkMode.value = mode
    }

    fun setSwipeActionsEnabled(enabled: Boolean) {
        ThemeHelper.setSwipeActionsEnabled(getApplication(), enabled)
        swipeActionsEnabled.value = enabled
    }

    fun setAppLanguage(lang: String) {
        ThemeHelper.setAppLanguage(getApplication(), lang)
        appLanguage.value = lang
    }

    fun setDateFormat(format: String) {
        ThemeHelper.setDateFormat(getApplication(), format)
        this.dateFormat.value = format
    }

    fun formatDate(timestamp: Long): String {
        return ThemeHelper.formatDate(timestamp, dateFormat.value)
    }

    fun formatDateTime(timestamp: Long): String {
        return ThemeHelper.formatDateTime(timestamp, dateFormat.value)
    }

    // --- Multi-Select with Folders and Contacts ---
    fun enterMultiSelectMode(initialPersonId: Long? = null, initialFolderId: Long? = null, index: Int? = null) {
        isMultiSelectMode.value = true
        selectedPersonIds.value = if (initialPersonId != null) setOf(initialPersonId) else emptySet()
        selectedFolderIds.value = if (initialFolderId != null) setOf(initialFolderId) else emptySet()
        lastSelectedPersonIndex.value = index
        syncActiveTabSelection(selectedPersonIds.value, selectedFolderIds.value)
    }

    fun setActiveHomeTab(tabIndex: Int) {
        if (activeHomeTab.value == tabIndex) return
        activeHomeTab.value = tabIndex
        when (tabIndex) {
            0 -> {
                selectedPersonIds.value = tab0SelectedPersons.value
                selectedFolderIds.value = emptySet()
                isMultiSelectMode.value = tab0SelectedPersons.value.isNotEmpty()
            }
            1 -> {
                selectedPersonIds.value = tab1SelectedPersons.value
                selectedFolderIds.value = tab1SelectedFolders.value
                isMultiSelectMode.value = tab1SelectedPersons.value.isNotEmpty() || tab1SelectedFolders.value.isNotEmpty()
            }
            2 -> {
                selectedPersonIds.value = emptySet()
                selectedFolderIds.value = emptySet()
                isMultiSelectMode.value = tab2SelectedDebts.value.isNotEmpty()
            }
        }
    }

    private fun syncActiveTabSelection(persons: Set<Long>, folders: Set<Long>) {
        when (activeHomeTab.value) {
            0 -> {
                tab0SelectedPersons.value = persons
            }
            1 -> {
                tab1SelectedPersons.value = persons
                tab1SelectedFolders.value = folders
            }
            2 -> {
                tab2SelectedDebts.value = emptySet()
            }
        }
    }

    fun exitMultiSelectMode() {
        isMultiSelectMode.value = false
        selectedPersonIds.value = emptySet()
        selectedFolderIds.value = emptySet()
        tab2SelectedDebts.value = emptySet()
        lastSelectedPersonIndex.value = null
        syncActiveTabSelection(emptySet(), emptySet())
    }

    fun toggleSelectPerson(personId: Long, index: Int? = null) {
        val current = selectedPersonIds.value.toMutableSet()
        if (current.contains(personId)) {
            current.remove(personId)
            if (current.isEmpty() && selectedFolderIds.value.isEmpty()) isMultiSelectMode.value = false
        } else {
            current.add(personId)
            isMultiSelectMode.value = true
        }
        selectedPersonIds.value = current
        syncActiveTabSelection(current, selectedFolderIds.value)
        lastSelectedPersonIndex.value = index
    }

    fun toggleSelectFolder(folderId: Long) {
        val current = selectedFolderIds.value.toMutableSet()
        if (current.contains(folderId)) {
            current.remove(folderId)
            if (current.isEmpty() && selectedPersonIds.value.isEmpty()) isMultiSelectMode.value = false
        } else {
            current.add(folderId)
            isMultiSelectMode.value = true
        }
        selectedFolderIds.value = current
        syncActiveTabSelection(selectedPersonIds.value, current)
    }

    fun selectRange(targetIndex: Int, allSummaries: List<PersonSummary>) {
        val startIndex = lastSelectedPersonIndex.value ?: targetIndex
        val min = minOf(startIndex, targetIndex)
        val max = maxOf(startIndex, targetIndex)

        val newSet = selectedPersonIds.value.toMutableSet()
        for (i in min..max) {
            if (i in allSummaries.indices) {
                newSet.add(allSummaries[i].person.id)
            }
        }
        selectedPersonIds.value = newSet
        syncActiveTabSelection(newSet, selectedFolderIds.value)
        isMultiSelectMode.value = true
    }

    fun selectAll(visibleFolderIds: List<Long>, visiblePersonIds: List<Long>) {
        val currentP = selectedPersonIds.value
        val currentF = selectedFolderIds.value
        val allP = visiblePersonIds.toSet()
        val allF = visibleFolderIds.toSet()

        val alreadyAllSelected = (allP.isEmpty() || currentP.containsAll(allP)) &&
                (allF.isEmpty() || currentF.containsAll(allF)) &&
                (currentP.isNotEmpty() || currentF.isNotEmpty())

        if (alreadyAllSelected) {
            exitMultiSelectMode()
        } else {
            selectedFolderIds.value = allF
            selectedPersonIds.value = allP
            syncActiveTabSelection(allP, allF)
            if (allF.isNotEmpty() || allP.isNotEmpty()) {
                isMultiSelectMode.value = true
            }
        }
    }

    fun selectAllPersons() {
        val allIds = displayedSummaries.value.map { it.person.id }.toSet()
        selectedPersonIds.value = allIds
        syncActiveTabSelection(allIds, selectedFolderIds.value)
        if (allIds.isNotEmpty()) isMultiSelectMode.value = true
    }

    fun pinSelectedItems() {
        val personIds = selectedPersonIds.value.toList()
        val folderIds = selectedFolderIds.value.toList()
        if (personIds.isEmpty() && folderIds.isEmpty()) return
        viewModelScope.launch {
            personIds.forEach { repository.setPersonPinned(it, true) }
            folderIds.forEach { repository.setFolderPinned(it, true) }
            hasPendingUndo.value = true
            hasPendingRedo.value = false
            pendingUndoAction = {
                viewModelScope.launch {
                    personIds.forEach { repository.unpinPerson(it) }
                    folderIds.forEach { repository.unpinFolder(it) }
                    hasPendingUndo.value = false
                    hasPendingRedo.value = true
                    snackbarMessage.value = "Unpinned item(s)"
                }
            }
            pendingRedoAction = {
                viewModelScope.launch {
                    personIds.forEach { repository.setPersonPinned(it, true) }
                    folderIds.forEach { repository.setFolderPinned(it, true) }
                    hasPendingRedo.value = false
                    hasPendingUndo.value = true
                    snackbarMessage.value = "Pinned item(s) to top"
                }
            }
            snackbarMessage.value = "Pinned ${personIds.size + folderIds.size} item(s) to top"
            exitMultiSelectMode()
        }
    }

    fun pinSelectedItemsBottom() {
        val personIds = selectedPersonIds.value.toList()
        val folderIds = selectedFolderIds.value.toList()
        if (personIds.isEmpty() && folderIds.isEmpty()) return
        viewModelScope.launch {
            personIds.forEach { repository.setPersonPinnedBottom(it, true) }
            folderIds.forEach { repository.setFolderPinnedBottom(it, true) }
            hasPendingUndo.value = true
            hasPendingRedo.value = false
            pendingUndoAction = {
                viewModelScope.launch {
                    personIds.forEach { repository.unpinPerson(it) }
                    folderIds.forEach { repository.unpinFolder(it) }
                    hasPendingUndo.value = false
                    hasPendingRedo.value = true
                    snackbarMessage.value = "Unpinned item(s)"
                }
            }
            pendingRedoAction = {
                viewModelScope.launch {
                    personIds.forEach { repository.setPersonPinnedBottom(it, true) }
                    folderIds.forEach { repository.setFolderPinnedBottom(it, true) }
                    hasPendingRedo.value = false
                    hasPendingUndo.value = true
                    snackbarMessage.value = "Pinned item(s) to bottom"
                }
            }
            snackbarMessage.value = "Pinned ${personIds.size + folderIds.size} item(s) to bottom"
            exitMultiSelectMode()
        }
    }

    fun unpinSelectedItems() {
        val personIds = selectedPersonIds.value.toList()
        val folderIds = selectedFolderIds.value.toList()
        if (personIds.isEmpty() && folderIds.isEmpty()) return
        viewModelScope.launch {
            personIds.forEach { repository.unpinPerson(it) }
            folderIds.forEach { repository.unpinFolder(it) }
            snackbarMessage.value = "Unpinned ${personIds.size + folderIds.size} item(s)"
            exitMultiSelectMode()
        }
    }

    fun pinSelectedDebtsToTop() {
        val ids = tab2SelectedDebts.value.toList()
        if (ids.isEmpty()) return
        batchSetDebtsPinned(ids, true)
        tab2SelectedDebts.value = emptySet()
        isMultiSelectMode.value = false
    }

    fun pinSelectedDebtsToBottom() {
        val ids = tab2SelectedDebts.value.toList()
        if (ids.isEmpty()) return
        batchSetDebtsPinnedBottom(ids, true)
        tab2SelectedDebts.value = emptySet()
        isMultiSelectMode.value = false
    }

    fun unpinSelectedDebts() {
        val ids = tab2SelectedDebts.value.toList()
        if (ids.isEmpty()) return
        batchUnpinDebts(ids)
        tab2SelectedDebts.value = emptySet()
        isMultiSelectMode.value = false
    }

    fun favoriteSelectedItems() {
        val personIds = selectedPersonIds.value.toList()
        if (personIds.isEmpty()) return
        viewModelScope.launch {
            personIds.forEach { repository.setPersonFavorite(it, true) }
            hasPendingUndo.value = true
            hasPendingRedo.value = false
            pendingUndoAction = {
                viewModelScope.launch {
                    personIds.forEach { repository.setPersonFavorite(it, false) }
                    hasPendingUndo.value = false
                    hasPendingRedo.value = true
                    snackbarMessage.value = "Removed from Favorites"
                }
            }
            pendingRedoAction = {
                viewModelScope.launch {
                    personIds.forEach { repository.setPersonFavorite(it, true) }
                    hasPendingRedo.value = false
                    hasPendingUndo.value = true
                    snackbarMessage.value = "Added to Favorites"
                }
            }
            snackbarMessage.value = "Added ${personIds.size} contact(s) to Favorites"
            exitMultiSelectMode()
        }
    }

    fun unfavoriteSelectedItems() {
        val personIds = selectedPersonIds.value.toList()
        if (personIds.isEmpty()) return
        viewModelScope.launch {
            personIds.forEach { repository.setPersonFavorite(it, false) }
            hasPendingUndo.value = true
            hasPendingRedo.value = false
            pendingUndoAction = {
                viewModelScope.launch {
                    personIds.forEach { repository.setPersonFavorite(it, true) }
                    hasPendingUndo.value = false
                    hasPendingRedo.value = true
                    snackbarMessage.value = "Added to Favorites"
                }
            }
            pendingRedoAction = {
                viewModelScope.launch {
                    personIds.forEach { repository.setPersonFavorite(it, false) }
                    hasPendingRedo.value = false
                    hasPendingUndo.value = true
                    snackbarMessage.value = "Removed from Favorites"
                }
            }
            snackbarMessage.value = "Removed ${personIds.size} contact(s) from Favorites"
            exitMultiSelectMode()
        }
    }

    fun deleteSelectedItems() {
        val personIds = selectedPersonIds.value.toList()
        val folderIds = selectedFolderIds.value.toList()
        viewModelScope.launch {
            if (personIds.isNotEmpty()) {
                repository.moveMultiplePersonsToRecycleBin(personIds)
            }
            folderIds.forEach { fId ->
                repository.deleteFolder(fId)
            }
            exitMultiSelectMode()
            hasPendingUndo.value = true
            hasPendingRedo.value = false
            pendingUndoAction = {
                viewModelScope.launch {
                    personIds.forEach { repository.restorePersonFromRecycleBin(it) }
                    hasPendingUndo.value = false
                    hasPendingRedo.value = true
                }
            }
            pendingRedoAction = {
                viewModelScope.launch {
                    if (personIds.isNotEmpty()) repository.moveMultiplePersonsToRecycleBin(personIds)
                    hasPendingRedo.value = false
                    hasPendingUndo.value = true
                }
            }
            val total = personIds.size + folderIds.size
            snackbarMessage.value = "Deleted $total item(s)"
        }
    }

    fun deleteSelectedPersons() {
        deleteSelectedItems()
    }

    fun archiveSelectedItems() {
        val personIds = selectedPersonIds.value.toList()
        val folderIds = selectedFolderIds.value.toList()
        viewModelScope.launch {
            if (personIds.isNotEmpty()) {
                repository.setMultiplePersonsArchived(personIds, true)
            }
            folderIds.forEach { fId ->
                repository.setFolderArchived(fId, true)
            }
            exitMultiSelectMode()
            hasPendingUndo.value = true
            hasPendingRedo.value = false
            pendingUndoAction = {
                viewModelScope.launch {
                    if (personIds.isNotEmpty()) repository.setMultiplePersonsArchived(personIds, false)
                    folderIds.forEach { repository.setFolderArchived(it, false) }
                    hasPendingUndo.value = false
                    hasPendingRedo.value = true
                }
            }
            pendingRedoAction = {
                viewModelScope.launch {
                    if (personIds.isNotEmpty()) repository.setMultiplePersonsArchived(personIds, true)
                    folderIds.forEach { repository.setFolderArchived(it, true) }
                    hasPendingRedo.value = false
                    hasPendingUndo.value = true
                }
            }
            val total = personIds.size + folderIds.size
            snackbarMessage.value = "Archived $total item(s)"
        }
    }

    fun archiveSelectedPersons() {
        archiveSelectedItems()
    }

    fun moveSelectedPersonsToFolder(targetFolderId: Long) {
        val personIds = selectedPersonIds.value.toList()
        val folderIds = selectedFolderIds.value.toList()
        viewModelScope.launch {
            val previousFolders = mutableMapOf<Long, Long>()
            personIds.forEach { personId ->
                val p = personSummaries.value.find { it.person.id == personId }?.person
                if (p != null) {
                    previousFolders[personId] = p.folderId
                    repository.setPersonFolder(personId, targetFolderId)
                }
            }
            folderIds.forEach { fId ->
                val peopleInFolder = personSummaries.value.filter { it.person.folderId == fId && !it.person.isArchived }
                peopleInFolder.forEach { s ->
                    previousFolders[s.person.id] = s.person.folderId
                    repository.setPersonFolder(s.person.id, targetFolderId)
                }
            }
            exitMultiSelectMode()
            hasPendingUndo.value = true
            hasPendingRedo.value = false
            pendingUndoAction = {
                viewModelScope.launch {
                    previousFolders.forEach { (pId, oldFId) ->
                        repository.setPersonFolder(pId, oldFId)
                    }
                    hasPendingUndo.value = false
                    hasPendingRedo.value = true
                }
            }
            pendingRedoAction = {
                viewModelScope.launch {
                    previousFolders.keys.forEach { personId ->
                        repository.setPersonFolder(personId, targetFolderId)
                    }
                    hasPendingRedo.value = false
                    hasPendingUndo.value = true
                }
            }
            val total = personIds.size + folderIds.size
            snackbarMessage.value = "Moved $total item(s) to folder"
        }
    }

    fun moveSelectedItemsToFolder(targetFolderId: Long) = moveSelectedPersonsToFolder(targetFolderId)

    fun copySelectedPersonsToFolder(targetFolderId: Long) {
        val personIds = selectedPersonIds.value.toList()
        val folderIds = selectedFolderIds.value.toList()
        viewModelScope.launch {
            val createdPersonIds = mutableListOf<Long>()
            val createdFolderIds = mutableListOf<Long>()

            // 1. Copy selected individual contacts
            personIds.forEach { pId ->
                val summary = personSummaries.value.find { it.person.id == pId }
                if (summary != null) {
                    val p = summary.person
                    val uniqueName = getUniquePersonCopyName(p.name)
                    val newPId = repository.addPerson(
                        name = uniqueName,
                        phone = p.phone ?: "",
                        address = p.address,
                        folderId = targetFolderId,
                        colorIndex = p.profileImgColorIndex
                    )
                    createdPersonIds.add(newPId)
                    summary.activeItems.forEach { d ->
                        repository.insertRawDebtItem(
                            DebtPaybackEntity(
                                personId = newPId,
                                amount = d.amount,
                                date = d.date,
                                isDebt = d.isDebt,
                                note = d.note,
                                currencyCode = d.currencyCode,
                                isPinned = d.isPinned,
                                isPinnedBottom = d.isPinnedBottom
                            )
                        )
                    }
                }
            }

            // 2. Copy selected folders with ALL contacts and ALL their debts & partial payments
            folderIds.forEach { fId ->
                val folder = allFolders.value.find { it.id == fId }
                if (folder != null) {
                    val uniqueFolderName = getUniqueFolderCopyName(folder.name)
                    val newFolderId = repository.createFolder(uniqueFolderName, folder.colorIndex, folder.iconIndex)
                    createdFolderIds.add(newFolderId)

                    val peopleInFolder = personSummaries.value.filter { it.person.folderId == fId && !it.person.isArchived }
                    peopleInFolder.forEach { summary ->
                        val p = summary.person
                        val uniquePersonName = getUniquePersonCopyName(p.name)
                        val newPId = repository.addPerson(
                            name = uniquePersonName,
                            phone = p.phone ?: "",
                            address = p.address,
                            folderId = newFolderId,
                            colorIndex = p.profileImgColorIndex
                        )
                        createdPersonIds.add(newPId)
                        summary.activeItems.forEach { d ->
                            repository.insertRawDebtItem(
                                DebtPaybackEntity(
                                    personId = newPId,
                                    amount = d.amount,
                                    date = d.date,
                                    isDebt = d.isDebt,
                                    note = d.note,
                                    currencyCode = d.currencyCode,
                                    isPinned = d.isPinned,
                                    isPinnedBottom = d.isPinnedBottom
                                )
                            )
                        }
                    }
                }
            }

            exitMultiSelectMode()
            hasPendingUndo.value = true
            hasPendingRedo.value = false
            pendingUndoAction = {
                viewModelScope.launch {
                    createdPersonIds.forEach { repository.moveToRecycleBin(it) }
                    createdFolderIds.forEach { repository.deleteFolder(it) }
                    hasPendingUndo.value = false
                    hasPendingRedo.value = true
                }
            }
            pendingRedoAction = {
                viewModelScope.launch {
                    createdPersonIds.forEach { repository.restorePersonFromRecycleBin(it) }
                    hasPendingRedo.value = false
                    hasPendingUndo.value = true
                }
            }
            val total = personIds.size + folderIds.size
            snackbarMessage.value = "Copied $total item(s) to destination"
        }
    }

    fun copySelectedItemsToFolder(targetFolderId: Long) = copySelectedPersonsToFolder(targetFolderId)

    fun setDefaultStartTab(tabIndex: Int) {
        ThemeHelper.setDefaultStartTab(getApplication(), tabIndex)
        defaultStartTab.value = tabIndex
        val name = when (tabIndex) {
            0 -> "Favorites"
            2 -> "Debts"
            else -> "People"
        }
        snackbarMessage.value = "Default tab set to $name"
    }

    // --- Pinning ---
    fun togglePersonPinned(personId: Long, currentPinned: Boolean) {
        viewModelScope.launch {
            repository.setPersonPinned(personId, !currentPinned)
            snackbarMessage.value = if (!currentPinned) "Contact pinned to top" else "Contact unpinned"
        }
    }

    fun setPersonPinned(personId: Long, isPinned: Boolean) {
        viewModelScope.launch {
            repository.setPersonPinned(personId, isPinned)
            snackbarMessage.value = if (isPinned) "Contact pinned to top" else "Contact unpinned"
        }
    }

    fun setPersonPinnedBottom(personId: Long, isPinnedBottom: Boolean) {
        viewModelScope.launch {
            repository.setPersonPinnedBottom(personId, isPinnedBottom)
            snackbarMessage.value = if (isPinnedBottom) "Contact pinned to bottom" else "Contact unpinned from bottom"
        }
    }

    fun unpinPerson(personId: Long) {
        viewModelScope.launch {
            repository.unpinPerson(personId)
            snackbarMessage.value = "Contact unpinned"
        }
    }

    fun togglePersonFavorite(personId: Long, currentFavorite: Boolean) {
        viewModelScope.launch {
            repository.setPersonFavorite(personId, !currentFavorite)
            snackbarMessage.value = if (!currentFavorite) "Added to favorites" else "Removed from favorites"
        }
    }

    fun toggleDebtPinned(debtId: Long, currentPinned: Boolean) {
        viewModelScope.launch {
            repository.setDebtPinned(debtId, !currentPinned)
            snackbarMessage.value = if (!currentPinned) "Debt pinned to top" else "Debt unpinned"
        }
    }

    fun setDebtPinned(debtId: Long, isPinned: Boolean) {
        viewModelScope.launch {
            repository.setDebtPinned(debtId, isPinned)
            snackbarMessage.value = if (isPinned) "Debt pinned to top" else "Debt unpinned"
        }
    }

    fun toggleDebtPinnedBottom(debtId: Long, currentPinnedBottom: Boolean) {
        viewModelScope.launch {
            repository.setDebtPinnedBottom(debtId, !currentPinnedBottom)
            snackbarMessage.value = if (!currentPinnedBottom) "Debt pinned to bottom" else "Debt unpinned from bottom"
        }
    }

    fun setDebtPinnedBottom(debtId: Long, isPinnedBottom: Boolean) {
        viewModelScope.launch {
            repository.setDebtPinnedBottom(debtId, isPinnedBottom)
            snackbarMessage.value = if (isPinnedBottom) "Debt pinned to bottom" else "Debt unpinned from bottom"
        }
    }

    fun unpinDebt(debtId: Long) {
        viewModelScope.launch {
            repository.unpinDebt(debtId)
            snackbarMessage.value = "Debt unpinned"
        }
    }

    fun toggleFolderPinned(folderId: Long, currentPinned: Boolean) {
        viewModelScope.launch {
            repository.setFolderPinned(folderId, !currentPinned)
            snackbarMessage.value = if (!currentPinned) "Folder pinned to top" else "Folder unpinned"
        }
    }

    fun setFolderPinned(folderId: Long, isPinned: Boolean) {
        viewModelScope.launch {
            repository.setFolderPinned(folderId, isPinned)
            snackbarMessage.value = if (isPinned) "Folder pinned to top" else "Folder unpinned"
        }
    }

    fun setFolderPinnedBottom(folderId: Long, isPinnedBottom: Boolean) {
        viewModelScope.launch {
            repository.setFolderPinnedBottom(folderId, isPinnedBottom)
            snackbarMessage.value = if (isPinnedBottom) "Folder pinned to bottom" else "Folder unpinned from bottom"
        }
    }

    fun unpinFolder(folderId: Long) {
        viewModelScope.launch {
            repository.unpinFolder(folderId)
            snackbarMessage.value = "Folder unpinned"
        }
    }

    fun restorePerson(personId: Long) {
        unarchivePerson(personId)
    }

    // --- Add Person without requiring debt ---
    fun addPerson(
        name: String,
        phone: String = "",
        address: String? = null,
        folderId: Long = currentFolderId.value ?: 0L,
        onComplete: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                val id = repository.addPerson(name, phone, address, folderId)
                snackbarMessage.value = "Contact added: ${PersonIntegrityHelper.cleanDisplayName(name)}"
                onComplete(id)
            } catch (e: Exception) {
                snackbarMessage.value = e.message ?: "Could not add contact"
            }
        }
    }

    fun updatePerson(person: PersonEntity, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                repository.updatePerson(person)
                snackbarMessage.value = "Contact updated"
                onComplete()
            } catch (e: Exception) {
                snackbarMessage.value = e.message ?: "Could not update contact"
            }
        }
    }

    // --- Soft Delete / Recycle Bin ---
    fun movePersonToRecycleBin(person: PersonEntity) {
        viewModelScope.launch {
            repository.moveToRecycleBin(person.id)
            hasPendingUndo.value = true
            hasPendingRedo.value = false
            pendingUndoAction = {
                viewModelScope.launch {
                    repository.restorePersonFromRecycleBin(person.id)
                    hasPendingUndo.value = false
                    hasPendingRedo.value = true
                    snackbarMessage.value = "Contact restored"
                }
            }
            pendingRedoAction = {
                viewModelScope.launch {
                    repository.moveToRecycleBin(person.id)
                    hasPendingRedo.value = false
                    hasPendingUndo.value = true
                    snackbarMessage.value = "Contact moved to Recycle Bin"
                }
            }
            snackbarMessage.value = "Contact moved to Recycle Bin"
        }
    }

    fun moveDebtToRecycleBin(item: DebtPaybackEntity) {
        viewModelScope.launch {
            repository.moveDebtToRecycleBin(item.id)
            hasPendingUndo.value = true
            hasPendingRedo.value = false
            pendingUndoAction = {
                viewModelScope.launch {
                    repository.restoreDebtFromRecycleBin(item.id)
                    hasPendingUndo.value = false
                    hasPendingRedo.value = true
                    snackbarMessage.value = "Entry restored"
                }
            }
            pendingRedoAction = {
                viewModelScope.launch {
                    repository.moveDebtToRecycleBin(item.id)
                    hasPendingRedo.value = false
                    hasPendingUndo.value = true
                    snackbarMessage.value = "Entry moved to Recycle Bin"
                }
            }
            snackbarMessage.value = "Entry moved to Recycle Bin"
        }
    }

    fun deleteDebtsByIds(ids: List<Long>, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            ids.forEach { id ->
                repository.moveDebtToRecycleBin(id)
            }
            hasPendingUndo.value = true
            hasPendingRedo.value = false
            pendingUndoAction = {
                viewModelScope.launch {
                    ids.forEach { id -> repository.restoreDebtFromRecycleBin(id) }
                    hasPendingUndo.value = false
                    hasPendingRedo.value = true
                    snackbarMessage.value = "Entries restored"
                }
            }
            pendingRedoAction = {
                viewModelScope.launch {
                    ids.forEach { id -> repository.moveDebtToRecycleBin(id) }
                    hasPendingRedo.value = false
                    hasPendingUndo.value = true
                    snackbarMessage.value = "${ids.size} entries moved to Recycle Bin"
                }
            }
            snackbarMessage.value = "${ids.size} entries moved to Recycle Bin"
            onComplete()
        }
    }

    fun deletePersonsByIds(ids: List<Long>, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            ids.forEach { id ->
                repository.moveToRecycleBin(id)
            }
            hasPendingUndo.value = true
            hasPendingRedo.value = false
            pendingUndoAction = {
                viewModelScope.launch {
                    ids.forEach { id -> repository.restorePersonFromRecycleBin(id) }
                    hasPendingUndo.value = false
                    hasPendingRedo.value = true
                    snackbarMessage.value = "Contacts restored"
                }
            }
            pendingRedoAction = {
                viewModelScope.launch {
                    ids.forEach { id -> repository.moveToRecycleBin(id) }
                    hasPendingRedo.value = false
                    hasPendingUndo.value = true
                    snackbarMessage.value = "${ids.size} contacts moved to Recycle Bin"
                }
            }
            snackbarMessage.value = "${ids.size} contacts moved to Recycle Bin"
            onComplete()
        }
    }

    fun restorePersonFromRecycleBin(personId: Long) {
        viewModelScope.launch {
            repository.restorePersonFromRecycleBin(personId)
            snackbarMessage.value = "Contact restored"
        }
    }

    fun restoreDebtFromRecycleBin(debtId: Long) {
        viewModelScope.launch {
            repository.restoreDebtFromRecycleBin(debtId)
            snackbarMessage.value = "Entry restored"
        }
    }

    fun deletePersonPermanently(personId: Long) {
        viewModelScope.launch {
            repository.deletePersonPermanently(personId)
            snackbarMessage.value = "Contact permanently deleted"
        }
    }

    fun deleteDebtPermanently(debtId: Long) {
        viewModelScope.launch {
            repository.deleteDebtPermanently(debtId)
            snackbarMessage.value = "Entry permanently deleted"
        }
    }

    fun emptyRecycleBin() {
        viewModelScope.launch {
            repository.emptyRecycleBin()
            snackbarMessage.value = "Recycle bin emptied"
        }
    }

    fun restoreAllFromRecycleBin() {
        viewModelScope.launch {
            repository.restoreAllFromRecycleBin()
            snackbarMessage.value = "All items restored"
        }
    }

    fun restoreMultiplePersonsFromRecycleBin(personIds: List<Long>) {
        if (personIds.isEmpty()) return
        viewModelScope.launch {
            repository.restoreMultiplePersonsFromRecycleBin(personIds)
            snackbarMessage.value = "${personIds.size} contact(s) restored"
        }
    }

    fun restoreMultipleDebtsFromRecycleBin(debtIds: List<Long>) {
        if (debtIds.isEmpty()) return
        viewModelScope.launch {
            repository.restoreMultipleDebtsFromRecycleBin(debtIds)
            snackbarMessage.value = "${debtIds.size} entry/entries restored"
        }
    }

    fun deleteMultiplePersonsPermanently(personIds: List<Long>) {
        if (personIds.isEmpty()) return
        viewModelScope.launch {
            repository.deleteMultiplePersonsPermanently(personIds)
            snackbarMessage.value = "${personIds.size} contact(s) permanently deleted"
        }
    }

    fun deleteMultipleDebtsPermanently(debtIds: List<Long>) {
        if (debtIds.isEmpty()) return
        viewModelScope.launch {
            repository.deleteMultipleDebtsPermanently(debtIds)
            snackbarMessage.value = "${debtIds.size} entry/entries permanently deleted"
        }
    }

    fun undo() {
        val action = pendingUndoAction
        if (action != null) {
            action.invoke()
            pendingUndoAction = null
            hasPendingUndo.value = false
            snackbarMessage.value = "Action undone"
        }
    }

    fun dismissUndo() {
        pendingUndoAction = null
        hasPendingUndo.value = false
        snackbarMessage.value = "Undo dismissed"
    }

    fun redo() {
        val action = pendingRedoAction
        if (action != null) {
            action.invoke()
            pendingRedoAction = null
            hasPendingRedo.value = false
            snackbarMessage.value = "Action redone"
        }
    }

    // --- Add Debt / Payment with currency and recurrence support ---
    fun addDebt(
        personId: Long,
        amount: Double,
        isIOwe: Boolean,
        note: String?,
        date: Long = System.currentTimeMillis(),
        currencyCode: String? = null,
        isRecurring: Boolean = false,
        recurrenceInterval: String? = null,
        recurrenceEndType: String? = null,
        recurrenceEndDate: Long? = null,
        recurrenceMaxCount: Int? = null,
        folderId: Long = 0L,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.addDebt(
                personId = personId,
                amount = amount,
                isIOwe = isIOwe,
                note = note,
                date = date,
                currencyCode = currencyCode,
                isRecurring = isRecurring,
                recurrenceInterval = recurrenceInterval,
                recurrenceEndType = recurrenceEndType,
                recurrenceEndDate = recurrenceEndDate,
                recurrenceMaxCount = recurrenceMaxCount,
                folderId = folderId
            )
            snackbarMessage.value = if (isRecurring) "Recurring debt scheduled" else "Debt recorded"
            onComplete()
        }
    }

    fun isLatestRecurringWithFutureEvents(item: DebtPaybackEntity): Boolean {
        if (!item.isRecurring) return false
        if (item.isRecurrenceActive) return true
        val seriesId = item.recurrenceSeriesId ?: item.id
        val personRecurring = allItems.value.filter {
            !it.isDeleted && it.personId == item.personId && it.isRecurring
        }
        val matchingSeries = personRecurring.filter {
            (it.recurrenceSeriesId ?: it.id) == seriesId ||
                (item.recurrenceSeriesId == null && it.recurrenceSeriesId == null &&
                    ((item.note != null && it.note == item.note) ||
                        (item.note == null && it.recurrenceInterval == item.recurrenceInterval) ||
                        it.id == item.id))
        }
        val latest = matchingSeries.maxWithOrNull(compareBy<DebtPaybackEntity> { it.date }.thenBy { it.id })
        val seriesHasActive = matchingSeries.any { it.isRecurrenceActive }
        return seriesHasActive && (latest == null || latest.id == item.id)
    }

    fun deleteRecurringDebtWithStopOption(item: DebtPaybackEntity, stopFutureEvents: Boolean) {
        deleteDebtsWithStopOption(listOf(item.id), stopFutureEvents)
    }

    fun deleteDebtsWithStopOption(
        debtIds: List<Long>,
        stopFutureEvents: Boolean,
        folderIds: List<Long> = emptyList(),
        personIds: List<Long> = emptyList(),
        onComplete: () -> Unit = {}
    ) {
        if (debtIds.isEmpty() && folderIds.isEmpty() && personIds.isEmpty()) return
        viewModelScope.launch {
            val allActive = allItems.value
            val selectedDebts = debtIds.mapNotNull { id -> allActive.find { it.id == id } }
            val hadActiveRecurring = selectedDebts.any { it.isRecurring && it.isRecurrenceActive }
            val idsToStop = if (stopFutureEvents && selectedDebts.isNotEmpty()) {
                selectedDebts.flatMap { item ->
                    if (!item.isRecurring) emptyList()
                    else {
                        val seriesId = item.recurrenceSeriesId ?: item.id
                        allActive.filter {
                            !it.isDeleted &&
                                it.personId == item.personId &&
                                it.isRecurring &&
                                it.isRecurrenceActive &&
                                ((it.recurrenceSeriesId ?: it.id) == seriesId ||
                                    (item.recurrenceSeriesId == null && it.recurrenceSeriesId == null &&
                                        (it.id == item.id ||
                                            (item.note != null && it.note == item.note) ||
                                            (item.note == null && it.recurrenceInterval == item.recurrenceInterval))))
                        }.map { it.id }
                    }
                }.distinct()
            } else emptyList()

            if (idsToStop.isNotEmpty()) {
                repository.setMultipleRecurrenceActive(idsToStop, false)
            }
            if (personIds.isNotEmpty()) {
                repository.moveMultiplePersonsToRecycleBin(personIds)
            }
            if (debtIds.isNotEmpty()) {
                repository.moveMultipleDebtsToRecycleBin(debtIds)
            }
            folderIds.forEach { repository.deleteFolder(it) }

            hasPendingUndo.value = true
            hasPendingRedo.value = false
            pendingUndoAction = {
                viewModelScope.launch {
                    if (personIds.isNotEmpty()) repository.restoreMultiplePersonsFromRecycleBin(personIds)
                    if (debtIds.isNotEmpty()) repository.restoreMultipleDebtsFromRecycleBin(debtIds)
                    if (idsToStop.isNotEmpty()) repository.setMultipleRecurrenceActive(idsToStop, true)
                    hasPendingUndo.value = false
                    hasPendingRedo.value = true
                    snackbarMessage.value = "Deleted item(s) restored"
                }
            }
            pendingRedoAction = {
                viewModelScope.launch {
                    if (idsToStop.isNotEmpty()) repository.setMultipleRecurrenceActive(idsToStop, false)
                    if (personIds.isNotEmpty()) repository.moveMultiplePersonsToRecycleBin(personIds)
                    if (debtIds.isNotEmpty()) repository.moveMultipleDebtsToRecycleBin(debtIds)
                    hasPendingRedo.value = false
                    hasPendingUndo.value = true
                }
            }
            val total = folderIds.size + personIds.size + debtIds.size
            snackbarMessage.value = when {
                idsToStop.isNotEmpty() -> "Moved $total item(s) to Recycle Bin & stopped future recurring events"
                hadActiveRecurring -> "Moved $total item(s) to Recycle Bin (future recurring kept active)"
                else -> "Moved $total item(s) to Recycle Bin"
            }
            onComplete()
        }
    }

    fun stopRecurring(debtId: Long) {
        viewModelScope.launch {
            repository.setRecurrenceActive(debtId, false)
            hasPendingUndo.value = true
            hasPendingRedo.value = false
            pendingUndoAction = {
                viewModelScope.launch {
                    repository.setRecurrenceActive(debtId, true)
                    hasPendingUndo.value = false
                    hasPendingRedo.value = true
                    snackbarMessage.value = "Recurring payments resumed for this debt"
                }
            }
            pendingRedoAction = {
                viewModelScope.launch {
                    repository.setRecurrenceActive(debtId, false)
                    hasPendingRedo.value = false
                    hasPendingUndo.value = true
                    snackbarMessage.value = "Recurring payments stopped for this debt"
                }
            }
            snackbarMessage.value = "Recurring payments stopped for this debt"
        }
    }

    fun resumeRecurring(debtId: Long) {
        viewModelScope.launch {
            repository.setRecurrenceActive(debtId, true)
            hasPendingUndo.value = true
            hasPendingRedo.value = false
            pendingUndoAction = {
                viewModelScope.launch {
                    repository.setRecurrenceActive(debtId, false)
                    hasPendingUndo.value = false
                    hasPendingRedo.value = true
                    snackbarMessage.value = "Recurring payments stopped for this debt"
                }
            }
            pendingRedoAction = {
                viewModelScope.launch {
                    repository.setRecurrenceActive(debtId, true)
                    hasPendingRedo.value = false
                    hasPendingUndo.value = true
                    snackbarMessage.value = "Recurring payments resumed for this debt"
                }
            }
            snackbarMessage.value = "Recurring payments resumed for this debt"
        }
    }

    fun stopMultipleRecurring(debtIds: List<Long>) {
        if (debtIds.isEmpty()) return
        viewModelScope.launch {
            repository.setMultipleRecurrenceActive(debtIds, false)
            hasPendingUndo.value = true
            hasPendingRedo.value = false
            pendingUndoAction = {
                viewModelScope.launch {
                    repository.setMultipleRecurrenceActive(debtIds, true)
                    hasPendingUndo.value = false
                    hasPendingRedo.value = true
                    snackbarMessage.value = "Recurrence restored for ${debtIds.size} item(s)"
                }
            }
            pendingRedoAction = {
                viewModelScope.launch {
                    repository.setMultipleRecurrenceActive(debtIds, false)
                    hasPendingRedo.value = false
                    hasPendingUndo.value = true
                    snackbarMessage.value = "Stopped recurrence for ${debtIds.size} item(s)"
                }
            }
            snackbarMessage.value = "Stopped recurrence for ${debtIds.size} item(s)"
            exitMultiSelectMode()
        }
    }

    // --- Tab 2 (Debts) Multi-Select Operations ---
    fun toggleSelectDebt(debtId: Long) {
        val current = tab2SelectedDebts.value.toMutableSet()
        if (current.contains(debtId)) {
            current.remove(debtId)
            if (current.isEmpty()) isMultiSelectMode.value = false
        } else {
            current.add(debtId)
            isMultiSelectMode.value = true
        }
        tab2SelectedDebts.value = current
    }

    fun selectAllDebts(visibleDebtIds: List<Long>) {
        val current = tab2SelectedDebts.value
        val all = visibleDebtIds.toSet()
        if (current.containsAll(all) && current.isNotEmpty()) {
            tab2SelectedDebts.value = emptySet()
            isMultiSelectMode.value = false
        } else {
            tab2SelectedDebts.value = all
            isMultiSelectMode.value = all.isNotEmpty()
        }
    }

    fun deleteSelectedDebts() {
        val ids = tab2SelectedDebts.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.moveMultipleDebtsToRecycleBin(ids)
            hasPendingUndo.value = true
            hasPendingRedo.value = false
            pendingUndoAction = {
                viewModelScope.launch {
                    ids.forEach { id -> repository.restoreDebtFromRecycleBin(id) }
                    hasPendingUndo.value = false
                    hasPendingRedo.value = true
                    snackbarMessage.value = "Restored ${ids.size} debt(s)"
                }
            }
            pendingRedoAction = {
                viewModelScope.launch {
                    repository.moveMultipleDebtsToRecycleBin(ids)
                    hasPendingRedo.value = false
                    hasPendingUndo.value = true
                    snackbarMessage.value = "Moved ${ids.size} debt(s) to Recycle Bin"
                }
            }
            snackbarMessage.value = "Moved ${ids.size} debt(s) to Recycle Bin"
            tab2SelectedDebts.value = emptySet()
            isMultiSelectMode.value = false
        }
    }

    fun stopSelectedDebtsRecurrence() {
        val ids = tab2SelectedDebts.value.toList()
        if (ids.isEmpty()) return
        stopMultipleRecurring(ids)
    }

    // --- Explicit-ID Batch Operations (used by AdvancedSearchScreen multi-select) ---
    fun batchMoveContactsAndFolders(personIds: List<Long>, folderIds: List<Long>, targetFolderId: Long) {
        if (personIds.isEmpty() && folderIds.isEmpty()) return
        viewModelScope.launch {
            val previousFolders = mutableMapOf<Long, Long>()
            personIds.forEach { personId ->
                val p = personSummaries.value.find { it.person.id == personId }?.person
                if (p != null) {
                    previousFolders[personId] = p.folderId
                    repository.setPersonFolder(personId, targetFolderId)
                }
            }
            folderIds.forEach { fId ->
                val peopleInFolder = personSummaries.value.filter { it.person.folderId == fId && !it.person.isArchived }
                peopleInFolder.forEach { s ->
                    previousFolders[s.person.id] = s.person.folderId
                    repository.setPersonFolder(s.person.id, targetFolderId)
                }
            }
            hasPendingUndo.value = true
            hasPendingRedo.value = false
            pendingUndoAction = {
                viewModelScope.launch {
                    previousFolders.forEach { (pId, oldFId) -> repository.setPersonFolder(pId, oldFId) }
                    hasPendingUndo.value = false
                    hasPendingRedo.value = true
                }
            }
            pendingRedoAction = {
                viewModelScope.launch {
                    previousFolders.keys.forEach { pId -> repository.setPersonFolder(pId, targetFolderId) }
                    hasPendingRedo.value = false
                    hasPendingUndo.value = true
                }
            }
            snackbarMessage.value = "Moved ${personIds.size + folderIds.size} item(s) to folder"
        }
    }

    fun batchCopyContactsAndFolders(personIds: List<Long>, folderIds: List<Long>, targetFolderId: Long) {
        if (personIds.isEmpty() && folderIds.isEmpty()) return
        viewModelScope.launch {
            val createdPersonIds = mutableListOf<Long>()
            val createdFolderIds = mutableListOf<Long>()
            personIds.forEach { pId ->
                val summary = personSummaries.value.find { it.person.id == pId }
                if (summary != null) {
                    val p = summary.person
                    val uniqueName = getUniquePersonCopyName(p.name)
                    val newPId = repository.addPerson(
                        name = uniqueName,
                        phone = p.phone ?: "",
                        address = p.address,
                        folderId = targetFolderId,
                        colorIndex = p.profileImgColorIndex
                    )
                    createdPersonIds.add(newPId)
                    summary.activeItems.forEach { d ->
                        repository.insertRawDebtItem(
                            DebtPaybackEntity(
                                personId = newPId,
                                amount = d.amount,
                                date = d.date,
                                isDebt = d.isDebt,
                                note = d.note,
                                currencyCode = d.currencyCode,
                                isPinned = d.isPinned,
                                isPinnedBottom = d.isPinnedBottom
                            )
                        )
                    }
                }
            }
            folderIds.forEach { fId ->
                val folder = allFolders.value.find { it.id == fId }
                if (folder != null) {
                    val uniqueFolderName = getUniqueFolderCopyName(folder.name)
                    val newFolderId = repository.createFolder(uniqueFolderName, folder.colorIndex, folder.iconIndex)
                    createdFolderIds.add(newFolderId)
                    val peopleInFolder = personSummaries.value.filter { it.person.folderId == fId && !it.person.isArchived }
                    peopleInFolder.forEach { summary ->
                        val p = summary.person
                        val uniquePersonName = getUniquePersonCopyName(p.name)
                        val newPId = repository.addPerson(
                            name = uniquePersonName,
                            phone = p.phone ?: "",
                            address = p.address,
                            folderId = newFolderId,
                            colorIndex = p.profileImgColorIndex
                        )
                        createdPersonIds.add(newPId)
                        summary.activeItems.forEach { d ->
                            repository.insertRawDebtItem(
                                DebtPaybackEntity(
                                    personId = newPId,
                                    amount = d.amount,
                                    date = d.date,
                                    isDebt = d.isDebt,
                                    note = d.note,
                                    currencyCode = d.currencyCode,
                                    isPinned = d.isPinned,
                                    isPinnedBottom = d.isPinnedBottom
                                )
                            )
                        }
                    }
                }
            }
            hasPendingUndo.value = true
            hasPendingRedo.value = false
            pendingUndoAction = {
                viewModelScope.launch {
                    createdPersonIds.forEach { repository.moveToRecycleBin(it) }
                    createdFolderIds.forEach { repository.deleteFolder(it) }
                    hasPendingUndo.value = false
                    hasPendingRedo.value = true
                }
            }
            pendingRedoAction = {
                viewModelScope.launch {
                    createdPersonIds.forEach { repository.restorePersonFromRecycleBin(it) }
                    hasPendingRedo.value = false
                    hasPendingUndo.value = true
                }
            }
            snackbarMessage.value = "Copied ${personIds.size + folderIds.size} item(s)"
        }
    }

    fun batchSetPinnedContactsAndFolders(personIds: List<Long>, folderIds: List<Long>, pinned: Boolean) {
        if (personIds.isEmpty() && folderIds.isEmpty()) return
        viewModelScope.launch {
            personIds.forEach { repository.setPersonPinned(it, pinned) }
            folderIds.forEach { repository.setFolderPinned(it, pinned) }
            hasPendingUndo.value = true
            hasPendingRedo.value = false
            pendingUndoAction = {
                viewModelScope.launch {
                    personIds.forEach { repository.setPersonPinned(it, !pinned) }
                    folderIds.forEach { repository.setFolderPinned(it, !pinned) }
                    hasPendingUndo.value = false
                    hasPendingRedo.value = true
                }
            }
            pendingRedoAction = {
                viewModelScope.launch {
                    personIds.forEach { repository.setPersonPinned(it, pinned) }
                    folderIds.forEach { repository.setFolderPinned(it, pinned) }
                    hasPendingRedo.value = false
                    hasPendingUndo.value = true
                }
            }
            val label = if (pinned) "Pinned" else "Unpinned"
            snackbarMessage.value = "$label ${personIds.size + folderIds.size} item(s)"
        }
    }

    fun batchSetPinnedBottomContactsAndFolders(personIds: List<Long>, folderIds: List<Long>, pinnedBottom: Boolean) {
        if (personIds.isEmpty() && folderIds.isEmpty()) return
        viewModelScope.launch {
            personIds.forEach { repository.setPersonPinnedBottom(it, pinnedBottom) }
            folderIds.forEach { repository.setFolderPinnedBottom(it, pinnedBottom) }
            hasPendingUndo.value = true
            hasPendingRedo.value = false
            pendingUndoAction = {
                viewModelScope.launch {
                    personIds.forEach { repository.setPersonPinnedBottom(it, !pinnedBottom) }
                    folderIds.forEach { repository.setFolderPinnedBottom(it, !pinnedBottom) }
                    hasPendingUndo.value = false
                    hasPendingRedo.value = true
                }
            }
            pendingRedoAction = {
                viewModelScope.launch {
                    personIds.forEach { repository.setPersonPinnedBottom(it, pinnedBottom) }
                    folderIds.forEach { repository.setFolderPinnedBottom(it, pinnedBottom) }
                    hasPendingRedo.value = false
                    hasPendingUndo.value = true
                }
            }
            val label = if (pinnedBottom) "Pinned to bottom" else "Unpinned"
            snackbarMessage.value = "$label ${personIds.size + folderIds.size} item(s)"
        }
    }

    fun batchUnpinContactsAndFolders(personIds: List<Long>, folderIds: List<Long>) {
        if (personIds.isEmpty() && folderIds.isEmpty()) return
        viewModelScope.launch {
            personIds.forEach { repository.unpinPerson(it) }
            folderIds.forEach { repository.unpinFolder(it) }
            snackbarMessage.value = "Unpinned ${personIds.size + folderIds.size} item(s)"
        }
    }

    fun batchSetFavoriteContacts(personIds: List<Long>, favorite: Boolean) {
        if (personIds.isEmpty()) return
        viewModelScope.launch {
            personIds.forEach { repository.setPersonFavorite(it, favorite) }
            hasPendingUndo.value = true
            hasPendingRedo.value = false
            pendingUndoAction = {
                viewModelScope.launch {
                    personIds.forEach { repository.setPersonFavorite(it, !favorite) }
                    hasPendingUndo.value = false
                    hasPendingRedo.value = true
                }
            }
            pendingRedoAction = {
                viewModelScope.launch {
                    personIds.forEach { repository.setPersonFavorite(it, favorite) }
                    hasPendingRedo.value = false
                    hasPendingUndo.value = true
                }
            }
            snackbarMessage.value = if (favorite) "Added ${personIds.size} contact(s) to Favorites" else "Removed ${personIds.size} contact(s) from Favorites"
        }
    }

    fun batchArchiveContactsAndFolders(personIds: List<Long>, folderIds: List<Long>) {
        if (personIds.isEmpty() && folderIds.isEmpty()) return
        viewModelScope.launch {
            if (personIds.isNotEmpty()) repository.setMultiplePersonsArchived(personIds, true)
            folderIds.forEach { repository.setFolderArchived(it, true) }
            hasPendingUndo.value = true
            hasPendingRedo.value = false
            pendingUndoAction = {
                viewModelScope.launch {
                    if (personIds.isNotEmpty()) repository.setMultiplePersonsArchived(personIds, false)
                    folderIds.forEach { repository.setFolderArchived(it, false) }
                    hasPendingUndo.value = false
                    hasPendingRedo.value = true
                }
            }
            pendingRedoAction = {
                viewModelScope.launch {
                    if (personIds.isNotEmpty()) repository.setMultiplePersonsArchived(personIds, true)
                    folderIds.forEach { repository.setFolderArchived(it, true) }
                    hasPendingRedo.value = false
                    hasPendingUndo.value = true
                }
            }
            snackbarMessage.value = "Archived ${personIds.size + folderIds.size} item(s)"
        }
    }

    fun batchMoveDebtsToPerson(debtIds: List<Long>, targetPersonId: Long) {
        if (debtIds.isEmpty()) return
        viewModelScope.launch {
            val previousPersonIds = mutableMapOf<Long, Long>()
            val targetName = personSummaries.value.find { it.person.id == targetPersonId }?.person?.name ?: "contact"
            debtIds.forEach { id ->
                val d = repository.getDebtById(id)
                if (d != null) {
                    previousPersonIds[id] = d.personId
                    repository.updateDebt(d.copy(personId = targetPersonId))
                }
            }
            hasPendingUndo.value = true
            hasPendingRedo.value = false
            pendingUndoAction = {
                viewModelScope.launch {
                    previousPersonIds.forEach { (dId, oldPId) ->
                        repository.getDebtById(dId)?.let { repository.updateDebt(it.copy(personId = oldPId)) }
                    }
                    hasPendingUndo.value = false
                    hasPendingRedo.value = true
                }
            }
            pendingRedoAction = {
                viewModelScope.launch {
                    previousPersonIds.keys.forEach { dId ->
                        repository.getDebtById(dId)?.let { repository.updateDebt(it.copy(personId = targetPersonId)) }
                    }
                    hasPendingRedo.value = false
                    hasPendingUndo.value = true
                }
            }
            snackbarMessage.value = "Moved ${debtIds.size} debt(s) to $targetName"
        }
    }

    fun batchCopyDebtsToPerson(debtIds: List<Long>, targetPersonId: Long) {
        if (debtIds.isEmpty()) return
        viewModelScope.launch {
            val createdDebtIds = mutableListOf<Long>()
            val targetName = personSummaries.value.find { it.person.id == targetPersonId }?.person?.name ?: "contact"
            debtIds.forEach { id ->
                val d = repository.getDebtById(id)
                if (d != null) {
                    val newId = repository.insertRawDebtItem(
                        DebtPaybackEntity(
                            personId = targetPersonId,
                            amount = d.amount,
                            date = d.date,
                            isDebt = d.isDebt,
                            note = d.note,
                            currencyCode = d.currencyCode,
                            isPinned = d.isPinned,
                            isPinnedBottom = d.isPinnedBottom
                        )
                    )
                    createdDebtIds.add(newId)
                }
            }
            hasPendingUndo.value = true
            hasPendingRedo.value = false
            pendingUndoAction = {
                viewModelScope.launch {
                    if (createdDebtIds.isNotEmpty()) repository.moveMultipleDebtsToRecycleBin(createdDebtIds)
                    hasPendingUndo.value = false
                    hasPendingRedo.value = true
                }
            }
            pendingRedoAction = {
                viewModelScope.launch {
                    if (createdDebtIds.isNotEmpty()) repository.restoreMultipleDebtsFromRecycleBin(createdDebtIds)
                    hasPendingRedo.value = false
                    hasPendingUndo.value = true
                }
            }
            snackbarMessage.value = "Copied ${createdDebtIds.size} debt(s) to $targetName"
        }
    }

    fun batchSetDebtsPinned(debtIds: List<Long>, pinned: Boolean) {
        if (debtIds.isEmpty()) return
        viewModelScope.launch {
            debtIds.forEach { repository.setDebtPinned(it, pinned) }
            hasPendingUndo.value = true
            hasPendingRedo.value = false
            pendingUndoAction = {
                viewModelScope.launch {
                    debtIds.forEach { repository.setDebtPinned(it, !pinned) }
                    hasPendingUndo.value = false
                    hasPendingRedo.value = true
                }
            }
            pendingRedoAction = {
                viewModelScope.launch {
                    debtIds.forEach { repository.setDebtPinned(it, pinned) }
                    hasPendingRedo.value = false
                    hasPendingUndo.value = true
                }
            }
            snackbarMessage.value = if (pinned) "Pinned ${debtIds.size} debt(s) to top" else "Unpinned ${debtIds.size} debt(s)"
        }
    }

    fun batchSetDebtsPinnedBottom(debtIds: List<Long>, pinnedBottom: Boolean) {
        if (debtIds.isEmpty()) return
        viewModelScope.launch {
            debtIds.forEach { repository.setDebtPinnedBottom(it, pinnedBottom) }
            hasPendingUndo.value = true
            hasPendingRedo.value = false
            pendingUndoAction = {
                viewModelScope.launch {
                    debtIds.forEach { repository.setDebtPinnedBottom(it, !pinnedBottom) }
                    hasPendingUndo.value = false
                    hasPendingRedo.value = true
                }
            }
            pendingRedoAction = {
                viewModelScope.launch {
                    debtIds.forEach { repository.setDebtPinnedBottom(it, pinnedBottom) }
                    hasPendingRedo.value = false
                    hasPendingUndo.value = true
                }
            }
            snackbarMessage.value = if (pinnedBottom) "Pinned ${debtIds.size} debt(s) to bottom" else "Unpinned ${debtIds.size} debt(s) from bottom"
        }
    }

    fun batchUnpinDebts(debtIds: List<Long>) {
        if (debtIds.isEmpty()) return
        viewModelScope.launch {
            debtIds.forEach { repository.unpinDebt(it) }
            snackbarMessage.value = "Unpinned ${debtIds.size} debt(s)"
        }
    }

    fun batchDeleteMixedSelection(folderIds: List<Long>, personIds: List<Long>, debtIds: List<Long>) {
        if (folderIds.isEmpty() && personIds.isEmpty() && debtIds.isEmpty()) return
        viewModelScope.launch {
            if (personIds.isNotEmpty()) repository.moveMultiplePersonsToRecycleBin(personIds)
            if (debtIds.isNotEmpty()) repository.moveMultipleDebtsToRecycleBin(debtIds)
            folderIds.forEach { repository.deleteFolder(it) }
            hasPendingUndo.value = true
            hasPendingRedo.value = false
            pendingUndoAction = {
                viewModelScope.launch {
                    if (personIds.isNotEmpty()) repository.restoreMultiplePersonsFromRecycleBin(personIds)
                    if (debtIds.isNotEmpty()) repository.restoreMultipleDebtsFromRecycleBin(debtIds)
                    hasPendingUndo.value = false
                    hasPendingRedo.value = true
                }
            }
            pendingRedoAction = {
                viewModelScope.launch {
                    if (personIds.isNotEmpty()) repository.moveMultiplePersonsToRecycleBin(personIds)
                    if (debtIds.isNotEmpty()) repository.moveMultipleDebtsToRecycleBin(debtIds)
                    hasPendingRedo.value = false
                    hasPendingUndo.value = true
                }
            }
            val total = folderIds.size + personIds.size + debtIds.size
            snackbarMessage.value = "Deleted $total item(s)"
        }
    }

    fun addPayment(
        personId: Long,
        amount: Double,
        note: String = "Payment",
        date: Long = System.currentTimeMillis(),
        currencyCode: String? = null,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.addPayment(personId, amount, note, date, currencyCode)
            snackbarMessage.value = "Payment recorded"
            onComplete()
        }
    }

    fun updateDebt(
        item: DebtPaybackEntity,
        clearRecurrenceSeries: Boolean = false,
        preservePastEntrySeries: Boolean = false,
        onComplete: (com.example.data.repository.UpdateDebtResult) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.updateDebt(
                item = item,
                clearRecurrenceSeries = clearRecurrenceSeries,
                preservePastEntrySeries = preservePastEntrySeries
            )
            snackbarMessage.value = when {
                result.recurrenceCleared -> "Recurring removed — all entries are now regular debts"
                result.recurringMovedToLatest -> "Updated — the latest entry is now the recurring one"
                else -> "Entry updated"
            }
            onComplete(result)
        }
    }

    fun settleAll(personId: Long) {
        viewModelScope.launch {
            repository.settleAll(personId)
            snackbarMessage.value = "Settlement entry added"
        }
    }

    fun separatePayments(personId: Long) {
        viewModelScope.launch {
            repository.separatePaymentsToNormalEntries(personId)
            snackbarMessage.value = "Payments separated to individual entries"
        }
    }

    fun resolveContactFromUri(uri: Uri): PickedContactData? {
        return repository.resolveContactFromUri(uri)
    }

    fun queryAllDeviceContacts(): List<Pair<String, String>> {
        return repository.queryAllDeviceContacts()
    }

    fun updateAvatar(personId: Long, colorIndex: Int, customInitials: String?) {
        viewModelScope.launch {
            repository.updateAvatar(personId, colorIndex, customInitials)
            snackbarMessage.value = "Avatar updated"
        }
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

    // --- PDF Exports with Language Selection (English / Arabic) ---
    fun exportPdfForPerson(
        person: PersonEntity,
        items: List<DebtPaybackEntity>,
        isDetailed: Boolean = true,
        language: String = "en"
    ) {
        viewModelScope.launch {
            try {
                val pdfFile = PdfStatementGenerator.generateContactStatementPdf(
                    context = getApplication(),
                    person = person,
                    items = items,
                    currency = currency.value,
                    isDetailed = isDetailed,
                    language = language
                )
                PdfStatementGenerator.sharePdfFile(getApplication(), pdfFile)
            } catch (e: Exception) {
                snackbarMessage.value = "Error creating PDF: ${e.message}"
            }
        }
    }

    fun exportAllPeoplePdf(isDetailed: Boolean = true, language: String = "en") {
        viewModelScope.launch {
            try {
                val pdfFile = PdfStatementGenerator.generateAllPeopleReportPdf(
                    context = getApplication(),
                    summaries = personSummaries.value,
                    currency = currency.value,
                    isDetailed = isDetailed,
                    language = language
                )
                PdfStatementGenerator.sharePdfFile(getApplication(), pdfFile)
            } catch (e: Exception) {
                snackbarMessage.value = "Error creating PDF: ${e.message}"
            }
        }
    }

    // --- Local & WebDAV Cloud Backups ---
    fun refreshBackups() {
        viewModelScope.launch {
            val app = getApplication<Application>()
            localBackups.value = SqliteBackupHelper.getLocalBackups(app)
            recycledLocalBackups.value = SqliteBackupHelper.getRecycledLocalBackups(app)
            lastLocalBackupTime.value = ThemeHelper.getLastLocalBackupTimeString(app)
            lastWebDavSyncTime.value = WebDavSyncHelper.getLastSyncTimeString(app)
            lastWebDavSyncStatus.value = WebDavSyncHelper.getLastSyncStatus(app)
            isSyncOver24Hours.value = ThemeHelper.isSyncOver24Hours(app)
            currentBackupFolderDisplay.value = SqliteBackupHelper.getDisplayFolderPath(app)
            maxRetainedBackups.value = ThemeHelper.getMaxRetainedBackups(app)
            backupRecycleBinDays.value = ThemeHelper.getBackupRecycleBinDays(app)
            backupRecycleDailyLimitEnabled.value = ThemeHelper.isBackupRecycleDailyLimitEnabled(app)
            backupRecycleMaxPerDay.value = ThemeHelper.getBackupRecycleMaxPerDay(app)
            cloudBackups.value = GoogleDriveSyncHelper.getCloudBackups(app)
            lastDriveSyncTime.value = GoogleDriveSyncHelper.getLastSyncTimeString(app)
            relativeSyncDuration.value = GoogleDriveSyncHelper.getRelativeSyncDuration(app)
            syncStatus.value = GoogleDriveSyncHelper.getSyncStatus(app)
        }
    }

    fun refreshRecycledBackups(includeRemote: Boolean = true) {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            recycledLocalBackups.value = SqliteBackupHelper.getRecycledLocalBackups(app)
            if (includeRemote && WebDavSyncHelper.isWebDavEnabled(app)) {
                isLoadingRecycledRemote.value = true
                try {
                    val res = WebDavSyncHelper.listRecycledRemoteBackups(app)
                    res.onSuccess { list ->
                        recycledRemoteBackups.value = list
                    }.onFailure { err ->
                        snackbarMessage.value = "WebDAV recycle bin error: ${err.message}"
                    }
                } finally {
                    isLoadingRecycledRemote.value = false
                }
            } else if (!WebDavSyncHelper.isWebDavEnabled(app)) {
                recycledRemoteBackups.value = emptyList()
            }
        }
    }

    fun restoreRecycledLocalBackup(info: com.example.util.RecycledBackupInfo) {
        viewModelScope.launch(Dispatchers.IO) {
            val ok = SqliteBackupHelper.restoreRecycledLocalBackup(getApplication(), info)
            refreshBackups()
            snackbarMessage.value = if (ok) "Restored ${info.originalName} to backups" else "Could not restore ${info.originalName}"
        }
    }

    fun deleteRecycledLocalBackup(info: com.example.util.RecycledBackupInfo) {
        viewModelScope.launch(Dispatchers.IO) {
            val ok = SqliteBackupHelper.deleteRecycledLocalBackupPermanently(getApplication(), info)
            refreshBackups()
            snackbarMessage.value = if (ok) "Permanently deleted ${info.originalName}" else "Could not delete ${info.originalName}"
        }
    }

    fun emptyLocalBackupRecycleBin() {
        viewModelScope.launch(Dispatchers.IO) {
            val count = SqliteBackupHelper.emptyLocalBackupRecycleBin(getApplication())
            refreshBackups()
            snackbarMessage.value = "Emptied $count local recycled backup(s)"
        }
    }

    fun restoreRecycledRemoteBackup(info: com.example.util.RecycledBackupInfo) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = WebDavSyncHelper.restoreRecycledRemoteBackup(getApplication(), info)
            res.onSuccess { msg ->
                snackbarMessage.value = msg
            }.onFailure { err ->
                snackbarMessage.value = "WebDAV restore error: ${err.message}"
            }
            refreshRecycledBackups(includeRemote = true)
        }
    }

    fun deleteRecycledRemoteBackup(info: com.example.util.RecycledBackupInfo) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = WebDavSyncHelper.deleteRecycledRemoteBackupPermanently(getApplication(), info)
            res.onSuccess {
                snackbarMessage.value = "Deleted ${info.originalName} from WebDAV recycle bin"
            }.onFailure { err ->
                snackbarMessage.value = "WebDAV delete error: ${err.message}"
            }
            refreshRecycledBackups(includeRemote = true)
        }
    }

    fun emptyRemoteBackupRecycleBin() {
        viewModelScope.launch(Dispatchers.IO) {
            val res = WebDavSyncHelper.emptyRemoteBackupRecycleBin(getApplication())
            res.onSuccess { count ->
                snackbarMessage.value = "Emptied $count WebDAV recycled backup(s)"
            }.onFailure { err ->
                snackbarMessage.value = "WebDAV error: ${err.message}"
            }
            refreshRecycledBackups(includeRemote = true)
        }
    }

    fun setBackupFolder(path: String?, deleteOldBackups: Boolean = false, oldFolderPath: String? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            if (deleteOldBackups && !oldFolderPath.isNullOrBlank() && oldFolderPath != path) {
                val removed = SqliteBackupHelper.deleteAppBackupsInFolder(app, oldFolderPath)
                snackbarMessage.value = "Switched folder & deleted $removed old backup(s)"
            }
            ThemeHelper.setCustomBackupFolderPath(app, path)
            currentBackupFolderDisplay.value = SqliteBackupHelper.getDisplayFolderPath(app)
            refreshBackups()
        }
    }

    fun setMaxRetainedBackups(count: Int) {
        ThemeHelper.setMaxRetainedBackups(getApplication(), count)
        maxRetainedBackups.value = count
        viewModelScope.launch(Dispatchers.IO) {
            SqliteBackupHelper.pruneOldBackups(getApplication())
            if (WebDavSyncHelper.isWebDavEnabled(getApplication())) {
                WebDavSyncHelper.pruneRemoteBackups(getApplication())
            }
            refreshBackups()
        }
    }

    fun setBackupRecycleBinDays(days: Int) {
        val safeDays = days.coerceAtLeast(1)
        ThemeHelper.setBackupRecycleBinDays(getApplication(), safeDays)
        backupRecycleBinDays.value = safeDays
        viewModelScope.launch(Dispatchers.IO) {
            SqliteBackupHelper.pruneOldBackups(getApplication())
            if (WebDavSyncHelper.isWebDavEnabled(getApplication())) {
                WebDavSyncHelper.pruneRemoteBackups(getApplication())
            }
            refreshBackups()
        }
    }

    fun setBackupRecycleDailyLimitEnabled(enabled: Boolean) {
        ThemeHelper.setBackupRecycleDailyLimitEnabled(getApplication(), enabled)
        backupRecycleDailyLimitEnabled.value = enabled
        viewModelScope.launch(Dispatchers.IO) {
            SqliteBackupHelper.pruneOldBackups(getApplication())
            if (WebDavSyncHelper.isWebDavEnabled(getApplication())) {
                WebDavSyncHelper.pruneRemoteBackups(getApplication())
            }
            refreshBackups()
        }
    }

    fun setBackupRecycleMaxPerDay(maxPerDay: Int) {
        val safeMax = maxPerDay.coerceAtLeast(1)
        ThemeHelper.setBackupRecycleMaxPerDay(getApplication(), safeMax)
        backupRecycleMaxPerDay.value = safeMax
        viewModelScope.launch(Dispatchers.IO) {
            SqliteBackupHelper.pruneOldBackups(getApplication())
            if (WebDavSyncHelper.isWebDavEnabled(getApplication())) {
                WebDavSyncHelper.pruneRemoteBackups(getApplication())
            }
            refreshBackups()
        }
    }

    fun setPersonAutoDeleteDays(personId: Long, days: Int, onDone: ((mergedCount: Int) -> Unit)? = null) {
        val safeDays = days.coerceAtLeast(0)
        viewModelScope.launch {
            val mergedCount = repository.setPersonAutoDeleteDays(personId, safeDays)
            snackbarMessage.value = if (safeDays > 0) {
                if (mergedCount > 0) {
                    "Auto-merge enabled ($safeDays days). Merged $mergedCount old debt(s) into Old Debts."
                } else {
                    "Auto-merge enabled ($safeDays days)."
                }
            } else {
                "Auto-merge turned off."
            }
            refreshBackups()
            onDone?.invoke(mergedCount)
        }
    }

    fun pruneOldBackupsManually() {
        viewModelScope.launch(Dispatchers.IO) {
            val localAffected = SqliteBackupHelper.pruneOldBackups(getApplication())
            val remoteAffected = if (WebDavSyncHelper.isWebDavEnabled(getApplication())) {
                WebDavSyncHelper.pruneRemoteBackups(getApplication())
            } else 0
            refreshBackups()
            val total = localAffected + remoteAffected
            snackbarMessage.value = if (total > 0) {
                "Updated $total backup(s) (moved excess to Backup Recycle Bin)"
            } else {
                "Backups are already within the limit"
            }
        }
    }

    fun syncWebDavNow(onResult: ((Result<String>) -> Unit)? = null) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val serverUrl = WebDavSyncHelper.getServerUrl(app)
            if (serverUrl.isBlank()) {
                val msg = "WebDAV server URL is missing"
                WebDavSyncHelper.setLastSyncStatus(app, "Error: $msg")
                lastWebDavSyncStatus.value = WebDavSyncHelper.getLastSyncStatus(app)
                snackbarMessage.value = msg
                onResult?.invoke(Result.failure(IllegalArgumentException(msg)))
                return@launch
            }
            WebDavSyncHelper.setWebDavEnabled(app, true)
            isSyncing.value = true
            try {
                val file = SqliteBackupHelper.createBackup(app)
                refreshBackups()
                lastLocalBackupTime.value = ThemeHelper.getLastLocalBackupTimeString(app)
                val result = WebDavSyncHelper.uploadBackup(app, file)
                lastWebDavSyncTime.value = WebDavSyncHelper.getLastSyncTimeString(app)
                lastWebDavSyncStatus.value = WebDavSyncHelper.getLastSyncStatus(app)
                result.onSuccess { msg ->
                    lastAutoSyncFailureAt = 0L
                    snackbarMessage.value = "WebDAV: $msg"
                    onResult?.invoke(result)
                }.onFailure { err ->
                    snackbarMessage.value = "WebDAV sync error: ${err.message}"
                    onResult?.invoke(result)
                }
            } catch (e: Exception) {
                WebDavSyncHelper.setLastSyncStatus(app, "Error: ${e.message}")
                lastWebDavSyncStatus.value = WebDavSyncHelper.getLastSyncStatus(app)
                snackbarMessage.value = "WebDAV error: ${e.message}"
                onResult?.invoke(Result.failure(e))
            } finally {
                isSyncing.value = false
                isSyncOver24Hours.value = ThemeHelper.isSyncOver24Hours(app)
            }
        }
    }

    fun exportDebtRecordToUri(uri: Uri, onComplete: ((Result<com.example.util.BackupInspection>) -> Unit)? = null) {
        viewModelScope.launch {
            try {
                val res = SqliteBackupHelper.createDebtRecordBackupToUri(getApplication(), uri)
                res.onSuccess { info ->
                    snackbarMessage.value = "Exported DebtRecord backup (${info.personCount} contacts, ${info.debtCount} items)"
                }.onFailure { err ->
                    snackbarMessage.value = "DebtRecord export failed: ${err.message}"
                }
                onComplete?.invoke(res)
            } catch (e: Exception) {
                snackbarMessage.value = "DebtRecord export failed: ${e.message}"
                onComplete?.invoke(Result.failure(e))
            }
        }
    }

    fun reloadAllSettingsFromPrefs() {
        val app = getApplication<Application>()
        currency.value = CurrencyHelper.getSelectedCurrency(app)
        themeOption.value = ThemeHelper.getSelectedThemeColor(app)
        darkMode.value = ThemeHelper.getDarkMode(app)
        defaultDebtType.value = ThemeHelper.getDefaultDebtType(app)
        showBalanceSummary.value = ThemeHelper.getShowBalanceSummary(app)
        swipeActionsEnabled.value = ThemeHelper.isSwipeActionsEnabled(app)
        folderPosition.value = ThemeHelper.getFolderPosition(app)
        viewMode.value = ThemeHelper.getViewMode(app)
        appLanguage.value = ThemeHelper.getAppLanguage(app)
        dateFormat.value = ThemeHelper.getDateFormat(app)
        defaultStartTab.value = ThemeHelper.getDefaultStartTab(app)
        sortOption.value = runCatching { SortOption.valueOf(ThemeHelper.getSortOption(app)) }.getOrDefault(SortOption.DATE_DESC)
        contactSortOption.value = runCatching { SortOption.valueOf(ThemeHelper.getContactSortOption(app)) }.getOrDefault(SortOption.DATE_DESC)
        currentBackupFolderDisplay.value = SqliteBackupHelper.getDisplayFolderPath(app)
        maxRetainedBackups.value = ThemeHelper.getMaxRetainedBackups(app)
        backupRecycleBinDays.value = ThemeHelper.getBackupRecycleBinDays(app)
        backupRecycleDailyLimitEnabled.value = ThemeHelper.isBackupRecycleDailyLimitEnabled(app)
        backupRecycleMaxPerDay.value = ThemeHelper.getBackupRecycleMaxPerDay(app)
        lastLocalBackupTime.value = ThemeHelper.getLastLocalBackupTimeString(app)
        lastWebDavSyncTime.value = WebDavSyncHelper.getLastSyncTimeString(app)
        lastWebDavSyncStatus.value = WebDavSyncHelper.getLastSyncStatus(app)
        lastDriveSyncTime.value = GoogleDriveSyncHelper.getLastSyncTimeString(app)
        relativeSyncDuration.value = GoogleDriveSyncHelper.getRelativeSyncDuration(app)
        syncStatus.value = GoogleDriveSyncHelper.getSyncStatus(app)
        isSyncOver24Hours.value = ThemeHelper.isSyncOver24Hours(app)
        settingsVersion.value += 1
    }

    private var isAutoSyncRunning = false
    private var lastAutoSyncFailureAt = 0L
    private var hasRunAppOpenSync = false

    fun checkAndRunAutoSync(isAppLaunch: Boolean = false) {
        if (isAutoSyncRunning) return
        viewModelScope.launch {
            isAutoSyncRunning = true
            try {
                val app = getApplication<Application>()
                val freq = ThemeHelper.getSyncFrequency(app)
                if (freq == "MANUAL") {
                    isSyncOver24Hours.value = ThemeHelper.isSyncOver24Hours(app)
                    return@launch
                }

                val now = System.currentTimeMillis()
                val intervalMillis = ThemeHelper.getSyncIntervalMillis(app)
                val failureCooldownMillis = 15L * 60 * 1000L
                val isWebDav = WebDavSyncHelper.isWebDavEnabled(app)
                val triggerOnAppOpen = (freq == "APP_OPEN" || freq == "DAILY_AND_APP_OPEN") &&
                    (isAppLaunch || !hasRunAppOpenSync)

                val lastLocal = ThemeHelper.getLastLocalBackupTime(app)
                val localDueByTime = (lastLocal <= 0L) || ((now - lastLocal) >= intervalMillis)
                val needsLocal = when (freq) {
                    "APP_OPEN" -> triggerOnAppOpen
                    "DAILY_AND_APP_OPEN" -> triggerOnAppOpen || localDueByTime
                    else -> localDueByTime
                }

                val lastWebDav = if (isWebDav) WebDavSyncHelper.getLastSyncTime(app) else 0L
                val webDavDueByTime = (lastWebDav <= 0L) || ((now - lastWebDav) >= intervalMillis)
                val cooldownElapsed = (lastAutoSyncFailureAt <= 0L) || ((now - lastAutoSyncFailureAt) >= failureCooldownMillis)
                val needsWebDav = isWebDav && cooldownElapsed && when (freq) {
                    "APP_OPEN" -> triggerOnAppOpen
                    "DAILY_AND_APP_OPEN" -> triggerOnAppOpen || webDavDueByTime
                    else -> webDavDueByTime
                }

                if (needsLocal || needsWebDav) {
                    hasRunAppOpenSync = true
                    isSyncing.value = true
                    var backupFile: File? = null
                    try {
                        backupFile = SqliteBackupHelper.createBackup(app)
                        refreshBackups()
                        lastLocalBackupTime.value = ThemeHelper.getLastLocalBackupTimeString(app)
                    } catch (e: Exception) {
                        lastAutoSyncFailureAt = now
                        snackbarMessage.value = "Auto-backup error: ${e.message}"
                    }

                    if (needsWebDav && backupFile != null) {
                        val result = WebDavSyncHelper.uploadBackup(app, backupFile)
                        lastWebDavSyncTime.value = WebDavSyncHelper.getLastSyncTimeString(app)
                        lastWebDavSyncStatus.value = WebDavSyncHelper.getLastSyncStatus(app)
                        result.onSuccess {
                            lastAutoSyncFailureAt = 0L
                        }.onFailure { err ->
                            lastAutoSyncFailureAt = now
                            snackbarMessage.value = "WebDAV auto-sync failed: ${err.message}"
                        }
                    }
                }
                isSyncOver24Hours.value = ThemeHelper.isSyncOver24Hours(app)
            } finally {
                isSyncing.value = false
                isAutoSyncRunning = false
                isSyncOver24Hours.value = ThemeHelper.isSyncOver24Hours(getApplication())
            }
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            isSyncing.value = true
            try {
                val app = getApplication<Application>()
                // 1. Create fresh verified local backup
                val file = SqliteBackupHelper.createBackup(app)
                refreshBackups()
                lastLocalBackupTime.value = ThemeHelper.getLastLocalBackupTimeString(app)

                // 2. If WebDAV cloud sync is configured, upload and verify on server
                if (WebDavSyncHelper.isWebDavEnabled(app)) {
                    val result = WebDavSyncHelper.uploadBackup(app, file)
                    lastWebDavSyncTime.value = WebDavSyncHelper.getLastSyncTimeString(app)
                    lastWebDavSyncStatus.value = WebDavSyncHelper.getLastSyncStatus(app)
                    result.onSuccess {
                        lastAutoSyncFailureAt = 0L
                        snackbarMessage.value = "Local backup saved & Cloud verified!"
                    }.onFailure { err ->
                        snackbarMessage.value = "Local backup created. Cloud error: ${err.message}"
                    }
                } else {
                    snackbarMessage.value = "Verified local backup created in ${SqliteBackupHelper.getDisplayFolderPath(app)}"
                }
            } catch (e: Exception) {
                snackbarMessage.value = "Backup error: ${e.message}"
            } finally {
                isSyncing.value = false
                isSyncOver24Hours.value = ThemeHelper.isSyncOver24Hours(getApplication())
            }
        }
    }

    fun syncGoogleDriveNow() = syncNow()

    fun shareLatestBackup() {
        val latest = localBackups.value.firstOrNull()
        if (latest != null && latest.file.exists()) {
            SqliteBackupHelper.shareBackupFile(getApplication(), latest.file)
        } else {
            viewModelScope.launch {
                try {
                    val file = SqliteBackupHelper.createBackup(getApplication())
                    refreshBackups()
                    SqliteBackupHelper.shareBackupFile(getApplication(), file)
                } catch (e: Exception) {
                    snackbarMessage.value = "Share error: ${e.message}"
                }
            }
        }
    }

    fun exportToUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val res = SqliteBackupHelper.createBackupToUri(getApplication(), uri)
                res.onSuccess { info ->
                    GoogleDriveSyncHelper.recordSyncCompleted(getApplication())
                    refreshBackups()
                    snackbarMessage.value = "Exported verified backup (${info.personCount} contacts, ${info.folderCount} folders, ${info.debtCount} items)"
                }.onFailure { err ->
                    snackbarMessage.value = "Error saving backup: ${err.message}"
                }
            } catch (e: Exception) {
                snackbarMessage.value = "Error saving backup: ${e.message}"
            }
        }
    }

    private suspend fun finalizeSuccessfulRestore(merge: Boolean, report: com.example.util.RestoreReport) {
        // Check if currently open folder still exists after restore
        val activeFolder = currentFolderId.value
        if (activeFolder != null) {
            val folderStillExists = database.folderDao().getFolderById(activeFolder)?.let { !it.isDeleted } ?: false
            if (!folderStillExists) {
                currentFolderId.value = null
            }
        }
        reloadAllSettingsFromPrefs()
        repository.repairDatabaseIntegrity()
        repository.processDueRecurringDebts()
        refreshBackups()
        val action = if (merge) "Merged" else "Restored"
        val settingsText = if (report.settingsRestoredCount > 0) ", ${report.settingsRestoredCount} settings" else ""
        snackbarMessage.value = "$action: ${report.personCount} contacts, ${report.folderCount} folders, ${report.debtCount} items$settingsText"
    }

    fun restoreFromFile(
        file: File,
        merge: Boolean = false,
        restoreSettings: Boolean = true,
        onComplete: ((Result<com.example.util.RestoreReport>) -> Unit)? = null
    ) {
        viewModelScope.launch {
            try {
                val report = SqliteBackupHelper.restoreFromSqliteFileDetailed(
                    context = getApplication(),
                    sqliteFile = file,
                    merge = merge,
                    restoreSettings = restoreSettings
                )
                if (report.success) {
                    finalizeSuccessfulRestore(merge, report)
                    onComplete?.invoke(Result.success(report))
                } else {
                    val msg = report.errorMessage ?: "Failed to restore backup"
                    snackbarMessage.value = msg
                    onComplete?.invoke(Result.failure(Exception(msg)))
                }
            } catch (e: Exception) {
                snackbarMessage.value = "Error restoring backup: ${e.message}"
                onComplete?.invoke(Result.failure(e))
            }
        }
    }

    fun restoreFromUri(
        uri: Uri,
        merge: Boolean = false,
        restoreSettings: Boolean = true,
        onComplete: ((Result<com.example.util.RestoreReport>) -> Unit)? = null
    ) {
        viewModelScope.launch {
            try {
                val report = SqliteBackupHelper.restoreFromAnyUriDetailed(
                    context = getApplication(),
                    uri = uri,
                    merge = merge,
                    restoreSettings = restoreSettings
                )
                if (report.success) {
                    finalizeSuccessfulRestore(merge, report)
                    onComplete?.invoke(Result.success(report))
                } else {
                    val msg = report.errorMessage ?: "Failed to restore backup"
                    snackbarMessage.value = msg
                    onComplete?.invoke(Result.failure(Exception(msg)))
                }
            } catch (e: Exception) {
                snackbarMessage.value = "Error restoring from file: ${e.message}"
                onComplete?.invoke(Result.failure(e))
            }
        }
    }

    fun backupToGoogleDriveDirect() {
        syncGoogleDriveNow()
    }

    fun createLocalBackupNow(onComplete: ((Result<File>) -> Unit)? = null) {
        viewModelScope.launch {
            try {
                val file = SqliteBackupHelper.createBackup(getApplication())
                lastLocalBackupTime.value = ThemeHelper.getLastLocalBackupTimeString(getApplication())
                isSyncOver24Hours.value = ThemeHelper.isSyncOver24Hours(getApplication())
                refreshBackups()
                snackbarMessage.value = "Verified backup created: ${file.name}"
                onComplete?.invoke(Result.success(file))
            } catch (e: Exception) {
                snackbarMessage.value = "Backup error: ${e.message}"
                onComplete?.invoke(Result.failure(e))
            }
        }
    }

    fun restoreFromGoogleDriveDirect(
        item: CloudBackupItem,
        merge: Boolean = false,
        restoreSettings: Boolean = true,
        onComplete: ((Result<com.example.util.RestoreReport>) -> Unit)? = null
    ) {
        viewModelScope.launch {
            try {
                val backupFile = File(SqliteBackupHelper.getBackupDirectory(getApplication()), item.id)
                if (backupFile.exists()) {
                    val report = SqliteBackupHelper.restoreFromSqliteFileDetailed(
                        context = getApplication(),
                        sqliteFile = backupFile,
                        merge = merge,
                        restoreSettings = restoreSettings
                    )
                    if (report.success) {
                        finalizeSuccessfulRestore(merge, report)
                        onComplete?.invoke(Result.success(report))
                    } else {
                        val msg = report.errorMessage ?: "Failed to restore backup"
                        snackbarMessage.value = msg
                        onComplete?.invoke(Result.failure(Exception(msg)))
                    }
                } else {
                    snackbarMessage.value = "Backup file not found"
                    onComplete?.invoke(Result.failure(Exception("Backup file not found")))
                }
            } catch (e: Exception) {
                snackbarMessage.value = "Error restoring from Drive: ${e.message}"
                onComplete?.invoke(Result.failure(e))
            }
        }
    }

    fun setShowBalanceSummary(show: Boolean) {
        ThemeHelper.setShowBalanceSummary(getApplication(), show)
        showBalanceSummary.value = show
    }

    // --- Folder operations ---
    fun createFolder(name: String, colorIndex: Int = 0, iconIndex: Int = 0, onCreated: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.createFolder(name, colorIndex, iconIndex)
            snackbarMessage.value = "Folder created: $name"
            onCreated(id)
        }
    }

    fun getFoldersForPerson(personId: Long): kotlinx.coroutines.flow.Flow<List<FolderEntity>> {
        return repository.getFoldersForPersonFlow(personId)
    }

    fun createFolderForPerson(
        personId: Long,
        name: String,
        parentFolderId: Long? = null,
        colorIndex: Int = 0,
        iconIndex: Int = 0,
        onCreated: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            val id = repository.createFolderForPerson(personId, name, parentFolderId, colorIndex, iconIndex)
            snackbarMessage.value = "Folder created: $name"
            onCreated(id)
        }
    }

    fun setDebtFolder(debtId: Long, folderId: Long) {
        viewModelScope.launch {
            repository.setDebtFolder(debtId, folderId)
            snackbarMessage.value = "Moved to folder"
        }
    }

    fun updateFolderDetails(id: Long, name: String, iconIndex: Int, colorIndex: Int) {
        viewModelScope.launch {
            repository.updateFolderDetails(id, name, iconIndex, colorIndex)
            snackbarMessage.value = "Folder updated"
        }
    }

    fun renameFolder(folder: FolderEntity, newName: String) {
        viewModelScope.launch {
            repository.updateFolder(folder.copy(name = newName.trim()))
            snackbarMessage.value = "Folder renamed to $newName"
        }
    }

    fun duplicateFolder(folderId: Long) {
        viewModelScope.launch {
            val folder = allFolders.value.find { it.id == folderId } ?: return@launch
            val uniqueFolderName = getUniqueFolderCopyName(folder.name)
            val newFolderId = repository.createFolder(
                name = uniqueFolderName,
                colorIndex = folder.colorIndex,
                iconIndex = folder.iconIndex
            )
            val personsInFolder = personSummaries.value.filter { it.person.folderId == folderId }
            val createdPersons = mutableListOf<Long>()
            personsInFolder.forEach { summary ->
                val p = summary.person
                val uniquePersonName = getUniquePersonCopyName(p.name)
                val newPersonId = repository.addPerson(
                    name = uniquePersonName,
                    phone = p.phone ?: "",
                    address = p.address,
                    folderId = newFolderId,
                    colorIndex = p.profileImgColorIndex
                )
                createdPersons.add(newPersonId)
                // Copy ALL items with exact isDebt (0 for payment, 1 for debt) and signed amounts!
                summary.activeItems.forEach { item ->
                    repository.insertRawDebtItem(
                        DebtPaybackEntity(
                            personId = newPersonId,
                            amount = item.amount,
                            date = item.date,
                            isDebt = item.isDebt,
                            note = item.note,
                            currencyCode = item.currencyCode,
                            isPinned = item.isPinned,
                            isPinnedBottom = item.isPinnedBottom
                        )
                    )
                }
            }

            hasPendingUndo.value = true
            hasPendingRedo.value = false
            pendingUndoAction = {
                viewModelScope.launch {
                    createdPersons.forEach { repository.deletePersonPermanently(it) }
                    repository.deleteFolder(newFolderId)
                    hasPendingUndo.value = false
                    hasPendingRedo.value = true
                }
            }
            pendingRedoAction = {
                duplicateFolder(folderId)
            }
            snackbarMessage.value = "Folder duplicated as $uniqueFolderName with all debt records"
        }
    }

    fun archiveFolder(folderId: Long) {
        viewModelScope.launch {
            repository.setFolderArchived(folderId, true)
            hasPendingUndo.value = true
            hasPendingRedo.value = false
            pendingUndoAction = {
                viewModelScope.launch {
                    repository.setFolderArchived(folderId, false)
                    hasPendingUndo.value = false
                    hasPendingRedo.value = true
                }
            }
            pendingRedoAction = {
                viewModelScope.launch {
                    repository.setFolderArchived(folderId, true)
                    hasPendingRedo.value = false
                    hasPendingUndo.value = true
                }
            }
            snackbarMessage.value = "Folder archived"
        }
    }

    fun unarchiveFolder(folderId: Long) {
        viewModelScope.launch {
            repository.setFolderArchived(folderId, false)
            snackbarMessage.value = "Folder restored from archive"
        }
    }

    fun archivePerson(personId: Long) {
        viewModelScope.launch {
            repository.setPersonArchived(personId, true)
            hasPendingUndo.value = true
            hasPendingRedo.value = false
            pendingUndoAction = {
                viewModelScope.launch {
                    repository.setPersonArchived(personId, false)
                    hasPendingUndo.value = false
                    hasPendingRedo.value = true
                }
            }
            pendingRedoAction = {
                viewModelScope.launch {
                    repository.setPersonArchived(personId, true)
                    hasPendingRedo.value = false
                    hasPendingUndo.value = true
                }
            }
            snackbarMessage.value = "Contact archived"
        }
    }

    fun unarchivePerson(personId: Long) {
        viewModelScope.launch {
            repository.setPersonArchived(personId, false)
            snackbarMessage.value = "Contact restored from archive"
        }
    }

    fun getItemsForPerson(personId: Long): kotlinx.coroutines.flow.Flow<List<DebtPaybackEntity>> {
        return repository.getItemsForPersonFlow(personId)
    }

    fun restorePersonToArchivedFolder(personId: Long) {
        viewModelScope.launch {
            var targetFolder = allFolders.value.find { it.name.equals("Archived", ignoreCase = true) }
            val folderId = if (targetFolder != null) {
                targetFolder.id
            } else {
                repository.createFolder(name = "Archived", colorIndex = 4, iconIndex = 0)
            }
            repository.setPersonFolder(personId, folderId)
            repository.setPersonArchived(personId, false)
            snackbarMessage.value = "Contact restored to 'Archived' folder"
        }
    }

    fun restoreAllArchived() {
        viewModelScope.launch {
            archivedFolders.value.forEach { f ->
                repository.setFolderArchived(f.id, false)
            }
            if (archivedPersons.value.isNotEmpty()) {
                var targetFolder = allFolders.value.find { it.name.equals("Archived", ignoreCase = true) }
                val folderId = if (targetFolder != null) {
                    targetFolder.id
                } else {
                    repository.createFolder(name = "Archived", colorIndex = 4, iconIndex = 0)
                }
                archivedPersons.value.forEach { p ->
                    repository.setPersonFolder(p.id, folderId)
                    repository.setPersonArchived(p.id, false)
                }
            }
            snackbarMessage.value = "All items restored"
        }
    }

    fun setFolderPosition(position: String) {
        ThemeHelper.setFolderPosition(getApplication(), position)
        folderPosition.value = position
    }

    fun getFolderSummary(folderId: Long): Pair<Int, Double> {
        val persons = personSummaries.value.filter { it.person.folderId == folderId }
        val count = persons.size
        val net = persons.sumOf { it.netBalance }
        return Pair(count, net)
    }

    // --- Duplicate Name Prevention Helpers (globally unique across root, all folders/subfolders & archive) ---
    fun isPersonNameDuplicate(name: String, excludeId: Long? = null): Boolean {
        val allNonDeleted = personSummaries.value.map { it.person } + archivedPersons.value
        return PersonIntegrityHelper.isNameTaken(name, allNonDeleted, excludePersonId = excludeId)
    }

    fun isFolderNameDuplicate(name: String, excludeId: Long? = null): Boolean {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return false
        return allFolders.value.any {
            (excludeId == null || it.id != excludeId) &&
            it.name.equals(trimmed, ignoreCase = true) &&
            !it.isArchived
        }
    }

    fun getUniquePersonCopyName(baseName: String): String {
        val taken = (personSummaries.value.map { it.person } + archivedPersons.value)
            .filter { !it.isDeleted }
            .map { PersonIntegrityHelper.normalizeName(it.name) }
            .toSet()
        return PersonIntegrityHelper.makeUniqueCopyName(baseName, taken)
    }

    fun getUniqueFolderCopyName(baseName: String): String {
        var candidate = "$baseName (Copy)"
        var counter = 2
        while (allFolders.value.any { it.name.equals(candidate, ignoreCase = true) && !it.isArchived }) {
            candidate = "$baseName (Copy $counter)"
            counter++
        }
        return candidate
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

    // Clipboard
    fun copyItem(type: String, id: Long) {
        copiedItem.value = Pair(type, id)
        snackbarMessage.value = "$type copied. Open destination and tap 'Paste Here'."
    }

    fun cutItem(type: String, id: Long) {
        copiedItem.value = Pair("CUT_$type", id)
        snackbarMessage.value = "$type cut. Open destination and tap 'Paste Here'."
    }

    fun clearCopiedItem() {
        copiedItem.value = null
    }

    fun pasteCopiedItem(destinationFolderId: Long = 0L, targetPersonId: Long? = null) {
        val item = copiedItem.value ?: return
        viewModelScope.launch {
            when (item.first) {
                "PERSON", "CUT_PERSON" -> {
                    repository.setPersonFolder(item.second, destinationFolderId)
                    snackbarMessage.value = "Contact moved successfully"
                }
                "FOLDER" -> {
                    val folder = allFolders.value.find { it.id == item.second }
                    if (folder != null) {
                        val newFolderName = getUniqueFolderCopyName(folder.name)
                        val newFolderId = repository.createFolder(newFolderName, folder.colorIndex, folder.iconIndex)
                        val personsInFolder = personSummaries.value.filter { it.person.folderId == folder.id && !it.person.isArchived }
                        personsInFolder.forEach { summary ->
                            val p = summary.person
                            val uniqueName = getUniquePersonCopyName(p.name)
                            val newPId = repository.addPerson(
                                name = uniqueName,
                                phone = p.phone ?: "",
                                address = p.address,
                                folderId = newFolderId,
                                colorIndex = p.profileImgColorIndex
                            )
                            summary.activeItems.forEach { d ->
                                repository.insertRawDebtItem(
                                    DebtPaybackEntity(
                                        personId = newPId,
                                        amount = d.amount,
                                        date = d.date,
                                        isDebt = d.isDebt,
                                        note = d.note,
                                        currencyCode = d.currencyCode,
                                        isPinned = d.isPinned,
                                        isPinnedBottom = d.isPinnedBottom
                                    )
                                )
                            }
                        }
                        snackbarMessage.value = "Folder '$newFolderName' and its contacts copied"
                    }
                }
                "DEBT" -> {
                    if (targetPersonId != null) {
                        val debt = repository.getDebtById(item.second)
                        if (debt != null) {
                            repository.addDebt(
                                personId = targetPersonId,
                                amount = abs(debt.amount),
                                isIOwe = debt.amount < 0,
                                note = if (debt.note != null) "${debt.note} (Copy)" else "Copy",
                                date = System.currentTimeMillis(),
                                currencyCode = debt.currencyCode
                            )
                            snackbarMessage.value = "Debt copied to contact"
                        }
                    }
                }
                "CUT_DEBT" -> {
                    if (targetPersonId != null) {
                        val debt = repository.getDebtById(item.second)
                        if (debt != null) {
                            repository.updateDebt(debt.copy(personId = targetPersonId))
                            snackbarMessage.value = "Debt moved to contact"
                        }
                    }
                }
            }
            copiedItem.value = null
        }
    }

    fun deleteDebt(debtId: Long) {
        viewModelScope.launch {
            repository.moveDebtToRecycleBin(debtId)
            hasPendingUndo.value = true
            hasPendingRedo.value = false
            pendingUndoAction = {
                viewModelScope.launch {
                    repository.restoreDebtFromRecycleBin(debtId)
                    hasPendingUndo.value = false
                    hasPendingRedo.value = true
                    snackbarMessage.value = "Debt restored"
                }
            }
            pendingRedoAction = {
                viewModelScope.launch {
                    repository.moveDebtToRecycleBin(debtId)
                    hasPendingRedo.value = false
                    hasPendingUndo.value = true
                    snackbarMessage.value = "Debt moved to Recycle Bin"
                }
            }
            snackbarMessage.value = "Debt moved to Recycle Bin"
        }
    }

    fun deletePayment(paymentId: Long) {
        viewModelScope.launch {
            repository.moveDebtToRecycleBin(paymentId)
            hasPendingUndo.value = true
            hasPendingRedo.value = false
            pendingUndoAction = {
                viewModelScope.launch {
                    repository.restoreDebtFromRecycleBin(paymentId)
                    hasPendingUndo.value = false
                    hasPendingRedo.value = true
                    snackbarMessage.value = "Payment restored"
                }
            }
            pendingRedoAction = {
                viewModelScope.launch {
                    repository.moveDebtToRecycleBin(paymentId)
                    hasPendingRedo.value = false
                    hasPendingUndo.value = true
                    snackbarMessage.value = "Payment deleted"
                }
            }
            snackbarMessage.value = "Payment deleted"
        }
    }

    fun clearSnackbar() {
        snackbarMessage.value = null
    }
}
