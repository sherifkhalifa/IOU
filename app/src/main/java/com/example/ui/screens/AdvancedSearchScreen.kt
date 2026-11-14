package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.example.data.model.DebtPaybackEntity
import com.example.data.model.FolderEntity
import com.example.data.model.PersonSummary
import com.example.ui.DebtViewModel
import com.example.ui.components.IouFolderCard
import com.example.util.CurrencyHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvancedSearchScreen(
    viewModel: DebtViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToContact: (Long) -> Unit
) {
    BackHandler { onNavigateBack() }

    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val searchFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(100)
        searchFocusRequester.requestFocus()
        keyboardController?.show()
    }
    val themeOption by viewModel.themeOption.collectAsState()
    val currency by viewModel.currency.collectAsState()
    val summaries by viewModel.personSummaries.collectAsState()
    val allDebts by viewModel.allItems.collectAsState()
    val allFolders by viewModel.allFolders.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var searchScope by remember { mutableStateOf("ALL") } // "ALL", "PEOPLE", "FOLDERS", "DEBTS"
    var typeFilter by remember { mutableStateOf("ALL") } // "ALL", "THEY_OWE", "I_OWE"

    var isCustomDateRange by remember { mutableStateOf(false) }
    var startDateMillis by remember { mutableLongStateOf(0L) }
    var endDateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    var minAmountText by remember { mutableStateOf("") }
    var maxAmountText by remember { mutableStateOf("") }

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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Advanced Search", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = themeOption.primaryColor,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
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
                shadowElevation = 2.dp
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
                                color = MaterialTheme.colorScheme.surfaceVariant,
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
                                color = MaterialTheme.colorScheme.surfaceVariant,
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
                        IouFolderCard(
                            folder = folder,
                            contactsCount = count,
                            netBalance = net,
                            currency = currency,
                            showBalance = true,
                            onClick = {
                                viewModel.setCurrentFolder(folder.id)
                                onNavigateBack()
                            },
                            onLongClick = {},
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
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigateToContact(summary.person.id) },
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(summary.person.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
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
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (p != null) onNavigateToContact(p.id)
                                },
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = if (isTheyOwe) Color(0xFF16A34A) else Color(0xFFDC2626))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(p?.name ?: "Unknown Contact", fontWeight = FontWeight.Bold, fontSize = 14.sp)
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
}
