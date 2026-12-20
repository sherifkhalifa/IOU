package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.VerticalAlignBottom
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DebtPaybackEntity
import com.example.data.model.FolderEntity
import com.example.data.model.PersonSummary
import com.example.ui.DebtViewModel
import com.example.ui.components.IouFolderCard
import com.example.util.AvatarColors
import com.example.util.CurrencyHelper
import com.example.util.FolderIcons
import com.example.util.str
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun AdvancedSearchScreen(
    viewModel: DebtViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToContact: (Long) -> Unit,
    onNavigateToEditDebt: ((Long) -> Unit)? = null
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val searchFocusRequester = remember { FocusRequester() }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        delay(100)
        searchFocusRequester.requestFocus()
        keyboardController?.show()
    }

    val themeOption by viewModel.themeOption.collectAsState()
    val currency by viewModel.currency.collectAsState()
    val summaries by viewModel.personSummaries.collectAsState()
    val allDebts by viewModel.allItems.collectAsState()
    val activeRecurringSeriesIds = remember(allDebts) {
        allDebts
            .filter { !it.isDeleted && it.isRecurring && it.isRecurrenceActive }
            .map { it.recurrenceSeriesId ?: it.id }
            .toSet()
    }
    val allFolders by viewModel.allFolders.collectAsState()
    val snackbarMessage by viewModel.snackbarMessage.collectAsState()

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            viewModel.snackbarMessage.value = null
            val result = snackbarHostState.showSnackbar(
                message = msg,
                actionLabel = if (viewModel.hasPendingUndo.value) "Undo" else null,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.undo()
            }
        }
    }

    var searchQuery by remember { mutableStateOf("") }
    var searchScope by remember { mutableStateOf("ALL") } // "ALL", "PEOPLE", "FOLDERS", "DEBTS"
    var typeFilter by remember { mutableStateOf("ALL") } // "ALL", "THEY_OWE", "I_OWE"

    var isCustomDateRange by remember { mutableStateOf(false) }
    var startDateMillis by remember { mutableLongStateOf(0L) }
    var endDateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    var minAmountText by remember { mutableStateOf("") }
    var maxAmountText by remember { mutableStateOf("") }

    // Multi-Select state for Search Results (supports Folders, Contacts, and Debts)
    var selectedFolderIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var selectedPersonIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var selectedDebtIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var isSelectionMode by remember { mutableStateOf(false) }
    var lastSelectedGlobalIndex by remember { mutableStateOf<Int?>(null) }

    fun clearSelection() {
        selectedFolderIds = emptySet()
        selectedPersonIds = emptySet()
        selectedDebtIds = emptySet()
        isSelectionMode = false
        lastSelectedGlobalIndex = null
    }

    fun syncSelectionFlag() {
        if (selectedFolderIds.isEmpty() && selectedPersonIds.isEmpty() && selectedDebtIds.isEmpty()) {
            isSelectionMode = false
            lastSelectedGlobalIndex = null
        }
    }

    BackHandler {
        if (isSelectionMode) {
            clearSelection()
        } else {
            onNavigateBack()
        }
    }

    // Batch Action Dialog States
    var showMoreActionsMenu by remember { mutableStateOf(false) }
    var showMoveToFolderDialog by remember { mutableStateOf(false) }
    var showCopyToFolderDialog by remember { mutableStateOf(false) }
    var showMoveDebtsToContactDialog by remember { mutableStateOf(false) }
    var showCopyDebtsToContactDialog by remember { mutableStateOf(false) }
    var showMixedActionChooserDialog by remember { mutableStateOf<String?>(null) } // "MOVE" or "COPY"
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var pendingFolderCreatedAction by remember { mutableStateOf<((Long) -> Unit)?>(null) }
    var newBatchFolderName by remember { mutableStateOf("") }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showStopRecurringConfirmDialog by remember { mutableStateOf(false) }

    val currentDateFormat by viewModel.dateFormat.collectAsState()
    val dateFormat = remember(currentDateFormat) { SimpleDateFormat(currentDateFormat, Locale.US) }

    fun pickDate(isStart: Boolean) {
        val initial = if (isStart) (if (startDateMillis > 0) startDateMillis else System.currentTimeMillis()) else endDateMillis
        val cal = Calendar.getInstance().apply { timeInMillis = initial }
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val newCal = Calendar.getInstance().apply {
                    set(year, month, dayOfMonth, if (isStart) 0 else 23, if (isStart) 0 else 59, if (isStart) 0 else 59)
                }
                if (isStart) startDateMillis = newCal.timeInMillis else endDateMillis = newCal.timeInMillis
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    val folderMap = remember(allFolders) { allFolders.associateBy { it.id } }

    // Matching Folders
    val matchingFolders = remember(searchQuery, searchScope, allFolders) {
        if (searchScope == "DEBTS" || searchScope == "PEOPLE") return@remember emptyList<FolderEntity>()
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) return@remember emptyList<FolderEntity>()
        allFolders.filter { !it.isArchived && it.name.lowercase().contains(q) }
    }

    // Filtered Persons (matches name, phone, or folder name)
    val matchingPersons = remember(searchQuery, searchScope, typeFilter, summaries, allFolders) {
        if (searchScope == "DEBTS" || searchScope == "FOLDERS") return@remember emptyList<PersonSummary>()
        val q = searchQuery.trim().lowercase()
        summaries.filter { s ->
            val folderName = folderMap[s.person.folderId]?.name?.lowercase() ?: ""
            val matchesQuery = q.isEmpty() ||
                s.person.name.lowercase().contains(q) ||
                (s.person.phone?.lowercase()?.contains(q) ?: false) ||
                folderName.contains(q)

            val matchesType = when (typeFilter) {
                "THEY_OWE" -> s.netBalance > 0
                "I_OWE" -> s.netBalance < 0
                else -> true
            }

            matchesQuery && matchesType
        }
    }

    // Filtered Debts
    val personMap = remember(summaries) { summaries.associate { it.person.id to it.person } }
    val matchingDebts = remember(searchQuery, searchScope, typeFilter, isCustomDateRange, startDateMillis, endDateMillis, minAmountText, maxAmountText, allDebts, personMap) {
        if (searchScope == "PEOPLE" || searchScope == "FOLDERS") return@remember emptyList<DebtPaybackEntity>()
        val q = searchQuery.trim().lowercase()
        val minAmt = minAmountText.toDoubleOrNull()
        val maxAmt = maxAmountText.toDoubleOrNull()

        allDebts.filter { debt ->
            if (debt.isDeleted) return@filter false

            val p = personMap[debt.personId]
            val pName = p?.name?.lowercase() ?: ""
            val note = debt.note?.lowercase() ?: ""
            val amtStr = debt.amount.toString()

            val matchesQuery = if (q.isEmpty()) {
                true
            } else if (searchScope == "DEBTS") {
                pName.contains(q) || note.contains(q) || amtStr.contains(q)
            } else {
                // In "ALL" mode, only include debts whose note or amount matches directly
                // so searching for a person's name returns the person without flooding every debt.
                note.contains(q) || amtStr.contains(q)
            }

            val matchesType = when (typeFilter) {
                "THEY_OWE" -> (debt.isDebt == 0 && debt.amount >= 0) || (debt.amount > 0 && debt.isDebt != 1)
                "I_OWE" -> debt.isDebt == 1 || debt.amount < 0
                else -> true
            }

            val matchesDate = if (!isCustomDateRange) true else {
                debt.date in startDateMillis..endDateMillis
            }

            val absVal = abs(debt.amount)
            val matchesMin = minAmt == null || absVal >= minAmt
            val matchesMax = maxAmt == null || absVal <= maxAmt

            matchesQuery && matchesType && matchesDate && matchesMin && matchesMax
        }
    }

    val orderedSearchEntries = remember(matchingFolders, matchingPersons, matchingDebts) {
        buildList {
            matchingFolders.forEach { add("FOLDER" to it.id) }
            matchingPersons.forEach { add("PERSON" to it.person.id) }
            matchingDebts.forEach { add("DEBT" to it.id) }
        }
    }

    fun handleSearchLongPress(entryType: String, itemId: Long) {
        val globalIdx = orderedSearchEntries.indexOf(entryType to itemId)
        if (!isSelectionMode) {
            isSelectionMode = true
            when (entryType) {
                "FOLDER" -> selectedFolderIds = setOf(itemId)
                "PERSON" -> selectedPersonIds = setOf(itemId)
                "DEBT" -> selectedDebtIds = setOf(itemId)
            }
            lastSelectedGlobalIndex = if (globalIdx >= 0) globalIdx else null
        } else if (globalIdx >= 0) {
            val start = lastSelectedGlobalIndex ?: globalIdx
            val min = minOf(start, globalIdx)
            val max = maxOf(start, globalIdx)
            val newFolders = selectedFolderIds.toMutableSet()
            val newPersons = selectedPersonIds.toMutableSet()
            val newDebts = selectedDebtIds.toMutableSet()
            for (i in min..max) {
                if (i in orderedSearchEntries.indices) {
                    val (t, id) = orderedSearchEntries[i]
                    when (t) {
                        "FOLDER" -> newFolders.add(id)
                        "PERSON" -> newPersons.add(id)
                        "DEBT" -> newDebts.add(id)
                    }
                }
            }
            selectedFolderIds = newFolders
            selectedPersonIds = newPersons
            selectedDebtIds = newDebts
            lastSelectedGlobalIndex = globalIdx
        }
        syncSelectionFlag()
    }

    fun handleSearchTapInSelection(entryType: String, itemId: Long) {
        val globalIdx = orderedSearchEntries.indexOf(entryType to itemId)
        when (entryType) {
            "FOLDER" -> {
                selectedFolderIds = if (selectedFolderIds.contains(itemId)) selectedFolderIds - itemId else selectedFolderIds + itemId
            }
            "PERSON" -> {
                selectedPersonIds = if (selectedPersonIds.contains(itemId)) selectedPersonIds - itemId else selectedPersonIds + itemId
            }
            "DEBT" -> {
                selectedDebtIds = if (selectedDebtIds.contains(itemId)) selectedDebtIds - itemId else selectedDebtIds + itemId
            }
        }
        lastSelectedGlobalIndex = if (globalIdx >= 0) globalIdx else null
        syncSelectionFlag()
    }

    fun selectAllVisibleResults() {
        val visibleFolders = matchingFolders.map { it.id }.toSet()
        val visiblePersons = matchingPersons.map { it.person.id }.toSet()
        val visibleDebts = matchingDebts.map { it.id }.toSet()

        val alreadyAll = (visibleFolders.isEmpty() || selectedFolderIds.containsAll(visibleFolders)) &&
            (visiblePersons.isEmpty() || selectedPersonIds.containsAll(visiblePersons)) &&
            (visibleDebts.isEmpty() || selectedDebtIds.containsAll(visibleDebts)) &&
            (selectedFolderIds.isNotEmpty() || selectedPersonIds.isNotEmpty() || selectedDebtIds.isNotEmpty())

        if (alreadyAll) {
            clearSelection()
        } else {
            selectedFolderIds = visibleFolders
            selectedPersonIds = visiblePersons
            selectedDebtIds = visibleDebts
            if (visibleFolders.isNotEmpty() || visiblePersons.isNotEmpty() || visibleDebts.isNotEmpty()) {
                isSelectionMode = true
                focusManager.clearFocus()
                keyboardController?.hide()
            }
        }
    }

    val totalSelectedCount = selectedFolderIds.size + selectedPersonIds.size + selectedDebtIds.size
    val hasPeopleOrFolders = selectedFolderIds.isNotEmpty() || selectedPersonIds.isNotEmpty()
    val hasDebts = selectedDebtIds.isNotEmpty()
    val primaryColor = themeOption.primaryColor

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (isSelectionMode && totalSelectedCount > 0) {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = { clearSelection() }) {
                            Icon(Icons.Default.Close, contentDescription = "Exit selection")
                        }
                    },
                    title = {
                        Text(
                            text = "$totalSelectedCount Selected",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    actions = {
                        // Move (to Folder for contacts/folders, or to Contact for debts)
                        IconButton(onClick = {
                            if (hasPeopleOrFolders && hasDebts) {
                                showMixedActionChooserDialog = "MOVE"
                            } else if (hasPeopleOrFolders) {
                                showMoveToFolderDialog = true
                            } else if (hasDebts) {
                                showMoveDebtsToContactDialog = true
                            }
                        }) {
                            Icon(Icons.Default.ContentCut, contentDescription = "Move selected")
                        }

                        // Copy (to Folder for contacts/folders, or to Contact for debts)
                        IconButton(onClick = {
                            if (hasPeopleOrFolders && hasDebts) {
                                showMixedActionChooserDialog = "COPY"
                            } else if (hasPeopleOrFolders) {
                                showCopyToFolderDialog = true
                            } else if (hasDebts) {
                                showCopyDebtsToContactDialog = true
                            }
                        }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy selected")
                        }

                        // Delete selected
                        IconButton(onClick = { showDeleteConfirmDialog = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete selected")
                        }

                        // Select All / Deselect All
                        IconButton(onClick = { selectAllVisibleResults() }) {
                            Icon(Icons.Default.SelectAll, contentDescription = "Select all")
                        }

                        // More actions menu (Pin, Pin Bottom, Favorite, Archive, Stop Recurring)
                        Box {
                            IconButton(onClick = { showMoreActionsMenu = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = "More actions")
                            }
                            DropdownMenu(
                                expanded = showMoreActionsMenu,
                                onDismissRequest = { showMoreActionsMenu = false }
                            ) {
                                if (hasPeopleOrFolders) {
                                    val selectedPeople = remember(selectedPersonIds, summaries) {
                                        summaries.filter { it.person.id in selectedPersonIds }.map { it.person }
                                    }
                                    val selectedFoldersList = remember(selectedFolderIds, allFolders) {
                                        allFolders.filter { it.id in selectedFolderIds }
                                    }
                                    if (selectedPeople.any { !it.isPinned } || selectedFoldersList.any { !it.isPinned }) {
                                        DropdownMenuItem(
                                            text = { Text("Pin Contacts/Folders to Top") },
                                            leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) },
                                            onClick = {
                                                showMoreActionsMenu = false
                                                viewModel.batchSetPinnedContactsAndFolders(selectedPersonIds.toList(), selectedFolderIds.toList(), true)
                                                clearSelection()
                                            }
                                        )
                                    }
                                    if (selectedPeople.any { !it.isPinnedBottom } || selectedFoldersList.any { !it.isPinnedBottom }) {
                                        DropdownMenuItem(
                                            text = { Text("Pin Contacts/Folders to Bottom") },
                                            leadingIcon = { Icon(Icons.Default.VerticalAlignBottom, contentDescription = null) },
                                            onClick = {
                                                showMoreActionsMenu = false
                                                viewModel.batchSetPinnedBottomContactsAndFolders(selectedPersonIds.toList(), selectedFolderIds.toList(), true)
                                                clearSelection()
                                            }
                                        )
                                    }
                                    if (selectedPeople.any { it.isPinned || it.isPinnedBottom } || selectedFoldersList.any { it.isPinned || it.isPinnedBottom }) {
                                        DropdownMenuItem(
                                            text = { Text("Unpin Contacts/Folders") },
                                            leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) },
                                            onClick = {
                                                showMoreActionsMenu = false
                                                viewModel.batchUnpinContactsAndFolders(selectedPersonIds.toList(), selectedFolderIds.toList())
                                                clearSelection()
                                            }
                                        )
                                    }
                                    if (selectedPeople.any { !it.isFavorite }) {
                                        DropdownMenuItem(
                                            text = { Text("Add to Favorites") },
                                            leadingIcon = { Icon(Icons.Default.Star, contentDescription = null) },
                                            onClick = {
                                                showMoreActionsMenu = false
                                                viewModel.batchSetFavoriteContacts(selectedPersonIds.toList(), true)
                                                clearSelection()
                                            }
                                        )
                                    }
                                    if (selectedPeople.any { it.isFavorite }) {
                                        DropdownMenuItem(
                                            text = { Text("Remove from Favorites") },
                                            leadingIcon = { Icon(Icons.Default.StarBorder, contentDescription = null) },
                                            onClick = {
                                                showMoreActionsMenu = false
                                                viewModel.batchSetFavoriteContacts(selectedPersonIds.toList(), false)
                                                clearSelection()
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("Move to Folder") },
                                        leadingIcon = { Icon(Icons.Default.ContentCut, contentDescription = null) },
                                        onClick = {
                                            showMoreActionsMenu = false
                                            showMoveToFolderDialog = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Copy to Folder") },
                                        leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                                        onClick = {
                                            showMoreActionsMenu = false
                                            showCopyToFolderDialog = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Archive Contacts/Folders") },
                                        leadingIcon = { Icon(Icons.Default.Archive, contentDescription = null) },
                                        onClick = {
                                            showMoreActionsMenu = false
                                            viewModel.batchArchiveContactsAndFolders(selectedPersonIds.toList(), selectedFolderIds.toList())
                                            clearSelection()
                                        }
                                    )
                                }

                                if (hasDebts) {
                                    val selectedDebtEntities = remember(selectedDebtIds, allDebts) {
                                        allDebts.filter { it.id in selectedDebtIds }
                                    }
                                    DropdownMenuItem(
                                        text = { Text("Move Debts to Contact") },
                                        leadingIcon = { Icon(Icons.Default.ContentCut, contentDescription = null) },
                                        onClick = {
                                            showMoreActionsMenu = false
                                            showMoveDebtsToContactDialog = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Copy Debts to Contact") },
                                        leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                                        onClick = {
                                            showMoreActionsMenu = false
                                            showCopyDebtsToContactDialog = true
                                        }
                                    )
                                    if (selectedDebtEntities.any { !it.isPinned }) {
                                        DropdownMenuItem(
                                            text = { Text("Pin Debts to Top") },
                                            leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) },
                                            onClick = {
                                                showMoreActionsMenu = false
                                                viewModel.batchSetDebtsPinned(selectedDebtIds.toList(), true)
                                                clearSelection()
                                            }
                                        )
                                    }
                                    if (selectedDebtEntities.any { !it.isPinnedBottom }) {
                                        DropdownMenuItem(
                                            text = { Text("Pin Debts to Bottom") },
                                            leadingIcon = { Icon(Icons.Default.VerticalAlignBottom, contentDescription = null) },
                                            onClick = {
                                                showMoreActionsMenu = false
                                                viewModel.batchSetDebtsPinnedBottom(selectedDebtIds.toList(), true)
                                                clearSelection()
                                            }
                                        )
                                    }
                                    if (selectedDebtEntities.any { it.isPinned || it.isPinnedBottom }) {
                                        DropdownMenuItem(
                                            text = { Text("Unpin Debts") },
                                            leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) },
                                            onClick = {
                                                showMoreActionsMenu = false
                                                viewModel.batchUnpinDebts(selectedDebtIds.toList())
                                                clearSelection()
                                            }
                                        )
                                    }
                                    if (selectedDebtEntities.any { it.isRecurring && it.isRecurrenceActive }) {
                                        DropdownMenuItem(
                                            text = { Text("Stop Recurring Schedules") },
                                            leadingIcon = { Icon(Icons.Default.EventBusy, contentDescription = null) },
                                            onClick = {
                                                showMoreActionsMenu = false
                                                showStopRecurringConfirmDialog = true
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = primaryColor,
                        titleContentColor = Color.White,
                        navigationIconContentColor = Color.White,
                        actionIconContentColor = Color.White
                    )
                )
            } else {
                TopAppBar(
                    title = { Text("Advanced Search", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        if (matchingFolders.isNotEmpty() || matchingPersons.isNotEmpty() || matchingDebts.isNotEmpty()) {
                            IconButton(onClick = {
                                isSelectionMode = true
                                focusManager.clearFocus()
                                keyboardController?.hide()
                            }) {
                                Icon(Icons.Default.CheckBox, contentDescription = "Select results")
                            }
                            IconButton(onClick = { selectAllVisibleResults() }) {
                                Icon(Icons.Default.SelectAll, contentDescription = "Select all results")
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = primaryColor,
                        titleContentColor = Color.White,
                        navigationIconContentColor = Color.White,
                        actionIconContentColor = Color.White
                    )
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Search Input Panel
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search by name, note, or amount...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear")
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(searchFocusRequester),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Scope Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = searchScope == "ALL",
                            onClick = { searchScope = "ALL" },
                            label = { Text("All Results") }
                        )
                        FilterChip(
                            selected = searchScope == "PEOPLE",
                            onClick = { searchScope = "PEOPLE" },
                            label = { Text("People Only") }
                        )
                        FilterChip(
                            selected = searchScope == "FOLDERS",
                            onClick = { searchScope = "FOLDERS" },
                            label = { Text("Folders Only") }
                        )
                        FilterChip(
                            selected = searchScope == "DEBTS",
                            onClick = { searchScope = "DEBTS" },
                            label = { Text("Debts Only") }
                        )

                        Spacer(modifier = Modifier.width(6.dp))

                        FilterChip(
                            selected = typeFilter == "THEY_OWE",
                            onClick = { typeFilter = if (typeFilter == "THEY_OWE") "ALL" else "THEY_OWE" },
                            label = { Text("They Owe Me (+)") }
                        )
                        FilterChip(
                            selected = typeFilter == "I_OWE",
                            onClick = { typeFilter = if (typeFilter == "I_OWE") "ALL" else "I_OWE" },
                            label = { Text("I Owe Them (-)") }
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Date range toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = isCustomDateRange,
                            onClick = {
                                isCustomDateRange = !isCustomDateRange
                                if (isCustomDateRange && startDateMillis == 0L) {
                                    startDateMillis = System.currentTimeMillis() - (30L * 24 * 60 * 60 * 1000L)
                                }
                            },
                            leadingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Custom Date Range") }
                        )

                        if (isCustomDateRange) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                                modifier = Modifier.clickable { pickDate(true) }
                            ) {
                                Text(
                                    text = "From: ${dateFormat.format(Date(startDateMillis))}",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                                modifier = Modifier.clickable { pickDate(false) }
                            ) {
                                Text(
                                    text = "To: ${dateFormat.format(Date(endDateMillis))}",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Results List
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Section: Matching Folders
                if (matchingFolders.isNotEmpty()) {
                    item {
                        Text(
                            text = "Folders (${matchingFolders.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    items(matchingFolders, key = { "folder_${it.id}" }) { folder ->
                        val (count, net) = viewModel.getFolderSummary(folder.id)
                        val isSelected = selectedFolderIds.contains(folder.id)
                        IouFolderCard(
                            folder = folder,
                            contactsCount = count,
                            netBalance = net,
                            currency = currency,
                            showBalance = true,
                            isSelected = isSelected,
                            onClick = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                if (isSelectionMode) {
                                    handleSearchTapInSelection("FOLDER", folder.id)
                                } else {
                                    viewModel.setCurrentFolder(folder.id)
                                    onNavigateBack()
                                }
                            },
                            onLongClick = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                handleSearchLongPress("FOLDER", folder.id)
                            },
                            onOptionsClick = {}
                        )
                    }
                }

                // Section: Matching People
                if (matchingPersons.isNotEmpty()) {
                    item {
                        if (matchingFolders.isNotEmpty()) Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Contacts (${matchingPersons.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    items(matchingPersons, key = { "person_${it.person.id}" }) { summary ->
                        val isSelected = selectedPersonIds.contains(summary.person.id)
                        val avatarColor = AvatarColors.getColor(summary.person.profileImgColorIndex)
                        val initials = AvatarColors.getInitials(summary.person.name, summary.person.address)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .combinedClickable(
                                    onClick = {
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                        if (isSelectionMode) {
                                            handleSearchTapInSelection("PERSON", summary.person.id)
                                        } else {
                                            onNavigateToContact(summary.person.id)
                                        }
                                    },
                                    onLongClick = {
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                        handleSearchLongPress("PERSON", summary.person.id)
                                    }
                                ),
                            shape = RoundedCornerShape(14.dp),
                            color = when {
                                isSelected -> primaryColor.copy(alpha = 0.13f)
                                summary.person.isPinnedBottom -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.06f)
                                else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.038f)
                            },
                            tonalElevation = 0.dp,
                            shadowElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) primaryColor else avatarColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(Icons.Default.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(20.dp))
                                        } else {
                                            Text(initials.ifBlank { "•" }, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(summary.person.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                            if (summary.person.isPinned) {
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Icon(Icons.Default.PushPin, contentDescription = "Pinned to Top", tint = primaryColor, modifier = Modifier.size(13.dp))
                                            } else if (summary.person.isPinnedBottom) {
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Icon(Icons.Default.VerticalAlignBottom, contentDescription = "Pinned to Bottom", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(13.dp))
                                            }
                                            if (summary.person.isFavorite) {
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(13.dp))
                                            }
                                        }
                                        val folderName = folderMap[summary.person.folderId]?.name
                                        if (!folderName.isNullOrBlank()) {
                                            Text(
                                                text = "📁 $folderName",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        if (!summary.person.phone.isNullOrBlank()) {
                                            Text(summary.person.phone, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = summary.formatBalancesSummary(currency),
                                        fontWeight = FontWeight.Bold,
                                        color = if (summary.netBalance > 0) Color(0xFF16A34A) else if (summary.netBalance < 0) Color(0xFFDC2626) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    val recurringCount = summary.recurringCount
                                    if (recurringCount > 0) {
                                        Text(
                                            text = if (recurringCount == 1) "1 recurring debt" else "$recurringCount recurring debts",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF2563EB)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Section: Matching Debts
                if (matchingDebts.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Debts & Transactions (${matchingDebts.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    items(matchingDebts, key = { "debt_${it.id}" }) { debt ->
                        val p = personMap[debt.personId]
                        val isTheyOwe = (debt.isDebt == 0 && debt.amount >= 0) || (debt.amount > 0 && debt.isDebt != 1)
                        val itemCurr = debt.currencyCode?.let { CurrencyHelper.getOptionByCode(it) } ?: currency
                        val isSelected = selectedDebtIds.contains(debt.id)

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(13.dp))
                                .combinedClickable(
                                    onClick = {
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                        if (isSelectionMode) {
                                            handleSearchTapInSelection("DEBT", debt.id)
                                        } else if (onNavigateToEditDebt != null) {
                                            onNavigateToEditDebt(debt.id)
                                        } else if (p != null) {
                                            onNavigateToContact(p.id)
                                        }
                                    },
                                    onLongClick = {
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                        handleSearchLongPress("DEBT", debt.id)
                                    }
                                ),
                            shape = RoundedCornerShape(13.dp),
                            color = when {
                                isSelected -> primaryColor.copy(alpha = 0.13f)
                                debt.isPinnedBottom -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
                                else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.038f)
                            },
                            tonalElevation = 0.dp,
                            shadowElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(primaryColor),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(16.dp))
                                        }
                                    } else {
                                        Icon(
                                            Icons.Default.ReceiptLong,
                                            contentDescription = null,
                                            tint = if (isTheyOwe) Color(0xFF16A34A) else Color(0xFFDC2626)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(p?.name ?: "Unknown Contact", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                            if (debt.isPinned) {
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Icon(Icons.Default.PushPin, contentDescription = null, tint = primaryColor, modifier = Modifier.size(12.dp))
                                            }
                                            if (debt.isPinnedBottom) {
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Icon(Icons.Default.VerticalAlignBottom, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(12.dp))
                                            }
                                            if (debt.isRecurring) {
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Icon(
                                                    imageVector = if (debt.isRecurrenceActive) Icons.Default.Repeat else Icons.Default.EventBusy,
                                                    contentDescription = null,
                                                    tint = if (debt.isRecurrenceActive) Color(0xFF2563EB) else Color(0xFFD97706),
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            } else if (debt.recurrenceSeriesId != null && debt.recurrenceSeriesId in activeRecurringSeriesIds) {
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Icon(
                                                    imageVector = Icons.Default.Repeat,
                                                    contentDescription = "Past repeat",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                                    modifier = Modifier.size(11.dp)
                                                )
                                                Spacer(modifier = Modifier.width(2.dp))
                                                Text(
                                                    text = str("Past repeat", "تكرار سابق", "Récurrence passée", "Repetición pasada", "Frühere Wdh."),
                                                    fontSize = 9.5.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(if (!isTheyOwe) Color(0xFFDC2626) else Color(0xFF16A34A))
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = debt.note?.ifBlank { null } ?: (if (!isTheyOwe) "Debt Record" else "Payment"),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                        Text(dateFormat.format(Date(debt.date)), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Text(
                                    text = "${if (debt.amount < 0) "-" else "+"}${CurrencyHelper.formatAmount(abs(debt.amount), itemCurr)}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = if (debt.amount < 0) Color(0xFFDC2626) else Color(0xFF16A34A)
                                )
                            }
                        }
                    }
                }

                if (matchingFolders.isEmpty() && matchingPersons.isEmpty() && matchingDebts.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No matching contacts or debts found", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    // Mixed Move/Copy Chooser Dialog (when both Contacts/Folders AND Debts are selected)
    showMixedActionChooserDialog?.let { mode ->
        val isMove = mode == "MOVE"
        AlertDialog(
            onDismissRequest = { showMixedActionChooserDialog = null },
            title = { Text(if (isMove) "Move Selected Items" else "Copy Selected Items", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "You have both contacts/folders and debts selected. Choose what you want to ${if (isMove) "move" else "copy"}:",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            showMixedActionChooserDialog = null
                            if (isMove) showMoveToFolderDialog = true else showCopyToFolderDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isMove) "Move Contacts/Folders to Folder" else "Copy Contacts/Folders to Folder")
                    }
                    OutlinedButton(
                        onClick = {
                            showMixedActionChooserDialog = null
                            if (isMove) showMoveDebtsToContactDialog = true else showCopyDebtsToContactDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isMove) "Move Debts to Contact" else "Copy Debts to Contact")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showMixedActionChooserDialog = null }) { Text("Cancel") }
            }
        )
    }

    // Move Contacts/Folders to Folder Dialog
    if (showMoveToFolderDialog) {
        AlertDialog(
            onDismissRequest = { showMoveToFolderDialog = false },
            title = { Text("Move Selected to Folder", fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp)) {
                    item {
                        Button(
                            onClick = {
                                val pIds = selectedPersonIds.toList()
                                val fIds = selectedFolderIds.toList()
                                newBatchFolderName = ""
                                pendingFolderCreatedAction = { newFolderId ->
                                    viewModel.batchMoveContactsAndFolders(pIds, fIds, newFolderId)
                                    clearSelection()
                                }
                                showMoveToFolderDialog = false
                                showCreateFolderDialog = true
                            },
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("+ Create New Folder")
                        }
                    }
                    item {
                        TextButton(
                            onClick = {
                                viewModel.batchMoveContactsAndFolders(selectedPersonIds.toList(), selectedFolderIds.toList(), 0L)
                                showMoveToFolderDialog = false
                                clearSelection()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Folder, contentDescription = null, tint = primaryColor)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Root (No folder)", fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                    items(allFolders.filter { !it.isArchived }, key = { it.id }) { folder ->
                        val folderColor = FolderIcons.getColor(folder.colorIndex)
                        val folderIcon = FolderIcons.getIcon(folder.iconIndex)
                        TextButton(
                            onClick = {
                                viewModel.batchMoveContactsAndFolders(selectedPersonIds.toList(), selectedFolderIds.toList(), folder.id)
                                showMoveToFolderDialog = false
                                clearSelection()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Icon(folderIcon, contentDescription = null, tint = folderColor)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(folder.name, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showMoveToFolderDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Copy Contacts/Folders to Folder Dialog
    if (showCopyToFolderDialog) {
        AlertDialog(
            onDismissRequest = { showCopyToFolderDialog = false },
            title = { Text("Copy Selected to Folder", fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp)) {
                    item {
                        Button(
                            onClick = {
                                val pIds = selectedPersonIds.toList()
                                val fIds = selectedFolderIds.toList()
                                newBatchFolderName = ""
                                pendingFolderCreatedAction = { newFolderId ->
                                    viewModel.batchCopyContactsAndFolders(pIds, fIds, newFolderId)
                                    clearSelection()
                                }
                                showCopyToFolderDialog = false
                                showCreateFolderDialog = true
                            },
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("+ Create New Folder")
                        }
                    }
                    item {
                        TextButton(
                            onClick = {
                                viewModel.batchCopyContactsAndFolders(selectedPersonIds.toList(), selectedFolderIds.toList(), 0L)
                                showCopyToFolderDialog = false
                                clearSelection()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Folder, contentDescription = null, tint = primaryColor)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Root (No folder)", fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                    items(allFolders.filter { !it.isArchived }, key = { it.id }) { folder ->
                        val folderColor = FolderIcons.getColor(folder.colorIndex)
                        val folderIcon = FolderIcons.getIcon(folder.iconIndex)
                        TextButton(
                            onClick = {
                                viewModel.batchCopyContactsAndFolders(selectedPersonIds.toList(), selectedFolderIds.toList(), folder.id)
                                showCopyToFolderDialog = false
                                clearSelection()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Icon(folderIcon, contentDescription = null, tint = folderColor)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(folder.name, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showCopyToFolderDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Move Debts to Contact Dialog
    if (showMoveDebtsToContactDialog) {
        var targetQuery by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showMoveDebtsToContactDialog = false },
            title = { Text("Move Debts to Contact", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = targetQuery,
                        onValueChange = { targetQuery = it },
                        placeholder = { Text("Filter contacts...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        shape = RoundedCornerShape(10.dp)
                    )
                    LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp)) {
                        val filteredTargets = summaries.filter {
                            targetQuery.isBlank() || it.person.name.lowercase().contains(targetQuery.trim().lowercase())
                        }
                        items(filteredTargets, key = { it.person.id }) { targetSummary ->
                            TextButton(
                                onClick = {
                                    viewModel.batchMoveDebtsToPerson(selectedDebtIds.toList(), targetSummary.person.id)
                                    showMoveDebtsToContactDialog = false
                                    clearSelection()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = primaryColor)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(targetSummary.person.name, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showMoveDebtsToContactDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Copy Debts to Contact Dialog
    if (showCopyDebtsToContactDialog) {
        var targetQuery by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCopyDebtsToContactDialog = false },
            title = { Text("Copy Debts to Contact", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = targetQuery,
                        onValueChange = { targetQuery = it },
                        placeholder = { Text("Filter contacts...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        shape = RoundedCornerShape(10.dp)
                    )
                    LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp)) {
                        val filteredTargets = summaries.filter {
                            targetQuery.isBlank() || it.person.name.lowercase().contains(targetQuery.trim().lowercase())
                        }
                        items(filteredTargets, key = { it.person.id }) { targetSummary ->
                            TextButton(
                                onClick = {
                                    viewModel.batchCopyDebtsToPerson(selectedDebtIds.toList(), targetSummary.person.id)
                                    showCopyDebtsToContactDialog = false
                                    clearSelection()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = primaryColor)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(targetSummary.person.name, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showCopyDebtsToContactDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Create New Folder Dialog inside Search Multi-Select Move/Copy
    if (showCreateFolderDialog) {
        var batchFolderError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = {
                showCreateFolderDialog = false
                newBatchFolderName = ""
                batchFolderError = null
            },
            title = { Text("New Folder", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newBatchFolderName,
                    onValueChange = {
                        newBatchFolderName = it
                        batchFolderError = null
                    },
                    label = { Text("Folder Name *") },
                    placeholder = { Text("e.g. Work, Trips") },
                    isError = batchFolderError != null,
                    supportingText = batchFolderError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = newBatchFolderName.trim()
                        if (trimmed.isBlank()) {
                            batchFolderError = "Folder name cannot be empty"
                        } else if (viewModel.isFolderNameDuplicate(trimmed)) {
                            batchFolderError = "A folder named '$trimmed' already exists"
                        } else {
                            viewModel.createFolder(trimmed) { createdFolderId ->
                                pendingFolderCreatedAction?.invoke(createdFolderId)
                                pendingFolderCreatedAction = null
                            }
                            newBatchFolderName = ""
                            batchFolderError = null
                            showCreateFolderDialog = false
                        }
                    }
                ) {
                    Text("Create & Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showCreateFolderDialog = false
                    newBatchFolderName = ""
                    batchFolderError = null
                }) { Text("Cancel") }
            }
        )
    }

    // Delete Confirmation Dialog
    if (showDeleteConfirmDialog) {
        val selectedDebtEntities = allDebts.filter { it.id in selectedDebtIds }
        val hasRecurringToStop = selectedDebtEntities.any { viewModel.isLatestRecurringWithFutureEvents(it) }
        if (hasRecurringToStop) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirmDialog = false },
                title = { Text("Delete Recurring Debt(s)?", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Your selection includes active recurring debt(s). Delete only the selected items (future recurring events continue) or delete and stop future recurring events?")
                        OutlinedButton(
                            onClick = {
                                viewModel.deleteDebtsWithStopOption(
                                    debtIds = selectedDebtIds.toList(),
                                    stopFutureEvents = false,
                                    folderIds = selectedFolderIds.toList(),
                                    personIds = selectedPersonIds.toList()
                                )
                                showDeleteConfirmDialog = false
                                clearSelection()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Delete Selected Only", fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = {
                                viewModel.deleteDebtsWithStopOption(
                                    debtIds = selectedDebtIds.toList(),
                                    stopFutureEvents = true,
                                    folderIds = selectedFolderIds.toList(),
                                    personIds = selectedPersonIds.toList()
                                )
                                showDeleteConfirmDialog = false
                                clearSelection()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Delete & Stop Future Events", fontWeight = FontWeight.Bold)
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirmDialog = false }) { Text("Cancel") }
                }
            )
        } else {
            AlertDialog(
                onDismissRequest = { showDeleteConfirmDialog = false },
                title = { Text("Delete Selected Items?", fontWeight = FontWeight.Bold) },
                text = {
                    Text("Are you sure you want to delete $totalSelectedCount selected item(s)? Contacts and debts will be moved to the Recycle Bin.")
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.batchDeleteMixedSelection(
                                folderIds = selectedFolderIds.toList(),
                                personIds = selectedPersonIds.toList(),
                                debtIds = selectedDebtIds.toList()
                            )
                            showDeleteConfirmDialog = false
                            clearSelection()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Delete", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirmDialog = false }) { Text("Cancel") }
                }
            )
        }
    }

    // Stop Recurring Confirmation Dialog
    if (showStopRecurringConfirmDialog) {
        val activeRecIds = allDebts
            .filter { it.id in selectedDebtIds && it.isRecurring && it.isRecurrenceActive }
            .map { it.id }
        AlertDialog(
            onDismissRequest = { showStopRecurringConfirmDialog = false },
            title = { Text("Stop Recurring Schedules?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Are you sure you want to stop future recurring schedules for ${activeRecIds.size} selected debt(s)?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.stopMultipleRecurring(activeRecIds)
                        showStopRecurringConfirmDialog = false
                        clearSelection()
                    }
                ) {
                    Text("Stop Recurring")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStopRecurringConfirmDialog = false }) { Text("Cancel") }
            }
        )
    }
}
