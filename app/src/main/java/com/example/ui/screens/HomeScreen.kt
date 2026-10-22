package com.example.ui.screens

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewList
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FolderEntity
import com.example.data.model.PersonEntity
import com.example.data.model.PersonSummary
import com.example.ui.DebtSubFilter
import com.example.ui.DebtViewModel
import com.example.ui.FilterOption
import com.example.ui.MainTab
import com.example.ui.SortOption
import com.example.ui.components.CustomizeAvatarDialog
import com.example.ui.components.IouContactCard
import com.example.util.CurrencyHelper
import com.example.util.ThemeHelper
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    viewModel: DebtViewModel,
    onNavigateToContact: (Long) -> Unit,
    onNavigateToAddPerson: () -> Unit,
    onNavigateToRecycleBin: () -> Unit,
    onNavigateToAdvancedSearch: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()

    val currency by viewModel.currency.collectAsState()
    val activeTab by viewModel.activeTab.collectAsState()
    val debtSubFilter by viewModel.debtSubFilter.collectAsState()
    val displayedSummaries by viewModel.displayedSummaries.collectAsState()
    val displayedAllDebts by viewModel.displayedAllDebts.collectAsState()
    val allFolders by viewModel.allFolders.collectAsState()
    val currentFolderId by viewModel.currentFolderId.collectAsState()
    val viewMode by viewModel.viewMode.collectAsState()
    val themeOption by viewModel.themeOption.collectAsState()
    val relativeSyncDuration by viewModel.relativeSyncDuration.collectAsState()
    val showBalanceSummary by viewModel.showBalanceSummary.collectAsState()
    val totals by viewModel.totals.collectAsState()
    val swipeEnabled by viewModel.swipeActionsEnabled.collectAsState()

    // Multi-select
    val isMultiSelectMode by viewModel.isMultiSelectMode.collectAsState()
    val selectedPersonIds by viewModel.selectedPersonIds.collectAsState()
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
    var showFolderRenameDialog by remember { mutableStateOf(false) }
    var renameFolderName by remember { mutableStateOf("") }

    var personForAvatarCustomization by remember { mutableStateOf<PersonEntity?>(null) }
    var personToDeleteConfirm by remember { mutableStateOf<PersonEntity?>(null) }

    // PDF options dialog (Brief vs Detailed)
    var showAllPdfDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarMessage by viewModel.snackbarMessage.collectAsState()

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            val result = snackbarHostState.showSnackbar(
                message = msg,
                actionLabel = if (viewModel.pendingUndoAction != null) "UNDO" else null,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.undo()
            }
            viewModel.clearSnackbar()
        }
    }

    var lastBackPressTime by remember { mutableLongStateOf(0L) }

    BackHandler {
        if (isMultiSelectMode) {
            viewModel.exitMultiSelectMode()
        } else if (currentFolderId != null) {
            viewModel.setCurrentFolder(null)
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
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    // Helper for toolbar button with long-press tooltip description
    @Composable
    fun ToolbarIconButton(
        icon: ImageVector,
        description: String,
        onClick: () -> Unit
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = {
                        Toast.makeText(context, description, Toast.LENGTH_SHORT).show()
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = description, tint = Color.White)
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
                // Top App Bar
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
                                        fontSize = 19.sp,
                                        maxLines = 1
                                    )
                                } else {
                                    Text(
                                        text = "IOU Ledger",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp
                                    )
                                }
                            }

                            // Sub-line: Last synced status
                            Text(
                                text = "Last synced: $relativeSyncDuration",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    },
                    actions = {
                        // 1. Dedicated Sync Button
                        ToolbarIconButton(
                            icon = Icons.Default.Sync,
                            description = "Sync with Google Drive now"
                        ) {
                            viewModel.syncGoogleDriveNow()
                        }

                        // 2. Filter & Sort Button
                        ToolbarIconButton(
                            icon = Icons.Default.FilterList,
                            description = "Filter and Sort records"
                        ) {
                            showFilterSortDialog = true
                        }

                        // 3. Search Button (Opens dedicated Advanced Search)
                        ToolbarIconButton(
                            icon = Icons.Default.Search,
                            description = "Advanced Search (Date range, amount, contacts)"
                        ) {
                            onNavigateToAdvancedSearch()
                        }

                        // 4. View Mode Switcher
                        ToolbarIconButton(
                            icon = when (viewMode) {
                                ThemeHelper.VIEW_MODE_LIST -> Icons.Default.ViewList
                                ThemeHelper.VIEW_MODE_SQUARE -> Icons.Default.GridView
                                else -> Icons.Default.ViewAgenda
                            },
                            description = "Switch layout (Dialer / List / Square)"
                        ) {
                            viewModel.cycleViewMode()
                        }

                        // 5. Settings Gear
                        ToolbarIconButton(
                            icon = Icons.Default.Settings,
                            description = "Settings & Preferences"
                        ) {
                            onNavigateToSettings()
                        }

                        // 6. 3-Dots Menu
                        ToolbarIconButton(
                            icon = Icons.Default.MoreVert,
                            description = "More options"
                        ) {
                            showMenu = true
                        }

                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Add Folder") },
                                leadingIcon = { Icon(Icons.Default.Folder, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    newFolderName = ""
                                    showAddFolderDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Export All (PDF Report)") },
                                leadingIcon = { Icon(Icons.Default.PictureAsPdf, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    showAllPdfDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Recycle Bin (Trash)") },
                                leadingIcon = { Icon(Icons.Default.DeleteSweep, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onNavigateToRecycleBin()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Settings & Themes") },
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

                // Return Tabs: People, Favorites, Debts
                TabRow(
                    selectedTabIndex = activeTab.ordinal,
                    containerColor = primaryColor,
                    contentColor = Color.White
                ) {
                    Tab(
                        selected = activeTab == MainTab.PEOPLE,
                        onClick = { viewModel.setActiveTab(MainTab.PEOPLE) },
                        text = { Text("People", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White) }
                    )
                    Tab(
                        selected = activeTab == MainTab.FAVORITES,
                        onClick = { viewModel.setActiveTab(MainTab.FAVORITES) },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color(0xFFFBBF24))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Favorites", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                            }
                        }
                    )
                    Tab(
                        selected = activeTab == MainTab.DEBTS,
                        onClick = { viewModel.setActiveTab(MainTab.DEBTS) },
                        text = { Text("Debts", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White) }
                    )
                }

                // Sub-chips for Debts tab: All, They Owe Me (+), I Owe Them (-)
                if (activeTab == MainTab.DEBTS) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(primaryColor.copy(alpha = 0.9f))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = debtSubFilter == DebtSubFilter.ALL,
                            onClick = { viewModel.setDebtSubFilter(DebtSubFilter.ALL) },
                            label = { Text("All Debts") }
                        )
                        FilterChip(
                            selected = debtSubFilter == DebtSubFilter.THEY_OWE,
                            onClick = { viewModel.setDebtSubFilter(DebtSubFilter.THEY_OWE) },
                            label = { Text("They Owe (+)") }
                        )
                        FilterChip(
                            selected = debtSubFilter == DebtSubFilter.I_OWE,
                            onClick = { viewModel.setDebtSubFilter(DebtSubFilter.I_OWE) },
                            label = { Text("I Owe (-)") }
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            // Replace simple plus button with explicit "Add Person" ExtendedFloatingActionButton!
            ExtendedFloatingActionButton(
                onClick = {
                    // Escape multi-select mode if active as requested
                    if (isMultiSelectMode) {
                        viewModel.exitMultiSelectMode()
                    }
                    onNavigateToAddPerson()
                },
                icon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                text = { Text("Add Person", fontWeight = FontWeight.Bold) },
                containerColor = primaryColor,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Multi-select Action Bar
                if (isMultiSelectMode) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        tonalElevation = 4.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${selectedPersonIds.size} selected (Long press first & last to select range)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { viewModel.selectAllPersons() }) {
                                    Text("Select All", fontSize = 12.sp)
                                }
                                IconButton(onClick = { viewModel.deleteSelectedPersons() }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete Selected", tint = MaterialTheme.colorScheme.error)
                                }
                                TextButton(onClick = { viewModel.exitMultiSelectMode() }) {
                                    Text("Done", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Balance summary card
                if (showBalanceSummary && activeTab != MainTab.DEBTS) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Total They Owe", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "+${CurrencyHelper.formatAmount(totals.totalTheyOwe, currency)}",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF16A34A)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Total You Owe", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "-${CurrencyHelper.formatAmount(totals.totalIOwe, currency)}",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFDC2626)
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Net Balance", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                val netSign = if (totals.netBalance > 0) "+" else if (totals.netBalance < 0) "-" else ""
                                Text(
                                    text = "$netSign${CurrencyHelper.formatAmount(abs(totals.netBalance), currency)}",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (totals.netBalance > 0) Color(0xFF16A34A) else if (totals.netBalance < 0) Color(0xFFDC2626) else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Folders Bar (shown in People tab at root)
                if (activeTab == MainTab.PEOPLE && currentFolderId == null && allFolders.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        allFolders.forEach { folder ->
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .combinedClickable(
                                        onClick = { viewModel.setCurrentFolder(folder.id) },
                                        onLongClick = { folderForOptions = folder }
                                    ),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                tonalElevation = 2.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Folder, contentDescription = null, tint = primaryColor, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(folder.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    if (folder.isPinned) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(Icons.Default.PushPin, contentDescription = null, tint = primaryColor, modifier = Modifier.size(12.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Content list
                if (activeTab == MainTab.DEBTS) {
                    // Global Debts Tab
                    if (displayedAllDebts.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No debts recorded yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(displayedAllDebts, key = { _, item -> item.first.id }) { _, pair ->
                                val debt = pair.first
                                val person = pair.second
                                val isTheyOwe = (debt.isDebt == 1 && debt.amount > 0) || (debt.isDebt == 0 && debt.amount < 0)
                                val itemCurr = debt.currencyCode?.let { CurrencyHelper.getOptionByCode(it) } ?: currency

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (person != null) onNavigateToContact(person.id)
                                        },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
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
                                                imageVector = Icons.Default.ReceiptLong,
                                                contentDescription = null,
                                                tint = if (isTheyOwe) Color(0xFF16A34A) else Color(0xFFDC2626)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(person?.name ?: "Contact", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                                Text(debt.note ?: (if (debt.isDebt == 1) "Debt" else "Payment"), fontSize = 12.sp)
                                                Text(dateFormat.format(Date(debt.date)), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }

                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "${if (debt.amount < 0) "-" else "+"}${CurrencyHelper.formatAmount(abs(debt.amount), itemCurr)}",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp,
                                                color = if (debt.amount < 0) Color(0xFFDC2626) else Color(0xFF16A34A)
                                            )
                                            Text(
                                                text = if (isTheyOwe) "they owe you" else "you owe them",
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // People & Favorites Tab
                    if (displayedSummaries.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = if (activeTab == MainTab.FAVORITES) "No favorite contacts yet. Star or pin contacts to see them here." else "No contacts yet. Tap 'Add Person' to start.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(displayedSummaries, key = { _, s -> s.person.id }) { index, summary ->
                                IouContactCard(
                                    summary = summary,
                                    currency = currency,
                                    viewMode = viewMode,
                                    isSelected = selectedPersonIds.contains(summary.person.id),
                                    swipeEnabled = swipeEnabled,
                                    onClick = {
                                        if (isMultiSelectMode) {
                                            viewModel.toggleSelectPerson(summary.person.id, index)
                                        } else {
                                            onNavigateToContact(summary.person.id)
                                        }
                                    },
                                    onAvatarClick = {
                                        personForAvatarCustomization = summary.person
                                    },
                                    onLongClick = {
                                        if (!isMultiSelectMode) {
                                            viewModel.enterMultiSelectMode(summary.person.id, index)
                                        } else {
                                            // Long press first and last selects all in-between!
                                            viewModel.selectRange(index, displayedSummaries)
                                        }
                                    },
                                    onSwipeEdit = {
                                        onNavigateToContact(summary.person.id)
                                    },
                                    onSwipeDelete = {
                                        personToDeleteConfirm = summary.person
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Floating "Paste Here" button if an item was copied/cut
            if (copiedItem != null) {
                FloatingActionButton(
                    onClick = { viewModel.pasteCopiedItem(currentFolderId ?: 0L) },
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp),
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = Color.White
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.ContentPaste, contentDescription = "Paste Here")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Paste Here", fontWeight = FontWeight.Bold, fontSize = 12.sp)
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
                        FilterOption.SETTLED to "Settled (Zero Balance)"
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

    // PDF Report Export Dialog (Brief vs Detailed)
    if (showAllPdfDialog) {
        AlertDialog(
            onDismissRequest = { showAllPdfDialog = false },
            title = { Text("Export All Contacts PDF", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Select report format to generate:", fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedButton(
                        onClick = {
                            showAllPdfDialog = false
                            viewModel.exportAllPeoplePdf(isDetailed = false)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Brief Summary (Quick overview of balances)")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            showAllPdfDialog = false
                            viewModel.exportAllPeoplePdf(isDetailed = true)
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
        AlertDialog(
            onDismissRequest = { showAddFolderDialog = false },
            title = { Text("Add Folder", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    label = { Text("Folder Name") },
                    placeholder = { Text("e.g. Work, Family, Trip") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (newFolderName.isNotBlank()) {
                        viewModel.createFolder(newFolderName.trim())
                    }
                    showAddFolderDialog = false
                }) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddFolderDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Folder Options Dialog (Pin, Copy, Rename, Delete)
    folderForOptions?.let { folder ->
        AlertDialog(
            onDismissRequest = { folderForOptions = null },
            title = { Text("Folder: ${folder.name}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            viewModel.toggleFolderPinned(folder.id, folder.isPinned)
                            folderForOptions = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.PushPin, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (folder.isPinned) "Unpin Folder" else "Pin Folder to Top")
                    }

                    OutlinedButton(
                        onClick = {
                            viewModel.copyItem("FOLDER", folder.id)
                            folderForOptions = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Copy Folder")
                    }

                    OutlinedButton(
                        onClick = {
                            renameFolderName = folder.name
                            showFolderRenameDialog = true
                            folderForOptions = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Rename Folder")
                    }

                    Button(
                        onClick = {
                            viewModel.deleteFolder(folder.id)
                            folderForOptions = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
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
}
