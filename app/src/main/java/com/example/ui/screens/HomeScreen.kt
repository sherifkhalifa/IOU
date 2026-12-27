package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import com.example.util.IouDatePickerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.VerticalAlignBottom
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DebtPaybackEntity
import com.example.data.model.FolderEntity
import com.example.data.model.PersonEntity
import com.example.data.model.PersonSummary
import com.example.ui.DebtSubFilter
import com.example.ui.DebtViewModel
import com.example.ui.FilterOption
import com.example.ui.MainTab
import com.example.ui.SortOption
import com.example.ui.components.ArchivedItemsDialog
import com.example.ui.components.CustomizeAvatarDialog
import com.example.ui.components.EditContactDialog
import com.example.ui.components.EditFolderDialog
import com.example.ui.components.IouContactCard
import com.example.util.RecurrenceHelper
import com.example.ui.components.IouFolderCard
import com.example.util.AvatarColors
import com.example.util.CurrencyHelper
import com.example.util.FolderIcons
import com.example.util.SyncStatus
import com.example.util.ThemeHelper
import com.example.util.IouStrings
import com.example.util.str
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

sealed interface IouListItem {
    data class Folder(val folder: FolderEntity) : IouListItem
    data class Contact(val summary: PersonSummary, val originalIndex: Int) : IouListItem
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    viewModel: DebtViewModel,
    onNavigateToContact: (Long) -> Unit,
    onNavigateToAddPerson: () -> Unit,
    onNavigateToRecycleBin: () -> Unit,
    onNavigateToAdvancedSearch: () -> Unit,
    onNavigateToArchivedItems: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToAddDebt: ((Long) -> Unit)? = null,
    onNavigateToEditDebt: ((Long) -> Unit)? = null,
    onNavigateToAddPayment: ((personId: Long, debtId: Long?) -> Unit)? = null
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()

    val currency by viewModel.currency.collectAsState()
    val activeTab by viewModel.activeTab.collectAsState()
    val debtSubFilter by viewModel.debtSubFilter.collectAsState()
    val allPersonSummaries by viewModel.personSummaries.collectAsState()
    val displayedSummaries by viewModel.displayedSummaries.collectAsState()
    val displayedPeopleSummaries by viewModel.displayedPeopleSummaries.collectAsState()
    val displayedFavoriteSummaries by viewModel.displayedFavoriteSummaries.collectAsState()
    val displayedAllDebts by viewModel.displayedAllDebts.collectAsState()
    val activeRecurringSeriesIds = remember(allPersonSummaries) {
        allPersonSummaries
            .flatMap { it.activeItems }
            .filter { it.isRecurring && it.isRecurrenceActive }
            .map { it.recurrenceSeriesId ?: it.id }
            .toSet()
    }
    val allFolders by viewModel.allFolders.collectAsState()
    val currentFolderId by viewModel.currentFolderId.collectAsState()
    val viewMode by viewModel.viewMode.collectAsState()
    val themeOption by viewModel.themeOption.collectAsState()
    val relativeSyncDuration by viewModel.relativeSyncDuration.collectAsState()
    val showBalanceSummary by viewModel.showBalanceSummary.collectAsState()
    val totals by viewModel.totals.collectAsState()
    val swipeEnabled by viewModel.swipeActionsEnabled.collectAsState()
    val defaultStartTab by viewModel.defaultStartTab.collectAsState()
    val hasPendingUndo by viewModel.hasPendingUndo.collectAsState()
    val hasPendingRedo by viewModel.hasPendingRedo.collectAsState()
    val syncStatus by viewModel.syncStatus.collectAsState()
    val archivedPersons by viewModel.archivedPersons.collectAsState()
    val archivedFolders by viewModel.archivedFolders.collectAsState()
    val folderPosition by viewModel.folderPosition.collectAsState()

    // Multi-select
    val isMultiSelectMode by viewModel.isMultiSelectMode.collectAsState()
    val selectedPersonIds by viewModel.selectedPersonIds.collectAsState()
    val selectedFolderIds by viewModel.selectedFolderIds.collectAsState()
    val copiedItem by viewModel.copiedItem.collectAsState()

    // Filter & Sort
    val filterOption by viewModel.filterOption.collectAsState()
    val sortOption by viewModel.sortOption.collectAsState()
    var showFilterSortDialog by remember { mutableStateOf(false) }

    // Dialogs & Menus
    var showMenu by remember { mutableStateOf(false) }
    var showAddFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var folderForOptions by remember { mutableStateOf<FolderEntity?>(null) }
    var folderToEdit by remember { mutableStateOf<FolderEntity?>(null) }
    var showFolderRenameDialog by remember { mutableStateOf(false) }
    var renameFolderName by remember { mutableStateOf("") }

    var defaultTabMenuIndex by remember { mutableStateOf<Int?>(null) }
    var showAddFavoriteDialog by remember { mutableStateOf(false) }
    var showBatchCopyFolderDialog by remember { mutableStateOf(false) }
    var showBatchMoveFolderDialog by remember { mutableStateOf(false) }
    var showArchivedItemsDialog by remember { mutableStateOf(false) }
    var showCreateFolderDialogInBatch by remember { mutableStateOf(false) }
    var onFolderCreatedBatchCallback by remember { mutableStateOf<((Long) -> Unit)?>(null) }
    var newBatchFolderName by remember { mutableStateOf("") }
    var personToEditContact by remember { mutableStateOf<PersonEntity?>(null) }

    var personForAvatarCustomization by remember { mutableStateOf<PersonEntity?>(null) }
    var personToDeleteConfirm by remember { mutableStateOf<PersonEntity?>(null) }
    var expandedDebtTabActionIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var debtToDeleteConfirm by remember { mutableStateOf<DebtPaybackEntity?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarMessage by viewModel.snackbarMessage.collectAsState()

    val pageCount = 3000
    // Fix: initialize to activeTab ordinal to prevent screen flashing/transitioning when returning from settings or details
    val initialPage = remember { 1500 + viewModel.activeTab.value.ordinal }
    val pagerState = rememberPagerState(initialPage = initialPage) { pageCount }
    val currentTabOrdinal by remember { derivedStateOf { pagerState.currentPage % 3 } }

    fun switchToTab(targetOrdinal: Int) {
        val current = pagerState.currentPage
        val currentMod = current % 3
        if (targetOrdinal == currentMod) return
        val target = current + (targetOrdinal - currentMod)
        scope.launch {
            pagerState.animateScrollToPage(
                page = target,
                animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
            )
        }
    }

    // Sync settled tab back to ViewModel only once a swipe or animation finishes
    // (avoids mid-animation ping-pong flicker between pagerState and activeTab).
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { settled ->
                val ordinal = settled % 3
                val tab = MainTab.entries[ordinal]
                if (viewModel.activeTab.value != tab) {
                    viewModel.setActiveTab(tab)
                }
                viewModel.setActiveHomeTab(ordinal)
                snackbarHostState.currentSnackbarData?.dismiss()
                viewModel.clearSnackbar()
            }
    }

    // Apply external activeTab changes only when the pager is idle.
    LaunchedEffect(activeTab) {
        if (!pagerState.isScrollInProgress) {
            val settledMod = pagerState.settledPage % 3
            if (settledMod != activeTab.ordinal) {
                pagerState.scrollToPage(pagerState.settledPage + (activeTab.ordinal - settledMod))
            }
        }
    }

    // PDF options dialog (Brief vs Detailed)
    var showAllPdfDialog by remember { mutableStateOf(false) }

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

    val tab2SelectedDebts by viewModel.tab2SelectedDebts.collectAsState()
    val isAnySelectionActive = isMultiSelectMode || tab2SelectedDebts.isNotEmpty() || selectedPersonIds.isNotEmpty() || selectedFolderIds.isNotEmpty()
    var lastBackPressTime by remember { mutableLongStateOf(0L) }

