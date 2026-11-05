package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.DebtViewModel
import com.example.util.CurrencyHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecycleBinScreen(
    viewModel: DebtViewModel,
    onNavigateBack: () -> Unit
) {
    val themeOption by viewModel.themeOption.collectAsState()
    val currency by viewModel.currency.collectAsState()
    val deletedPersons by viewModel.recycleBinPersons.collectAsState()
    val deletedDebts by viewModel.recycleBinDebts.collectAsState()

    var selectedTabIndex by remember { mutableIntStateOf(0) }

    // Multi-selection states
    var selectedPersonIds by remember { mutableStateOf(setOf<Long>()) }
    var selectedDebtIds by remember { mutableStateOf(setOf<Long>()) }

    val isContactTab = selectedTabIndex == 0
    val activeSelectedIds = if (isContactTab) selectedPersonIds else selectedDebtIds
    val isMultiSelectMode = activeSelectedIds.isNotEmpty()

    var showEmptyConfirmDialog by remember { mutableStateOf(false) }
    var showRestoreAllConfirmDialog by remember { mutableStateOf(false) }
    var showDeleteSelectedConfirmDialog by remember { mutableStateOf(false) }

    BackHandler {
        if (isMultiSelectMode) {
            if (isContactTab) selectedPersonIds = emptySet() else selectedDebtIds = emptySet()
        } else {
            onNavigateBack()
        }
    }

    val currentDateFormat by viewModel.dateFormat.collectAsState()
    val dateFormat = remember(currentDateFormat) { SimpleDateFormat("$currentDateFormat, hh:mm a", Locale.US) }

    fun calculateDaysLeft(deletedTimestamp: Long): Int {
        val thirtyDaysMillis = 30L * 24 * 60 * 60 * 1000L
        val elapsed = System.currentTimeMillis() - deletedTimestamp
        val remaining = thirtyDaysMillis - elapsed
        return ((remaining / (24L * 60 * 60 * 1000L)).coerceAtLeast(0L)).toInt()
    }

    // Confirmation dialog: Delete All / Empty Bin
    if (showEmptyConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showEmptyConfirmDialog = false },
            title = { Text("Delete All (Empty Recycle Bin)?", fontWeight = FontWeight.Bold) },
            text = { Text("This will permanently remove all deleted contacts and debts. This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.emptyRecycleBin()
                        selectedPersonIds = emptySet()
                        selectedDebtIds = emptySet()
                        showEmptyConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete All Permanently")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmptyConfirmDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Confirmation dialog: Restore All
    if (showRestoreAllConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreAllConfirmDialog = false },
            title = { Text("Restore All Items?", fontWeight = FontWeight.Bold) },
            text = { Text("All deleted contacts and debts will be restored back to your active list.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.restoreAllFromRecycleBin()
                        selectedPersonIds = emptySet()
                        selectedDebtIds = emptySet()
                        showRestoreAllConfirmDialog = false
                    }
                ) {
                    Text("Restore All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreAllConfirmDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Confirmation dialog: Delete Selected
    if (showDeleteSelectedConfirmDialog) {
        val count = activeSelectedIds.size
        val itemLabel = if (isContactTab) "$count contact(s)" else "$count debt entry/entries"
        AlertDialog(
            onDismissRequest = { showDeleteSelectedConfirmDialog = false },
            title = { Text("Delete Selected Items?", fontWeight = FontWeight.Bold) },
            text = { Text("Permanently delete $itemLabel? This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        if (isContactTab) {
                            viewModel.deleteMultiplePersonsPermanently(selectedPersonIds.toList())
                            selectedPersonIds = emptySet()
                        } else {
                            viewModel.deleteMultipleDebtsPermanently(selectedDebtIds.toList())
                            selectedDebtIds = emptySet()
                        }
                        showDeleteSelectedConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete Permanently")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteSelectedConfirmDialog = false }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        topBar = {
            if (isMultiSelectMode) {
                // Contextual selection TopAppBar
                TopAppBar(
                    title = {
                        Text(
                            "${activeSelectedIds.size} selected",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = {
                            if (isContactTab) selectedPersonIds = emptySet() else selectedDebtIds = emptySet()
                        }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear selection", tint = Color.White)
                        }
                    },
                    actions = {
                        // Toggle select all
                        val currentListSize = if (isContactTab) deletedPersons.size else deletedDebts.size
                        val allSelected = activeSelectedIds.size == currentListSize && currentListSize > 0
                        IconButton(onClick = {
                            if (isContactTab) {
                                selectedPersonIds = if (allSelected) emptySet() else deletedPersons.map { it.id }.toSet()
                            } else {
                                selectedDebtIds = if (allSelected) emptySet() else deletedDebts.map { it.id }.toSet()
                            }
                        }) {
                            Icon(Icons.Default.SelectAll, contentDescription = if (allSelected) "Deselect All" else "Select All", tint = Color.White)
                        }

                        // Restore Selected
                        IconButton(onClick = {
                            if (isContactTab) {
                                viewModel.restoreMultiplePersonsFromRecycleBin(selectedPersonIds.toList())
                                selectedPersonIds = emptySet()
                            } else {
                                viewModel.restoreMultipleDebtsFromRecycleBin(selectedDebtIds.toList())
                                selectedDebtIds = emptySet()
                            }
                        }) {
                            Icon(Icons.Default.Restore, contentDescription = "Restore Selected", tint = Color.White)
                        }

                        // Delete Selected
                        IconButton(onClick = { showDeleteSelectedConfirmDialog = true }) {
                            Icon(Icons.Default.DeleteForever, contentDescription = "Delete Selected", tint = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = themeOption.primaryColor,
                        titleContentColor = Color.White,
                        navigationIconContentColor = Color.White
                    )
                )
            } else {
                TopAppBar(
                    title = { Text("Recycle Bin", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        if (deletedPersons.isNotEmpty() || deletedDebts.isNotEmpty()) {
                            IconButton(
                                onClick = { showRestoreAllConfirmDialog = true }
                            ) {
                                Icon(Icons.Default.Restore, contentDescription = "Restore All", tint = Color.White)
                            }
                            IconButton(
                                onClick = { showEmptyConfirmDialog = true }
                            ) {
                                Icon(Icons.Default.DeleteForever, contentDescription = "Delete All (Empty Bin)", tint = Color.White)
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = themeOption.primaryColor,
                        titleContentColor = Color.White,
                        navigationIconContentColor = Color.White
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
            // Retention notice banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFFEF3C7))
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Items are automatically kept for 30 days before permanent deletion.",
                    fontSize = 12.sp,
                    color = Color(0xFF92400E)
                )
            }

            // Quick Actions Bar when items are present
            val totalBinItems = deletedPersons.size + deletedDebts.size
            if (totalBinItems > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isMultiSelectMode) {
                        Button(
                            onClick = {
                                if (isContactTab) {
                                    viewModel.restoreMultiplePersonsFromRecycleBin(selectedPersonIds.toList())
                                    selectedPersonIds = emptySet()
                                } else {
                                    viewModel.restoreMultipleDebtsFromRecycleBin(selectedDebtIds.toList())
                                    selectedDebtIds = emptySet()
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restore (${activeSelectedIds.size})", fontSize = 13.sp)
                        }

                        Button(
                            onClick = { showDeleteSelectedConfirmDialog = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) {
                            Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Delete (${activeSelectedIds.size})", fontSize = 13.sp)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { showRestoreAllConfirmDialog = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restore All", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }

                        Button(
                            onClick = { showEmptyConfirmDialog = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) {
                            Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Delete All", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Tabs: Contacts vs Debts
            TabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(
                    selected = selectedTabIndex == 0,
                    onClick = {
                        selectedTabIndex = 0
                    },
                    text = { Text("Contacts (${deletedPersons.size})", fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = selectedTabIndex == 1,
                    onClick = {
                        selectedTabIndex = 1
                    },
                    text = { Text("Debts (${deletedDebts.size})", fontWeight = FontWeight.Bold) }
                )
            }

            if (selectedTabIndex == 0) {
                // Deleted Contacts List
                if (deletedPersons.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Recycle bin is empty for contacts", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(deletedPersons, key = { it.id }) { person ->
                            val daysLeft = calculateDaysLeft(person.deletedTimestamp)
                            val isSelected = selectedPersonIds.contains(person.id)
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedPersonIds = if (isSelected) {
                                            selectedPersonIds - person.id
                                        } else {
                                            selectedPersonIds + person.id
                                        }
                                    },
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) themeOption.primaryColor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 0.dp else 1.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = isSelected,
                                            onCheckedChange = { checked ->
                                                selectedPersonIds = if (checked) {
                                                    selectedPersonIds + person.id
                                                } else {
                                                    selectedPersonIds - person.id
                                                }
                                            },
                                            colors = CheckboxDefaults.colors(checkedColor = themeOption.primaryColor)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(person.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                                Text("$daysLeft days left", color = Color(0xFFD97706), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                            if (!person.phone.isNullOrBlank()) {
                                                Text(person.phone, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Text(
                                                text = "Deleted on ${dateFormat.format(Date(person.deletedTimestamp))}",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(onClick = { viewModel.deletePersonPermanently(person.id) }) {
                                            Text("Delete Forever", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Button(
                                            onClick = { viewModel.restorePersonFromRecycleBin(person.id) },
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Restore", fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Deleted Debts List
                if (deletedDebts.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Recycle bin is empty for debts", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(deletedDebts, key = { it.id }) { item ->
                            val daysLeft = calculateDaysLeft(item.deletedTimestamp)
                            val itemCurr = item.currencyCode?.let { CurrencyHelper.getOptionByCode(it) } ?: currency
                            val isSelected = selectedDebtIds.contains(item.id)
                            val isTheyOwe = (item.isDebt == 1 && item.amount > 0) || (item.isDebt == 0 && item.amount < 0)

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedDebtIds = if (isSelected) {
                                            selectedDebtIds - item.id
                                        } else {
                                            selectedDebtIds + item.id
                                        }
                                    },
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) themeOption.primaryColor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 0.dp else 1.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = isSelected,
                                            onCheckedChange = { checked ->
                                                selectedDebtIds = if (checked) {
                                                    selectedDebtIds + item.id
                                                } else {
                                                    selectedDebtIds - item.id
                                                }
                                            },
                                            colors = CheckboxDefaults.colors(checkedColor = themeOption.primaryColor)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "${if (item.amount < 0) "-" else "+"}${CurrencyHelper.formatAmount(abs(item.amount), itemCurr)}",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 16.sp,
                                                    color = if (item.amount < 0) Color(0xFFDC2626) else Color(0xFF16A34A)
                                                )
                                                Text("$daysLeft days left", color = Color(0xFFD97706), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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
                                                    text = item.note?.ifBlank { null } ?: (if (!isTheyOwe) "Debt Record" else "Payment"),
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                            Text(
                                                text = "Deleted on ${dateFormat.format(Date(item.deletedTimestamp))}",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(onClick = { viewModel.deleteDebtPermanently(item.id) }) {
                                            Text("Delete Forever", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Button(
                                            onClick = { viewModel.restoreDebtFromRecycleBin(item.id) },
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Restore", fontSize = 12.sp)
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
