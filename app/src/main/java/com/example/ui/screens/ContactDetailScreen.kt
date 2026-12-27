package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Merge
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.EventBusy
import com.example.util.IouDatePickerDefaults
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.VerticalAlignBottom
import androidx.compose.runtime.mutableIntStateOf
import com.example.data.model.FolderEntity
import com.example.util.FolderIcons
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.example.util.PersonAutoDeleteHelper
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import com.example.data.model.DebtPaybackEntity
import com.example.data.model.PersonEntity
import com.example.ui.DebtViewModel
import com.example.ui.FilterOption
import com.example.ui.SortOption
import com.example.ui.components.CustomizeAvatarDialog
import com.example.ui.components.DebtDetailViewDialog
import com.example.ui.components.EditContactDialog
import com.example.util.AvatarColors
import com.example.util.CurrencyHelper
import com.example.util.IouStrings
import com.example.util.RecurrenceHelper
import com.example.util.str
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun ContactDetailScreen(
    contactId: Long,
    isReadOnly: Boolean = false,
    viewModel: DebtViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToAddDebt: (personId: Long, folderId: Long?) -> Unit,
    onNavigateToEditDebt: (debtId: Long) -> Unit,
    onNavigateToViewDebt: ((debtId: Long, personName: String, isReadOnly: Boolean) -> Unit)? = null,
    onNavigateToAddPayment: (personId: Long, debtId: Long?) -> Unit,
    onNavigateToSettings: () -> Unit = {}
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    val currency by viewModel.currency.collectAsState()
    val allFolders by viewModel.allFolders.collectAsState()
    val personSummaries by viewModel.personSummaries.collectAsState()
    val archivedPersons by viewModel.archivedPersons.collectAsState()
    val themeOption by viewModel.themeOption.collectAsState()
    val swipeEnabled by viewModel.swipeActionsEnabled.collectAsState()

    val summary = personSummaries.find { it.person.id == contactId }
    val archivedPerson = archivedPersons.find { it.id == contactId }
    val person = summary?.person ?: archivedPerson
    val itemsFromDb by viewModel.getItemsForPerson(contactId).collectAsState(initial = emptyList())
    val allPersonItems = if (summary != null) summary.activeItems else itemsFromDb

    val personFolders by viewModel.getFoldersForPerson(contactId).collectAsState(initial = emptyList())
    var activePersonFolderId by remember { mutableStateOf<Long?>(null) }
    var showCreatePersonFolderDialog by remember { mutableStateOf(false) }
    var parentFolderForNewFolder by remember { mutableStateOf<Long?>(null) }
    var personFolderToEdit by remember { mutableStateOf<FolderEntity?>(null) }
    var personFolderToDelete by remember { mutableStateOf<FolderEntity?>(null) }
    var debtToAssignFolder by remember { mutableStateOf<DebtPaybackEntity?>(null) }
    var menuOpenForFolderId by remember { mutableStateOf<Long?>(null) }

    val copiedItem by viewModel.copiedItem.collectAsState()

    // Dialog & View States
    var itemToView by remember { mutableStateOf<DebtPaybackEntity?>(null) }
    var itemToDeleteConfirm by remember { mutableStateOf<DebtPaybackEntity?>(null) }
    var paymentToEdit by remember { mutableStateOf<DebtPaybackEntity?>(null) }
    var paymentToDeleteConfirm by remember { mutableStateOf<DebtPaybackEntity?>(null) }
    var showAvatarCustomization by remember { mutableStateOf(false) }
    var showEditContactDialog by remember { mutableStateOf(false) }
    var showAutoDeleteDialog by remember { mutableStateOf(false) }
    var autoDeleteConfirmStep1 by remember { mutableStateOf(false) }
    var pendingAutoDeleteDays by remember { mutableIntStateOf(PersonAutoDeleteHelper.DEFAULT_PERSON_AUTO_DELETE_DAYS) }
    var pendingAutoDeleteLabel by remember { mutableStateOf("2 months (60 days)") }
    var showMenu by remember { mutableStateOf(false) }
    var showPdfDialog by remember { mutableStateOf(false) }

    // Multi-Select inside contact
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedDebtIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var lastSelectedIndex by remember { mutableStateOf<Int?>(null) }
    var showBatchMoreMenu by remember { mutableStateOf(false) }
    var showDeleteBatchDebtsDialog by remember { mutableStateOf(false) }
    var showStopRecurringBatchDialog by remember { mutableStateOf(false) }

    // Undo / Redo & Snackbar in Contact Detail
    val hasPendingUndo by viewModel.hasPendingUndo.collectAsState()
    val hasPendingRedo by viewModel.hasPendingRedo.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarMessage by viewModel.snackbarMessage.collectAsState()

    DisposableEffect(Unit) {
        onDispose {
            snackbarHostState.currentSnackbarData?.dismiss()
            viewModel.clearSnackbar()
        }
    }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            viewModel.clearSnackbar()
            val result = snackbarHostState.showSnackbar(
                message = msg,
                actionLabel = if (viewModel.pendingUndoAction != null) "UNDO" else null,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.undo()
            }
        }
    }

    // In-contact search (searches debts only)
    var isSearchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val searchFocusRequester = remember { FocusRequester() }
    val searchKeyboardController = LocalSoftwareKeyboardController.current
    LaunchedEffect(isSearchActive) {
        if (isSearchActive) {
            delay(100)
            searchFocusRequester.requestFocus()
            searchKeyboardController?.show()
        }
    }

    // In-contact filter and sort
    var showFilterSortDialog by remember { mutableStateOf(false) }
    var contactFilter by remember { mutableStateOf(FilterOption.ALL) }
    val contactSort by viewModel.contactSortOption.collectAsState()

    // Collapsible breakdown state in balance card
    var isBreakdownExpanded by remember { mutableStateOf(false) }

    // Collapsible portion payments per debt
    var expandedDebtIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var expandedActionDebtIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    val currentDateFormat by viewModel.dateFormat.collectAsState()
    val dateFormat = remember(currentDateFormat) { SimpleDateFormat("$currentDateFormat, hh:mm a", Locale.US) }

    fun handleNavigateBack() {
        snackbarHostState.currentSnackbarData?.dismiss()
        viewModel.clearSnackbar()
        onNavigateBack()
    }

    BackHandler(enabled = true) {
        if (isSelectionMode || selectedDebtIds.isNotEmpty()) {
            isSelectionMode = false
            selectedDebtIds = emptySet()
            lastSelectedIndex = null
        } else if (isSearchActive) {
            isSearchActive = false
            searchQuery = ""
        } else if (activePersonFolderId != null) {
            val current = personFolders.find { it.id == activePersonFolderId }
            activePersonFolderId = current?.parentFolderId
        } else {
            handleNavigateBack()
        }
    }

    // Separate main debts vs partial payments [ref:id]
    val refRegex = remember { Regex("\\[ref:(\\d+)\\]") }
    val paymentsByParentDebt = remember(allPersonItems) {
        val map = mutableMapOf<Long, MutableList<DebtPaybackEntity>>()
        allPersonItems.forEach { item ->
            val match = item.note?.let { refRegex.find(it) }
            if (match != null) {
                val parentId = match.groupValues[1].toLongOrNull()
                if (parentId != null) {
                    map.getOrPut(parentId) { mutableListOf() }.add(item)
                }
            }
        }
        map.values.forEach { list -> list.sortWith(compareBy<DebtPaybackEntity> { it.date }.thenBy { it.id }) }
        map
    }

    // Main display items (excluding partial payment children)
    val displayItems = remember(allPersonItems) {
        allPersonItems.filter { item ->
            val match = item.note?.let { refRegex.find(it) }
            match == null
        }
    }

    fun getDescendantFolderIds(folderId: Long, folders: List<FolderEntity>): Set<Long> {
        val result = mutableSetOf(folderId)
        var added = true
        while (added) {
            val children = folders.filter { it.parentFolderId in result && !result.contains(it.id) }.map { it.id }
            if (children.isEmpty()) {
                added = false
            } else {
                result.addAll(children)
            }
        }
        return result
    }

    val activeRecurringSeriesIds = remember(allPersonItems) {
        allPersonItems
            .filter { !it.isDeleted && it.isRecurring && it.isRecurrenceActive }
            .map { it.recurrenceSeriesId ?: it.id }
            .toSet()
    }

    // Filter and Sort display items
    val filteredDisplayItems = remember(displayItems, searchQuery, contactFilter, contactSort, activePersonFolderId, personFolders) {
        val q = searchQuery.trim().lowercase()
        var list = displayItems.filter { item ->
            if (q.isEmpty()) true else {
                val note = item.note?.lowercase() ?: ""
                val amt = item.amount.toString()
                val idStr = item.id.toString()
                note.contains(q) || amt.contains(q) || idStr.contains(q)
            }
        }

        if (activePersonFolderId != null) {
            val folderIds = getDescendantFolderIds(activePersonFolderId!!, personFolders)
            list = list.filter { it.folderId in folderIds }
        } else if (q.isEmpty() && personFolders.isNotEmpty()) {
            list = list.filter { it.folderId == 0L }
        }

        list = when (contactFilter) {
            FilterOption.ALL -> list
            FilterOption.THEY_OWE -> list.filter { (it.isDebt == 0 && it.amount >= 0) || (it.amount > 0 && it.isDebt != 1) }
            FilterOption.I_OWE -> list.filter { it.isDebt == 1 || it.amount < 0 }
            FilterOption.WITH_PAYMENTS -> list.filter { (paymentsByParentDebt[it.id]?.size ?: 0) > 0 }
            FilterOption.SETTLED -> list.filter { item ->
                val payments = paymentsByParentDebt[item.id] ?: emptyList()
                val totalPaid = payments.sumOf { abs(it.amount) }
                abs(item.amount) - totalPaid <= 0.001
            }
            FilterOption.RECURRING -> list.filter { it.isRecurring }
        }

        when (contactSort) {
            SortOption.DATE_DESC -> list.sortedWith(compareBy<DebtPaybackEntity> { it.isPinnedBottom }.thenByDescending { it.isPinned }.thenByDescending { it.date }.thenByDescending { it.id })
            SortOption.DATE_ASC -> list.sortedWith(compareBy<DebtPaybackEntity> { it.isPinnedBottom }.thenByDescending { it.isPinned }.thenBy { it.date }.thenBy { it.id })
            SortOption.AMOUNT_DESC -> list.sortedWith(compareBy<DebtPaybackEntity> { it.isPinnedBottom }.thenByDescending { it.isPinned }.thenByDescending { abs(it.amount) })
            SortOption.AMOUNT_ASC -> list.sortedWith(compareBy<DebtPaybackEntity> { it.isPinnedBottom }.thenByDescending { it.isPinned }.thenBy { abs(it.amount) })
            SortOption.NAME_ASC -> list.sortedWith(compareBy<DebtPaybackEntity> { it.isPinnedBottom }.thenByDescending { it.isPinned }.thenBy { it.note ?: "" })
            SortOption.NAME_DESC -> list.sortedWith(compareBy<DebtPaybackEntity> { it.isPinnedBottom }.thenByDescending { it.isPinned }.thenByDescending { it.note ?: "" })
        }
    }

    // Helper for toolbar button with optional custom long-press action
    @Composable
    fun ToolbarIconButton(
        icon: ImageVector,
        description: String,
        onLongClick: (() -> Unit)? = null,
        onClick: () -> Unit
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick ?: { Toast.makeText(context, description, Toast.LENGTH_SHORT).show() }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = description, tint = Color.White)
        }
    }

    val primaryColor = themeOption.primaryColor
    val avatarColor = AvatarColors.getColor(person?.profileImgColorIndex ?: 0)
    val initials = AvatarColors.getInitials(person?.name ?: "", person?.address)

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (isSelectionMode) {
                TopAppBar(
                    title = {
                        Text(
                            text = IouStrings.selectedCount(selectedDebtIds.size),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = {
                            isSelectionMode = false
                            selectedDebtIds = emptySet()
                            lastSelectedIndex = null
                        }) {
                            Icon(Icons.Default.Close, contentDescription = "Close selection", tint = Color.White)
                        }
                    },
                    actions = {
                        // Select All / Deselect All
                        ToolbarIconButton(
                            icon = Icons.Default.SelectAll,
                            description = IouStrings.selectAll()
                        ) {
                            if (selectedDebtIds.size == filteredDisplayItems.size) {
                                selectedDebtIds = emptySet()
                            } else {
                                selectedDebtIds = filteredDisplayItems.map { it.id }.toSet()
                            }
                        }

                        // Stop recurrence for selected recurring debts with confirmation
                        val selectedRecurring = filteredDisplayItems.filter { selectedDebtIds.contains(it.id) && it.isRecurring && it.isRecurrenceActive }
                        if (selectedRecurring.isNotEmpty()) {
                            ToolbarIconButton(
                                icon = Icons.Default.EventBusy,
                                description = IouStrings.stopRecurringBatch()
                            ) {
                                showStopRecurringBatchDialog = true
                            }
                        }

                        // Delete selected debts with confirmation
                        ToolbarIconButton(
                            icon = Icons.Default.Delete,
                            description = IouStrings.deleteSelected()
                        ) {
                            if (selectedDebtIds.isNotEmpty()) {
                                showDeleteBatchDebtsDialog = true
                            }
                        }

                        // Batch Pin / Unpin menu for selected debts
                        val selectedDebtsList = remember(selectedDebtIds, filteredDisplayItems) {
                            filteredDisplayItems.filter { selectedDebtIds.contains(it.id) }
                        }
                        val canRecordPartialPayment = selectedDebtsList.size == 1 && !isReadOnly
                        val canPinSelectedTop = selectedDebtsList.any { !it.isPinned }
                        val canPinSelectedBottom = selectedDebtsList.any { !it.isPinnedBottom }
                        val canUnpinSelected = selectedDebtsList.any { it.isPinned || it.isPinnedBottom }
                        if (canRecordPartialPayment || canPinSelectedTop || canPinSelectedBottom || canUnpinSelected) {
                            Box {
                                ToolbarIconButton(
                                    icon = Icons.Default.MoreVert,
                                    description = "More selection actions"
                                ) {
                                    showBatchMoreMenu = true
                                }
                                DropdownMenu(
                                    expanded = showBatchMoreMenu,
                                    onDismissRequest = { showBatchMoreMenu = false }
                                ) {
                                    if (canRecordPartialPayment) {
                                        val singleDebt = selectedDebtsList.first()
                                        DropdownMenuItem(
                                            text = { Text(IouStrings.recordPayment()) },
                                            leadingIcon = { Icon(Icons.Default.Payment, contentDescription = null, tint = primaryColor) },
                                            onClick = {
                                                showBatchMoreMenu = false
                                                isSelectionMode = false
                                                selectedDebtIds = emptySet()
                                                onNavigateToAddPayment(contactId, singleDebt.id)
                                            }
                                        )
                                    }
                                    if (canPinSelectedTop) {
                                        DropdownMenuItem(
                                            text = { Text("Pin Selected to Top") },
                                            leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) },
                                            onClick = {
                                                showBatchMoreMenu = false
                                                viewModel.batchSetDebtsPinned(selectedDebtIds.toList(), true)
                                                isSelectionMode = false
                                                selectedDebtIds = emptySet()
                                            }
                                        )
                                    }
                                    if (canPinSelectedBottom) {
                                        DropdownMenuItem(
                                            text = { Text("Pin Selected to Bottom") },
                                            leadingIcon = { Icon(Icons.Default.VerticalAlignBottom, contentDescription = null) },
                                            onClick = {
                                                showBatchMoreMenu = false
                                                viewModel.batchSetDebtsPinnedBottom(selectedDebtIds.toList(), true)
                                                isSelectionMode = false
                                                selectedDebtIds = emptySet()
                                            }
                                        )
                                    }
                                    if (canUnpinSelected) {
                                        DropdownMenuItem(
                                            text = { Text("Unpin Selected") },
                                            leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) },
                                            onClick = {
                                                showBatchMoreMenu = false
                                                viewModel.batchUnpinDebts(selectedDebtIds.toList())
                                                isSelectionMode = false
                                                selectedDebtIds = emptySet()
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = primaryColor,
                        titleContentColor = Color.White
                    )
                )
            } else {
                TopAppBar(
                    title = {
                        val firstName = person?.name?.trim()?.split(Regex("\\s+"))?.firstOrNull() ?: person?.name ?: "Contact"
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { showEditContactDialog = true }
                        ) {
                            Text(
                                text = firstName,
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (person?.isPinned == true) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(Icons.Default.PushPin, contentDescription = "Pinned to Top", tint = Color.White, modifier = Modifier.size(14.dp))
                            } else if (person?.isPinnedBottom == true) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(Icons.Default.VerticalAlignBottom, contentDescription = "Pinned to Bottom", tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = {
                            if (activePersonFolderId != null) {
                                val current = personFolders.find { it.id == activePersonFolderId }
                                activePersonFolderId = current?.parentFolderId
                            } else {
                                handleNavigateBack()
                            }
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                    },
                    actions = {
                        // Undo & Redo buttons (long-press Undo to dismiss)
                        if (hasPendingUndo) {
                            ToolbarIconButton(
                                icon = Icons.Default.Undo,
                                description = "${IouStrings.undo()} (Long press to dismiss)",
                                onLongClick = { viewModel.dismissUndo() }
                            ) {
                                viewModel.undo()
                            }
                        }
                        if (hasPendingRedo) {
                            ToolbarIconButton(icon = Icons.Default.Redo, description = IouStrings.redo()) {
                                viewModel.redo()
                            }
                        }

                        // Call button if phone exists
                        if (!person?.phone.isNullOrBlank()) {
                            ToolbarIconButton(icon = Icons.Default.Call, description = "Call contact") {
                                try {
                                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${person.phone}"))
                                    context.startActivity(intent)
                                } catch (_: Exception) {}
                            }
                        }

                        // Search button (searches debts in this contact)
                        ToolbarIconButton(
                            icon = if (isSearchActive) Icons.Default.Clear else Icons.Default.Search,
                            description = str("Search debts", "بحث في المعاملات", "Rechercher", "Buscar", "Suchen")
                        ) {
                            isSearchActive = !isSearchActive
                            if (!isSearchActive) searchQuery = ""
                        }

                        // 3-Dots Menu
                        ToolbarIconButton(icon = Icons.Default.MoreVert, description = str("More", "المزيد", "Plus", "Más", "Mehr")) {
                            showMenu = true
                        }

                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            if (!isReadOnly) {
                                DropdownMenuItem(
                                    text = { Text(if (activePersonFolderId != null) str("New Subfolder", "مجلد فرعي جديد", "Nouveau sous-dossier", "Nueva subcarpeta", "Neuer Unterordner") else str("New Folder", "مجلد جديد", "Nouveau dossier", "Nueva carpeta", "Neuer Ordner")) },
                                    leadingIcon = { Icon(Icons.Default.Folder, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        parentFolderForNewFolder = activePersonFolderId
                                        showCreatePersonFolderDialog = true
                                    }
                                )
                                if (person != null) {
                                    if (!person.isPinned) {
                                        DropdownMenuItem(
                                            text = { Text("Pin Contact to Top") },
                                            leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) },
                                            onClick = {
                                                showMenu = false
                                                viewModel.setPersonPinned(person.id, true)
                                            }
                                        )
                                    }
                                    if (!person.isPinnedBottom) {
                                        DropdownMenuItem(
                                            text = { Text("Pin Contact to Bottom") },
                                            leadingIcon = { Icon(Icons.Default.VerticalAlignBottom, contentDescription = null) },
                                            onClick = {
                                                showMenu = false
                                                viewModel.setPersonPinnedBottom(person.id, true)
                                            }
                                        )
                                    }
                                    if (person.isPinned || person.isPinnedBottom) {
                                        DropdownMenuItem(
                                            text = { Text("Unpin Contact") },
                                            leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) },
                                            onClick = {
                                                showMenu = false
                                                viewModel.unpinPerson(person.id)
                                            }
                                        )
                                    }
                                    if (!person.isFavorite) {
                                        DropdownMenuItem(
                                            text = { Text("Add to Favorites") },
                                            leadingIcon = { Icon(Icons.Default.Star, contentDescription = null) },
                                            onClick = {
                                                showMenu = false
                                                viewModel.togglePersonFavorite(person.id, false)
                                            }
                                        )
                                    } else {
                                        DropdownMenuItem(
                                            text = { Text("Remove from Favorites") },
                                            leadingIcon = { Icon(Icons.Default.StarBorder, contentDescription = null) },
                                            onClick = {
                                                showMenu = false
                                                viewModel.togglePersonFavorite(person.id, true)
                                            }
                                        )
                                    }
                                }
                            }
                            DropdownMenuItem(
                                text = { Text(IouStrings.filterAndSort()) },
                                leadingIcon = { Icon(Icons.Default.FilterList, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    showFilterSortDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(IouStrings.exportPdfStatement()) },
                                leadingIcon = { Icon(Icons.Default.PictureAsPdf, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    showPdfDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(str("Edit Contact Details", "تعديل بيانات الشخص", "Modifier les coordonnées", "Editar datos del contacto", "Kontaktdetails bearbeiten")) },
                                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    showEditContactDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    val days = person?.autoDeleteDays ?: 0
                                    Text(
                                        if (days > 0) {
                                            str("Auto-Merge Old Debts (${days}d)", "دمج الديون القديمة تلقائياً (${days}ي)", "Fusion auto (${days}j)", "Auto-fusionar (${days}d)", "Auto-Merge (${days}T)")
                                        } else {
                                            str("Auto-Merge Old Debts", "دمج الديون القديمة تلقائياً", "Fusion auto des dettes", "Auto-fusionar deudas antiguas", "Alte Schulden zusammenführen")
                                        }
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Merge,
                                        contentDescription = null,
                                        tint = if ((person?.autoDeleteDays ?: 0) > 0) Color(0xFFB45309) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    pendingAutoDeleteDays = if ((person?.autoDeleteDays ?: 0) > 0) {
                                        person?.autoDeleteDays ?: PersonAutoDeleteHelper.DEFAULT_PERSON_AUTO_DELETE_DAYS
                                    } else {
                                        PersonAutoDeleteHelper.DEFAULT_PERSON_AUTO_DELETE_DAYS
                                    }
                                    showAutoDeleteDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(str("Settle All Debts (Zero Balance)", "تصفية كل الحسابات (تصفير)", "Tout solder (Solde nul)", "Saldar todas las deudas", "Alle Schulden begleichen")) },
                                leadingIcon = { Icon(Icons.Default.Clear, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    viewModel.settleAll(contactId)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(str("Select Multiple Debts", "تحديد معاملات متعددة", "Sélectionner plusieurs", "Seleccionar varias deudas", "Mehrere Schulden auswählen")) },
                                leadingIcon = { Icon(Icons.Default.SelectAll, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    isSelectionMode = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(IouStrings.settings()) },
                                leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onNavigateToSettings()
                                }
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = primaryColor,
                        titleContentColor = Color.White
                    )
                )
            }
        },
        floatingActionButton = {
            if (!isReadOnly) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (copiedItem != null && (copiedItem?.first == "DEBT" || copiedItem?.first == "CUT_DEBT")) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.secondary,
                        contentColor = Color.White,
                        shadowElevation = 6.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .clickable { viewModel.pasteCopiedItem(destinationFolderId = 0L, targetPersonId = contactId) }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.ContentPaste, contentDescription = "Paste Debt", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Paste Debt", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .clickable { viewModel.clearCopiedItem() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Skip paste", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                ExtendedFloatingActionButton(
                    onClick = {
                        if (isSelectionMode) {
                            isSelectionMode = false
                            selectedDebtIds = emptySet()
                        }
                        onNavigateToAddDebt(contactId, activePersonFolderId)
                    },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text(IouStrings.addDebt(), fontWeight = FontWeight.Bold) },
                    containerColor = primaryColor,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp)
                )
            }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // In-Contact Search Bar (searches debts only)
            AnimatedVisibility(visible = isSearchActive) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 2.dp
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(str("Search debts by note or amount...", "بحث في المعاملات بالبيان أو المبلغ...", "Rechercher par note ou montant...", "Buscar por nota o importe...", "Nach Notiz oder Betrag suchen...")) },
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
                            .focusRequester(searchFocusRequester)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            val listState = rememberLazyListState()
            val isScrolled by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 30 } }

            // 1-Line Sticky Summary Header when scrolling up (summarizes full name, phone, and total debt in one line)
            AnimatedVisibility(visible = isScrolled) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.95f),
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(avatarColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = initials.ifBlank { "•" },
                                    color = Color.White,
                                    style = TextStyle(
                                        fontSize = 11.sp,
                                        lineHeight = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        lineHeightStyle = LineHeightStyle(
                                            alignment = LineHeightStyle.Alignment.Center,
                                            trim = LineHeightStyle.Trim.Both
                                        )
                                    ),
                                    maxLines = 1
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = person?.name ?: "Contact",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        val net = summary?.netBalance ?: 0.0
                        Text(
                            text = summary?.formatBalancesSummary(currency) ?: "0.00",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (net > 0) Color(0xFF16A34A) else if (net < 0) Color(0xFFDC2626) else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Active Filter Indicator Line with clear (X) button
            if (contactFilter != FilterOption.ALL) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.045f),
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.FilterAlt,
                                contentDescription = null,
                                tint = Color(0xFF2563EB),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            val filterText = when (contactFilter) {
                                FilterOption.THEY_OWE -> "Filter: They Owe Me (+)"
                                FilterOption.I_OWE -> "Filter: I Owe Them (-)"
                                FilterOption.WITH_PAYMENTS -> "Filter: With Partial Payments"
                                FilterOption.SETTLED -> "Filter: Settled Records"
                                FilterOption.RECURRING -> "Filter: Recurring Debts"
                                else -> "Filter Active"
                            }
                            Text(
                                text = filterText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = { contactFilter = FilterOption.ALL },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Clear filter",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Contact Profile & Net Balance Card composable (shaded & clearly separable from debt list)
            val profileBalanceCard: @Composable () -> Unit = {
                val net = summary?.netBalance ?: 0.0
                val balanceTint = when {
                    net > 0 -> Color(0xFF16A34A)
                    net < 0 -> Color(0xFFDC2626)
                    else -> MaterialTheme.colorScheme.onSurface
                }
                val balanceBadgeBg = when {
                    net > 0 -> Color(0xFFDCFCE7)
                    net < 0 -> Color(0xFFFFE4E6)
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
                Column(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 8.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { showEditContactDialog = true },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.055f),
                        border = null,
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(avatarColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = initials.ifBlank { "•" },
                                            color = Color.White,
                                            style = TextStyle(
                                                fontSize = 17.sp,
                                                lineHeight = 17.sp,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                                lineHeightStyle = LineHeightStyle(
                                                    alignment = LineHeightStyle.Alignment.Center,
                                                    trim = LineHeightStyle.Trim.Both
                                                )
                                            ),
                                            maxLines = 1
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = person?.name ?: "Contact",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (!person?.phone.isNullOrBlank()) {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = person.phone,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontSize = 13.sp,
                                                color = primaryColor,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        if ((person?.autoDeleteDays ?: 0) > 0) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            val autoDelDays = person?.autoDeleteDays ?: 0
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = Color(0xFFFEF3C7),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        pendingAutoDeleteDays = autoDelDays
                                                        showAutoDeleteDialog = true
                                                    }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Merge,
                                                        contentDescription = null,
                                                        tint = Color(0xFFB45309),
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = str(
                                                            "Auto-merge ${autoDelDays}d",
                                                            "دمج تلقائي ${autoDelDays}ي",
                                                            "Auto-fusion ${autoDelDays}j",
                                                            "Auto-fusión ${autoDelDays}d",
                                                            "Auto-Merge ${autoDelDays}T"
                                                        ),
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFF92400E),
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                // Shaded Balance summary pill + breakdown toggle
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    modifier = Modifier.clickable { isBreakdownExpanded = !isBreakdownExpanded }
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = balanceBadgeBg
                                    ) {
                                        Text(
                                            text = summary?.formatBalancesSummary(currency) ?: "0.00",
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = balanceTint
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = if (isBreakdownExpanded) "Hide details" else "View details",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = primaryColor
                                        )
                                        Icon(
                                            imageVector = if (isBreakdownExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = null,
                                            tint = primaryColor,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }

                            // Collapsible breakdown details
                            AnimatedVisibility(visible = isBreakdownExpanded) {
                                Column(modifier = Modifier.padding(top = 10.dp)) {
                                    HorizontalDivider(color = primaryColor.copy(alpha = 0.25f))
                                    Spacer(modifier = Modifier.height(6.dp))

                                    val sentMap = summary?.totalSentByCurrency ?: emptyMap()
                                    val recvMap = summary?.totalReceivedByCurrency ?: emptyMap()
                                    val allCurrencies = (sentMap.keys + recvMap.keys).toSet().ifEmpty { setOf("DEFAULT") }

                                    allCurrencies.forEach { code ->
                                        val curr = if (code != "DEFAULT") CurrencyHelper.getOptionByCode(code) else currency
                                        val sent = sentMap[code] ?: 0.0
                                        val recv = recvMap[code] ?: 0.0

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 2.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(str("Total Given / Owed to you:", "إجمالي اللي سلفته / اللي ليك:", "Total prêté / dû :", "Total prestado / debido:", "Gesamt verliehen / geschuldet:"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("+${CurrencyHelper.formatAmount(sent, curr)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF16A34A))
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 2.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(str("Total Received / Paid back:", "إجمالي المستلم / المسدد:", "Total reçu / remboursé :", "Total recibido / pagado:", "Gesamt erhalten / zurückgezahlt:"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("-${CurrencyHelper.formatAmount(recv, curr)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFDC2626))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    // Subtle separator between profile header and transactions
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                        thickness = 1.dp,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
            }

            val currentLevelFolders = remember(personFolders, activePersonFolderId) {
                if (activePersonFolderId == null) {
                    personFolders.filter { it.parentFolderId == null }
                } else {
                    personFolders.filter { it.parentFolderId == activePersonFolderId }
                }.sortedWith(compareBy<FolderEntity> { it.isPinnedBottom }.thenByDescending { it.isPinned }.thenBy { it.name.lowercase() })
            }
            val topAndNormalFolders = remember(currentLevelFolders) {
                currentLevelFolders.filter { !it.isPinnedBottom }
            }
            val bottomPinnedFolders = remember(currentLevelFolders) {
                currentLevelFolders.filter { it.isPinnedBottom }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = 0.dp,
                    bottom = if (!isReadOnly && copiedItem != null) 144.dp else if (!isReadOnly) 96.dp else 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // 1. Read-only banner if archived
                item {
                    if (isReadOnly) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "Archived Contact (Read-Only)",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                        Text(
                                            text = "All search, filter, and export features active",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
                                        )
                                    }
                                }
                                Button(
                                    onClick = {
                                        viewModel.restorePerson(contactId)
                                        Toast.makeText(context, "${person?.name ?: "Contact"} restored", Toast.LENGTH_SHORT).show()
                                        onNavigateBack()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(Icons.Default.Unarchive, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Restore", fontSize = 12.sp, color = Color.White)
                                }
                            }
                        }
                    }
                }

                // 2. Profile and Balance Card
                item {
                    profileBalanceCard()
                }

                // 3. Folder navigation header and "+ Folder" action
                item {
                    val activeFolder = if (activePersonFolderId != null) personFolders.find { it.id == activePersonFolderId } else null
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        if (activeFolder != null) {
                            val activeFolderDebts = displayItems.filter { it.folderId in getDescendantFolderIds(activeFolder.id, personFolders) }
                            val activeFolderNet = activeFolderDebts.sumOf {
                                val isThey = (it.isDebt == 0 && it.amount >= 0) || (it.amount > 0 && it.isDebt != 1)
                                if (isThey) abs(it.amount) else -abs(it.amount)
                            }
                            Surface(
                                onClick = { activePersonFolderId = activeFolder.parentFolderId },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                color = primaryColor.copy(alpha = 0.08f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.AutoMirrored.Default.ArrowBack, contentDescription = "Back", tint = primaryColor, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "📁 ${activeFolder.name}",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = primaryColor
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "${if (activeFolderNet >= 0) "+" else "-"}${CurrencyHelper.formatAmount(abs(activeFolderNet), currency)}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = if (activeFolderNet >= 0) Color(0xFF16A34A) else Color(0xFFDC2626)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        IconButton(
                                            onClick = { activePersonFolderId = null },
                                            modifier = Modifier.size(22.dp)
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = "Close folder", tint = primaryColor, modifier = Modifier.size(13.dp))
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (activePersonFolderId != null) "Subfolders & Debts" else "Debts & Folders",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // In-list folders for current level (top-pinned and normal folders)
                val renderPersonFolderRow: @Composable (FolderEntity) -> Unit = { f ->
                    val fDebts = displayItems.filter { it.folderId in getDescendantFolderIds(f.id, personFolders) }
                    val fNet = fDebts.sumOf {
                        val isThey = (it.isDebt == 0 && it.amount >= 0) || (it.amount > 0 && it.isDebt != 1)
                        if (isThey) abs(it.amount) else -abs(it.amount)
                    }
                    val subCount = personFolders.count { it.parentFolderId == f.id }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            onClick = { activePersonFolderId = f.id },
                            modifier = Modifier.fillMaxWidth(),
                            color = if (f.isPinnedBottom) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.06f) else Color.Transparent,
                            shape = if (f.isPinnedBottom) RoundedCornerShape(10.dp) else RoundedCornerShape(0.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(AvatarColors.getColor(f.colorIndex).copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = FolderIcons.getIcon(f.iconIndex),
                                            contentDescription = null,
                                            tint = AvatarColors.getColor(f.colorIndex),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(f.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                            if (f.isPinned) {
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Icon(
                                                    imageVector = Icons.Default.PushPin,
                                                    contentDescription = "Pinned to Top",
                                                    tint = primaryColor,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            } else if (f.isPinnedBottom) {
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Icon(
                                                    imageVector = Icons.Default.VerticalAlignBottom,
                                                    contentDescription = "Pinned to Bottom",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${fDebts.size} debts" + if (subCount > 0) " • $subCount subfolders" else "",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "${if (fNet >= 0) "+" else "-"}${CurrencyHelper.formatAmount(abs(fNet), currency)}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = if (fNet >= 0) Color(0xFF16A34A) else Color(0xFFDC2626)
                                        )
                                        Text(
                                            text = if (fNet >= 0) "they owe" else "you owe",
                                            fontSize = 9.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (!isReadOnly) {
                                        Box {
                                            IconButton(
                                                onClick = { menuOpenForFolderId = f.id },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(Icons.Default.MoreVert, contentDescription = "Folder options", modifier = Modifier.size(16.dp))
                                            }
                                            DropdownMenu(
                                                expanded = menuOpenForFolderId == f.id,
                                                onDismissRequest = { menuOpenForFolderId = null }
                                            ) {
                                                if (!f.isPinned) {
                                                    DropdownMenuItem(
                                                        text = { Text("Pin Folder to Top") },
                                                        leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) },
                                                        onClick = {
                                                            viewModel.setFolderPinned(f.id, true)
                                                            menuOpenForFolderId = null
                                                        }
                                                    )
                                                }
                                                if (!f.isPinnedBottom) {
                                                    DropdownMenuItem(
                                                        text = { Text("Pin Folder to Bottom") },
                                                        leadingIcon = { Icon(Icons.Default.VerticalAlignBottom, contentDescription = null) },
                                                        onClick = {
                                                            viewModel.setFolderPinnedBottom(f.id, true)
                                                            menuOpenForFolderId = null
                                                        }
                                                    )
                                                }
                                                if (f.isPinned || f.isPinnedBottom) {
                                                    DropdownMenuItem(
                                                        text = { Text("Unpin Folder") },
                                                        leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) },
                                                        onClick = {
                                                            viewModel.unpinFolder(f.id)
                                                            menuOpenForFolderId = null
                                                        }
                                                    )
                                                }
                                                DropdownMenuItem(
                                                    text = { Text("Add Subfolder") },
                                                    leadingIcon = { Icon(Icons.Default.Folder, contentDescription = null) },
                                                    onClick = {
                                                        parentFolderForNewFolder = f.id
                                                        showCreatePersonFolderDialog = true
                                                        menuOpenForFolderId = null
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Delete Folder", color = MaterialTheme.colorScheme.error) },
                                                    leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                                    onClick = {
                                                        personFolderToDelete = f
                                                        menuOpenForFolderId = null
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            thickness = 0.8.dp,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }

                if (topAndNormalFolders.isNotEmpty()) {
                    items(topAndNormalFolders, key = { "person_folder_${it.id}" }) { f ->
                        renderPersonFolderRow(f)
                    }
                }

                // 4. Empty State or Debt List
                if (currentLevelFolders.isEmpty() && filteredDisplayItems.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (searchQuery.isNotEmpty()) "No matching debts found" else if (activePersonFolderId != null) "No debts in this folder yet" else "No debts recorded for ${person?.name ?: "this contact"}.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    }
                } else {
                    itemsIndexed(filteredDisplayItems, key = { _, item -> item.id }) { index, item ->
                        val isSelected = selectedDebtIds.contains(item.id)
                        val payments = paymentsByParentDebt[item.id] ?: emptyList()
                        val hasPayments = payments.isNotEmpty()
                        val isExpanded = expandedDebtIds.contains(item.id)

                        val origAmount = abs(item.amount)
                        val totalPaid = payments.sumOf { abs(it.amount) }
                        val netRemaining = maxOf(0.0, origAmount - totalPaid)

                        val itemCurr = item.currencyCode?.let { CurrencyHelper.getOptionByCode(it) } ?: currency
                        val isTheyOwe = (item.isDebt == 0 && item.amount >= 0) || (item.amount > 0 && item.isDebt != 1)
                        var itemMenuExpanded by remember(item.id) { mutableStateOf(false) }

                        val debtItemContent = @Composable {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(13.dp))
                                        .focusProperties { canFocus = false }
                                        .combinedClickable(
                                            onClick = {
                                                focusManager.clearFocus()
                                                if (isSelectionMode) {
                                                    val set = selectedDebtIds.toMutableSet()
                                                    if (set.contains(item.id)) set.remove(item.id) else set.add(item.id)
                                                    selectedDebtIds = set
                                                    if (set.isEmpty()) isSelectionMode = false
                                                    lastSelectedIndex = index
                                                } else {
                                                if (onNavigateToViewDebt != null) {
                                                    onNavigateToViewDebt(item.id, person?.name ?: "", isReadOnly)
                                                } else {
                                                    itemToView = item
                                                }
                                                }
                                            },
                                            onLongClick = {
                                                focusManager.clearFocus()
                                                if (!isReadOnly) {
                                                    if (!isSelectionMode) {
                                                        isSelectionMode = true
                                                        selectedDebtIds = setOf(item.id)
                                                        lastSelectedIndex = index
                                                    } else {
                                                        val start = lastSelectedIndex ?: index
                                                        val min = minOf(start, index)
                                                        val max = maxOf(start, index)
                                                        val newSet = selectedDebtIds.toMutableSet()
                                                        for (i in min..max) {
                                                            if (i in filteredDisplayItems.indices) {
                                                                newSet.add(filteredDisplayItems[i].id)
                                                            }
                                                        }
                                                        selectedDebtIds = newSet
                                                    }
                                                }
                                            }
                                        ),
                                    shape = RoundedCornerShape(13.dp),
                                    color = when {
                                        isSelected -> primaryColor.copy(alpha = 0.13f)
                                        item.isPinnedBottom -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
                                        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.038f)
                                    },
                                    border = null,
                                    tonalElevation = 0.dp,
                                    shadowElevation = 0.dp
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                        // Row 1: Note / Description + Amount Display
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    if (isSelected) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(20.dp)
                                                                .clip(CircleShape)
                                                                .background(primaryColor),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Check,
                                                                contentDescription = "Selected",
                                                                tint = Color.White,
                                                                modifier = Modifier.size(12.dp)
                                                            )
                                                        }
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .size(7.dp)
                                                            .clip(CircleShape)
                                                            .background(if (isTheyOwe) Color(0xFF16A34A) else Color(0xFFDC2626))
                                                    )
                                                    Spacer(modifier = Modifier.width(5.dp))
                                                    Text(
                                                        text = item.note?.ifBlank { null } ?: (if (isTheyOwe) "Payment" else "Debt Record"),
                                                        fontSize = 15.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    if (item.isPinned) {
                                                        Spacer(modifier = Modifier.width(5.dp))
                                                        Icon(
                                                            imageVector = Icons.Default.PushPin,
                                                            contentDescription = "Pinned to Top",
                                                            tint = primaryColor,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                    }
                                                    if (item.isPinnedBottom) {
                                                        Spacer(modifier = Modifier.width(5.dp))
                                                        Icon(
                                                            imageVector = Icons.Default.VerticalAlignBottom,
                                                            contentDescription = "Pinned to Bottom",
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                    }
                                                }

                                                Spacer(modifier = Modifier.height(2.dp))
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = IouDatePickerDefaults.sanitizeMonthText(dateFormat.format(Date(item.date))),
                                                        fontSize = 11.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )

                                                    // Assigned folder badge if any
                                                    if (item.folderId != 0L) {
                                                        val assignedFolder = personFolders.find { it.id == item.folderId }
                                                        if (assignedFolder != null) {
                                                            Surface(
                                                                shape = RoundedCornerShape(4.dp),
                                                                color = AvatarColors.getColor(assignedFolder.colorIndex).copy(alpha = 0.14f)
                                                            ) {
                                                                Row(
                                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                                                    verticalAlignment = Alignment.CenterVertically
                                                                ) {
                                                                    Icon(
                                                                        imageVector = FolderIcons.getIcon(assignedFolder.iconIndex),
                                                                        contentDescription = null,
                                                                        tint = AvatarColors.getColor(assignedFolder.colorIndex),
                                                                        modifier = Modifier.size(10.dp)
                                                                    )
                                                                    Spacer(modifier = Modifier.width(3.dp))
                                                                    Text(
                                                                        text = assignedFolder.name,
                                                                        fontSize = 10.sp,
                                                                        color = AvatarColors.getColor(assignedFolder.colorIndex),
                                                                        fontWeight = FontWeight.SemiBold
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }

                                                    if (item.isRecurring) {
                                                        Surface(
                                                            shape = RoundedCornerShape(4.dp),
                                                            color = if (item.isRecurrenceActive) primaryColor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Icon(
                                                                    imageVector = if (item.isRecurrenceActive) Icons.Default.Repeat else Icons.Default.EventBusy,
                                                                    contentDescription = "Recurring",
                                                                    tint = if (item.isRecurrenceActive) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    modifier = Modifier.size(10.dp)
                                                                )
                                                                Spacer(modifier = Modifier.width(3.dp))
                                                                Text(
                                                                    text = RecurrenceHelper.formatRecurrenceBadge(item.recurrenceInterval, item.isRecurrenceActive),
                                                                    fontSize = 10.sp,
                                                                    color = if (item.isRecurrenceActive) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    fontWeight = FontWeight.SemiBold
                                                                )
                                                            }
                                                        }
                                                    } else if (item.recurrenceSeriesId != null && item.recurrenceSeriesId in activeRecurringSeriesIds) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Repeat,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                                                modifier = Modifier.size(9.dp)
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
                                                }
                                            }

                                            // Amount on the right
                                            Column(horizontalAlignment = Alignment.End) {
                                                if (hasPayments) {
                                                    Text(
                                                        text = "${if (isTheyOwe) "+" else "-"}${CurrencyHelper.formatAmount(netRemaining, itemCurr)}",
                                                        fontSize = 16.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isTheyOwe) Color(0xFF16A34A) else Color(0xFFDC2626)
                                                    )
                                                    Text(
                                                        text = "rem. of ${CurrencyHelper.formatAmount(origAmount, itemCurr)}",
                                                        fontSize = 10.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                } else {
                                                    Text(
                                                        text = "${if (isTheyOwe) "+" else "-"}${CurrencyHelper.formatAmount(origAmount, itemCurr)}",
                                                        fontSize = 16.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isTheyOwe) Color(0xFF16A34A) else Color(0xFFDC2626)
                                                    )
                                                    Text(
                                                        text = if (isTheyOwe) "they owe you" else "you owe them",
                                                        fontSize = 10.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }

                                        // Action buttons & Collapsed partial payments toggle
                                        val isActionsExpanded = expandedActionDebtIds.contains(item.id)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (hasPayments) {
                                                Row(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .clickable {
                                                            expandedDebtIds = if (isExpanded) expandedDebtIds - item.id else expandedDebtIds + item.id
                                                        }
                                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = "${payments.size} payment(s)",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            } else {
                                                Spacer(modifier = Modifier.width(1.dp))
                                            }

                                            // Expand quick actions & 3-dot Menu
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(
                                                    onClick = {
                                                        expandedActionDebtIds = if (isActionsExpanded) {
                                                            expandedActionDebtIds - item.id
                                                        } else {
                                                            expandedActionDebtIds + item.id
                                                        }
                                                    },
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (isActionsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                        contentDescription = if (isActionsExpanded) "Hide actions" else "Show actions",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                if (!isReadOnly) {
                                                    Box {
                                                        IconButton(
                                                            onClick = { itemMenuExpanded = true },
                                                            modifier = Modifier.size(28.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.MoreVert,
                                                                contentDescription = "Debt options",
                                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                        DropdownMenu(
                                                            expanded = itemMenuExpanded,
                                                            onDismissRequest = { itemMenuExpanded = false }
                                                        ) {
                                                            if (!item.isPinned) {
                                                                DropdownMenuItem(
                                                                    text = { Text("Pin to Top") },
                                                                    leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null, tint = primaryColor) },
                                                                    onClick = {
                                                                        itemMenuExpanded = false
                                                                        viewModel.setDebtPinned(item.id, true)
                                                                    }
                                                                )
                                                            }
                                                            if (!item.isPinnedBottom) {
                                                                DropdownMenuItem(
                                                                    text = { Text("Pin to Bottom") },
                                                                    leadingIcon = { Icon(Icons.Default.VerticalAlignBottom, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                                                                    onClick = {
                                                                        itemMenuExpanded = false
                                                                        viewModel.setDebtPinnedBottom(item.id, true)
                                                                    }
                                                                )
                                                            }
                                                            if (item.isPinned || item.isPinnedBottom) {
                                                                DropdownMenuItem(
                                                                    text = { Text("Unpin") },
                                                                    leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                                                                    onClick = {
                                                                        itemMenuExpanded = false
                                                                        viewModel.unpinDebt(item.id)
                                                                    }
                                                                )
                                                            }
                                                            DropdownMenuItem(
                                                                text = { Text("Move to Folder") },
                                                                leadingIcon = { Icon(Icons.Default.Folder, contentDescription = null) },
                                                                onClick = {
                                                                    itemMenuExpanded = false
                                                                    debtToAssignFolder = item
                                                                }
                                                            )
                                                            DropdownMenuItem(
                                                                text = { Text("Record Payment") },
                                                                leadingIcon = { Icon(Icons.Default.Payment, contentDescription = null, tint = primaryColor) },
                                                                onClick = {
                                                                    itemMenuExpanded = false
                                                                    onNavigateToAddPayment(contactId, item.id)
                                                                }
                                                            )
                                                            DropdownMenuItem(
                                                                text = { Text("Edit Debt") },
                                                                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = primaryColor) },
                                                                onClick = {
                                                                    itemMenuExpanded = false
                                                                    onNavigateToEditDebt(item.id)
                                                                }
                                                            )
                                                            DropdownMenuItem(
                                                                text = { Text("Copy Debt") },
                                                                leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                                                                onClick = {
                                                                    itemMenuExpanded = false
                                                                    viewModel.copyItem("DEBT", item.id)
                                                                }
                                                            )
                                                            DropdownMenuItem(
                                                                text = { Text("Cut / Move Debt") },
                                                                leadingIcon = { Icon(Icons.Default.ContentCut, contentDescription = null) },
                                                                onClick = {
                                                                    itemMenuExpanded = false
                                                                    viewModel.cutItem("DEBT", item.id)
                                                                }
                                                            )
                                                            if (item.isRecurring) {
                                                                DropdownMenuItem(
                                                                    text = { Text(if (item.isRecurrenceActive) "Stop Recurrence" else "Resume Recurrence") },
                                                                    leadingIcon = {
                                                                        Icon(
                                                                            imageVector = if (item.isRecurrenceActive) Icons.Default.EventBusy else Icons.Default.PlayArrow,
                                                                            contentDescription = null,
                                                                            tint = if (item.isRecurrenceActive) MaterialTheme.colorScheme.error else Color(0xFF16A34A)
                                                                        )
                                                                    },
                                                                    onClick = {
                                                                        itemMenuExpanded = false
                                                                        if (item.isRecurrenceActive) viewModel.stopRecurring(item.id)
                                                                        else viewModel.resumeRecurring(item.id)
                                                                    }
                                                                )
                                                            }
                                                            DropdownMenuItem(
                                                                text = { Text("Delete Debt", color = MaterialTheme.colorScheme.error) },
                                                                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                                                onClick = {
                                                                    itemMenuExpanded = false
                                                                    itemToDeleteConfirm = item
                                                                }
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        // Expandable Actions Strip
                                        AnimatedVisibility(visible = isActionsExpanded) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 4.dp)
                                            ) {
                                                HorizontalDivider(
                                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                                    thickness = 0.6.dp
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.End,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    // Assign / Move to Folder
                                                    if (!isReadOnly) {
                                                        IconButton(
                                                            onClick = { debtToAssignFolder = item },
                                                            modifier = Modifier.size(30.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Folder,
                                                                contentDescription = "Assign Folder",
                                                                tint = if (item.folderId != 0L) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                                                modifier = Modifier.size(15.dp)
                                                            )
                                                        }
                                                    }

                                                    // Pin / Unpin Debt
                                                    if (!isReadOnly) {
                                                        if (!item.isPinned) {
                                                            IconButton(
                                                                onClick = {
                                                                    viewModel.setDebtPinned(item.id, true)
                                                                    Toast.makeText(context, "Pinned debt to top", Toast.LENGTH_SHORT).show()
                                                                },
                                                                modifier = Modifier.size(30.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Default.PushPin,
                                                                    contentDescription = "Pin to Top",
                                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    modifier = Modifier.size(15.dp)
                                                                )
                                                            }
                                                        }
                                                        if (!item.isPinnedBottom) {
                                                            IconButton(
                                                                onClick = {
                                                                    viewModel.setDebtPinnedBottom(item.id, true)
                                                                    Toast.makeText(context, "Pinned debt to bottom", Toast.LENGTH_SHORT).show()
                                                                },
                                                                modifier = Modifier.size(30.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Default.VerticalAlignBottom,
                                                                    contentDescription = "Pin to Bottom",
                                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    modifier = Modifier.size(15.dp)
                                                                )
                                                            }
                                                        }
                                                        if (item.isPinned || item.isPinnedBottom) {
                                                            IconButton(
                                                                onClick = {
                                                                    viewModel.unpinDebt(item.id)
                                                                    Toast.makeText(context, "Unpinned debt", Toast.LENGTH_SHORT).show()
                                                                },
                                                                modifier = Modifier.size(30.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = if (item.isPinnedBottom) Icons.Default.VerticalAlignBottom else Icons.Default.PushPin,
                                                                    contentDescription = "Unpin",
                                                                    tint = primaryColor,
                                                                    modifier = Modifier.size(15.dp)
                                                                )
                                                            }
                                                        }
                                                    }

                                                    // Record Payment for this debt
                                                    if (!isReadOnly) {
                                                        IconButton(
                                                            onClick = {
                                                                Toast.makeText(context, "Record partial payment", Toast.LENGTH_SHORT).show()
                                                                onNavigateToAddPayment(contactId, item.id)
                                                            },
                                                            modifier = Modifier.size(30.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Payment,
                                                                contentDescription = "Pay",
                                                                tint = primaryColor,
                                                                modifier = Modifier.size(15.dp)
                                                            )
                                                        }
                                                    }

                                                    // Copy Debt
                                                    IconButton(
                                                        onClick = {
                                                            viewModel.copyItem("DEBT", item.id)
                                                            Toast.makeText(context, "Debt copied to clipboard", Toast.LENGTH_SHORT).show()
                                                        },
                                                        modifier = Modifier.size(30.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.ContentCopy,
                                                            contentDescription = "Copy Debt",
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                    }

                                                    // Cut / Move Debt
                                                    if (!isReadOnly) {
                                                        IconButton(
                                                            onClick = {
                                                                viewModel.cutItem("DEBT", item.id)
                                                                Toast.makeText(context, "Debt cut (ready to move)", Toast.LENGTH_SHORT).show()
                                                            },
                                                            modifier = Modifier.size(30.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.ContentCut,
                                                                contentDescription = "Cut Debt",
                                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                modifier = Modifier.size(15.dp)
                                                            )
                                                        }
                                                    }

                                                    // Edit Debt
                                                    if (!isReadOnly) {
                                                        IconButton(
                                                            onClick = {
                                                                Toast.makeText(context, "Edit debt details", Toast.LENGTH_SHORT).show()
                                                                onNavigateToEditDebt(item.id)
                                                            },
                                                            modifier = Modifier.size(30.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Edit,
                                                                contentDescription = "Edit",
                                                                tint = primaryColor,
                                                                modifier = Modifier.size(15.dp)
                                                            )
                                                        }
                                                    }

                                                    // Stop or Resume Recurring schedule
                                                    if (item.isRecurring && !isReadOnly) {
                                                        if (item.isRecurrenceActive) {
                                                            IconButton(
                                                                onClick = { viewModel.stopRecurring(item.id) },
                                                                modifier = Modifier.size(30.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Default.EventBusy,
                                                                    contentDescription = "Stop Recurrence",
                                                                    tint = MaterialTheme.colorScheme.error,
                                                                    modifier = Modifier.size(15.dp)
                                                                )
                                                            }
                                                        } else {
                                                            IconButton(
                                                                onClick = { viewModel.resumeRecurring(item.id) },
                                                                modifier = Modifier.size(30.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Default.PlayArrow,
                                                                    contentDescription = "Resume Recurrence",
                                                                    tint = Color(0xFF16A34A),
                                                                    modifier = Modifier.size(15.dp)
                                                                )
                                                            }
                                                        }
                                                    }

                                                    // Delete Debt
                                                    if (!isReadOnly) {
                                                        IconButton(
                                                            onClick = {
                                                                Toast.makeText(context, "Delete debt", Toast.LENGTH_SHORT).show()
                                                                itemToDeleteConfirm = item
                                                            },
                                                            modifier = Modifier.size(30.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Delete,
                                                                contentDescription = "Delete",
                                                                tint = MaterialTheme.colorScheme.error,
                                                                modifier = Modifier.size(15.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        // Collapsed partial payment details
                                        AnimatedVisibility(visible = isExpanded && hasPayments) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 8.dp)
                                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                                    .padding(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text("Payment History:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                payments.forEach { p ->
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(p.note ?: "Payment", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                                            Text(IouDatePickerDefaults.sanitizeMonthText(dateFormat.format(Date(p.date))), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                        }
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Text(
                                                                text = "-${CurrencyHelper.formatAmount(abs(p.amount), itemCurr)}",
                                                                fontSize = 12.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = Color(0xFF16A34A)
                                                            )
                                                            if (!isReadOnly) {
                                                                Spacer(modifier = Modifier.width(4.dp))
                                                                IconButton(
                                                                    onClick = { paymentToEdit = p },
                                                                    modifier = Modifier.size(28.dp)
                                                                ) {
                                                                    Icon(Icons.Default.Edit, contentDescription = "Edit Payment", tint = primaryColor, modifier = Modifier.size(14.dp))
                                                                }
                                                                IconButton(
                                                                    onClick = { paymentToDeleteConfirm = p },
                                                                    modifier = Modifier.size(28.dp)
                                                                ) {
                                                                    Icon(Icons.Default.Delete, contentDescription = "Delete Payment", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(14.dp))
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Swipe-to-dismiss is bypassed completely when swipe is disabled or screen is read-only!
                        // This prevents any horizontal touch interception during vertical scrolling.
                        if (swipeEnabled && !isReadOnly) {
                            val dismissState = rememberSwipeToDismissBoxState(
                                confirmValueChange = { value ->
                                    when (value) {
                                        SwipeToDismissBoxValue.StartToEnd -> {
                                            onNavigateToEditDebt(item.id)
                                            false
                                        }
                                        SwipeToDismissBoxValue.EndToStart -> {
                                            itemToDeleteConfirm = item
                                            false
                                        }
                                        SwipeToDismissBoxValue.Settled -> false
                                    }
                                }
                            )

                            SwipeToDismissBox(
                                state = dismissState,
                                enableDismissFromStartToEnd = true,
                                enableDismissFromEndToStart = true,
                                backgroundContent = {
                                    val direction = dismissState.dismissDirection
                                    val color by animateColorAsState(
                                        when (dismissState.targetValue) {
                                            SwipeToDismissBoxValue.StartToEnd -> Color(0xFF2563EB)
                                            SwipeToDismissBoxValue.EndToStart -> Color(0xFFDC2626)
                                            SwipeToDismissBoxValue.Settled -> Color.Transparent
                                        },
                                        label = "debt_swipe_bg"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(color)
                                            .padding(horizontal = 20.dp),
                                        contentAlignment = if (direction == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart else Alignment.CenterEnd
                                    ) {
                                        if (direction == SwipeToDismissBoxValue.StartToEnd) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit", tint = Color.White)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text("Edit", color = Color.White, fontWeight = FontWeight.Bold)
                                            }
                                        } else if (direction == SwipeToDismissBoxValue.EndToStart) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("Delete", color = Color.White, fontWeight = FontWeight.Bold)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.White)
                                            }
                                        }
                                    }
                                }
                            ) {
                                debtItemContent()
                            }
                        } else {
                            debtItemContent()
                        }
                    }
                }
                if (bottomPinnedFolders.isNotEmpty()) {
                    items(bottomPinnedFolders, key = { "person_folder_bottom_${it.id}" }) { f ->
                        renderPersonFolderRow(f)
                    }
                }
            }
        }
    }
    // Filter & Sort Dialog for debts
    if (showFilterSortDialog) {
        AlertDialog(
            onDismissRequest = { showFilterSortDialog = false },
            title = { Text("Filter & Sort Debts", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("FILTER BY", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    listOf(
                        FilterOption.ALL to "All Transactions",
                        FilterOption.THEY_OWE to "They Owe Me (+)",
                        FilterOption.I_OWE to "I Owe Them (-)",
                        FilterOption.WITH_PAYMENTS to "With Partial Payments",
                        FilterOption.SETTLED to "Fully Settled",
                        FilterOption.RECURRING to "Recurring Debts"
                    ).forEach { (opt, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { contactFilter = opt }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = contactFilter == opt, onClick = { contactFilter = opt })
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(label, fontSize = 13.sp)
                        }
                    }

                    HorizontalDivider()

                    Text("SORT BY", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    listOf(
                        SortOption.DATE_DESC to "Date (Newest First) [Default]",
                        SortOption.DATE_ASC to "Date (Oldest First)",
                        SortOption.AMOUNT_DESC to "Amount (High to Low)",
                        SortOption.AMOUNT_ASC to "Amount (Low to High)"
                    ).forEach { (opt, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.setContactSortOption(opt) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = contactSort == opt, onClick = { viewModel.setContactSortOption(opt) })
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(label, fontSize = 13.sp)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showFilterSortDialog = false }) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showFilterSortDialog = false }) { Text("Cancel") }
            }
        )
    }

    var pdfLanguage by remember { mutableStateOf("en") }

    // PDF Statement Export Dialog (Brief vs Detailed + English / Arabic)
    if (showPdfDialog) {
        AlertDialog(
            onDismissRequest = { showPdfDialog = false },
            title = { Text("Export Debt Statement", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Select Language / اختر اللغة:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilterChip(
                            selected = pdfLanguage == "en",
                            onClick = { pdfLanguage = "en" },
                            label = { Text("English") }
                        )
                        FilterChip(
                            selected = pdfLanguage == "ar",
                            onClick = { pdfLanguage = "ar" },
                            label = { Text("العربية (Arabic)") }
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Choose statement format for ${person?.name}:", fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            showPdfDialog = false
                            if (person != null) viewModel.exportPdfForPerson(person, allPersonItems, isDetailed = false, language = pdfLanguage)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (pdfLanguage == "ar") "ملخص الحساب (موجز الأرصدة)" else "Brief Summary (Overview of balances)")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            showPdfDialog = false
                            if (person != null) viewModel.exportPdfForPerson(person, allPersonItems, isDetailed = true, language = pdfLanguage)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (pdfLanguage == "ar") "كشف حساب تفصيلي (جميع المعاملات والتواريخ)" else "Detailed Statement (Every transaction & date)")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showPdfDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Delete Single Debt Confirmation (with "Delete This Only" vs "Delete & Stop Future Events" for latest recurring debt)
    itemToDeleteConfirm?.let { item ->
        val askStopFuture = viewModel.isLatestRecurringWithFutureEvents(item)
        if (askStopFuture) {
            AlertDialog(
                onDismissRequest = { itemToDeleteConfirm = null },
                title = { Text("Delete Recurring Debt?", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("This is an active recurring debt. Would you like to delete only this debt (future recurring events continue) or delete it and stop future recurring events?")
                        OutlinedButton(
                            onClick = {
                                viewModel.deleteRecurringDebtWithStopOption(item, stopFutureEvents = false)
                                itemToDeleteConfirm = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Delete This Only", fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = {
                                viewModel.deleteRecurringDebtWithStopOption(item, stopFutureEvents = true)
                                itemToDeleteConfirm = null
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
                    TextButton(onClick = { itemToDeleteConfirm = null }) { Text("Cancel") }
                }
            )
        } else {
            AlertDialog(
                onDismissRequest = { itemToDeleteConfirm = null },
                title = { Text("Move to Recycle Bin?", fontWeight = FontWeight.Bold) },
                text = { Text("This entry will be moved to the Recycle Bin. You can restore it within 30 days.") },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.moveDebtToRecycleBin(item)
                            itemToDeleteConfirm = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Move to Bin")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { itemToDeleteConfirm = null }) { Text("Cancel") }
                }
            )
        }
    }

    // Delete Multiple Debts Confirmation
    if (showDeleteBatchDebtsDialog && selectedDebtIds.isNotEmpty()) {
        val selectedList = filteredDisplayItems.filter { selectedDebtIds.contains(it.id) }
        val hasRecurringToStop = selectedList.any { viewModel.isLatestRecurringWithFutureEvents(it) }
        if (hasRecurringToStop) {
            AlertDialog(
                onDismissRequest = { showDeleteBatchDebtsDialog = false },
                title = { Text("Delete Recurring Debt(s)?", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Your selection includes active recurring debt(s). Would you like to delete only the selected records (future recurring events continue) or delete them and stop future recurring events?")
                        OutlinedButton(
                            onClick = {
                                viewModel.deleteDebtsWithStopOption(selectedDebtIds.toList(), stopFutureEvents = false) {
                                    isSelectionMode = false
                                    selectedDebtIds = emptySet()
                                    lastSelectedIndex = null
                                    showDeleteBatchDebtsDialog = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Delete Selected Only", fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = {
                                viewModel.deleteDebtsWithStopOption(selectedDebtIds.toList(), stopFutureEvents = true) {
                                    isSelectionMode = false
                                    selectedDebtIds = emptySet()
                                    lastSelectedIndex = null
                                    showDeleteBatchDebtsDialog = false
                                }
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
                    TextButton(onClick = { showDeleteBatchDebtsDialog = false }) { Text("Cancel") }
                }
            )
        } else {
            AlertDialog(
                onDismissRequest = { showDeleteBatchDebtsDialog = false },
                title = { Text("Move ${selectedDebtIds.size} Debt(s) to Recycle Bin?", fontWeight = FontWeight.Bold) },
                text = { Text("Are you sure you want to move ${selectedDebtIds.size} selected transaction(s) to the Recycle Bin? You can restore them within 30 days.") },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deleteDebtsByIds(selectedDebtIds.toList()) {
                                isSelectionMode = false
                                selectedDebtIds = emptySet()
                                lastSelectedIndex = null
                                showDeleteBatchDebtsDialog = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Move to Bin")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteBatchDebtsDialog = false }) { Text("Cancel") }
                }
            )
        }
    }

    // Stop Recurring Confirmation Dialog
    if (showStopRecurringBatchDialog && selectedDebtIds.isNotEmpty()) {
        val selectedRecurring = filteredDisplayItems.filter { selectedDebtIds.contains(it.id) && it.isRecurring && it.isRecurrenceActive }
        AlertDialog(
            onDismissRequest = { showStopRecurringBatchDialog = false },
            title = { Text("Stop Recurring Payment?", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to stop future recurring schedules for ${selectedRecurring.size} selected item(s)? Past transactions will remain intact.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.stopMultipleRecurring(selectedRecurring.map { it.id })
                        isSelectionMode = false
                        selectedDebtIds = emptySet()
                        showStopRecurringBatchDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Stop Recurring")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStopRecurringBatchDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Debt Detail View Dialog (Full Screen)
    itemToView?.let { item ->
        DebtDetailViewDialog(
            item = item,
            currency = currency,
            personName = person?.name ?: "",
            onDismiss = { itemToView = null },
            onEdit = {
                itemToView = null
                onNavigateToEditDebt(item.id)
            },
            onDelete = {
                itemToView = null
                itemToDeleteConfirm = item
            }
        )
    }

    // Edit Partial Payment Dialog
    paymentToEdit?.let { payment ->
        var editAmountText by remember(payment) { mutableStateOf(CurrencyHelper.formatAmountRaw(abs(payment.amount))) }
        var editNoteText by remember(payment) { mutableStateOf(payment.note ?: "Payment") }
        var editDate by remember(payment) { mutableLongStateOf(payment.date) }
        var showDatePicker by remember { mutableStateOf(false) }
        var amountError by remember { mutableStateOf(false) }

        if (showDatePicker) {
            val datePickerState = rememberDatePickerState(
                initialSelectedDateMillis = IouDatePickerDefaults.localMillisToUtcPickerMillis(editDate)
            )
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        datePickerState.selectedDateMillis?.let { selected ->
                            editDate = IouDatePickerDefaults.combinePickerDateWithTime(selected, editDate)
                        }
                        showDatePicker = false
                    }) {
                        Text("OK", color = primaryColor)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDatePicker = false }) {
                        Text("Cancel")
                    }
                }
            ) {
                DatePicker(
                    state = datePickerState,
                    dateFormatter = IouDatePickerDefaults.formatter
                )
            }
        }

        AlertDialog(
            onDismissRequest = { paymentToEdit = null },
            title = { Text("Edit Partial Payment", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editAmountText,
                        onValueChange = {
                            editAmountText = it
                            amountError = false
                        },
                        label = { Text("Amount (${currency.code})") },
                        isError = amountError,
                        supportingText = if (amountError) { { Text("Enter a valid amount", color = MaterialTheme.colorScheme.error) } } else null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = editNoteText,
                        onValueChange = { editNoteText = it },
                        label = { Text("Note / Description") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Date: ${IouDatePickerDefaults.sanitizeMonthText(dateFormat.format(Date(editDate)))}")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = CurrencyHelper.parseAmount(editAmountText)
                        if (parsed == null || parsed <= 0) {
                            amountError = true
                        } else {
                            val signed = if (payment.amount < 0) -parsed else parsed
                            viewModel.updateDebt(
                                payment.copy(
                                    amount = signed,
                                    note = editNoteText.trim(),
                                    date = editDate
                                )
                            )
                            paymentToEdit = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = primaryColor)
                ) {
                    Text("Save Changes")
                }
            },
            dismissButton = {
                TextButton(onClick = { paymentToEdit = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Delete Partial Payment Confirmation
    paymentToDeleteConfirm?.let { p ->
        AlertDialog(
            onDismissRequest = { paymentToDeleteConfirm = null },
            title = { Text("Delete Partial Payment?", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to delete this payment of ${CurrencyHelper.formatAmount(abs(p.amount), currency)}?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deletePayment(p.id)
                        paymentToDeleteConfirm = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { paymentToDeleteConfirm = null }) { Text("Cancel") }
            }
        )
    }

    // Customize Avatar Dialog
    if (showAvatarCustomization && person != null) {
        CustomizeAvatarDialog(
            person = person,
            onDismiss = { showAvatarCustomization = false },
            onSave = { colorIdx, initialsStr ->
                viewModel.updateAvatar(person.id, colorIdx, initialsStr)
                showAvatarCustomization = false
            }
        )
    }

    // Edit Contact Dialog (Name, Phone, Folder, Avatar)
    if (showEditContactDialog && person != null) {
        EditContactDialog(
            person = person,
            allFolders = allFolders,
            isNameDuplicate = { viewModel.isPersonNameDuplicate(it, person.id) },
            onDismiss = { showEditContactDialog = false },
            onSave = { updatedPerson ->
                viewModel.updatePerson(updatedPerson)
                showEditContactDialog = false
            }
        )
    }

    // Create Person Folder / Subfolder Dialog
    if (showCreatePersonFolderDialog) {
        var folderName by remember { mutableStateOf("") }
        var selectedColorIndex by remember { mutableIntStateOf(0) }
        var selectedIconIndex by remember { mutableIntStateOf(0) }
        var selectedParentId by remember { mutableStateOf<Long?>(parentFolderForNewFolder) }
        var isPinned by remember { mutableStateOf(false) } // Default unpinned!
        var showParentDropdown by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showCreatePersonFolderDialog = false },
            title = { Text(if (selectedParentId != null) "New Subfolder" else "New Folder", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = folderName,
                        onValueChange = { folderName = it },
                        label = { Text("Folder Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Parent Folder Selection
                    if (personFolders.isNotEmpty()) {
                        Column {
                            Text("Parent Folder (for Subfolder)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            val parentName = if (selectedParentId == null) "None (Root of Contact)" else personFolders.find { it.id == selectedParentId }?.name ?: "Root"
                            Surface(
                                onClick = { showParentDropdown = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(parentName, fontSize = 13.sp)
                                    Icon(Icons.Default.ExpandMore, contentDescription = null)
                                }
                            }
                            DropdownMenu(
                                expanded = showParentDropdown,
                                onDismissRequest = { showParentDropdown = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("None (Root of Contact)") },
                                    onClick = {
                                        selectedParentId = null
                                        showParentDropdown = false
                                    }
                                )
                                personFolders.forEach { pf ->
                                    DropdownMenuItem(
                                        text = { Text(pf.name) },
                                        onClick = {
                                            selectedParentId = pf.id
                                            showParentDropdown = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Pin toggle (default false as requested: "these folders inside persons are not pinned by default unless I pin them")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isPinned = !isPinned },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = isPinned, onCheckedChange = { isPinned = it })
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Pin folder to top", fontSize = 13.sp)
                    }

                    // Color Selector
                    Text("Folder Color", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AvatarColors.PALETTE.forEachIndexed { idx, color ->
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .clickable { selectedColorIndex = idx },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selectedColorIndex == idx) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (folderName.isNotBlank()) {
                            viewModel.createFolderForPerson(
                                personId = contactId,
                                name = folderName.trim(),
                                parentFolderId = selectedParentId,
                                colorIndex = selectedColorIndex,
                                iconIndex = selectedIconIndex
                            ) { newId ->
                                if (isPinned) {
                                    viewModel.setFolderPinned(newId, true)
                                }
                            }
                            showCreatePersonFolderDialog = false
                        }
                    },
                    enabled = folderName.isNotBlank()
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePersonFolderDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Delete Person Folder Confirmation Dialog
    personFolderToDelete?.let { pf ->
        AlertDialog(
            onDismissRequest = { personFolderToDelete = null },
            title = { Text("Delete Folder?", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to delete '${pf.name}'? Debts inside will remain in this contact without a folder.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteFolder(pf.id)
                        if (activePersonFolderId == pf.id) activePersonFolderId = null
                        personFolderToDelete = null
                        Toast.makeText(context, "Folder deleted", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { personFolderToDelete = null }) { Text("Cancel") }
            }
        )
    }

    // Move Debt to Folder Dialog
    debtToAssignFolder?.let { targetDebt ->
        AlertDialog(
            onDismissRequest = { debtToAssignFolder = null },
            title = { Text("Move Debt to Folder", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = {
                            viewModel.setDebtFolder(targetDebt.id, 0L)
                            debtToAssignFolder = null
                            Toast.makeText(context, "Moved to root", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = if (targetDebt.folderId == 0L) primaryColor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Folder, contentDescription = null, tint = primaryColor)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("No Folder (Root of Contact)", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    personFolders.forEach { pf ->
                        val isCurrent = targetDebt.folderId == pf.id
                        val isSub = pf.parentFolderId != null
                        Surface(
                            onClick = {
                                viewModel.setDebtFolder(targetDebt.id, pf.id)
                                debtToAssignFolder = null
                                Toast.makeText(context, "Moved to '${pf.name}'", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            color = if (isCurrent) primaryColor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (isSub) Spacer(modifier = Modifier.width(16.dp))
                                Icon(FolderIcons.getIcon(pf.iconIndex), contentDescription = null, tint = AvatarColors.getColor(pf.colorIndex))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(if (isSub) "↳ ${pf.name}" else pf.name, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { debtToAssignFolder = null }) {
                    Text("Close")
                }
            }
        )
    }

    // Per-person Auto-Delete Settings Dialog (Smooth expandable Dialog with Day/Month/Year units)
    if (showAutoDeleteDialog && person != null) {
        val currentDays = person.autoDeleteDays
        // Unit index: 0 = Days (x1), 1 = Months (x30), 2 = Years (x365)
        val initialUnit = when {
            currentDays <= 0 -> 1 // Default: 2 months (60 days)
            currentDays % 365 == 0 -> 2
            currentDays % 30 == 0 -> 1
            else -> 0
        }
        val initialAmount = when {
            currentDays <= 0 -> "2"
            initialUnit == 2 -> (currentDays / 365).toString()
            initialUnit == 1 -> (currentDays / 30).toString()
            else -> currentDays.toString()
        }

        var enabled by remember(person.id, currentDays) { mutableStateOf(currentDays > 0) }
        var selectedUnit by remember(person.id, currentDays) { mutableIntStateOf(initialUnit) }
        var amountInput by remember(person.id, currentDays) { mutableStateOf(initialAmount) }

        val unitMultiplier = when (selectedUnit) {
            1 -> 30
            2 -> 365
            else -> 1
        }
        val parsedAmount = amountInput.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val totalDays = (parsedAmount * unitMultiplier).coerceAtLeast(1)
        val durationLabel = when (selectedUnit) {
            2 -> if (parsedAmount == 1) "1 year ($totalDays days)" else "$parsedAmount years ($totalDays days)"
            1 -> if (parsedAmount == 1) "1 month ($totalDays days)" else "$parsedAmount months ($totalDays days)"
            else -> if (parsedAmount == 1) "1 day" else "$parsedAmount days"
        }

        val itemSnapshots = remember(allPersonItems) {
            allPersonItems.map {
                PersonAutoDeleteHelper.AutoDeleteItemSnapshot(
                    id = it.id,
                    dateMillis = it.date,
                    isDeleted = it.isDeleted,
                    isRecurring = it.isRecurring,
                    isRecurrenceActive = it.isRecurrenceActive,
                    recurrenceSeriesId = it.recurrenceSeriesId
                )
            }
        }
        val nowSnapshot = remember(showAutoDeleteDialog) { System.currentTimeMillis() }
        val affectedCount = remember(itemSnapshots, totalDays, nowSnapshot) {
            PersonAutoDeleteHelper.findOldDebtIdsToAutoDelete(
                autoDeleteDays = totalDays,
                personItems = itemSnapshots,
                nowMillis = nowSnapshot
            ).size
        }

        Dialog(
            onDismissRequest = { showAutoDeleteDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .animateContentSize(
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                    ),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Merge,
                            contentDescription = null,
                            tint = Color(0xFFB45309),
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = str(
                                "Auto-Merge Old Debts",
                                "دمج الديون القديمة تلقائياً",
                                "Fusion automatique",
                                "Auto-fusionar deudas antiguas",
                                "Alte Schulden zusammenführen"
                            ),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Toggle Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { enabled = !enabled }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = str(
                                    "Enable for ${person.name}",
                                    "تفعيل لـ ${person.name}",
                                    "Activer pour ${person.name}",
                                    "Activar para ${person.name}",
                                    "Aktivieren für ${person.name}"
                                ),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = str(
                                    "Combines debts older than the limit into one \"Old Debts\" entry per currency.",
                                    "يدمج الديون الأقدم من المدة المحددة في سجل \"Old Debts\" واحد لكل عملة.",
                                    "Regroupe les anciennes dettes en une entrée « Old Debts » par devise.",
                                    "Agrupa deudas antiguas en una entrada «Old Debts» por moneda.",
                                    "Fasst alte Schulden je Währung in einem Eintrag «Old Debts» zusammen."
                                ),
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = enabled,
                            onCheckedChange = { enabled = it }
                        )
                    }

                    // Smoothly animated expandable options (Day / Month / Year + number)
                    AnimatedVisibility(
                        visible = enabled,
                        enter = fadeIn(tween(180)) + expandVertically(tween(220, easing = FastOutSlowInEasing)),
                        exit = fadeOut(tween(130)) + shrinkVertically(tween(190, easing = FastOutSlowInEasing))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = str(
                                    "Choose unit & enter duration:",
                                    "اختر الوحدة ثم أدخل الرقم:",
                                    "Choisir l'unité et la durée :",
                                    "Elige unidad y duración:",
                                    "Einheit & Dauer wählen:"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    0 to str("Days", "أيام", "Jours", "Días", "Tage"),
                                    1 to str("Months", "أشهر", "Mois", "Meses", "Monate"),
                                    2 to str("Years", "سنوات", "Ans", "Años", "Jahre")
                                ).forEach { (unitIdx, label) ->
                                    FilterChip(
                                        selected = selectedUnit == unitIdx,
                                        onClick = { selectedUnit = unitIdx },
                                        label = {
                                            Text(
                                                text = label,
                                                fontSize = 12.5.sp,
                                                fontWeight = if (selectedUnit == unitIdx) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = amountInput,
                                onValueChange = { raw -> amountInput = raw.filter { it.isDigit() }.take(4) },
                                label = {
                                    Text(
                                        when (selectedUnit) {
                                            2 -> str("Number of years (min 1)", "عدد السنوات (أقل شيء 1)", "Années", "Años", "Jahre")
                                            1 -> str("Number of months (min 1)", "عدد الأشهر (أقل شيء 1)", "Mois", "Meses", "Monate")
                                            else -> str("Number of days (min 1)", "عدد الأيام (أقل شيء 1)", "Jours", "Días", "Tage")
                                        }
                                    )
                                },
                                supportingText = if (selectedUnit != 0) {
                                    { Text("= $totalDays days", fontSize = 11.5.sp) }
                                } else null,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = str(
                                            "$affectedCount current debt(s) older than $durationLabel will be merged per currency.",
                                            "سيتم دمج $affectedCount معاملة أقدم من $totalDays يوماً لكل عملة.",
                                            "$affectedCount dette(s) de plus de $totalDays jours seront fusionnées par devise.",
                                            "$affectedCount deuda(s) mayores a $totalDays días se fusionarán por moneda.",
                                            "$affectedCount Schuld(en) älter als $totalDays Tage werden je Währung zusammengeführt."
                                        ),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = str(
                                            "Keeps the oldest date, updates the \"From ... to ...\" note, and keeps recurring schedules active.",
                                            "يحتفظ بأقدم تاريخ، ويحدّث ملاحظة الفترة (من ... إلى ...)، وتستمر الديون المتكررة بشكل طبيعي.",
                                            "Conserve la date la plus ancienne, met à jour la note et garde les récurrences actives.",
                                            "Conserva la fecha más antigua, actualiza la nota y mantiene activas las recurrencias.",
                                            "Behält das älteste Datum, aktualisiert die Notiz und lässt Wiederholungen weiterlaufen."
                                        ),
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                        lineHeight = 14.sp
                                    )
                                }
                            }
                        }
                    }

                    // Action Buttons
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { showAutoDeleteDialog = false }) {
                            Text(str("Cancel", "إلغاء", "Annuler", "Cancelar", "Abbrechen"))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (!enabled) {
                                    viewModel.setPersonAutoDeleteDays(person.id, 0)
                                    showAutoDeleteDialog = false
                                } else {
                                    pendingAutoDeleteDays = totalDays
                                    pendingAutoDeleteLabel = durationLabel
                                    showAutoDeleteDialog = false
                                    autoDeleteConfirmStep1 = true
                                }
                            },
                            colors = if (enabled) ButtonDefaults.buttonColors(containerColor = Color(0xFFB45309)) else ButtonDefaults.buttonColors()
                        ) {
                            Text(
                                if (!enabled) str("Turn Off", "إيقاف", "Désactiver", "Desactivar", "Aus")
                                else str("Continue", "متابعة", "Continuer", "Continuar", "Weiter")
                            )
                        }
                    }
                }
            }
        }
    }

    // Auto-Delete Confirmation Dialog (single confirmation step after Continue)
    if (autoDeleteConfirmStep1 && person != null) {
        val affectedCount = remember(allPersonItems, pendingAutoDeleteDays) {
            PersonAutoDeleteHelper.findOldDebtIdsToAutoDelete(
                autoDeleteDays = pendingAutoDeleteDays,
                personItems = allPersonItems.map {
                    PersonAutoDeleteHelper.AutoDeleteItemSnapshot(
                        id = it.id,
                        dateMillis = it.date,
                        isDeleted = it.isDeleted,
                        isRecurring = it.isRecurring,
                        isRecurrenceActive = it.isRecurrenceActive,
                        recurrenceSeriesId = it.recurrenceSeriesId
                    )
                },
                nowMillis = System.currentTimeMillis()
            ).size
        }
        AlertDialog(
            onDismissRequest = { autoDeleteConfirmStep1 = false },
            icon = { Icon(Icons.Default.Merge, contentDescription = null, tint = Color(0xFFD97706)) },
            title = {
                Text(
                    str("Confirm Auto-Merge", "تأكيد الدمج التلقائي", "Confirmer la fusion auto", "Confirmar auto-fusión", "Auto-Merge bestätigen"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    str(
                        "Activate Auto-Merge ($pendingAutoDeleteLabel) for ${person.name}?\n\nDebts older than $pendingAutoDeleteDays days will merge into one \"Old Debts\" entry per currency, keeping the oldest date and updating the \"From ... to ...\" note. Right now, $affectedCount debt(s) match.\n\nRecurring debts keep their schedule so future payments continue normally.",
                        "تفعيل الدمج التلقائي ($pendingAutoDeleteDays يوماً) لـ ${person.name}؟\n\nسيتم دمج الديون الأقدم من $pendingAutoDeleteDays يوماً في سجل \"Old Debts\" واحد لكل عملة مع الاحتفاظ بأقدم تاريخ وتحديث ملاحظة الفترة (من ... إلى ...). حالياً هناك $affectedCount معاملة مطابقة.\n\nالديون المتكررة تستمر بالتكرار بشكل طبيعي.",
                        "Activer la fusion auto ($pendingAutoDeleteDays jours) pour ${person.name} ? ($affectedCount dette(s) actuellement).",
                        "¿Activar auto-fusión ($pendingAutoDeleteDays días) para ${person.name}? ($affectedCount deuda(s) ahora).",
                        "Auto-Merge ($pendingAutoDeleteDays Tage) für ${person.name} aktivieren? ($affectedCount aktuell)."
                    ),
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        autoDeleteConfirmStep1 = false
                        viewModel.setPersonAutoDeleteDays(person.id, pendingAutoDeleteDays)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706))
                ) {
                    Text(str("Yes, Activate", "نعم، تفعيل", "Oui, activer", "Sí, activar", "Ja, aktivieren"))
                }
            },
            dismissButton = {
                TextButton(onClick = { autoDeleteConfirmStep1 = false }) {
                    Text(str("Cancel", "إلغاء", "Annuler", "Cancelar", "Abbrechen"))
                }
            }
        )
    }

}
