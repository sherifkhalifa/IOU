package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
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
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    BackHandler { onNavigateBack() }

    val currency by viewModel.currency.collectAsState()
    val personSummaries by viewModel.personSummaries.collectAsState()
    val themeOption by viewModel.themeOption.collectAsState()

    val summary = personSummaries.find { it.person.id == contactId }
    val person = summary?.person

    var showAddDebtSheet by remember { mutableStateOf(false) }
    var selectedDebtForPayment by remember { mutableStateOf<DebtPaybackEntity?>(null) }
    var itemToDelete by remember { mutableStateOf<DebtPaybackEntity?>(null) }
    var showContactOptions by remember { mutableStateOf(false) }
    var showAvatarCustomization by remember { mutableStateOf(false) }

    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    val primaryBlue = themeOption.primaryColor
    val activeRed = Color(0xFFFF5252)

    val items = summary?.items ?: emptyList()

    Scaffold(
        topBar = {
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
                                    fontSize = 19.sp,
                                    color = Color.White
                                )
                                Text(
                                    text = "Hold name for Settle All",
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
                    if (person != null && !person.phone.isNullOrBlank()) {
                        IconButton(
                            onClick = {
                                val intent = Intent(Intent.ACTION_DIAL).apply {
                                    data = Uri.parse("tel:${person.phone}")
                                }
                                context.startActivity(intent)
                            }
                        ) {
                            Icon(imageVector = Icons.Default.Call, contentDescription = "Call", tint = Color.White)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = primaryBlue,
                    titleContentColor = Color.White
                )
            )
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
            // Net Balance Header Bar in light grey
            val net = summary?.netBalance ?: 0.0
            val isTheyOwe = net > 0
            val isIOwe = net < 0
            val absNet = kotlin.math.abs(net)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFE8ECEF))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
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
                            fontSize = 24.sp,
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

            // Tip Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF8FAFC))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Tip: Long-press any debt below to add a payment.",
                    fontSize = 12.sp,
                    color = Color(0xFF64748B)
                )
            }

            // Transaction History List
            if (items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No entries recorded yet.\nTap '+' to add a debt.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(items, key = { it.id }) { item ->
                        val isDebt = item.isDebt == 1
                        val isPositive = item.amount > 0
                        val isSettlement = item.note?.equals("Settlement", ignoreCase = true) == true

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = {},
                                    onLongClick = {
                                        // User requested: "remove add payment button but i can add it by long press"
                                        selectedDebtForPayment = item
                                    }
                                ),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = when {
                                                isSettlement -> Color(0xFFE2E8F0)
                                                !isDebt -> Color(0xFFE0E7FF) // Payback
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

                                    Spacer(modifier = Modifier.height(4.dp))

                                    if (!item.note.isNullOrBlank()) {
                                        Text(
                                            text = item.note,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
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

                                    Text(
                                        text = CurrencyHelper.formatAmount(absAmt, currency),
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = amtColor
                                    )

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
                    }
                }
            }
        }
    }

    // Add Debt Bottom Sheet
    if (showAddDebtSheet && person != null) {
        AddDebtBottomSheet(
            allPersons = listOf(person),
            preselectedPersonId = person.id,
            currency = currency,
            onDismiss = { showAddDebtSheet = false },
            onResolveContactFromUri = { null },
            onSaveDebt = { personId, _, _, amount, isIOwe, note, _ ->
                showAddDebtSheet = false
                viewModel.addDebt(personId, amount, isIOwe, note)
            }
        )
    }

    // Long press on debt item opens Add Payment dialog
    if (selectedDebtForPayment != null && person != null) {
        AddPaymentDialog(
            targetDebt = selectedDebtForPayment!!,
            personName = person.name,
            currency = currency,
            onDismiss = { selectedDebtForPayment = null },
            onConfirm = { amount, note ->
                val pId = person.id
                selectedDebtForPayment = null
                viewModel.addPayment(pId, amount, note)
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
                viewModel.settleAll(contactId)
            },
            onCustomizeAvatar = {
                showAvatarCustomization = true
            },
            onDeleteContact = {
                viewModel.deletePerson(person!!)
                onNavigateBack()
            }
        )
    }

    // Customize Avatar Dialog
    if (showAvatarCustomization && person != null) {
        CustomizeAvatarDialog(
            person = person,
            onDismiss = { showAvatarCustomization = false },
            onSave = { colorIndex, customInitials ->
                showAvatarCustomization = false
                viewModel.updateAvatar(person.id, colorIndex, customInitials)
            }
        )
    }

    // Delete confirmation dialog
    if (itemToDelete != null) {
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = { Text("Delete Entry?") },
            text = { Text("This entry will be permanently removed.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteItem(itemToDelete!!)
                        itemToDelete = null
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
}
