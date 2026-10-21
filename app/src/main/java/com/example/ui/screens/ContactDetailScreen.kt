package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DebtPaybackEntity
import com.example.ui.DebtViewModel
import com.example.ui.components.AddDebtBottomSheet
import com.example.ui.components.AddPaymentDialog
import com.example.ui.components.ContactOptionsSheet
import com.example.ui.components.CustomizeAvatarDialog
import com.example.ui.components.DebtDetailViewDialog
import com.example.ui.components.EditDebtBottomSheet
import com.example.util.AvatarColors
import com.example.util.CurrencyHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ContactDetailScreen(
    contactId: Long,
    viewModel: DebtViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToSettings: () -> Unit = {}
) {
    val context = LocalContext.current

    val currency by viewModel.currency.collectAsState()
    val personSummaries by viewModel.personSummaries.collectAsState()
    val themeOption by viewModel.themeOption.collectAsState()

    val summary = personSummaries.find { it.person.id == contactId }
    val person = summary?.person
    val items = summary?.items ?: emptyList()

    // Dialog & Sheet States
    var showAddDebtSheet by remember { mutableStateOf(false) }
    var itemToView by remember { mutableStateOf<DebtPaybackEntity?>(null) }
    var itemToEdit by remember { mutableStateOf<DebtPaybackEntity?>(null) }
    var itemToDelete by remember { mutableStateOf<DebtPaybackEntity?>(null) }
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }
    var selectedDebtForPayment by remember { mutableStateOf<DebtPaybackEntity?>(null) }
    var showContactOptions by remember { mutableStateOf(false) }
    var showAvatarCustomization by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }

    // Multi-select mode
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedDebtIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    // Collapsible Payments Grouping
    val refRegex = remember { Regex("\\[ref:(\\d+)\\]") }
    val childPayments = remember(items) {
        items.filter { it.note != null && refRegex.containsMatchIn(it.note) }
    }
    val parentPaymentsMap = remember(items) {
        childPayments.groupBy {
            refRegex.find(it.note!!)?.groupValues?.get(1)?.toLongOrNull()
        }
    }
    val childPaymentIds = remember(childPayments) { childPayments.map { it.id }.toSet() }
    val visibleItems = remember(items, childPaymentIds) {
        items.filter { !childPaymentIds.contains(it.id) }
    }

    // Filter Chips: ALL, THEY_OWE, I_OWE, WITH_PAYMENTS
    var currentFilter by remember { mutableStateOf("ALL") }
    val filteredDisplayItems = remember(visibleItems, currentFilter, parentPaymentsMap) {
        when (currentFilter) {
            "THEY_OWE" -> visibleItems.filter { it.amount > 0 }
            "I_OWE" -> visibleItems.filter { it.amount < 0 }
            "WITH_PAYMENTS" -> visibleItems.filter { parentPaymentsMap.containsKey(it.id) }
            else -> visibleItems
        }
    }

    // Search state
    var isSearchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val searchFilteredItems = remember(filteredDisplayItems, searchQuery) {
        if (searchQuery.isBlank()) filteredDisplayItems
        else {
            val q = searchQuery.trim().lowercase()
            filteredDisplayItems.filter { item ->
                val noteMatch = item.note?.lowercase()?.contains(q) == true
                val amtMatch = kotlin.math.abs(item.amount).toString().contains(q)
                val idMatch = item.id.toString() == q || "#${item.id}" == q
                noteMatch || amtMatch || idMatch
            }
        }
    }

    // Collapsed by default as requested: "collapse as default and + when I click + I see the detailed payments"
    var expandedDebtIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    BackHandler {
        if (isSelectionMode) {
            isSelectionMode = false
            selectedDebtIds = emptySet()
        } else if (isSearchActive) {
            isSearchActive = false
            searchQuery = ""
        } else {
            onNavigateBack()
        }
    }

    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    val primaryBlue = themeOption.primaryColor
    val activeRed = Color(0xFFFF5252)

    Scaffold(
        topBar = {
            if (isSelectionMode) {
                // Selection Mode Top App Bar
                TopAppBar(
                    title = {
                        Text(
                            text = "${selectedDebtIds.size} selected",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = {
                            isSelectionMode = false
                            selectedDebtIds = emptySet()
                        }) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Close Selection", tint = Color.White)
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            val allIds = items.map { it.id }.toSet()
                            selectedDebtIds = if (selectedDebtIds.size == allIds.size) emptySet() else allIds
                            if (selectedDebtIds.isEmpty()) isSelectionMode = false
                        }) {
                            Icon(imageVector = Icons.Default.SelectAll, contentDescription = "Select All", tint = Color.White)
                        }

                        // If single selection: allow "Add Payment", "Edit", "Delete"
                        // If multiselect (>1): NO option to add payment, only Delete!
                        if (selectedDebtIds.size == 1) {
                            val singleId = selectedDebtIds.first()
                            val singleItem = items.find { it.id == singleId }
                            if (singleItem != null) {
                                IconButton(onClick = {
                                    selectedDebtForPayment = singleItem
                                    isSelectionMode = false
                                    selectedDebtIds = emptySet()
                                }) {
                                    Icon(imageVector = Icons.Default.Payment, contentDescription = "Add Payment", tint = Color.White)
                                }
                                IconButton(onClick = {
                                    itemToEdit = singleItem
                                    isSelectionMode = false
                                    selectedDebtIds = emptySet()
                                }) {
                                    Icon(imageVector = Icons.Default.Edit, contentDescription = "Edit", tint = Color.White)
                                }
                            }
                        }

                        IconButton(onClick = {
                            showBatchDeleteConfirm = true
                        }) {
                            Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete", tint = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color(0xFF1E293B),
                        titleContentColor = Color.White
                    )
                )
            } else {
                // Normal Top App Bar
                TopAppBar(
                    title = {
                        if (person != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.combinedClickable(
                                    onClick = {},
                                    onLongClick = { showContactOptions = true }
                                )
                            ) {
                                val avatarColor = AvatarColors.getColor(person.profileImgColorIndex)
                                val initials = AvatarColors.getInitials(person.name, person.address)

                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(avatarColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = initials,
                                        color = Color.White,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = person.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Hold for options",
                                        fontSize = 11.sp,
                                        color = Color.White.copy(alpha = 0.75f)
                                    )
                                }
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                    },
                    actions = {
                        // Search button inside contact
                        IconButton(onClick = { isSearchActive = !isSearchActive }) {
                            Icon(
                                imageVector = if (isSearchActive) Icons.Default.Close else Icons.Default.Search,
                                contentDescription = "Search debts",
                                tint = Color.White
                            )
                        }

                        // Small PDF Report Icon on top
                        IconButton(onClick = {
                            if (person != null) {
                                viewModel.exportPdfForPerson(person, items)
                            }
                        }) {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = "Create PDF Report",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        // Call action if phone is provided
                        if (person != null && !person.phone.isNullOrBlank()) {
                            IconButton(onClick = {
                                val intent = Intent(Intent.ACTION_DIAL).apply {
                                    data = Uri.parse("tel:${person.phone}")
                                }
                                context.startActivity(intent)
                            }) {
                                Icon(imageVector = Icons.Default.Call, contentDescription = "Call", tint = Color.White)
                            }
                        }

                        // Top 3-dot overflow menu
                        IconButton(onClick = { showOverflowMenu = true }) {
                            Icon(imageVector = Icons.Default.MoreVert, contentDescription = "More", tint = Color.White)
                        }

                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Settings") },
                                leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    onNavigateToSettings()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Settle All Balance to 0") },
                                onClick = {
                                    showOverflowMenu = false
                                    viewModel.settleAll(contactId)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Separate Payments to Normal Entries") },
                                onClick = {
                                    showOverflowMenu = false
                                    viewModel.separatePaymentsToNormalEntries(contactId)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Customize Avatar") },
                                onClick = {
                                    showOverflowMenu = false
                                    showAvatarCustomization = true
                                }
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = primaryBlue,
                        titleContentColor = Color.White
                    )
                )
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDebtSheet = true },
                containerColor = activeRed,
                contentColor = Color.White,
                shape = CircleShape
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Add Debt", modifier = Modifier.size(28.dp))
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // In-Contact Search Bar (Search inside this contact only)
            AnimatedVisibility(visible = isSearchActive) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shadowElevation = 2.dp
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search debts (description, amount, #id)...") },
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
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            // Net Balance Header Bar in light grey
            val net = summary?.netBalance ?: 0.0
            val isTheyOwe = net > 0
            val isIOwe = net < 0
            val absNet = kotlin.math.abs(net)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFE8ECEF))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Net Balance",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF64748B)
                        )
                        val textSign = if (isTheyOwe) "+" else if (isIOwe) "-" else ""
                        val textColor = if (isTheyOwe) Color(0xFF16A34A) else if (isIOwe) Color(0xFFDC2626) else Color(0xFF334155)
                        Text(
                            text = if (net == 0.0) "All settled" else "$textSign${CurrencyHelper.formatAmount(absNet, currency)}",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = textColor
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = when {
                            isTheyOwe -> Color(0xFFDCFCE7)
                            isIOwe -> Color(0xFFFFE4E6)
                            else -> Color(0xFFF1F5F9)
                        }
                    ) {
                        Text(
                            text = when {
                                isTheyOwe -> "they owe you"
                                isIOwe -> "you owe them"
                                else -> "0.00"
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                isTheyOwe -> Color(0xFF15803D)
                                isIOwe -> Color(0xFFB91C1C)
                                else -> Color(0xFF475569)
                            }
                        )
                    }
                }
            }

            // Filter Chips Bar above entries (All, They Owe, I Owe, With Payments)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF8FAFC))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = currentFilter == "ALL",
                    onClick = { currentFilter = "ALL" },
                    label = { Text("All (${visibleItems.size})", fontSize = 12.sp) }
                )
                FilterChip(
                    selected = currentFilter == "THEY_OWE",
                    onClick = { currentFilter = "THEY_OWE" },
                    label = { Text("They Owe", fontSize = 12.sp) }
                )
                FilterChip(
                    selected = currentFilter == "I_OWE",
                    onClick = { currentFilter = "I_OWE" },
                    label = { Text("I Owe", fontSize = 12.sp) }
                )
                FilterChip(
                    selected = currentFilter == "WITH_PAYMENTS",
                    onClick = { currentFilter = "WITH_PAYMENTS" },
                    label = { Text("With Payments (${parentPaymentsMap.size})", fontSize = 12.sp) }
                )
            }

            // Transaction History List
            if (searchFilteredItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (searchQuery.isNotEmpty()) "No debts match \"$searchQuery\"" else "No entries found.\nTap '+' to add a debt.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(searchFilteredItems, key = { it.id }) { item ->
                        val isDebt = item.isDebt == 1
                        val isPositive = item.amount > 0
                        val isSettlement = item.note?.equals("Settlement", ignoreCase = true) == true
                        val paymentsForThisDebt = parentPaymentsMap[item.id] ?: emptyList()
                        val hasPayments = paymentsForThisDebt.isNotEmpty()
                        val isExpanded = expandedDebtIds.contains(item.id)
                        val isSelected = selectedDebtIds.contains(item.id)

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = {
                                        if (isSelectionMode) {
                                            val current = selectedDebtIds.toMutableSet()
                                            if (current.contains(item.id)) current.remove(item.id) else current.add(item.id)
                                            selectedDebtIds = current
                                            if (current.isEmpty()) isSelectionMode = false
                                        } else {
                                            // Clicking any debt shows a full view only window with details and edit button below
                                            itemToView = item
                                        }
                                    },
                                    onLongClick = {
                                        // Long pressing any debt enters multiselect mode
                                        isSelectionMode = true
                                        selectedDebtIds = setOf(item.id)
                                    }
                                ),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Checkbox in selection mode
                                    if (isSelectionMode) {
                                        Checkbox(
                                            checked = isSelected,
                                            onCheckedChange = { checked ->
                                                val current = selectedDebtIds.toMutableSet()
                                                if (checked) current.add(item.id) else current.remove(item.id)
                                                selectedDebtIds = current
                                                if (current.isEmpty()) isSelectionMode = false
                                            },
                                            modifier = Modifier.padding(end = 8.dp)
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = when {
                                                    isSettlement -> Color(0xFFE2E8F0)
                                                    !isDebt -> Color(0xFFE0E7FF)
                                                    isPositive -> Color(0xFFDCFCE7)
                                                    else -> Color(0xFFFFE4E6)
                                                }
                                            ) {
                                                Text(
                                                    text = when {
                                                        isSettlement -> "Settlement"
                                                        !isDebt -> "Payment"
                                                        isPositive -> "They owe"
                                                        else -> "I owe"
                                                    },
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = when {
                                                        isSettlement -> Color(0xFF475569)
                                                        !isDebt -> Color(0xFF4338CA)
                                                        isPositive -> Color(0xFF15803D)
                                                        else -> Color(0xFFB91C1C)
                                                    }
                                                )
                                            }

                                            Spacer(modifier = Modifier.width(8.dp))

                                            Text(
                                                text = dateFormat.format(Date(item.date)),
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(6.dp))

                                        val cleanNote = item.note?.replace(refRegex, "")?.trim()
                                        if (!cleanNote.isNullOrBlank()) {
                                            Text(
                                                text = cleanNote,
                                                fontSize = 17.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }

                                        // If this debt has payments, show badge info
                                        if (hasPayments) {
                                            val totalPaid = paymentsForThisDebt.sumOf { kotlin.math.abs(it.amount) }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "${paymentsForThisDebt.size} portion payment(s) • Paid: ${CurrencyHelper.formatAmount(totalPaid, currency)}",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        val absAmt = kotlin.math.abs(item.amount)
                                        val amtColor = when {
                                            isSettlement -> Color(0xFF475569)
                                            !isDebt -> Color(0xFF4338CA)
                                            isPositive -> Color(0xFF16A34A)
                                            else -> Color(0xFFDC2626)
                                        }

                                        if (hasPayments) {
                                            val totalPaid = paymentsForThisDebt.sumOf { kotlin.math.abs(it.amount) }
                                            val netBalance = kotlin.math.max(0.0, absAmt - totalPaid)
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = CurrencyHelper.formatAmount(netBalance, currency),
                                                    fontSize = 20.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = amtColor
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = "Orig: ${CurrencyHelper.formatAmount(absAmt, currency)}",
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        } else {
                                            Text(
                                                text = CurrencyHelper.formatAmount(absAmt, currency),
                                                fontSize = 20.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = amtColor
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(6.dp))

                                        // Collapsible '+' / '−' Toggle button for entries with payments
                                        if (hasPayments) {
                                            IconButton(
                                                onClick = {
                                                    val currentExpanded = expandedDebtIds.toMutableSet()
                                                    if (isExpanded) currentExpanded.remove(item.id) else currentExpanded.add(item.id)
                                                    expandedDebtIds = currentExpanded
                                                },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                    contentDescription = if (isExpanded) "Collapse Payments" else "Expand Payments",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        } else {
                                            IconButton(
                                                onClick = { itemToDelete = item },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Delete",
                                                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Collapsed child payments revealed when user taps '+'
                                AnimatedVisibility(visible = isExpanded && hasPayments) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                            .padding(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Payments for this debt:",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))

                                        paymentsForThisDebt.forEach { p ->
                                            val pCleanNote = p.note?.replace(refRegex, "")?.trim() ?: "Payment"
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .combinedClickable(
                                                        onClick = { itemToView = p },
                                                        onLongClick = { itemToEdit = p }
                                                    )
                                                    .padding(vertical = 6.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Surface(
                                                            shape = RoundedCornerShape(4.dp),
                                                            color = Color(0xFFE0E7FF)
                                                        ) {
                                                            Text(
                                                                text = "Payment",
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = Color(0xFF4338CA)
                                                            )
                                                        }
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text(
                                                            text = dateFormat.format(Date(p.date)),
                                                            fontSize = 11.sp,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    Text(
                                                        text = pCleanNote,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }

                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = CurrencyHelper.formatAmount(kotlin.math.abs(p.amount), currency),
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFF4338CA)
                                                    )
                                                    IconButton(
                                                        onClick = { itemToDelete = p },
                                                        modifier = Modifier.size(28.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Delete,
                                                            contentDescription = "Delete",
                                                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.5f),
                                                            modifier = Modifier.size(14.dp)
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

    // Full View-Only Details Dialog with Edit button below
    if (itemToView != null && person != null) {
        val current = itemToView!!
        DebtDetailViewDialog(
            item = current,
            personName = person.name,
            currency = currency,
            onDismiss = { itemToView = null },
            onEdit = {
                val toEdit = current
                itemToView = null
                itemToEdit = toEdit
            }
        )
    }

    // Add Debt Bottom Sheet
    if (showAddDebtSheet && person != null) {
        AddDebtBottomSheet(
            allPersons = listOf(person),
            preselectedPersonId = person.id,
            currency = currency,
            onDismiss = { showAddDebtSheet = false },
            onResolveContactFromUri = { null },
            onSaveDebt = { personId, _, _, amount, isIOwe, note, _, date ->
                showAddDebtSheet = false
                viewModel.addDebt(personId, amount, isIOwe, note, date)
            }
        )
    }

    // Edit Debt Bottom Sheet
    if (itemToEdit != null) {
        val current = itemToEdit!!
        EditDebtBottomSheet(
            item = current,
            currency = currency,
            onDismiss = { itemToEdit = null },
            onSave = { amount, isIOwe, note, date ->
                itemToEdit = null
                viewModel.updateDebt(current, amount, isIOwe, note, date)
            },
            onDelete = {
                val toDelete = current
                itemToEdit = null
                itemToDelete = toDelete
            }
        )
    }

    // Add Payment Dialog for specific parent debt (links debt via [ref:id])
    if (selectedDebtForPayment != null && person != null) {
        val targetDebt = selectedDebtForPayment!!
        AddPaymentDialog(
            targetDebt = targetDebt,
            personName = person.name,
            currency = currency,
            onDismiss = { selectedDebtForPayment = null },
            onConfirm = { amount, note ->
                val pId = person.id
                val dId = targetDebt.id
                selectedDebtForPayment = null
                viewModel.addPaymentForDebt(pId, dId, amount, note)
            }
        )
    }

    // Single item delete dialog
    if (itemToDelete != null) {
        val toDelete = itemToDelete!!
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = { Text("Delete Entry") },
            text = { Text("Are you sure you want to delete this entry? This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        itemToDelete = null
                        viewModel.deleteItem(toDelete)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { itemToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Batch items delete dialog
    if (showBatchDeleteConfirm) {
        val count = selectedDebtIds.size
        AlertDialog(
            onDismissRequest = { showBatchDeleteConfirm = false },
            title = { Text("Delete $count Selected Entry(ies)") },
            text = { Text("Are you sure you want to delete the selected $count entries? This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        val ids = selectedDebtIds.toList()
                        showBatchDeleteConfirm = false
                        isSelectionMode = false
                        selectedDebtIds = emptySet()
                        viewModel.deleteDebtsByIds(ids)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete All ($count)")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showBatchDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Contact Options Sheet (triggered by long-pressing contact name in header)
    if (showContactOptions && summary != null) {
        ContactOptionsSheet(
            summary = summary,
            currency = currency,
            onDismiss = { showContactOptions = false },
            onSettleAll = {
                showContactOptions = false
                viewModel.settleAll(contactId)
            },
            onCustomizeAvatar = {
                showContactOptions = false
                showAvatarCustomization = true
            },
            onDeleteContact = {
                showContactOptions = false
                viewModel.deletePerson(summary.person)
                onNavigateBack()
            }
        )
    }

    // Customize Avatar Dialog
    if (showAvatarCustomization && person != null) {
        CustomizeAvatarDialog(
            person = person,
            onDismiss = { showAvatarCustomization = false },
            onSave = { colorIdx, initials ->
                showAvatarCustomization = false
                viewModel.updateAvatar(contactId, colorIdx, initials)
            }
        )
    }
}
