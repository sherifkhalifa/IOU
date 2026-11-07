package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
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
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.Redo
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.util.str
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun ContactDetailScreen(
    contactId: Long,
    viewModel: DebtViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToAddDebt: (personId: Long) -> Unit,
    onNavigateToEditDebt: (debtId: Long) -> Unit,
    onNavigateToAddPayment: (personId: Long, debtId: Long?) -> Unit,
    onNavigateToSettings: () -> Unit = {}
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    val currency by viewModel.currency.collectAsState()
    val allFolders by viewModel.allFolders.collectAsState()
    val personSummaries by viewModel.personSummaries.collectAsState()
    val themeOption by viewModel.themeOption.collectAsState()
    val swipeEnabled by viewModel.swipeActionsEnabled.collectAsState()

    val summary = personSummaries.find { it.person.id == contactId }
    val person = summary?.person
    val allPersonItems = summary?.activeItems ?: emptyList()

    val copiedItem by viewModel.copiedItem.collectAsState()

    // Dialog & View States
    var itemToView by remember { mutableStateOf<DebtPaybackEntity?>(null) }
    var itemToDeleteConfirm by remember { mutableStateOf<DebtPaybackEntity?>(null) }
    var paymentToEdit by remember { mutableStateOf<DebtPaybackEntity?>(null) }
    var paymentToDeleteConfirm by remember { mutableStateOf<DebtPaybackEntity?>(null) }
    var showAvatarCustomization by remember { mutableStateOf(false) }
    var showEditContactDialog by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showPdfDialog by remember { mutableStateOf(false) }

    // Multi-Select inside contact
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedDebtIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var lastSelectedIndex by remember { mutableStateOf<Int?>(null) }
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

    // In-contact filter and sort
    var showFilterSortDialog by remember { mutableStateOf(false) }
    var contactFilter by remember { mutableStateOf(FilterOption.ALL) }
    var contactSort by remember { mutableStateOf(SortOption.DATE_DESC) }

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
        map
    }

    // Main display items (excluding partial payment children)
    val displayItems = remember(allPersonItems) {
        allPersonItems.filter { item ->
            val match = item.note?.let { refRegex.find(it) }
            match == null
        }
    }

    // Filter and Sort display items
    val filteredDisplayItems = remember(displayItems, searchQuery, contactFilter, contactSort) {
        val q = searchQuery.trim().lowercase()
        var list = displayItems.filter { item ->
            if (q.isEmpty()) true else {
                val note = item.note?.lowercase() ?: ""
                val amt = item.amount.toString()
                val idStr = item.id.toString()
                note.contains(q) || amt.contains(q) || idStr.contains(q)
            }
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
            SortOption.DATE_DESC -> list.sortedWith(compareByDescending<DebtPaybackEntity> { it.isPinned }.thenByDescending { it.date })
            SortOption.DATE_ASC -> list.sortedWith(compareByDescending<DebtPaybackEntity> { it.isPinned }.thenBy { it.date })
            SortOption.AMOUNT_DESC -> list.sortedWith(compareByDescending<DebtPaybackEntity> { it.isPinned }.thenByDescending { abs(it.amount) })
            SortOption.AMOUNT_ASC -> list.sortedWith(compareByDescending<DebtPaybackEntity> { it.isPinned }.thenBy { abs(it.amount) })
            SortOption.NAME_ASC -> list.sortedWith(compareByDescending<DebtPaybackEntity> { it.isPinned }.thenBy { it.note ?: "" })
            SortOption.NAME_DESC -> list.sortedWith(compareByDescending<DebtPaybackEntity> { it.isPinned }.thenByDescending { it.note ?: "" })
        }
    }

    // Helper for toolbar button with long-press tooltip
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
                    onLongClick = { Toast.makeText(context, description, Toast.LENGTH_SHORT).show() }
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
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = primaryColor,
                        titleContentColor = Color.White
                    )
                )
            } else {
                TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { showEditContactDialog = true }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(avatarColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initials.ifBlank { "•" },
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        val firstName = person?.name?.trim()?.split(Regex("\\s+"))?.firstOrNull() ?: person?.name ?: "Contact"
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = firstName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (person?.isPinned == true) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(Icons.Default.PushPin, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                }
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { handleNavigateBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                actions = {
                    // Undo & Redo buttons
                    if (hasPendingUndo) {
                        ToolbarIconButton(icon = Icons.Default.Undo, description = IouStrings.undo()) {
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

                    // Search button at top in every contact (searches debts only!)
                    ToolbarIconButton(
                        icon = if (isSearchActive) Icons.Default.Clear else Icons.Default.Search,
                        description = str("Search debts", "بحث في المعاملات", "Rechercher", "Buscar", "Suchen")
                    ) {
                        isSearchActive = !isSearchActive
                        if (!isSearchActive) searchQuery = ""
                    }

                    // Filter & Sort
                    ToolbarIconButton(icon = Icons.Default.FilterList, description = IouStrings.filterAndSort()) {
                        showFilterSortDialog = true
                    }

                    // PDF Statement
                    ToolbarIconButton(icon = Icons.Default.PictureAsPdf, description = IouStrings.exportPdfStatement()) {
                        showPdfDialog = true
                    }

                    // 3-Dots Menu
                    ToolbarIconButton(icon = Icons.Default.MoreVert, description = str("More", "المزيد", "Plus", "Más", "Mehr")) {
                        showMenu = true
                    }

                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(str("Edit Contact Details", "تعديل بيانات الشخص", "Modifier les coordonnées", "Editar datos del contacto", "Kontaktdetails bearbeiten")) },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                showEditContactDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(IouStrings.recordPayment()) },
                            leadingIcon = { Icon(Icons.Default.Payment, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onNavigateToAddPayment(contactId, null)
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
                            text = { Text(IouStrings.exportPdfStatement()) },
                            leadingIcon = { Icon(Icons.Default.PictureAsPdf, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                showPdfDialog = true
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
                        onNavigateToAddDebt(contactId)
                    },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text(IouStrings.addDebt(), fontWeight = FontWeight.Bold) },
                    containerColor = primaryColor,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp)
                )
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
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            // Contact Profile Info Banner: Guarantees full contact name is completely visible with no truncation
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .clickable { showEditContactDialog = true },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(avatarColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials.ifBlank { "•" },
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = person?.name ?: "Contact",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            softWrap = true
                        )
                        if (!person?.phone.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = person.phone,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        if (!person?.address.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = person.address,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                softWrap = true
                            )
                        }
                    }
                    IconButton(onClick = { showEditContactDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Contact",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Net Balance Header with Collapsible Breakdown (Total Received, Total Sent, Net Balance)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .clickable { isBreakdownExpanded = !isBreakdownExpanded },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(IouStrings.netBalance().uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            val net = summary?.netBalance ?: 0.0
                            val balanceText = summary?.formatBalancesSummary(currency) ?: "0.00 ${currency.symbol}"
                            Text(
                                text = balanceText,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (net > 0) Color(0xFF16A34A) else if (net < 0) Color(0xFFDC2626) else MaterialTheme.colorScheme.onSurface
                            )
                            val activeRec = summary?.activeRecurringCount ?: 0
                            val pausedRec = summary?.pausedRecurringCount ?: 0
                            if (activeRec > 0 || pausedRec > 0) {
                                Spacer(modifier = Modifier.height(3.dp))
                                val isPausedOnly = activeRec == 0 && pausedRec > 0
                                val badgeColor = if (isPausedOnly) Color(0xFFD97706) else Color(0xFF2563EB)
                                val badgeIcon = if (isPausedOnly) Icons.Default.EventBusy else Icons.Default.Repeat
                                val recurringText = when {
                                    activeRec > 0 && pausedRec > 0 ->
                                        str("$activeRec active, $pausedRec paused", "$activeRec نشطة، $pausedRec متوقفة", "$activeRec active(s), $pausedRec en pause", "$activeRec activa(s), $pausedRec pausada(s)", "$activeRec aktiv, $pausedRec pausiert")
                                    activeRec > 0 ->
                                        if (activeRec == 1) str("1 recurring debt", "1 معاملة متكررة", "1 dette récurrente", "1 deuda periódica", "1 wiederkehrende Schuld")
                                        else str("$activeRec recurring debts", "$activeRec معاملات متكررة", "$activeRec dettes récurrentes", "$activeRec deudas periódicas", "$activeRec wiederkehrende Schulden")
                                    else ->
                                        if (pausedRec == 1) str("1 paused recurring debt", "1 معاملة متكررة متوقفة", "1 dette en pause", "1 deuda pausada", "1 pausierte Schuld")
                                        else str("$pausedRec paused recurring debts", "$pausedRec معاملات متكررة متوقفة", "$pausedRec dettes en pause", "$pausedRec deudas pausadas", "$pausedRec pausierte Schulden")
                                }
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = badgeColor.copy(alpha = 0.12f)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = badgeIcon,
                                            contentDescription = null,
                                            tint = badgeColor,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = recurringText,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = badgeColor
                                        )
                                    }
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (isBreakdownExpanded) str("Hide Details", "إخفاء التفاصيل", "Masquer", "Ocultar", "Ausblenden") else str("View Details", "عرض التفاصيل", "Détails", "Ver detalles", "Details anzeigen"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = if (isBreakdownExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // Collapsible breakdown line with Total Received and Total Sent
                    AnimatedVisibility(visible = isBreakdownExpanded) {
                        Column(modifier = Modifier.padding(top = 10.dp)) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(modifier = Modifier.height(8.dp))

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
                                        .padding(vertical = 3.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(str("Total Given / Owed to you:", "إجمالي اللي سلفته / اللي ليك:", "Total prêté / dû :", "Total prestado / debido:", "Gesamt verliehen / geschuldet:"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("+${CurrencyHelper.formatAmount(sent, curr)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF16A34A))
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(str("Total Received / Paid back:", "إجمالي المستلم / المسدد:", "Total reçu / remboursé :", "Total recibido / pagado:", "Gesamt erhalten / zurückgezahlt:"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("-${CurrencyHelper.formatAmount(recv, curr)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFDC2626))
                                }
                            }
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
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    tonalElevation = 1.dp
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

            // Debt list - Larger and easily visible as requested!
            if (filteredDisplayItems.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (searchQuery.isNotEmpty()) "No matching debts found" else "No debts recorded for ${person?.name ?: "this contact"}. Tap 'Add Debt' below.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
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

                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { value ->
                                if (!swipeEnabled) return@rememberSwipeToDismissBoxState false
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
                            enableDismissFromStartToEnd = swipeEnabled,
                            enableDismissFromEndToStart = swipeEnabled,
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
                                        .clip(RoundedCornerShape(14.dp))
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
                            // Large, easily visible Debt Card
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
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
                                                itemToView = item
                                            }
                                        },
                                        onLongClick = {
                                            focusManager.clearFocus()
                                            if (!isSelectionMode) {
                                                isSelectionMode = true
                                                selectedDebtIds = setOf(item.id)
                                                lastSelectedIndex = index
                                            } else {
                                                // Range selection in debts!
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
                                    ),
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) primaryColor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
                                border = null,
                                tonalElevation = 0.dp,
                                shadowElevation = if (isSelected) 0.dp else 0.5.dp
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    // Row 1: Note / Description + Amount Display
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                if (isSelected) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(22.dp)
                                                            .clip(CircleShape)
                                                            .background(primaryColor),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Check,
                                                            contentDescription = "Selected",
                                                            tint = Color.White,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                }
                                                // Small colored dot prefix: red for my debt (I owe), green for payment (they owe)
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isTheyOwe) Color(0xFF16A34A) else Color(0xFFDC2626))
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = item.note?.ifBlank { null } ?: (if (isTheyOwe) "Payment" else "Debt Record"),
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                if (item.isPinned) {
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Icon(
                                                        imageVector = Icons.Default.PushPin,
                                                        contentDescription = "Pinned",
                                                        tint = primaryColor,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(4.dp))
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = IouDatePickerDefaults.sanitizeMonthText(dateFormat.format(Date(item.date))),
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                if (item.isRecurring) {
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = if (item.isRecurrenceActive) primaryColor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Icon(
                                                                imageVector = if (item.isRecurrenceActive) Icons.Default.Repeat else Icons.Default.EventBusy,
                                                                contentDescription = "Recurring",
                                                                tint = if (item.isRecurrenceActive) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                                                modifier = Modifier.size(11.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text(
                                                                text = if (item.isRecurrenceActive) (item.recurrenceInterval ?: "Recurring") else "Stopped",
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = if (item.isRecurrenceActive) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        // Prominent Net Balance with Original Debt in Smaller Font
                                        Column(horizontalAlignment = Alignment.End) {
                                            if (hasPayments) {
                                                val netDiff = origAmount - totalPaid
                                                val isSettled = abs(netDiff) <= 0.001
                                                val isOverpaid = netDiff < -0.001
                                                val currentIsTheyOwe = if (isOverpaid) !isTheyOwe else isTheyOwe
                                                val displayNet = if (isOverpaid) abs(netDiff) else netDiff
                                                val displayColor = if (isSettled) Color(0xFF16A34A) else if (currentIsTheyOwe) Color(0xFF16A34A) else Color(0xFFDC2626)

                                                // Net Remaining Balance in Large Bold Font
                                                Text(
                                                    text = if (isSettled) "SETTLED" else "${if (currentIsTheyOwe) "+" else "-"}${CurrencyHelper.formatAmount(displayNet, itemCurr)}",
                                                    fontSize = 19.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = displayColor
                                                )
                                                Text(
                                                    text = if (isSettled) "fully settled" else if (isOverpaid) (if (currentIsTheyOwe) "they owe you (overpaid net)" else "you owe them (overpaid net)") else (if (currentIsTheyOwe) "they owe you" else "you owe them"),
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = "Original: ${CurrencyHelper.formatAmount(origAmount, itemCurr)}",
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = "Paid: ${CurrencyHelper.formatAmount(totalPaid, itemCurr)}",
                                                    fontSize = 11.sp,
                                                    color = Color(0xFF16A34A)
                                                )
                                            } else {
                                                // Single transaction amount in large font
                                                Text(
                                                    text = "${if (isTheyOwe) "+" else "-"}${CurrencyHelper.formatAmount(origAmount, itemCurr)}",
                                                    fontSize = 19.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isTheyOwe) Color(0xFF16A34A) else Color(0xFFDC2626)
                                                )
                                                Text(
                                                    text = if (isTheyOwe) "they owe you" else "you owe them",
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }

                                    // Action buttons & Collapsed partial payments toggle
                                    val isActionsExpanded = expandedActionDebtIds.contains(item.id)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Portion payments collapse / expand toggle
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

                                        // Expand/collapse actions button (small arrow down)
                                        IconButton(
                                            onClick = {
                                                expandedActionDebtIds = if (isActionsExpanded) {
                                                    expandedActionDebtIds - item.id
                                                } else {
                                                    expandedActionDebtIds + item.id
                                                }
                                            },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isActionsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                contentDescription = if (isActionsExpanded) "Hide actions" else "Show actions",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    // Expandable Quick Action Buttons (Pin, Record Payment, Copy, Cut, Edit, Delete)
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
                                                // Pin Debt
                                                IconButton(
                                                    onClick = {
                                                        viewModel.toggleDebtPinned(item.id, item.isPinned)
                                                        Toast.makeText(context, if (item.isPinned) "Unpinned debt" else "Pinned debt to top", Toast.LENGTH_SHORT).show()
                                                    },
                                                    modifier = Modifier.size(30.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.PushPin,
                                                        contentDescription = "Pin",
                                                        tint = if (item.isPinned) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }

                                                // Record Payment for this debt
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

                                                // Edit Debt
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

                                                // Stop or Resume Recurring schedule
                                                if (item.isRecurring) {
                                                    if (item.isRecurrenceActive) {
                                                        IconButton(
                                                            onClick = {
                                                                viewModel.stopRecurring(item.id)
                                                            },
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
                                                            onClick = {
                                                                viewModel.resumeRecurring(item.id)
                                                            },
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

                                    // Collapsed partial payment details
                                    AnimatedVisibility(visible = isExpanded && hasPayments) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 10.dp)
                                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                                .padding(10.dp),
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
                                .clickable { contactSort = opt }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = contactSort == opt, onClick = { contactSort = opt })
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

    // Delete Single Debt Confirmation
    itemToDeleteConfirm?.let { item ->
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

    // Delete Multiple Debts Confirmation
    if (showDeleteBatchDebtsDialog && selectedDebtIds.isNotEmpty()) {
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

    // Debt Detail View Dialog
    itemToView?.let { item ->
        DebtDetailViewDialog(
            item = item,
            currency = currency,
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
            val datePickerState = rememberDatePickerState(initialSelectedDateMillis = editDate)
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        datePickerState.selectedDateMillis?.let { selected ->
                            editDate = selected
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
}
}
