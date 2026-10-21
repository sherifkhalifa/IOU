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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import com.example.data.model.FolderEntity
import com.example.data.model.PersonEntity
import com.example.data.model.PersonSummary
import com.example.ui.DebtViewModel
import com.example.ui.components.AddDebtBottomSheet
import com.example.ui.components.AddPersonDialog
import com.example.ui.components.ContactOptionsSheet
import com.example.ui.components.CustomizeAvatarDialog
import com.example.ui.components.IouContactCard
import com.example.util.CurrencyHelper
import com.example.util.ThemeHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    viewModel: DebtViewModel,
    onNavigateToContact: (Long) -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val currency by viewModel.currency.collectAsState()
    val totals by viewModel.totals.collectAsState()
    val filteredSummaries by viewModel.filteredSummaries.collectAsState()
    val allFolders by viewModel.allFolders.collectAsState()
    val allItems by viewModel.allItems.collectAsState()
    val currentFolderId by viewModel.currentFolderId.collectAsState()
    val viewMode by viewModel.viewMode.collectAsState()
    val relativeSyncDuration by viewModel.relativeSyncDuration.collectAsState()
    val themeOption by viewModel.themeOption.collectAsState()
    val showBalanceSummary by viewModel.showBalanceSummary.collectAsState()
    val copiedItem by viewModel.copiedItem.collectAsState()

    var showMenu by remember { mutableStateOf(false) }
    var showAddDebtSheet by remember { mutableStateOf(false) }
    var showAddPersonDialog by remember { mutableStateOf(false) }
    var showAddFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }

    var folderForOptions by remember { mutableStateOf<FolderEntity?>(null) }
    var showRenameFolderDialog by remember { mutableStateOf(false) }
    var renameFolderName by remember { mutableStateOf("") }

    var personForOptions by remember { mutableStateOf<PersonSummary?>(null) }
    var personForAvatarCustomization by remember { mutableStateOf<PersonEntity?>(null) }

    var showSearchRow by remember { mutableStateOf(false) }
    var searchInput by remember { mutableStateOf("") }
    var searchTab by remember { mutableIntStateOf(0) } // 0: People & Folders, 1: Debts
    var debtDateFilter by remember { mutableStateOf("ALL") } // ALL, TODAY, WEEK, MONTH

    val context = LocalContext.current
    val activity = context as? Activity
    var lastBackPressTime by remember { mutableLongStateOf(0L) }

    BackHandler {
        if (currentFolderId != null) {
            viewModel.setCurrentFolder(null)
        } else if (showSearchRow) {
            showSearchRow = false
            searchInput = ""
            viewModel.setSearchQuery("")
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

    val primaryBlue = themeOption.primaryColor
    val activeRed = Color(0xFFFF5252)

    val currentFolder = allFolders.find { it.id == currentFolderId }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(primaryBlue)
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
                                        fontSize = 20.sp,
                                        maxLines = 1
                                    )
                                } else {
                                    Text(
                                        text = "IOU",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 22.sp
                                    )
                                }
                            }

                            // Sub-line: "Last synced: 1 hour ago"
                            Text(
                                text = "Last synced: $relativeSyncDuration",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    },
                    actions = {
                        // Change View Mode Button (Square Grid, Dialer Rounded, List View)
                        IconButton(onClick = { viewModel.cycleViewMode() }) {
                            val viewIcon = when (viewMode) {
                                ThemeHelper.VIEW_MODE_SQUARE -> Icons.Default.GridView
                                ThemeHelper.VIEW_MODE_DIALER -> Icons.Default.ViewAgenda
                                else -> Icons.Default.ViewList
                            }
                            Icon(imageVector = viewIcon, contentDescription = "Change View", tint = Color.White)
                        }

                        // Search Toggle Icon
                        IconButton(onClick = { showSearchRow = !showSearchRow }) {
                            Icon(imageVector = Icons.Default.Search, contentDescription = "Search", tint = Color.White)
                        }

                        // Settings Gear Icon (replaces folder icon on top)
                        IconButton(onClick = onNavigateToSettings) {
                            Icon(imageVector = Icons.Default.Settings, contentDescription = "Settings", tint = Color.White)
                        }

                        // 3-dots Overflow Menu
                        IconButton(onClick = { showMenu = true }) {
                            Icon(imageVector = Icons.Default.MoreVert, contentDescription = "More", tint = Color.White)
                        }

                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Add Folder") },
                                onClick = {
                                    showMenu = false
                                    newFolderName = ""
                                    showAddFolderDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Add Person") },
                                onClick = {
                                    showMenu = false
                                    showAddPersonDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Create Backup (.sqlite)") },
                                onClick = {
                                    showMenu = false
                                    viewModel.createLocalBackupNow()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Settings & Themes") },
                                onClick = {
                                    showMenu = false
                                    onNavigateToSettings()
                                }
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = primaryBlue,
                        titleContentColor = Color.White
                    )
                )

                // Search Panel with Tabs (People & Folders vs Debts)
                AnimatedVisibility(visible = showSearchRow) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(primaryBlue)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        OutlinedTextField(
                            value = searchInput,
                            onValueChange = {
                                searchInput = it
                                viewModel.setSearchQuery(it)
                            },
                            placeholder = {
                                Text(
                                    if (searchTab == 0) "Search contacts & folders..." else "Search debt description, #ID, amount...",
                                    color = Color.White.copy(alpha = 0.7f),
                                    fontSize = 14.sp
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            leadingIcon = {
                                Icon(Icons.Default.Search, contentDescription = null, tint = Color.White)
                            },
                            trailingIcon = {
                                if (searchInput.isNotEmpty()) {
                                    IconButton(onClick = {
                                        searchInput = ""
                                        viewModel.setSearchQuery("")
                                    }) {
                                        Icon(Icons.Default.Clear, contentDescription = "Clear", tint = Color.White)
                                    }
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                cursorColor = Color.White,
                                focusedBorderColor = Color.White,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.5f)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        // Search Tabs: People & Folders vs Debts
                        TabRow(
                            selectedTabIndex = searchTab,
                            containerColor = primaryBlue,
                            contentColor = Color.White
                        ) {
                            Tab(
                                selected = searchTab == 0,
                                onClick = { searchTab = 0 },
                                text = { Text("People & Folders", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White) }
                            )
                            Tab(
                                selected = searchTab == 1,
                                onClick = { searchTab = 1 },
                                text = { Text("Debts Search", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White) }
                            )
                        }

                        // Date range filters when in Debts search tab
                        if (searchTab == 1) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "ALL" to "All Time",
                                    "TODAY" to "Today",
                                    "WEEK" to "This Week",
                                    "MONTH" to "This Month"
                                ).forEach { (key, label) ->
                                    FilterChip(
                                        selected = debtDateFilter == key,
                                        onClick = { debtDateFilter = key },
                                        label = { Text(label, fontSize = 11.sp, color = if (debtDateFilter == key) Color.White else Color(0xFFBACADB)) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDebtSheet = true },
                containerColor = activeRed,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier.size(56.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add Debt",
                    modifier = Modifier.size(28.dp)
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
                // Subheader Bar: "Total: $..."
                val netTotal = totals.netBalance
                if (showBalanceSummary) {
                    val sign = if (netTotal > 0) "+" else if (netTotal < 0) "-" else ""
                    val absTotal = if (netTotal < 0) -netTotal else netTotal

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = Color(0xFFECEFF1)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Total:",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF374151)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (netTotal == 0.0) "0.00 ${currency.symbol}" else "$sign${CurrencyHelper.formatAmount(absTotal, currency)}",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        netTotal > 0 -> Color(0xFF15803D)
                                        netTotal < 0 -> Color(0xFFDC2626)
                                        else -> Color(0xFF374151)
                                    }
                                )
                            }

                            IconButton(
                                onClick = { viewModel.setShowBalanceSummary(false) },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Hide summary",
                                    tint = Color.Gray,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // If searching debts specifically in Debts Search Tab
                if (showSearchRow && searchTab == 1) {
                    val query = searchInput.trim().lowercase()
                    val now = System.currentTimeMillis()
                    val oneDay = 24L * 60 * 60 * 1000L

                    val matchingDebts = allItems.filter { d ->
                        // Folder check
                        if (currentFolderId != null) {
                            val person = filteredSummaries.find { it.person.id == d.personId }
                            if (person == null) return@filter false
                        }

                        // Date check
                        val matchesDate = when (debtDateFilter) {
                            "TODAY" -> (now - d.date) < oneDay
                            "WEEK" -> (now - d.date) < 7 * oneDay
                            "MONTH" -> (now - d.date) < 30 * oneDay
                            else -> true
                        }
                        if (!matchesDate) return@filter false

                        if (query.isEmpty()) return@filter true

                        val idMatch = d.id.toString() == query || "#${d.id}" == query
                        val noteMatch = d.note?.lowercase()?.contains(query) == true
                        val amountMatch = d.amount.toString().contains(query)
                        idMatch || noteMatch || amountMatch
                    }

                    if (matchingDebts.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No debts found matching query", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(matchingDebts, key = { it.id }) { debt ->
                                val person = filteredSummaries.find { it.person.id == debt.personId }?.person
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            viewModel.setCurrentFolder(null)
                                            onNavigateToContact(debt.personId)
                                        },
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "${person?.name ?: "Contact"} • #${debt.id}",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp
                                            )
                                            Text(
                                                text = debt.note ?: (if (debt.isDebt == 1) "Debt" else "Payment"),
                                                fontSize = 13.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(debt.date)),
                                                fontSize = 11.sp,
                                                color = Color.Gray
                                            )
                                        }
                                        Text(
                                            text = CurrencyHelper.formatAmount(kotlin.math.abs(debt.amount), currency),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp,
                                            color = if (debt.amount > 0) Color(0xFF16A34A) else Color(0xFFDC2626)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Regular Contact List & Folders View
                    if (viewMode == ThemeHelper.VIEW_MODE_LIST) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 80.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Folders section at top when in root
                            if (currentFolderId == null && allFolders.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "Folders (${allFolders.size})",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                }
                                items(allFolders, key = { "f_${it.id}" }) { folder ->
                                    val count = filteredSummaries.count { it.person.folderId == folder.id }
                                    FolderCard(
                                        folder = folder,
                                        contactCount = count,
                                        onClick = { viewModel.setCurrentFolder(folder.id) },
                                        onLongClick = { folderForOptions = folder }
                                    )
                                }
                                item {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Contacts (${filteredSummaries.size})",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                }
                            }

                            items(filteredSummaries, key = { it.person.id }) { summary ->
                                IouContactCard(
                                    summary = summary,
                                    currency = currency,
                                    viewMode = ThemeHelper.VIEW_MODE_LIST,
                                    onClick = { onNavigateToContact(summary.person.id) },
                                    onAvatarClick = { personForAvatarCustomization = summary.person },
                                    onLongClick = { personForOptions = summary }
                                )
                            }
                        }
                    } else {
                        // Grid Layout (Square or Dialer Rounded)
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 80.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Folders section at top
                            if (currentFolderId == null && allFolders.isNotEmpty()) {
                                item(span = { GridItemSpan(2) }) {
                                    Text(
                                        text = "Folders (${allFolders.size})",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                }
                                items(allFolders, key = { "f_${it.id}" }) { folder ->
                                    val count = filteredSummaries.count { it.person.folderId == folder.id }
                                    FolderCard(
                                        folder = folder,
                                        contactCount = count,
                                        onClick = { viewModel.setCurrentFolder(folder.id) },
                                        onLongClick = { folderForOptions = folder }
                                    )
                                }
                                item(span = { GridItemSpan(2) }) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Contacts (${filteredSummaries.size})",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                }
                            }

                            items(filteredSummaries, key = { it.person.id }) { summary ->
                                IouContactCard(
                                    summary = summary,
                                    currency = currency,
                                    viewMode = viewMode,
                                    onClick = { onNavigateToContact(summary.person.id) },
                                    onAvatarClick = { personForAvatarCustomization = summary.person },
                                    onLongClick = { personForOptions = summary }
                                )
                            }
                        }
                    }
                }
            }

            // Floating "Paste Here" Banner when an item is copied
            if (copiedItem != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(16.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF1E293B),
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.ContentPaste, contentDescription = null, tint = Color(0xFF38BDF8))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${copiedItem?.first} ready to paste",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { viewModel.clearCopiedItem() },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                            ) {
                                Text("Cancel", fontSize = 12.sp)
                            }

                            Button(
                                onClick = { viewModel.pasteCopiedItem(currentFolderId ?: 0L) },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8))
                            ) {
                                Text("Paste Here", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                            }
                        }
                    }
                }
            }
        }
    }

    // Add Folder Dialog
    if (showAddFolderDialog) {
        AlertDialog(
            onDismissRequest = { showAddFolderDialog = false },
            title = { Text("Add Folder", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Separate your contacts into custom folders (e.g., Work, Family, Clients).")
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = newFolderName,
                        onValueChange = { newFolderName = it },
                        label = { Text("Folder Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newFolderName.isNotBlank()) {
                            viewModel.createFolder(newFolderName.trim())
                            showAddFolderDialog = false
                        }
                    }
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showAddFolderDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Rename Folder Dialog
    if (showRenameFolderDialog && folderForOptions != null) {
        AlertDialog(
            onDismissRequest = { showRenameFolderDialog = false },
            title = { Text("Rename Folder", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = renameFolderName,
                    onValueChange = { renameFolderName = it },
                    label = { Text("Folder Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (renameFolderName.isNotBlank()) {
                            viewModel.renameFolder(folderForOptions!!, renameFolderName.trim())
                            showRenameFolderDialog = false
                        }
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showRenameFolderDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Folder Context Options (Long Press on Folder)
    folderForOptions?.let { folder ->
        AlertDialog(
            onDismissRequest = { folderForOptions = null },
            title = { Text(folder.name, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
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
                            showRenameFolderDialog = true
                            folderForOptions = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Rename Folder")
                    }

                    OutlinedButton(
                        onClick = {
                            viewModel.deleteFolder(folder.id)
                            folderForOptions = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF4444))
                    ) {
                        Text("Delete Folder")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                OutlinedButton(onClick = { folderForOptions = null }) {
                    Text("Close")
                }
            }
        )
    }

    // Add Person Dialog
    if (showAddPersonDialog) {
        AddPersonDialog(
            onDismiss = { showAddPersonDialog = false },
            onResolveContactFromUri = { uri -> viewModel.resolveContactFromUri(uri) },
            onConfirm = { name, phone, address ->
                viewModel.addPerson(name, phone, address) {
                    showAddPersonDialog = false
                }
            }
        )
    }

    // Add Debt Bottom Sheet
    if (showAddDebtSheet) {
        AddDebtBottomSheet(
            allPersons = filteredSummaries.map { it.person },
            preselectedPersonId = null,
            currency = currency,
            onDismiss = { showAddDebtSheet = false },
            onResolveContactFromUri = { uri -> viewModel.resolveContactFromUri(uri) },
            onSaveDebt = { personId, newName, newPhone, amount, isIOwe, note, _, date ->
                showAddDebtSheet = false
                if (personId > 0) {
                    viewModel.addDebt(personId, amount, isIOwe, note, date)
                } else if (!newName.isNullOrBlank()) {
                    viewModel.addPerson(name = newName, phone = newPhone ?: "") { newPId ->
                        viewModel.addDebt(newPId, amount, isIOwe, note, date)
                    }
                }
            }
        )
    }

    // Contact Options Sheet (Move to folder, Copy, Settle, Delete)
    personForOptions?.let { summary ->
        ContactOptionsSheet(
            summary = summary,
            currency = currency,
            onDismiss = { personForOptions = null },
            onSettleAll = {
                viewModel.settleAll(summary.person.id)
                personForOptions = null
            },
            onCustomizeAvatar = {
                personForAvatarCustomization = summary.person
                personForOptions = null
            },
            onDeleteContact = {
                viewModel.deletePerson(summary.person)
                personForOptions = null
            }
        )
    }

    // Customize Avatar Dialog
    personForAvatarCustomization?.let { person ->
        CustomizeAvatarDialog(
            person = person,
            onDismiss = { personForAvatarCustomization = null },
            onSave = { colorIndex, customInitials ->
                viewModel.updatePersonAvatar(person.id, colorIndex, customInitials)
                personForAvatarCustomization = null
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderCard(
    folder: FolderEntity,
    contactCount: Int,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F5F9)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE0E7FF)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Folder,
                    contentDescription = null,
                    tint = Color(0xFF4F46E5),
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column {
                Text(
                    text = folder.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1
                )
                Text(
                    text = "$contactCount contact(s) • Hold for options",
                    fontSize = 11.sp,
                    color = Color.Gray
                )
            }
        }
    }
}
