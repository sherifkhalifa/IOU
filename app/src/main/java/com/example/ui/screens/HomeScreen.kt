package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PersonEntity
import com.example.data.model.PersonSummary
import com.example.ui.DebtViewModel
import com.example.ui.IouTab
import com.example.ui.components.AddDebtBottomSheet
import com.example.ui.components.AddPersonDialog
import com.example.ui.components.ContactOptionsSheet
import com.example.ui.components.CustomizeAvatarDialog
import com.example.ui.components.IouContactCard
import com.example.util.CurrencyHelper
import com.example.util.SyncStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: DebtViewModel,
    onNavigateToContact: (Long) -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val currency by viewModel.currency.collectAsState()
    val totals by viewModel.totals.collectAsState()
    val filteredSummaries by viewModel.filteredSummaries.collectAsState()
    val selectedTab by viewModel.selectedTab.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val syncStatus by viewModel.syncStatus.collectAsState()
    val themeOption by viewModel.themeOption.collectAsState()
    val showBalanceSummary by viewModel.showBalanceSummary.collectAsState()

    var showMenu by remember { mutableStateOf(false) }
    var showAddDebtSheet by remember { mutableStateOf(false) }
    var showAddPersonDialog by remember { mutableStateOf(false) }
    var personForOptions by remember { mutableStateOf<PersonSummary?>(null) }
    var personForAvatarCustomization by remember { mutableStateOf<PersonEntity?>(null) }
    var showSearchRow by remember { mutableStateOf(false) }

    val primaryBlue = themeOption.primaryColor
    val activeRed = Color(0xFFFF5252) // Classic IOU red highlight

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
                        Text(
                            text = "IOU",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp
                        )
                    },
                    actions = {
                        // Search Toggle Icon
                        IconButton(onClick = { showSearchRow = !showSearchRow }) {
                            Icon(imageVector = Icons.Default.Search, contentDescription = "Search", tint = Color.White)
                        }

                        // Sync Icon
                        IconButton(onClick = { viewModel.refreshBackups() }) {
                            when (syncStatus) {
                                SyncStatus.SYNCED_OK -> Icon(imageVector = Icons.Default.CloudDone, contentDescription = "Synced", tint = Color(0xFF4ADE80))
                                SyncStatus.SYNCED_LONG_AGO -> Icon(imageVector = Icons.Default.CloudSync, contentDescription = "Synced > 24h", tint = Color(0xFFFBBF24))
                                SyncStatus.NEVER_SYNCED -> Icon(imageVector = Icons.Default.Sync, contentDescription = "Sync", tint = Color.White)
                            }
                        }

                        // Folder Icon (Backups & Restore)
                        IconButton(onClick = onNavigateToSettings) {
                            Icon(imageVector = Icons.Default.Folder, contentDescription = "Backups", tint = Color.White)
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
                                text = { Text("Settings & Themes") },
                                onClick = {
                                    showMenu = false
                                    onNavigateToSettings()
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
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = primaryBlue,
                        titleContentColor = Color.White
                    )
                )

                // Classic 3 Tabs: THEIR DEBTS | MY DEBTS | CONTACTS
                val tabList = listOf(
                    IouTab.THEIR_DEBTS to "THEIR DEBTS",
                    IouTab.MY_DEBTS to "MY DEBTS",
                    IouTab.CONTACTS to "CONTACTS"
                )

                val selectedIndex = tabList.indexOfFirst { it.first == selectedTab }.coerceAtLeast(0)

                TabRow(
                    selectedTabIndex = selectedIndex,
                    containerColor = primaryBlue,
                    contentColor = Color.White,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedIndex]),
                            height = 3.5.dp,
                            color = activeRed
                        )
                    },
                    divider = {}
                ) {
                    tabList.forEach { (tab, title) ->
                        val isSelected = selectedTab == tab
                        Tab(
                            selected = isSelected,
                            onClick = { viewModel.setTab(tab) },
                            text = {
                                Text(
                                    text = title,
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else Color.White.copy(alpha = 0.72f)
                                )
                            }
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            // Classic Coral/Red Circular FAB with white '+'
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Subheader Bar: "Total: $..." in light grey bar matching screenshot
            val subheaderTotal = when (selectedTab) {
                IouTab.THEIR_DEBTS -> totals.totalTheyOwe
                IouTab.MY_DEBTS -> totals.totalIOwe
                IouTab.CONTACTS -> totals.netBalance
            }

            if (showBalanceSummary) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFE8ECEF))
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val sign = if (selectedTab == IouTab.CONTACTS && totals.netBalance > 0) "+" else if (selectedTab == IouTab.CONTACTS && totals.netBalance < 0) "-" else ""
                        val absVal = kotlin.math.abs(subheaderTotal)
                        Text(
                            text = "Total: $sign${CurrencyHelper.formatAmount(absVal, currency)}",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF475569)
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "+ Add Person",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryBlue,
                                modifier = Modifier
                                    .clickable { showAddPersonDialog = true }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelMedium
                            )
                            IconButton(
                                onClick = { viewModel.setShowBalanceSummary(false) },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Hide Summary",
                                    tint = Color(0xFF64748B),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Compact Single-Line Search Field (if toggled or query exists)
            AnimatedVisibility(visible = showSearchRow || searchQuery.isNotEmpty()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    placeholder = { Text("Search name, note, or amount...", fontSize = 14.sp) },
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    },
                    trailingIcon = {
                        IconButton(onClick = {
                            viewModel.setSearchQuery("")
                            showSearchRow = false
                        }) {
                            Icon(imageVector = Icons.Default.Clear, contentDescription = "Close search", modifier = Modifier.size(18.dp))
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    singleLine = true
                )
            }

            // Contact / Debt List matching classic IOU Cards
            if (filteredSummaries.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = when (selectedTab) {
                                IouTab.THEIR_DEBTS -> "No one owes you right now"
                                IouTab.MY_DEBTS -> "You don't owe anyone right now"
                                IouTab.CONTACTS -> "No contacts yet"
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Tap the '+' button to record an IOU or tap '+ Add Person'",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(
                        items = filteredSummaries,
                        key = { it.person.id }
                    ) { summary ->
                        IouContactCard(
                            summary = summary,
                            currency = currency,
                            onClick = { onNavigateToContact(summary.person.id) },
                            onLongClick = {
                                // Long press shows options: Settle All, Customize Avatar, Delete
                                personForOptions = summary
                            }
                        )
                    }
                }
            }
        }
    }

    // Add Debt Bottom Sheet
    if (showAddDebtSheet) {
        AddDebtBottomSheet(
            allPersons = filteredSummaries.map { it.person },
            preselectedPersonId = null,
            currency = currency,
            onDismiss = { showAddDebtSheet = false },
            onResolveContactFromUri = { uri -> viewModel.resolveContactFromUri(uri) },
            onSaveDebt = { personId, newName, newPhone, amount, isIOwe, note, _ ->
                showAddDebtSheet = false
                if (newName != null) {
                    viewModel.addPerson(newName, newPhone ?: "") { newId ->
                        viewModel.addDebt(newId, amount, isIOwe, note)
                    }
                } else {
                    viewModel.addDebt(personId, amount, isIOwe, note)
                }
            }
        )
    }

    // Add Person Dialog
    if (showAddPersonDialog) {
        AddPersonDialog(
            onDismiss = { showAddPersonDialog = false },
            onResolveContactFromUri = { uri -> viewModel.resolveContactFromUri(uri) },
            onConfirm = { name, phone, notes ->
                showAddPersonDialog = false
                viewModel.addPerson(name, phone, notes)
            }
        )
    }

    // Long press Contact Options Sheet: Settle All, Customize Avatar, Delete
    if (personForOptions != null) {
        ContactOptionsSheet(
            summary = personForOptions!!,
            currency = currency,
            onDismiss = { personForOptions = null },
            onSettleAll = {
                val pId = personForOptions!!.person.id
                personForOptions = null
                viewModel.settleAll(pId)
            },
            onCustomizeAvatar = {
                val p = personForOptions!!.person
                personForOptions = null
                personForAvatarCustomization = p
            },
            onDeleteContact = {
                val p = personForOptions!!.person
                personForOptions = null
                viewModel.deletePerson(p)
            }
        )
    }

    // Customize Avatar Dialog
    if (personForAvatarCustomization != null) {
        CustomizeAvatarDialog(
            person = personForAvatarCustomization!!,
            onDismiss = { personForAvatarCustomization = null },
            onSave = { colorIdx, customInitials ->
                val pId = personForAvatarCustomization!!.id
                personForAvatarCustomization = null
                viewModel.updateAvatar(pId, colorIdx, customInitials)
            }
        )
    }
}