    BackHandler(enabled = true) {
        snackbarHostState.currentSnackbarData?.dismiss()
        viewModel.clearSnackbar()
        val defaultTabOrdinal = defaultStartTab.coerceIn(0, 2)
        if (isAnySelectionActive) {
            viewModel.exitMultiSelectMode()
        } else if (currentTabOrdinal == 1 && currentFolderId != null) {
            viewModel.setCurrentFolder(null)
        } else if (currentTabOrdinal != defaultTabOrdinal) {
            lastBackPressTime = 0L
            switchToTab(defaultTabOrdinal)
        } else {
            val now = System.currentTimeMillis()
            if (now - lastBackPressTime < 2000) {
                activity?.finish()
            } else {
                lastBackPressTime = now
                Toast.makeText(context, "Press again to close app", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val primaryColor = themeOption.primaryColor
    val currentFolder = allFolders.find { it.id == currentFolderId }
    val currentDateFormat by viewModel.dateFormat.collectAsState()
    val dateFormat = remember(currentDateFormat) { SimpleDateFormat(currentDateFormat, Locale.US) }

    val isSyncing by viewModel.isSyncing.collectAsState()
    val lastLocalBackupTime by viewModel.lastLocalBackupTime.collectAsState()
    val lastWebDavSyncTime by viewModel.lastWebDavSyncTime.collectAsState()
    val isSyncOver24Hours by viewModel.isSyncOver24Hours.collectAsState()

    val infiniteTransition = rememberInfiniteTransition(label = "sync_spin")
    val syncRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sync_rotation"
    )
    val syncScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sync_scale"
    )

    var showMultiSelectMoreMenu by remember { mutableStateOf(false) }
    var showDebtMultiSelectMoreMenu by remember { mutableStateOf(false) }
    var showDeleteBatchConfirmDialog by remember { mutableStateOf(false) }
    var showStopRecurringBatchConfirmDialog by remember { mutableStateOf(false) }
    var showSponsorConfirmDialog by remember { mutableStateOf(false) }

    // Helper for toolbar button with optional long-press handler
    @Composable
    fun ToolbarIconButton(
        icon: ImageVector,
        description: String,
        iconModifier: Modifier = Modifier,
        iconTint: Color = Color.White,
        buttonTestTag: String? = null,
        badgeContent: (@Composable () -> Unit)? = null,
        onLongClick: (() -> Unit)? = null,
        onClick: () -> Unit
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .let { if (buttonTestTag != null) it.testTag(buttonTestTag) else it },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .combinedClickable(
                        onClick = onClick,
                        onLongClick = onLongClick ?: {
                            Toast.makeText(context, description, Toast.LENGTH_SHORT).show()
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = description,
                    tint = iconTint,
                    modifier = iconModifier
                )
            }
            if (badgeContent != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 2.dp, end = 2.dp)
                ) {
                    badgeContent()
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(primaryColor)
            ) {
                // Top App Bar - Seamlessly switches to Multi-select action bar without extra spacing
                if (isAnySelectionActive) {
                    val totalSelected = if (currentTabOrdinal == 2) tab2SelectedDebts.size else (selectedPersonIds.size + selectedFolderIds.size)
                    TopAppBar(
                        navigationIcon = {
                            IconButton(onClick = { viewModel.exitMultiSelectMode() }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Exit selection",
                                    tint = Color.White
                                )
                            }
                        },
                        title = {
                            Text(
                                text = IouStrings.selectedCount(totalSelected),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        actions = {
                            if (currentTabOrdinal == 2) {
                                // Actions for Debts Tab selection
                                val selectedRecurring = displayedAllDebts.filter { tab2SelectedDebts.contains(it.first.id) && it.first.isRecurring && it.first.isRecurrenceActive }
                                if (selectedRecurring.isNotEmpty()) {
                                    ToolbarIconButton(
                                        icon = Icons.Default.EventBusy,
                                        description = IouStrings.stopRecurringBatch()
                                    ) {
                                        showStopRecurringBatchConfirmDialog = true
                                    }
                                }
                                ToolbarIconButton(
                                    icon = Icons.Default.Delete,
                                    description = IouStrings.deleteSelected()
                                ) {
                                    showDeleteBatchConfirmDialog = true
                                }
                                ToolbarIconButton(
                                    icon = Icons.Default.SelectAll,
                                    description = IouStrings.selectAll()
                                ) {
                                    viewModel.selectAllDebts(displayedAllDebts.map { it.first.id })
                                }
                                val selectedDebtEntities = remember(tab2SelectedDebts, displayedAllDebts) {
                                    displayedAllDebts.filter { tab2SelectedDebts.contains(it.first.id) }.map { it.first }
                                }
                                val canPinDebtTop = selectedDebtEntities.any { !it.isPinned }
                                val canPinDebtBottom = selectedDebtEntities.any { !it.isPinnedBottom }
                                val canUnpinDebt = selectedDebtEntities.any { it.isPinned || it.isPinnedBottom }
                                if (canPinDebtTop || canPinDebtBottom || canUnpinDebt) {
                                    Box {
                                        ToolbarIconButton(
                                            icon = Icons.Default.MoreVert,
                                            description = "More selection actions"
                                        ) {
                                            showDebtMultiSelectMoreMenu = true
                                        }
                                        DropdownMenu(
                                            expanded = showDebtMultiSelectMoreMenu,
                                            onDismissRequest = { showDebtMultiSelectMoreMenu = false }
                                        ) {
                                            if (canPinDebtTop) {
                                                DropdownMenuItem(
                                                    text = { Text("Pin Selected to Top") },
                                                    leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) },
                                                    onClick = {
                                                        showDebtMultiSelectMoreMenu = false
                                                        viewModel.pinSelectedDebtsToTop()
                                                    }
                                                )
                                            }
                                            if (canPinDebtBottom) {
                                                DropdownMenuItem(
                                                    text = { Text("Pin Selected to Bottom") },
                                                    leadingIcon = { Icon(Icons.Default.VerticalAlignBottom, contentDescription = null) },
                                                    onClick = {
                                                        showDebtMultiSelectMoreMenu = false
                                                        viewModel.pinSelectedDebtsToBottom()
                                                    }
                                                )
                                            }
                                            if (canUnpinDebt) {
                                                DropdownMenuItem(
                                                    text = { Text("Unpin Selected") },
                                                    leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) },
                                                    onClick = {
                                                        showDebtMultiSelectMoreMenu = false
                                                        viewModel.unpinSelectedDebts()
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                // Move to folder (Scissors icon as requested)
                                ToolbarIconButton(
                                    icon = Icons.Default.ContentCut,
                                    description = IouStrings.moveToFolder()
                                ) {
                                    showBatchMoveFolderDialog = true
                                }
                                // Copy to folder
                                ToolbarIconButton(
                                    icon = Icons.Default.ContentCopy,
                                    description = IouStrings.copyToFolder()
                                ) {
                                    showBatchCopyFolderDialog = true
                                }
                                // Delete selected (with confirmation dialog!)
                                ToolbarIconButton(
                                    icon = Icons.Default.Delete,
                                    description = IouStrings.deleteSelected()
                                ) {
                                    showDeleteBatchConfirmDialog = true
                                }
                                // Select All / Deselect All (includes folders)
                                ToolbarIconButton(
                                    icon = Icons.Default.SelectAll,
                                    description = IouStrings.selectAll()
                                ) {
                                    val visibleFolderIds = if (currentTabOrdinal == 1 && currentFolderId == null) {
                                        allFolders.filter { !it.isArchived }.map { it.id }
                                    } else emptyList()
                                    val visiblePersonIds = if (currentTabOrdinal == 0) {
                                        displayedFavoriteSummaries.map { it.person.id }
                                    } else {
                                        displayedPeopleSummaries.map { it.person.id }
                                    }
                                    viewModel.selectAll(visibleFolderIds, visiblePersonIds)
                                }
                                // More selection options (Pin, Favorite, Archive)
                                Box {
                                    ToolbarIconButton(
                                        icon = Icons.Default.MoreVert,
                                        description = "More selection actions"
                                    ) {
                                        showMultiSelectMoreMenu = true
                                    }
                                    DropdownMenu(
                                        expanded = showMultiSelectMoreMenu,
                                        onDismissRequest = { showMultiSelectMoreMenu = false }
                                    ) {
                                        val selectedPersons = remember(selectedPersonIds, allPersonSummaries) {
                                            allPersonSummaries.filter { it.person.id in selectedPersonIds }.map { it.person }
                                        }
                                        val selectedFolders = remember(selectedFolderIds, allFolders) {
                                            allFolders.filter { it.id in selectedFolderIds }
                                        }
                                        val canPinTop = selectedPersons.any { !it.isPinned } || selectedFolders.any { !it.isPinned }
                                        val canPinBottom = selectedPersons.any { !it.isPinnedBottom } || selectedFolders.any { !it.isPinnedBottom }
                                        val canUnpin = selectedPersons.any { it.isPinned || it.isPinnedBottom } || selectedFolders.any { it.isPinned || it.isPinnedBottom }
                                        if (canPinTop) {
                                            DropdownMenuItem(
                                                text = { Text("Pin Selected to Top") },
                                                leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) },
                                                onClick = {
                                                    showMultiSelectMoreMenu = false
                                                    viewModel.pinSelectedItems()
                                                }
                                            )
                                        }
                                        if (canPinBottom) {
                                            DropdownMenuItem(
                                                text = { Text("Pin Selected to Bottom") },
                                                leadingIcon = { Icon(Icons.Default.VerticalAlignBottom, contentDescription = null) },
                                                onClick = {
                                                    showMultiSelectMoreMenu = false
                                                    viewModel.pinSelectedItemsBottom()
                                                }
                                            )
                                        }
                                        if (canUnpin) {
                                            DropdownMenuItem(
                                                text = { Text("Unpin Selected") },
                                                leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) },
                                                onClick = {
                                                    showMultiSelectMoreMenu = false
                                                    viewModel.unpinSelectedItems()
                                                }
                                            )
                                        }
                                        val canAddFavorite = selectedPersons.any { !it.isFavorite }
                                        val canRemoveFavorite = selectedPersons.any { it.isFavorite }
                                        if (canAddFavorite) {
                                            DropdownMenuItem(
                                                text = { Text("Add Selected to Favorites") },
                                                leadingIcon = { Icon(Icons.Default.Star, contentDescription = null) },
                                                onClick = {
                                                    showMultiSelectMoreMenu = false
                                                    viewModel.favoriteSelectedItems()
                                                }
                                            )
                                        }
                                        if (canRemoveFavorite) {
                                            DropdownMenuItem(
                                                text = { Text("Remove from Favorites") },
                                                leadingIcon = { Icon(Icons.Default.StarBorder, contentDescription = null) },
                                                onClick = {
                                                    showMultiSelectMoreMenu = false
                                                    viewModel.unfavoriteSelectedItems()
                                                }
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text("Archive Selected") },
                                            leadingIcon = { Icon(Icons.Default.Archive, contentDescription = null) },
                                            onClick = {
                                                showMultiSelectMoreMenu = false
                                                viewModel.archiveSelectedItems()
                                            }
                                        )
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
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (currentFolder != null) {
                                        IconButton(
                                            onClick = { viewModel.setCurrentFolder(null) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = "Back",
                                                tint = Color.White
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = currentFolder.name,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    } else {
                                        Text(
                                            text = IouStrings.appTitle(),
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                // Sub-line: Backup & Cloud Sync status
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(top = 1.dp)
                                ) {
                                    if (isSyncOver24Hours) {
                                        Box(
                                            modifier = Modifier
                                                .size(11.dp)
                                                .clip(CircleShape)
                                                .background(Color.White),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "!",
                                                color = Color(0xFFDC2626),
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Black,
                                                lineHeight = 8.sp
                                            )
                                        }
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF4ADE80))
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "${IouStrings.backupLabel()}: $lastLocalBackupTime • ${IouStrings.cloudLabel()}: $lastWebDavSyncTime",
                                        color = Color.White.copy(alpha = 0.95f),
                                        fontSize = 10.5.sp,
                                        lineHeight = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 2
                                    )
                                }
                            }
                        },
                        actions = {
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
                                ToolbarIconButton(
                                    icon = Icons.Default.Redo,
                                    description = IouStrings.redo()
                                ) {
                                    viewModel.redo()
                                }
                            }

                            ToolbarIconButton(
                                icon = Icons.Default.Sync,
                                description = if (isSyncOver24Hours) "${IouStrings.syncNow()} (Local or cloud backup over 24h ago)" else IouStrings.syncNow(),
                                iconModifier = Modifier.graphicsLayer {
                                    rotationZ = if (isSyncing) syncRotation else 0f
                                    scaleX = if (isSyncing) syncScale else 1f
                                    scaleY = if (isSyncing) syncScale else 1f
                                },
                                badgeContent = {
                                    if (isSyncOver24Hours) {
                                        Box(
                                            modifier = Modifier
                                                .size(13.dp)
                                                .background(Color.White, CircleShape)
                                                .border(1.dp, primaryColor, CircleShape),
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
                                                .size(9.dp)
                                                .background(Color(0xFF4ADE80), CircleShape)
                                                .border(1.5.dp, primaryColor, CircleShape)
                                        )
                                    }
                                }
                            ) {
                                viewModel.syncNow()
                            }

                            ToolbarIconButton(
                                icon = Icons.Default.Search,
                                description = str("Search", "بحث", "Recherche", "Buscar", "Suchen")
                            ) {
                                onNavigateToAdvancedSearch()
                            }

                            ToolbarIconButton(
                                icon = Icons.Default.Favorite,
                                description = IouStrings.sponsorLabel(),
                                iconTint = Color(0xFFDC2626),
                                iconModifier = Modifier
                                    .size(26.dp)
                                    .background(Color.White.copy(alpha = 0.92f), CircleShape)
                                    .padding(4.dp),
                                buttonTestTag = "sponsor_toolbar_button",
                                badgeContent = {
                                    Box(
                                        modifier = Modifier
                                            .size(13.dp)
                                            .background(Color.White, CircleShape)
                                            .border(1.dp, primaryColor, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                            contentDescription = null,
                                            tint = Color(0xFFDC2626),
                                            modifier = Modifier.size(8.dp)
                                        )
                                    }
                                }
                            ) {
                                showSponsorConfirmDialog = true
                            }

                            ToolbarIconButton(
                                icon = Icons.Default.MoreVert,
                                description = str("More", "المزيد", "Plus", "Más", "Mehr")
                            ) {
                                showMenu = true
                            }

                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        val modeName = when (viewMode) {
                                            ThemeHelper.VIEW_MODE_LIST -> str("List", "قائمة", "Liste", "Lista", "Liste")
                                            ThemeHelper.VIEW_MODE_SQUARE -> str("Square Grid", "شبكة مربعة", "Grille", "Cuadrícula", "Gitter")
                                            else -> str("Modern Dialer", "عصري", "Moderne", "Moderno", "Modern")
                                        }
                                        Text(str("Layout: $modeName", "المظهر: $modeName", "Disposition : $modeName", "Diseño: $modeName", "Layout: $modeName"))
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = when (viewMode) {
                                                ThemeHelper.VIEW_MODE_LIST -> Icons.Default.ViewList
                                                ThemeHelper.VIEW_MODE_SQUARE -> Icons.Default.GridView
                                                else -> Icons.Default.ViewAgenda
                                            },
                                            contentDescription = null
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        viewModel.cycleViewMode()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(IouStrings.filterAndSort()) },
                                    leadingIcon = { Icon(Icons.Default.FilterList, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        showFilterSortDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(IouStrings.addFolder()) },
                                    leadingIcon = { Icon(Icons.Default.Folder, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        newFolderName = ""
                                        showAddFolderDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("${IouStrings.archivedTitle()} (${archivedPersons.size + archivedFolders.size})") },
                                    leadingIcon = { Icon(Icons.Default.Archive, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        onNavigateToArchivedItems()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(str("Export All (PDF Report)", "تصدير تقرير شامل (PDF)", "Exporter tout (PDF)", "Exportar todo (PDF)", "Alle exportieren (PDF)")) },
                                    leadingIcon = { Icon(Icons.Default.PictureAsPdf, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        showAllPdfDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(IouStrings.recycleBinTitle()) },
                                    leadingIcon = { Icon(Icons.Default.DeleteSweep, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        onNavigateToRecycleBin()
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

                // Return Tabs: People, Favorites, Debts (high-contrast amber gold indicator and long-press default selector)
                TabRow(
                    selectedTabIndex = currentTabOrdinal,
                    containerColor = primaryColor,
                    contentColor = Color.White,
                    indicator = { tabPositions ->
                        if (currentTabOrdinal in tabPositions.indices) {
                            TabRowDefaults.SecondaryIndicator(
                                Modifier.tabIndicatorOffset(tabPositions[currentTabOrdinal]),
                                height = 4.dp,
                                color = Color(0xFFFBBF24)
                            )
                        }
                    }
                ) {
                    // Tab 0: Favorites
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .combinedClickable(
                                onClick = {
                                    switchToTab(0)
                                },
                                onLongClick = {
                                    defaultTabMenuIndex = 0
                                }
                            )
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = IouStrings.favoritesTab(),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color.White
                            )
                            if (defaultStartTab == 0) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("★", color = Color(0xFFFBBF24), fontSize = 12.sp)
                            }
                        }

                        DropdownMenu(
                            expanded = defaultTabMenuIndex == 0,
                            onDismissRequest = { defaultTabMenuIndex = null }
                        ) {
                            DropdownMenuItem(
                                text = { Text(str("Set as default tab", "تعيين كالتبويب الافتراضي", "Définir par défaut", "Establecer como predeterminado", "Als Standard festlegen")) },
                                leadingIcon = { Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFBBF24)) },
                                onClick = {
                                    viewModel.setDefaultStartTab(0)
                                    defaultTabMenuIndex = null
                                    Toast.makeText(context, "Favorites set as default tab", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    }

                    // Tab 1: People
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .combinedClickable(
                                onClick = {
                                    switchToTab(1)
                                },
                                onLongClick = {
                                    defaultTabMenuIndex = 1
                                }
                            )
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = IouStrings.peopleTab(),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color.White
                            )
                            if (defaultStartTab == 1) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("★", color = Color(0xFFFBBF24), fontSize = 12.sp)
                            }
                        }

                        DropdownMenu(
                            expanded = defaultTabMenuIndex == 1,
                            onDismissRequest = { defaultTabMenuIndex = null }
                        ) {
                            DropdownMenuItem(
                                text = { Text(str("Set as default tab", "تعيين كالتبويب الافتراضي", "Définir par défaut", "Establecer como predeterminado", "Als Standard festlegen")) },
                                leadingIcon = { Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFBBF24)) },
                                onClick = {
                                    viewModel.setDefaultStartTab(1)
                                    defaultTabMenuIndex = null
                                    Toast.makeText(context, "People set as default tab", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    }

                    // Tab 2: Debts
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .combinedClickable(
                                onClick = {
                                    switchToTab(2)
                                },
                                onLongClick = {
                                    defaultTabMenuIndex = 2
                                }
                            )
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = IouStrings.debtsTab(),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color.White
                            )
                            if (defaultStartTab == 2) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("★", color = Color(0xFFFBBF24), fontSize = 12.sp)
                            }
                        }

                        DropdownMenu(
                            expanded = defaultTabMenuIndex == 2,
                            onDismissRequest = { defaultTabMenuIndex = null }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Set as default tab") },
                                leadingIcon = { Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFBBF24)) },
                                onClick = {
                                    viewModel.setDefaultStartTab(2)
                                    defaultTabMenuIndex = null
                                    Toast.makeText(context, "Debts set as default tab", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    }
                }

                // Sub-chips for Debts tab: All, They Owe Me (+), I Owe Them (-), Recurring
                AnimatedVisibility(
                    visible = currentTabOrdinal == 2,
                    enter = fadeIn(tween(130)) + expandVertically(tween(170, easing = FastOutSlowInEasing)),
                    exit = fadeOut(tween(100)) + shrinkVertically(tween(150, easing = FastOutSlowInEasing))
                ) {
                    val chipColors = FilterChipDefaults.filterChipColors(
                        containerColor = Color.White.copy(alpha = 0.22f),
                        labelColor = Color.White,
                        selectedContainerColor = Color.White,
                        selectedLabelColor = primaryColor
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(primaryColor.copy(alpha = 0.9f))
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = debtSubFilter == DebtSubFilter.ALL,
                            onClick = { viewModel.setDebtSubFilter(DebtSubFilter.ALL) },
                            label = { Text(str("All Debts", "كل المعاملات", "Toutes", "Todas", "Alle"), fontWeight = if (debtSubFilter == DebtSubFilter.ALL) FontWeight.Bold else FontWeight.Medium, maxLines = 1, softWrap = false) },
                            colors = chipColors,
                            border = BorderStroke(1.dp, if (debtSubFilter == DebtSubFilter.ALL) Color.White else Color.White.copy(alpha = 0.6f))
                        )
                        FilterChip(
                            selected = debtSubFilter == DebtSubFilter.THEY_OWE,
                            onClick = { viewModel.setDebtSubFilter(DebtSubFilter.THEY_OWE) },
                            label = { Text(IouStrings.theyOwe(), fontWeight = if (debtSubFilter == DebtSubFilter.THEY_OWE) FontWeight.Bold else FontWeight.Medium, maxLines = 1, softWrap = false) },
                            colors = chipColors,
                            border = BorderStroke(1.dp, if (debtSubFilter == DebtSubFilter.THEY_OWE) Color.White else Color.White.copy(alpha = 0.6f))
                        )
                        FilterChip(
                            selected = debtSubFilter == DebtSubFilter.I_OWE,
                            onClick = { viewModel.setDebtSubFilter(DebtSubFilter.I_OWE) },
                            label = { Text(IouStrings.iOwe(), fontWeight = if (debtSubFilter == DebtSubFilter.I_OWE) FontWeight.Bold else FontWeight.Medium, maxLines = 1, softWrap = false) },
                            colors = chipColors,
                            border = BorderStroke(1.dp, if (debtSubFilter == DebtSubFilter.I_OWE) Color.White else Color.White.copy(alpha = 0.6f))
                        )
                        FilterChip(
                            selected = debtSubFilter == DebtSubFilter.RECURRING,
                            onClick = { viewModel.setDebtSubFilter(DebtSubFilter.RECURRING) },
                            label = { Text(str("Recurring 🔁", "دورية 🔁", "Récurrent 🔁", "Periódico 🔁", "Wiederkehrend 🔁"), fontWeight = if (debtSubFilter == DebtSubFilter.RECURRING) FontWeight.Bold else FontWeight.Medium, maxLines = 1, softWrap = false) },
                            colors = chipColors,
                            border = BorderStroke(1.dp, if (debtSubFilter == DebtSubFilter.RECURRING) Color.White else Color.White.copy(alpha = 0.6f))
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (currentTabOrdinal == 0) {
                // In Favorites Tab: Replace "Add Person" with "Add Favorite"
                ExtendedFloatingActionButton(
                    onClick = {
                        if (isMultiSelectMode) {
                            viewModel.exitMultiSelectMode()
                        }
                        showAddFavoriteDialog = true
                    },
                    icon = { Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFBBF24)) },
                    text = { Text(str("Add Favorite", "إضافة للمفضلة", "Ajouter aux favoris", "Añadir a favoritos", "Zu Favoriten hinzufügen"), fontWeight = FontWeight.Bold) },
                    containerColor = primaryColor,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp)
                )
            } else {
                ExtendedFloatingActionButton(
                    onClick = {
                        if (isMultiSelectMode) {
                            viewModel.exitMultiSelectMode()
                        }
                        onNavigateToAddPerson()
                    },
                    icon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                    text = { Text(IouStrings.addPerson(), fontWeight = FontWeight.Bold) },
                    containerColor = primaryColor,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp)
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {

                // Balance summary card (Redesigned with prominent Net Balance hero row and 2 balanced columns to prevent text clipping/wrapping)
                AnimatedVisibility(
                    visible = showBalanceSummary && currentTabOrdinal != 2,
                    enter = fadeIn(tween(130)) + expandVertically(tween(170, easing = FastOutSlowInEasing)),
                    exit = fadeOut(tween(100)) + shrinkVertically(tween(150, easing = FastOutSlowInEasing))
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        tonalElevation = 1.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            // Row 1: Hero Net Balance
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(IouStrings.netBalance(), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
                                    val netSign = if (totals.netBalance > 0) "+" else if (totals.netBalance < 0) "-" else ""
                                    Text(
                                        text = "$netSign${CurrencyHelper.formatAmount(abs(totals.netBalance), currency)}",
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (totals.netBalance > 0) Color(0xFF16A34A) else if (totals.netBalance < 0) Color(0xFFDC2626) else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (totals.netBalance > 0) Color(0xFFDCFCE7) else if (totals.netBalance < 0) Color(0xFFFFE4E6) else MaterialTheme.colorScheme.surface
                                ) {
                                    Text(
                                        text = if (totals.netBalance > 0) str("They Owe You", "ليك عندهم", "On vous doit", "Te deben", "Sie schulden dir") else if (totals.netBalance < 0) str("You Owe Them", "عليك ليهم", "Vous leur devez", "Les debes", "Du schuldest ihnen") else IouStrings.settled(),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (totals.netBalance > 0) Color(0xFF15803D) else if (totals.netBalance < 0) Color(0xFFB91C1C) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                            Spacer(modifier = Modifier.height(8.dp))

                            // Row 2: Sub-totals in two balanced columns
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(IouStrings.totalTheyOwe(), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = "+${CurrencyHelper.formatAmount(totals.totalTheyOwe, currency)}",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF16A34A),
                                        maxLines = 1
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(IouStrings.totalIOwe(), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = "-${CurrencyHelper.formatAmount(totals.totalIOwe, currency)}",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFDC2626),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // Active Filter Indicator Line with clear (X) button
                if (filterOption != FilterOption.ALL) {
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
                                    tint = primaryColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                val filterText = when (filterOption) {
                                    FilterOption.THEY_OWE -> "Filter: They Owe Me (+)"
                                    FilterOption.I_OWE -> "Filter: I Owe Them (-)"
                                    FilterOption.WITH_PAYMENTS -> "Filter: With Partial Payments"
                                    FilterOption.SETTLED -> "Filter: Settled Records"
                                    else -> "Filter Active"
                                }
                                Text(
                                    text = filterText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(
                                onClick = { viewModel.setFilterOption(FilterOption.ALL) },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear filter",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Hoist list construction outside HorizontalPager so swiping does zero list filtering/sorting work
                val activeFolders = remember(allFolders) { allFolders.filter { !it.isArchived } }
                val favoritesListItems: List<IouListItem> = remember(displayedFavoriteSummaries) {
                    displayedFavoriteSummaries.mapIndexed { idx, s -> IouListItem.Contact(s, idx) }
                }
                val peopleListItems: List<IouListItem> = remember(
                    currentFolderId,
                    folderPosition,
                    activeFolders,
                    displayedPeopleSummaries
                ) {
                    if (currentFolderId != null) {
                        displayedPeopleSummaries.mapIndexed { idx, s -> IouListItem.Contact(s, idx) }
                    } else {
                        val indexedContacts = displayedPeopleSummaries.mapIndexed { idx, s -> IouListItem.Contact(s, idx) }
                        val pinnedTopContacts = indexedContacts.filter { it.summary.person.isPinned }
                        val pinnedBottomContacts = indexedContacts.filter { it.summary.person.isPinnedBottom }
                        val normalContacts = indexedContacts.filter { !it.summary.person.isPinned && !it.summary.person.isPinnedBottom }

                        val pinnedTopFolders = activeFolders.filter { it.isPinned }.map { IouListItem.Folder(it) }
                        val pinnedBottomFolders = activeFolders.filter { it.isPinnedBottom }.map { IouListItem.Folder(it) }
                        val normalFolders = activeFolders.filter { !it.isPinned && !it.isPinnedBottom }.map { IouListItem.Folder(it) }

                        val topSection = when (folderPosition) {
                            ThemeHelper.FOLDER_POS_VERY_TOP -> pinnedTopFolders + normalFolders + pinnedTopContacts
                            else -> pinnedTopContacts + pinnedTopFolders
                        }
                        val middleSection = when (folderPosition) {
                            ThemeHelper.FOLDER_POS_VERY_TOP -> normalContacts
                            ThemeHelper.FOLDER_POS_MIXED -> (normalFolders + normalContacts).sortedBy { item ->
                                when (item) {
                                    is IouListItem.Folder -> item.folder.name.lowercase()
                                    is IouListItem.Contact -> item.summary.person.name.lowercase()
                                }
                            }
                            else -> normalFolders + normalContacts
                        }
                        val bottomSection = pinnedBottomFolders + pinnedBottomContacts
                        topSection + middleSection + bottomSection
                    }
                }

                // HorizontalPager with Looping Swipe Navigation (3 warm tabs: prev, current, next)
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    flingBehavior = PagerDefaults.flingBehavior(
                        state = pagerState,
                        snapPositionalThreshold = 0.2f,
                        snapAnimationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                    ),
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                ) { page ->
                    val pageTabOrdinal = page % 3
                    when (pageTabOrdinal) {
                        0, 1 -> {
                            val listItems = if (pageTabOrdinal == 0) favoritesListItems else peopleListItems

                            if (listItems.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (pageTabOrdinal == 0) str("No favorite contacts yet. Star contacts to see them here.", "لا توجد عناصر بالمفضلة بعد. قم بتمييز أي شخص ليظهر هنا.", "Aucun favori pour le moment.", "No hay contactos favoritos aún.", "Noch keine Favoriten vorhanden.") else str("No contacts or folders yet. Tap 'Add Person' or use Menu > 'Add Folder' to start.", "لا يوجد أشخاص أو مجلدات بعد. اضغط 'إضافة شخص' للبدء.", "Aucun contact ou dossier.", "No hay contactos o carpetas aún.", "Noch keine Kontakte oder Ordner."),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(24.dp)
                                    )
                                }
                            } else if (viewMode == ThemeHelper.VIEW_MODE_SQUARE) {
                                // Square 2-Column Grid
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(2),
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 96.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (currentFolderId != null && pageTabOrdinal == 1) {
                                        item(span = { GridItemSpan(2) }, key = "folder_breadcrumb") {
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable { viewModel.setCurrentFolder(null) },
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Folders / ${currentFolder?.name ?: "Folder"}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                    Spacer(modifier = Modifier.weight(1f))
                                                    Text("Tap to exit folder", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                        }
                                    }
                                    gridItems(listItems, key = { item ->
                                        when (item) {
                                            is IouListItem.Folder -> "f_${item.folder.id}"
                                            is IouListItem.Contact -> "p_${item.summary.person.id}"
                                        }
                                    }) { item ->
                                        when (item) {
                                            is IouListItem.Folder -> {
                                                val folder = item.folder
                                                val (count, net) = viewModel.getFolderSummary(folder.id)
                                                IouFolderCard(
                                                    folder = folder,
                                                    contactsCount = count,
                                                    netBalance = net,
                                                    currency = currency,
                                                    showBalance = true,
                                                    isSelected = selectedFolderIds.contains(folder.id),
                                                    viewMode = viewMode,
                                                    onClick = {
                                                        focusManager.clearFocus()
                                                        if (isMultiSelectMode) {
                                                            viewModel.toggleSelectFolder(folder.id)
                                                        } else {
                                                            viewModel.setCurrentFolder(folder.id)
                                                        }
                                                    },
                                                    onLongClick = {
                                                        focusManager.clearFocus()
                                                        if (!isMultiSelectMode) {
                                                            viewModel.enterMultiSelectMode(initialFolderId = folder.id)
                                                        } else {
                                                            viewModel.toggleSelectFolder(folder.id)
                                                        }
                                                    },
                                                    onOptionsClick = {
                                                        folderForOptions = folder
                                                    }
                                                )
                                            }
                                            is IouListItem.Contact -> {
                                                val summary = item.summary
                                                val index = item.originalIndex
                                                IouContactCard(
                                                    summary = summary,
                                                    currency = currency,
                                                    viewMode = viewMode,
                                                    isSelected = selectedPersonIds.contains(summary.person.id),
                                                    swipeEnabled = swipeEnabled,
                                                    onClick = {
                                                        focusManager.clearFocus()
                                                        if (isMultiSelectMode) {
                                                            viewModel.toggleSelectPerson(summary.person.id, index)
                                                        } else {
                                                            onNavigateToContact(summary.person.id)
                                                        }
                                                    },
                                                    onAvatarClick = {
                                                        personToEditContact = summary.person
                                                    },
                                                    onLongClick = {
                                                        focusManager.clearFocus()
                                                        if (!isMultiSelectMode) {
                                                            viewModel.enterMultiSelectMode(initialPersonId = summary.person.id, index = index)
                                                        } else {
                                                            viewModel.toggleSelectPerson(summary.person.id, index)
                                                        }
                                                    },
                                                    onSwipeEdit = {
                                                        personToEditContact = summary.person
                                                    },
                                                    onSwipeDelete = {
                                                        personToDeleteConfirm = summary.person
                                                    },
                                                    onAddDebtClick = {
                                                        onNavigateToAddDebt?.invoke(summary.person.id)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                // List or Dialer Mode
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 96.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (currentFolderId != null && pageTabOrdinal == 1) {
                                        item(key = "folder_breadcrumb") {
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable { viewModel.setCurrentFolder(null) },
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Folders / ${currentFolder?.name ?: "Folder"}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                    Spacer(modifier = Modifier.weight(1f))
                                                    Text("Tap to exit folder", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                        }
                                    }
                                    items(listItems, key = { item ->
                                        when (item) {
                                            is IouListItem.Folder -> "f_${item.folder.id}"
                                            is IouListItem.Contact -> "p_${item.summary.person.id}"
                                        }
                                    }) { item ->
                                        when (item) {
                                            is IouListItem.Folder -> {
                                                val folder = item.folder
                                                val (count, net) = viewModel.getFolderSummary(folder.id)
                                                IouFolderCard(
                                                    folder = folder,
                                                    contactsCount = count,
                                                    netBalance = net,
                                                    currency = currency,
                                                    showBalance = true,
                                                    isSelected = selectedFolderIds.contains(folder.id),
                                                    viewMode = viewMode,
                                                    onClick = {
                                                        focusManager.clearFocus()
                                                        if (isMultiSelectMode) {
                                                            viewModel.toggleSelectFolder(folder.id)
                                                        } else {
                                                            viewModel.setCurrentFolder(folder.id)
                                                        }
                                                    },
                                                    onLongClick = {
                                                        focusManager.clearFocus()
                                                        if (!isMultiSelectMode) {
                                                            viewModel.enterMultiSelectMode(initialFolderId = folder.id)
                                                        } else {
                                                            viewModel.toggleSelectFolder(folder.id)
                                                        }
                                                    },
                                                    onOptionsClick = {
                                                        folderForOptions = folder
                                                    }
                                                )
                                            }
                                            is IouListItem.Contact -> {
                                                val summary = item.summary
                                                val index = item.originalIndex
                                                IouContactCard(
                                                    summary = summary,
                                                    currency = currency,
                                                    viewMode = viewMode,
                                                    isSelected = selectedPersonIds.contains(summary.person.id),
                                                    swipeEnabled = swipeEnabled,
                                                    onClick = {
                                                        focusManager.clearFocus()
                                                        if (isMultiSelectMode) {
                                                            viewModel.toggleSelectPerson(summary.person.id, index)
                                                        } else {
                                                            onNavigateToContact(summary.person.id)
                                                        }
                                                    },
                                                    onAvatarClick = {
                                                        personToEditContact = summary.person
                                                    },
                                                    onLongClick = {
                                                        focusManager.clearFocus()
                                                        if (!isMultiSelectMode) {
                                                            viewModel.enterMultiSelectMode(initialPersonId = summary.person.id, index = index)
                                                        } else {
                                                            viewModel.toggleSelectPerson(summary.person.id, index)
                                                        }
                                                    },
                                                    onSwipeEdit = {
                                                        personToEditContact = summary.person
                                                    },
                                                    onSwipeDelete = {
                                                        personToDeleteConfirm = summary.person
                                                    },
                                                    onAddDebtClick = {
                                                        onNavigateToAddDebt?.invoke(summary.person.id)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        2 -> {
                            // Debts Tab
                            if (displayedAllDebts.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(IouStrings.noDebtsFound(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 96.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    itemsIndexed(displayedAllDebts, key = { _, item -> item.first.id }) { _, pair ->
                                        val debt = pair.first
                                        val person = pair.second
                                        val isTheyOwe = (debt.isDebt == 0 && debt.amount >= 0) || (debt.amount > 0 && debt.isDebt != 1)
                                        val itemCurr = debt.currencyCode?.let { CurrencyHelper.getOptionByCode(it) } ?: currency
                                        val isSelected = tab2SelectedDebts.contains(debt.id)
                                        val isActionsExpanded = expandedDebtTabActionIds.contains(debt.id)
                                        var debtMenuExpanded by remember(debt.id) { mutableStateOf(false) }

                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(13.dp))
                                                    .focusProperties { canFocus = false }
                                                    .combinedClickable(
                                                        onClick = {
                                                            focusManager.clearFocus()
                                                            if (isMultiSelectMode) {
                                                                viewModel.toggleSelectDebt(debt.id)
                                                            } else {
                                                                if (onNavigateToEditDebt != null) {
                                                                    onNavigateToEditDebt(debt.id)
                                                                } else if (person != null) {
                                                                    onNavigateToContact(person.id)
                                                                }
                                                            }
                                                        },
                                                        onLongClick = {
                                                            focusManager.clearFocus()
                                                            viewModel.toggleSelectDebt(debt.id)
                                                        }
                                                    ),
                                                shape = RoundedCornerShape(13.dp),
                                                color = when {
                                                    isSelected -> primaryColor.copy(alpha = 0.13f)
                                                    debt.isPinnedBottom -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
                                                    else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.038f)
                                                },
                                                border = null,
                                                tonalElevation = 0.dp,
                                                shadowElevation = 0.dp
                                            ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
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
                                                                Icon(
                                                                    imageVector = Icons.Default.Check,
                                                                    contentDescription = "Selected",
                                                                    tint = Color.White,
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                            }
                                                        } else {
                                                            Icon(
                                                                imageVector = Icons.Default.ReceiptLong,
                                                                contentDescription = null,
                                                                tint = if (isTheyOwe) Color(0xFF16A34A) else Color(0xFFDC2626)
                                                            )
                                                        }
                                                        Spacer(modifier = Modifier.width(10.dp))
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                                Text(
                                                                    text = person?.name ?: "Contact",
                                                                    fontWeight = FontWeight.Bold,
                                                                    fontSize = 15.sp,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                    modifier = Modifier.weight(1f, fill = false)
                                                                )
                                                                if (debt.isPinned) {
                                                                    Spacer(modifier = Modifier.width(4.dp))
                                                                    Icon(
                                                                        imageVector = Icons.Default.PushPin,
                                                                        contentDescription = "Pinned to Top",
                                                                        tint = primaryColor,
                                                                        modifier = Modifier.size(13.dp)
                                                                    )
                                                                }
                                                                if (debt.isPinnedBottom) {
                                                                    Spacer(modifier = Modifier.width(4.dp))
                                                                    Icon(
                                                                        imageVector = Icons.Default.VerticalAlignBottom,
                                                                        contentDescription = "Pinned to Bottom",
                                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                        modifier = Modifier.size(13.dp)
                                                                    )
                                                                }
                                                            }
                                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(7.dp)
                                                                        .clip(CircleShape)
                                                                        .background(if (isTheyOwe) Color(0xFF16A34A) else Color(0xFFDC2626))
                                                                )
                                                                Spacer(modifier = Modifier.width(5.dp))
                                                                Text(
                                                                    text = debt.note?.ifBlank { null } ?: (if (isTheyOwe) "Payment" else "Debt Record"),
                                                                    fontSize = 12.sp,
                                                                    fontWeight = FontWeight.Medium,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            }
                                                            Spacer(modifier = Modifier.height(2.dp))
                                                            FlowRow(
                                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                                            ) {
                                                                Text(
                                                                    text = IouDatePickerDefaults.sanitizeMonthText(dateFormat.format(Date(debt.date))),
                                                                    fontSize = 10.sp,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    modifier = Modifier.align(Alignment.CenterVertically)
                                                                )
                                                                if (debt.isRecurring) {
                                                                    Surface(
                                                                        shape = RoundedCornerShape(4.dp),
                                                                        color = if (debt.isRecurrenceActive) Color(0xFF2563EB).copy(alpha = 0.12f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                                                        modifier = Modifier
                                                                            .align(Alignment.CenterVertically)
                                                                            .then(
                                                                                if (!debt.isRecurrenceActive && !isAnySelectionActive) {
                                                                                    Modifier.clickable {
                                                                                        viewModel.resumeRecurring(debt.id)
                                                                                    }
                                                                                } else Modifier
                                                                            )
                                                                    ) {
                                                                        Row(
                                                                            verticalAlignment = Alignment.CenterVertically,
                                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                                        ) {
                                                                            Icon(
                                                                                imageVector = if (debt.isRecurrenceActive) Icons.Default.Repeat else Icons.Default.EventBusy,
                                                                                contentDescription = "Recurring",
                                                                                tint = if (debt.isRecurrenceActive) Color(0xFF2563EB) else MaterialTheme.colorScheme.onSurfaceVariant,
                                                                                modifier = Modifier.size(10.dp)
                                                                            )
                                                                            Spacer(modifier = Modifier.width(3.dp))
                                                                            Text(
                                                                                text = if (debt.isRecurrenceActive) {
                                                                                    RecurrenceHelper.formatRecurrenceBadge(debt.recurrenceInterval, true)
                                                                                } else {
                                                                                    "Stopped (Resume)"
                                                                                },
                                                                                fontSize = 10.sp,
                                                                                fontWeight = FontWeight.SemiBold,
                                                                                maxLines = 1,
                                                                                softWrap = false,
                                                                                color = if (debt.isRecurrenceActive) Color(0xFF2563EB) else MaterialTheme.colorScheme.onSurfaceVariant
                                                                            )
                                                                            if (!debt.isRecurrenceActive) {
                                                                                Spacer(modifier = Modifier.width(2.dp))
                                                                                Icon(
                                                                                    imageVector = Icons.Default.PlayArrow,
                                                                                    contentDescription = "Resume Recurrence",
                                                                                    tint = Color(0xFF16A34A),
                                                                                    modifier = Modifier.size(11.dp)
                                                                                )
                                                                            }
                                                                        }
                                                                    }
                                                                } else if (debt.recurrenceSeriesId != null && debt.recurrenceSeriesId in activeRecurringSeriesIds) {
                                                                    Row(
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                        modifier = Modifier.align(Alignment.CenterVertically)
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
                                                    }

                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Column(horizontalAlignment = Alignment.End) {
                                                            Text(
                                                                text = "${if (!isTheyOwe) "-" else "+"}${CurrencyHelper.formatAmount(abs(debt.amount), itemCurr)}",
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 15.sp,
                                                                color = if (!isTheyOwe) Color(0xFFDC2626) else Color(0xFF16A34A)
                                                            )
                                                            Text(
                                                                text = if (isTheyOwe) "they owe you" else "you owe them",
                                                                fontSize = 10.sp,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }

                                                        Spacer(modifier = Modifier.width(4.dp))

                                                        IconButton(
                                                            onClick = {
                                                                expandedDebtTabActionIds = if (isActionsExpanded) {
                                                                    expandedDebtTabActionIds - debt.id
                                                                } else {
                                                                    expandedDebtTabActionIds + debt.id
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

                                                        Box {
                                                            IconButton(
                                                                onClick = { debtMenuExpanded = true },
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
                                                                expanded = debtMenuExpanded,
                                                                onDismissRequest = { debtMenuExpanded = false }
                                                            ) {
                                                                if (!debt.isPinned) {
                                                                    DropdownMenuItem(
                                                                        text = { Text("Pin to Top") },
                                                                        leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null, tint = primaryColor) },
                                                                        onClick = {
                                                                            debtMenuExpanded = false
                                                                            viewModel.setDebtPinned(debt.id, true)
                                                                        }
                                                                    )
                                                                }
                                                                if (!debt.isPinnedBottom) {
                                                                    DropdownMenuItem(
                                                                        text = { Text("Pin to Bottom") },
                                                                        leadingIcon = { Icon(Icons.Default.VerticalAlignBottom, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                                                                        onClick = {
                                                                            debtMenuExpanded = false
                                                                            viewModel.setDebtPinnedBottom(debt.id, true)
                                                                        }
                                                                    )
                                                                }
                                                                if (debt.isPinned || debt.isPinnedBottom) {
                                                                    DropdownMenuItem(
                                                                        text = { Text("Unpin") },
                                                                        leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                                                                        onClick = {
                                                                            debtMenuExpanded = false
                                                                            viewModel.unpinDebt(debt.id)
                                                                        }
                                                                    )
                                                                }
                                                                if (person != null) {
                                                                    DropdownMenuItem(
                                                                        text = { Text("Record Payment") },
                                                                        leadingIcon = { Icon(Icons.Default.Payment, contentDescription = null, tint = primaryColor) },
                                                                        onClick = {
                                                                            debtMenuExpanded = false
                                                                            onNavigateToAddPayment?.invoke(person.id, debt.id)
                                                                        }
                                                                    )
                                                                }
                                                                DropdownMenuItem(
                                                                    text = { Text("Edit Debt") },
                                                                    leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = primaryColor) },
                                                                    onClick = {
                                                                        debtMenuExpanded = false
                                                                        onNavigateToEditDebt?.invoke(debt.id)
                                                                    }
                                                                )
                                                                DropdownMenuItem(
                                                                    text = { Text("Copy Debt") },
                                                                    leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                                                                    onClick = {
                                                                        debtMenuExpanded = false
                                                                        viewModel.copyItem("DEBT", debt.id)
                                                                    }
                                                                )
                                                                DropdownMenuItem(
                                                                    text = { Text("Cut / Move Debt") },
                                                                    leadingIcon = { Icon(Icons.Default.ContentCut, contentDescription = null) },
                                                                    onClick = {
                                                                        debtMenuExpanded = false
                                                                        viewModel.cutItem("DEBT", debt.id)
                                                                    }
                                                                )
                                                                if (debt.isRecurring) {
                                                                    DropdownMenuItem(
                                                                        text = { Text(if (debt.isRecurrenceActive) "Pause Recurrence" else "Resume Recurrence") },
                                                                        leadingIcon = {
                                                                            Icon(
                                                                                imageVector = if (debt.isRecurrenceActive) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                                                contentDescription = null,
                                                                                tint = if (debt.isRecurrenceActive) MaterialTheme.colorScheme.error else Color(0xFF16A34A)
                                                                            )
                                                                        },
                                                                        onClick = {
                                                                            debtMenuExpanded = false
                                                                            if (debt.isRecurrenceActive) viewModel.stopRecurring(debt.id)
                                                                            else viewModel.resumeRecurring(debt.id)
                                                                        }
                                                                    )
                                                                }
                                                                DropdownMenuItem(
                                                                    text = { Text("Delete Debt", color = MaterialTheme.colorScheme.error) },
                                                                    leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                                                    onClick = {
                                                                        debtMenuExpanded = false
                                                                        debtToDeleteConfirm = debt
                                                                    }
                                                                )
                                                            }
                                                        }
                                                    }
                                                }

                                                // Expandable Quick Action Buttons (Pin, Record Payment, Copy, Cut, Edit, Recurring, Delete)
                                                AnimatedVisibility(visible = isActionsExpanded) {
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(top = 4.dp)
                                                    ) {
                                                        HorizontalDivider(
                                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                                            thickness = 0.8.dp
                                                        )
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.End,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            // Pin / Unpin Debt
                                                            if (!debt.isPinned) {
                                                                IconButton(
                                                                    onClick = {
                                                                        viewModel.setDebtPinned(debt.id, true)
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
                                                            if (!debt.isPinnedBottom) {
                                                                IconButton(
                                                                    onClick = {
                                                                        viewModel.setDebtPinnedBottom(debt.id, true)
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
                                                            if (debt.isPinned || debt.isPinnedBottom) {
                                                                IconButton(
                                                                    onClick = {
                                                                        viewModel.unpinDebt(debt.id)
                                                                        Toast.makeText(context, "Unpinned debt", Toast.LENGTH_SHORT).show()
                                                                    },
                                                                    modifier = Modifier.size(30.dp)
                                                                ) {
                                                                    Icon(
                                                                        imageVector = if (debt.isPinnedBottom) Icons.Default.VerticalAlignBottom else Icons.Default.PushPin,
                                                                        contentDescription = "Unpin",
                                                                        tint = primaryColor,
                                                                        modifier = Modifier.size(15.dp)
                                                                    )
                                                                }
                                                            }

                                                            // Record Payment for this debt
                                                            if (person != null) {
                                                                IconButton(
                                                                    onClick = {
                                                                        Toast.makeText(context, "Record partial payment", Toast.LENGTH_SHORT).show()
                                                                        onNavigateToAddPayment?.invoke(person.id, debt.id)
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
                                                                    viewModel.copyItem("DEBT", debt.id)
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
                                                            IconButton(
                                                                onClick = {
                                                                    viewModel.cutItem("DEBT", debt.id)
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

                                                            // Edit Debt
                                                            IconButton(
                                                                onClick = {
                                                                    Toast.makeText(context, "Edit debt details", Toast.LENGTH_SHORT).show()
                                                                    onNavigateToEditDebt?.invoke(debt.id)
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

                                                            // Stop / Resume Recurring
                                                            if (debt.isRecurring) {
                                                                if (debt.isRecurrenceActive) {
                                                                    IconButton(
                                                                        onClick = {
                                                                            viewModel.stopRecurring(debt.id)
                                                                            Toast.makeText(context, "Recurring paused", Toast.LENGTH_SHORT).show()
                                                                        },
                                                                        modifier = Modifier.size(30.dp)
                                                                    ) {
                                                                        Icon(
                                                                            imageVector = Icons.Default.Pause,
                                                                            contentDescription = "Pause Recurring",
                                                                            tint = MaterialTheme.colorScheme.error,
                                                                            modifier = Modifier.size(15.dp)
                                                                        )
                                                                    }
                                                                } else {
                                                                    IconButton(
                                                                        onClick = {
                                                                            viewModel.resumeRecurring(debt.id)
                                                                            Toast.makeText(context, "Recurring resumed", Toast.LENGTH_SHORT).show()
                                                                        },
                                                                        modifier = Modifier.size(30.dp)
                                                                    ) {
                                                                        Icon(
                                                                            imageVector = Icons.Default.PlayArrow,
                                                                            contentDescription = "Resume Recurring",
                                                                            tint = Color(0xFF16A34A),
                                                                            modifier = Modifier.size(15.dp)
                                                                        )
                                                                    }
                                                                }
                                                            }

                                                            // Delete Debt
                                                            IconButton(
                                                                onClick = {
                                                                    debtToDeleteConfirm = debt
                                                                },
                                                                modifier = Modifier.size(30.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Default.Delete,
                                                                    contentDescription = "Delete Debt",
                                                                    tint = MaterialTheme.colorScheme.error,
                                                                    modifier = Modifier.size(15.dp)
                                                                )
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
                }
            }
        }

            // Floating "Paste Here" button with 'X' icon to skip
            if (copiedItem != null) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.secondary,
                    contentColor = Color.White,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .clickable { viewModel.pasteCopiedItem(currentFolderId ?: 0L) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.ContentPaste, contentDescription = "Paste Here", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Paste Here", fontWeight = FontWeight.Bold, fontSize = 13.sp)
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
        }
    }

    // Filter & Sort Dialog
    if (showFilterSortDialog) {
        var tempFilter by remember { mutableStateOf(filterOption) }
        var tempSort by remember { mutableStateOf(sortOption) }

        AlertDialog(
            onDismissRequest = { showFilterSortDialog = false },
            title = { Text("Filter & Sort", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("FILTER BY BALANCE / TYPE", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    listOf(
                        FilterOption.ALL to "All Records",
                        FilterOption.THEY_OWE to "They Owe Me (+)",
                        FilterOption.I_OWE to "I Owe Them (-)",
                        FilterOption.WITH_PAYMENTS to "With Partial Payments",
                        FilterOption.SETTLED to "Settled (Zero Balance)",
                        FilterOption.RECURRING to "Recurring Payments 🔁"
                    ).forEach { (opt, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { tempFilter = opt }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = tempFilter == opt, onClick = { tempFilter = opt })
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(label, fontSize = 13.sp)
                        }
                    }

                    HorizontalDivider()

                    Text("SORT BY", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    listOf(
                        SortOption.DATE_DESC to "Date (Newest First) [Default]",
                        SortOption.DATE_ASC to "Date (Oldest First)",
                        SortOption.NAME_ASC to "Name (A to Z)",
                        SortOption.NAME_DESC to "Name (Z to A)",
                        SortOption.AMOUNT_DESC to "Amount (High to Low)",
                        SortOption.AMOUNT_ASC to "Amount (Low to High)"
                    ).forEach { (opt, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { tempSort = opt }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = tempSort == opt, onClick = { tempSort = opt })
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(label, fontSize = 13.sp)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.setFilterOption(tempFilter)
                    viewModel.setSortOption(tempSort)
                    showFilterSortDialog = false
                }) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFilterSortDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Delete Person Confirmation Dialog
    personToDeleteConfirm?.let { p ->
        AlertDialog(
            onDismissRequest = { personToDeleteConfirm = null },
            title = { Text("Move ${p.name} to Recycle Bin?", fontWeight = FontWeight.Bold) },
            text = { Text("This contact and their transaction records will be moved to the Recycle Bin. You can restore them anytime within 30 days.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.movePersonToRecycleBin(p)
                        personToDeleteConfirm = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Move to Bin")
                }
            },
            dismissButton = {
                TextButton(onClick = { personToDeleteConfirm = null }) { Text("Cancel") }
            }
        )
    }

    // Delete Debt Confirmation Dialog (with Stop Future Events choice for recurring debts)
    debtToDeleteConfirm?.let { d ->
        val askStopFuture = viewModel.isLatestRecurringWithFutureEvents(d)
        if (askStopFuture) {
            AlertDialog(
                onDismissRequest = { debtToDeleteConfirm = null },
                title = { Text("Delete Recurring Debt?", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("This is an active recurring debt. Do you want to delete only this debt (future recurring events continue) or delete it and stop future recurring events?")
                        OutlinedButton(
                            onClick = {
                                viewModel.deleteRecurringDebtWithStopOption(d, stopFutureEvents = false)
                                debtToDeleteConfirm = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Delete This Only", fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = {
                                viewModel.deleteRecurringDebtWithStopOption(d, stopFutureEvents = true)
                                debtToDeleteConfirm = null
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
                    TextButton(onClick = { debtToDeleteConfirm = null }) { Text("Cancel") }
                }
            )
        } else {
            AlertDialog(
                onDismissRequest = { debtToDeleteConfirm = null },
                title = { Text("Move Debt to Recycle Bin?", fontWeight = FontWeight.Bold) },
                text = { Text("This debt record will be moved to the Recycle Bin. You can restore it anytime within 30 days.") },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deleteDebt(d.id)
                            debtToDeleteConfirm = null
                            Toast.makeText(context, "Debt moved to Recycle Bin", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Move to Bin")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { debtToDeleteConfirm = null }) { Text("Cancel") }
                }
            )
        }
    }

    // PDF Report Export Dialog (Brief vs Detailed with Language)
    if (showAllPdfDialog) {
        var pdfLanguage by remember { mutableStateOf("en") }
        AlertDialog(
            onDismissRequest = { showAllPdfDialog = false },
            title = { Text("Export All Contacts PDF", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Select report language:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = pdfLanguage == "en",
                            onClick = { pdfLanguage = "en" },
                            label = { Text("English", maxLines = 1, softWrap = false) }
                        )
                        FilterChip(
                            selected = pdfLanguage == "ar",
                            onClick = { pdfLanguage = "ar" },
                            label = { Text("العربية (Arabic)", maxLines = 1, softWrap = false) }
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Select report format:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            showAllPdfDialog = false
                            viewModel.exportAllPeoplePdf(isDetailed = false, language = pdfLanguage)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Brief Summary (Quick overview of balances)")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            showAllPdfDialog = false
                            viewModel.exportAllPeoplePdf(isDetailed = true, language = pdfLanguage)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Detailed Statement (Full ledger of all transactions)")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showAllPdfDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Add Folder Dialog
    if (showAddFolderDialog) {
        var addFolderError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = {
                showAddFolderDialog = false
                newFolderName = ""
                addFolderError = null
            },
            title = { Text("Add Folder", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = {
                        newFolderName = it
                        addFolderError = null
                    },
                    label = { Text("Folder Name *") },
                    placeholder = { Text("e.g. Work, Family, Trip") },
                    isError = addFolderError != null,
                    supportingText = addFolderError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val trimmed = newFolderName.trim()
                    if (trimmed.isBlank()) {
                        addFolderError = "Folder name cannot be empty"
                    } else if (viewModel.isFolderNameDuplicate(trimmed)) {
                        addFolderError = "A folder named '$trimmed' already exists"
                    } else {
                        viewModel.createFolder(trimmed)
                        newFolderName = ""
                        addFolderError = null
                        showAddFolderDialog = false
                    }
                }) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAddFolderDialog = false
                    newFolderName = ""
                    addFolderError = null
                }) { Text("Cancel") }
            }
        )
    }

    // Folder Options Dialog (Edit, Duplicate, Archive, Pin, Delete)
    folderForOptions?.let { folder ->
        AlertDialog(
            onDismissRequest = { folderForOptions = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val folderColor = FolderIcons.getColor(folder.colorIndex)
                    val folderIcon = FolderIcons.getIcon(folder.iconIndex)
                    Icon(folderIcon, contentDescription = null, tint = folderColor, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Folder: ${folder.name}", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            folderToEdit = folder
                            folderForOptions = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Edit Name, Icon & Color")
                    }

                    OutlinedButton(
                        onClick = {
                            viewModel.duplicateFolder(folder.id)
                            folderForOptions = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Duplicate Folder & Debts")
                    }

                    OutlinedButton(
                        onClick = {
                            viewModel.archiveFolder(folder.id)
                            folderForOptions = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Archive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Archive Folder")
                    }

                    if (!folder.isPinned) {
                        OutlinedButton(
                            onClick = {
                                viewModel.setFolderPinned(folder.id, true)
                                folderForOptions = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.PushPin, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Pin Folder to Top")
                        }
                    }

                    if (!folder.isPinnedBottom) {
                        OutlinedButton(
                            onClick = {
                                viewModel.setFolderPinnedBottom(folder.id, true)
                                folderForOptions = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.VerticalAlignBottom, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Pin Folder to Bottom")
                        }
                    }

                    if (folder.isPinned || folder.isPinnedBottom) {
                        OutlinedButton(
                            onClick = {
                                viewModel.unpinFolder(folder.id)
                                folderForOptions = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.PushPin, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Unpin Folder")
                        }
                    }

                    Button(
                        onClick = {
                            viewModel.deleteFolder(folder.id)
                            folderForOptions = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Delete Folder")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { folderForOptions = null }) { Text("Cancel") }
            }
        )
    }

    // Rename Folder Dialog
    if (showFolderRenameDialog) {
        AlertDialog(
            onDismissRequest = { showFolderRenameDialog = false },
            title = { Text("Rename Folder", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = renameFolderName,
                    onValueChange = { renameFolderName = it },
                    label = { Text("New Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val folder = allFolders.find { it.name == renameFolderName }
                    if (folder != null && renameFolderName.isNotBlank()) {
                        viewModel.renameFolder(folder, renameFolderName.trim())
                    }
                    showFolderRenameDialog = false
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFolderRenameDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Customize Avatar Dialog
    personForAvatarCustomization?.let { p ->
        CustomizeAvatarDialog(
            person = p,
            onDismiss = { personForAvatarCustomization = null },
            onSave = { colorIdx, initials ->
                viewModel.updateAvatar(p.id, colorIdx, initials)
                personForAvatarCustomization = null
            }
        )
    }

    // Edit Contact Dialog (Name, Phone, Folder, Avatar Color & Initials)
    personToEditContact?.let { p ->
        EditContactDialog(
            person = p,
            allFolders = allFolders,
            isNameDuplicate = { viewModel.isPersonNameDuplicate(it, p.id) },
            onDismiss = { personToEditContact = null },
            onSave = { updatedPerson ->
                viewModel.updatePerson(updatedPerson)
                personToEditContact = null
            }
        )
    }

    // Add Favorite Dialog (Select from existing contacts)
    if (showAddFavoriteDialog) {
        val nonFavoritePersons = allPersonSummaries
            .map { it.person }
            .filter { !it.isFavorite }

        AlertDialog(
            onDismissRequest = { showAddFavoriteDialog = false },
            title = { Text("Add to Favorites", fontWeight = FontWeight.Bold) },
            text = {
                if (nonFavoritePersons.isEmpty()) {
                    Text(
                        text = "All contacts are already added to favorites.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 350.dp)
                    ) {
                        items(nonFavoritePersons, key = { it.id }) { person ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.togglePersonFavorite(person.id, person.isFavorite)
                                        showAddFavoriteDialog = false
                                        Toast.makeText(context, "${person.name} added to favorites", Toast.LENGTH_SHORT).show()
                                    }
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = AvatarColors.getColor(person.profileImgColorIndex),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = AvatarColors.getInitials(person.name, person.address),
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(person.name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                    if (!person.phone.isNullOrBlank()) {
                                        Text(person.phone, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Default.StarBorder,
                                    contentDescription = "Add to Favorite",
                                    tint = Color(0xFFFBBF24)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showAddFavoriteDialog = false }) { Text("Close") }
            }
        )
    }

    // Batch Copy to Folder Dialog
    if (showBatchCopyFolderDialog) {
        AlertDialog(
            onDismissRequest = { showBatchCopyFolderDialog = false },
            title = { Text("Copy Selected to Folder", fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp)) {
                    item {
                        Button(
                            onClick = {
                                newBatchFolderName = ""
                                onFolderCreatedBatchCallback = { newFolderId ->
                                    viewModel.copySelectedPersonsToFolder(newFolderId)
                                }
                                showBatchCopyFolderDialog = false
                                showCreateFolderDialogInBatch = true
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
                                viewModel.copySelectedPersonsToFolder(0L)
                                showBatchCopyFolderDialog = false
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
                    items(allFolders, key = { it.id }) { folder ->
                        val folderColor = FolderIcons.getColor(folder.colorIndex)
                        val folderIcon = FolderIcons.getIcon(folder.iconIndex)
                        TextButton(
                            onClick = {
                                viewModel.copySelectedPersonsToFolder(folder.id)
                                showBatchCopyFolderDialog = false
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
                TextButton(onClick = { showBatchCopyFolderDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Batch Move to Folder Dialog
    if (showBatchMoveFolderDialog) {
        AlertDialog(
            onDismissRequest = { showBatchMoveFolderDialog = false },
            title = { Text("Move Selected to Folder", fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp)) {
                    item {
                        Button(
                            onClick = {
                                newBatchFolderName = ""
                                onFolderCreatedBatchCallback = { newFolderId ->
                                    viewModel.moveSelectedPersonsToFolder(newFolderId)
                                }
                                showBatchMoveFolderDialog = false
                                showCreateFolderDialogInBatch = true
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
                                viewModel.moveSelectedPersonsToFolder(0L)
                                showBatchMoveFolderDialog = false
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
                    items(allFolders, key = { it.id }) { folder ->
                        val folderColor = FolderIcons.getColor(folder.colorIndex)
                        val folderIcon = FolderIcons.getIcon(folder.iconIndex)
                        TextButton(
                            onClick = {
                                viewModel.moveSelectedPersonsToFolder(folder.id)
                                showBatchMoveFolderDialog = false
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
                TextButton(onClick = { showBatchMoveFolderDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Create New Folder Dialog in Batch Move/Copy
    if (showCreateFolderDialogInBatch) {
        var batchFolderError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = {
                showCreateFolderDialogInBatch = false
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
                                onFolderCreatedBatchCallback?.invoke(createdFolderId)
                            }
                            newBatchFolderName = ""
                            batchFolderError = null
                            showCreateFolderDialogInBatch = false
                        }
                    }
                ) {
                    Text("Create & Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showCreateFolderDialogInBatch = false
                    newBatchFolderName = ""
                    batchFolderError = null
                }) { Text("Cancel") }
            }
        )
    }

    // Edit Folder Dialog (Name, Icon, Color)
    folderToEdit?.let { folder ->
        EditFolderDialog(
            folder = folder,
            isNameDuplicate = { viewModel.isFolderNameDuplicate(it, folder.id) },
            onDismiss = { folderToEdit = null },
            onSave = { name, iconIdx, colorIdx ->
                viewModel.updateFolderDetails(folder.id, name, iconIdx, colorIdx)
                folderToEdit = null
            }
        )
    }

    // Delete Confirmation Dialog for Multi-Selection
    if (showDeleteBatchConfirmDialog) {
        val totalCount = if (currentTabOrdinal == 2) tab2SelectedDebts.size else (selectedPersonIds.size + selectedFolderIds.size)
        val selectedTab2Entities = if (currentTabOrdinal == 2) {
            displayedAllDebts.filter { tab2SelectedDebts.contains(it.first.id) }.map { it.first }
        } else emptyList()
        val hasRecurringToStop = currentTabOrdinal == 2 && selectedTab2Entities.any { viewModel.isLatestRecurringWithFutureEvents(it) }

        if (hasRecurringToStop) {
            AlertDialog(
                onDismissRequest = { showDeleteBatchConfirmDialog = false },
                title = { Text("Delete Recurring Debt(s)?", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Your selection includes active recurring debt(s). Would you like to delete only the selected debt(s) (future recurring events continue) or delete them and stop future recurring events?")
                        OutlinedButton(
                            onClick = {
                                viewModel.deleteDebtsWithStopOption(tab2SelectedDebts.toList(), stopFutureEvents = false) {
                                    viewModel.exitMultiSelectMode()
                                    showDeleteBatchConfirmDialog = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Delete Selected Only", fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = {
                                viewModel.deleteDebtsWithStopOption(tab2SelectedDebts.toList(), stopFutureEvents = true) {
                                    viewModel.exitMultiSelectMode()
                                    showDeleteBatchConfirmDialog = false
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
                    TextButton(onClick = { showDeleteBatchConfirmDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        } else {
            AlertDialog(
                onDismissRequest = { showDeleteBatchConfirmDialog = false },
                title = { Text(if (currentTabOrdinal == 2) "Delete Selected Debts?" else "Delete Selected Items?", fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        if (currentTabOrdinal == 2)
                            "Are you sure you want to delete $totalCount selected debt(s)? They will be moved to the Recycle Bin."
                        else
                            "Are you sure you want to delete $totalCount selected item(s)? They will be moved to the Recycle Bin and can be restored if needed."
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (currentTabOrdinal == 2) {
                                viewModel.deleteSelectedDebts()
                            } else {
                                viewModel.deleteSelectedItems()
                            }
                            showDeleteBatchConfirmDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Delete", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteBatchConfirmDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }

    // Stop Recurring Confirmation Dialog for Debts Tab
    if (showStopRecurringBatchConfirmDialog) {
        val selectedRecurring = displayedAllDebts.filter { tab2SelectedDebts.contains(it.first.id) && it.first.isRecurring && it.first.isRecurrenceActive }
        AlertDialog(
            onDismissRequest = { showStopRecurringBatchConfirmDialog = false },
            title = { Text("Stop Recurring Payment?", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to stop future recurring schedules for ${selectedRecurring.size} selected item(s)? Existing transaction records will remain intact.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.stopSelectedDebtsRecurrence()
                        showStopRecurringBatchConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Stop Recurring")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStopRecurringBatchConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showSponsorConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showSponsorConfirmDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = null,
                        tint = Color(0xFFDC2626),
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = str(
                            "Open GitHub Sponsors?",
                            "فتح صفحة الدعم على GitHub؟",
                            "Ouvrir GitHub Sponsors ?",
                            "¿Abrir GitHub Sponsors?",
                            "GitHub Sponsors öffnen?"
                        ),
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        str(
                            "This will leave the app and open the sponsor page in your browser:",
                            "سيتم الخروج من التطبيق وفتح صفحة الدعم في المتصفح:",
                            "Cela quittera l'application et ouvrira la page de parrainage dans votre navigateur :",
                            "Esto saldrá de la app y abrirá la página de patrocinio en tu navegador:",
                            "Dadurch wird die App verlassen und die Sponsorenseite im Browser geöffnet:"
                        )
                    )
                    Text(
                        text = IouStrings.SPONSOR_URL,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSponsorConfirmDialog = false
                        try {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(IouStrings.SPONSOR_URL))
                            )
                        } catch (_: Exception) {
                            Toast.makeText(context, IouStrings.SPONSOR_URL, Toast.LENGTH_LONG).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFDC2626),
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("sponsor_confirm_open_button")
                ) {
                    Text(str("Open", "فتح", "Ouvrir", "Abrir", "Öffnen"))
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSponsorConfirmDialog = false },
                    modifier = Modifier.testTag("sponsor_confirm_cancel_button")
                ) {
                    Text(IouStrings.cancel())
                }
            }
        )
    }
}
