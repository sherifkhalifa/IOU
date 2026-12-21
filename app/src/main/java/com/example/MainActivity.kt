package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.Color
import com.example.ui.DebtViewModel
import com.example.ui.components.DebtDetailViewDialog
import com.example.ui.screens.AddDebtScreen
import com.example.ui.screens.AddPaymentScreen
import com.example.ui.screens.AddPersonScreen
import com.example.ui.screens.AdvancedSearchScreen
import com.example.ui.screens.AppLockScreen
import com.example.ui.screens.ArchivedItemsScreen
import com.example.ui.screens.ContactDetailScreen
import com.example.ui.screens.EditDebtScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.RecycleBinScreen
import com.example.ui.screens.SettingsScreen
import androidx.compose.runtime.LaunchedEffect
import com.example.ui.theme.MyApplicationTheme
import com.example.util.IouStrings
import com.example.util.ThemeHelper
import java.util.Locale

sealed interface Screen {
    data object Home : Screen
    data class ContactDetail(val contactId: Long, val isReadOnly: Boolean = false) : Screen
    data object Settings : Screen
    data class AddPerson(val prefilledFolderId: Long? = null) : Screen
    data class AddDebt(val preselectedPersonId: Long? = null, val initialFolderId: Long? = null) : Screen
    data class ViewDebt(val debtId: Long, val personName: String = "", val isReadOnly: Boolean = false) : Screen
    data class EditDebt(val debtId: Long) : Screen
    data class AddPayment(val personId: Long, val targetDebtId: Long? = null) : Screen
    data object RecycleBin : Screen
    data object AdvancedSearch : Screen
    data object ArchivedItems : Screen
}

class MainActivity : ComponentActivity() {
    private val viewModel: DebtViewModel by viewModels()

    override fun onResume() {
        super.onResume()
        viewModel.processRecurringDebts()
        viewModel.checkAndRunAutoSync(isAppLaunch = false)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            window.decorView.defaultFocusHighlightEnabled = false
        }

        // Auto-sync according to configured schedule
        viewModel.checkAndRunAutoSync(isAppLaunch = true)

        setContent {
            val isLockEnabled = remember { ThemeHelper.isAppLockEnabled(this@MainActivity) }
            var isUnlocked by remember { mutableStateOf(!isLockEnabled) }

            val darkMode by viewModel.darkMode.collectAsState()
            val themeOption by viewModel.themeOption.collectAsState()
            val appLanguage by viewModel.appLanguage.collectAsState()
            val layoutDirection = if (IouStrings.isRtl(appLanguage)) LayoutDirection.Rtl else LayoutDirection.Ltr

            LaunchedEffect(appLanguage) {
                try {
                    val locale = Locale(appLanguage)
                    Locale.setDefault(locale)
                    val config = resources.configuration
                    config.setLocale(locale)
                    config.setLayoutDirection(locale)
                    @Suppress("DEPRECATION")
                    resources.updateConfiguration(config, resources.displayMetrics)
                } catch (_: Exception) {}
            }

            MyApplicationTheme(darkMode = darkMode, themeOption = themeOption) {
                CompositionLocalProvider(
                    LocalLayoutDirection provides layoutDirection,
                    com.example.util.LocalAppLanguage provides appLanguage
                ) {
                    if (!isUnlocked) {
                    AppLockScreen(
                        onUnlockSuccess = {
                            isUnlocked = true
                        }
                    )
                } else {
                    var screenStack by remember { mutableStateOf<List<Screen>>(listOf(Screen.Home)) }
                    val currentScreen = screenStack.lastOrNull() ?: Screen.Home

                    fun navigateTo(screen: Screen) {
                        screenStack = screenStack + screen
                    }

                    fun navigateBack() {
                        if (screenStack.size > 1) {
                            screenStack = screenStack.dropLast(1)
                        } else {
                            finish()
                        }
                    }

                    when (currentScreen) {
                            is Screen.Home -> {
                                HomeScreen(
                                    viewModel = viewModel,
                                    onNavigateToContact = { id ->
                                        navigateTo(Screen.ContactDetail(id))
                                    },
                                    onNavigateToAddPerson = {
                                        navigateTo(Screen.AddPerson(viewModel.currentFolderId.value))
                                    },
                                    onNavigateToRecycleBin = {
                                        navigateTo(Screen.RecycleBin)
                                    },
                                    onNavigateToAdvancedSearch = {
                                        navigateTo(Screen.AdvancedSearch)
                                    },
                                    onNavigateToArchivedItems = {
                                        navigateTo(Screen.ArchivedItems)
                                    },
                                    onNavigateToSettings = {
                                        navigateTo(Screen.Settings)
                                    },
                                    onNavigateToAddDebt = { personId ->
                                        navigateTo(Screen.AddDebt(personId))
                                    },
                                    onNavigateToEditDebt = { debtId ->
                                        navigateTo(Screen.EditDebt(debtId))
                                    },
                                    onNavigateToAddPayment = { personId, debtId ->
                                        navigateTo(Screen.AddPayment(personId, debtId))
                                    }
                                )
                            }
                            is Screen.ContactDetail -> {
                                ContactDetailScreen(
                                    contactId = currentScreen.contactId,
                                    isReadOnly = currentScreen.isReadOnly,
                                    viewModel = viewModel,
                                    onNavigateBack = { navigateBack() },
                                    onNavigateToAddDebt = { personId, folderId ->
                                        navigateTo(Screen.AddDebt(personId, folderId))
                                    },
                                    onNavigateToEditDebt = { debtId ->
                                        navigateTo(Screen.EditDebt(debtId))
                                    },
                                    onNavigateToViewDebt = { debtId, personName, isReadOnly ->
                                        navigateTo(Screen.ViewDebt(debtId, personName, isReadOnly))
                                    },
                                    onNavigateToAddPayment = { personId, debtId ->
                                        navigateTo(Screen.AddPayment(personId, debtId))
                                    },
                                    onNavigateToSettings = {
                                        navigateTo(Screen.Settings)
                                    }
                                )
                            }
                            is Screen.Settings -> {
                                SettingsScreen(
                                    viewModel = viewModel,
                                    onNavigateBack = { navigateBack() },
                                    onNavigateToRecycleBin = { navigateTo(Screen.RecycleBin) }
                                )
                            }
                            is Screen.AddPerson -> {
                                AddPersonScreen(
                                    viewModel = viewModel,
                                    prefilledFolderId = currentScreen.prefilledFolderId,
                                    onNavigateBack = { navigateBack() },
                                    onPersonCreated = { newId ->
                                        screenStack = screenStack.dropLast(1) + Screen.ContactDetail(newId)
                                    }
                                )
                            }
                            is Screen.AddDebt -> {
                                AddDebtScreen(
                                    viewModel = viewModel,
                                    preselectedPersonId = currentScreen.preselectedPersonId,
                                    initialFolderId = currentScreen.initialFolderId,
                                    onNavigateBack = { navigateBack() }
                                )
                            }
                            is Screen.ViewDebt -> {
                                val allItems by viewModel.allItems.collectAsState()
                                val currency by viewModel.currency.collectAsState()
                                val debtItem = remember(currentScreen.debtId, allItems) {
                                    allItems.find { it.id == currentScreen.debtId }
                                }
                                var showDeleteConfirm by remember(currentScreen.debtId) { mutableStateOf(false) }

                                if (debtItem == null) {
                                    LaunchedEffect(currentScreen.debtId) {
                                        navigateBack()
                                    }
                                } else {
                                    DebtDetailViewDialog(
                                        item = debtItem,
                                        currency = currency,
                                        personName = currentScreen.personName,
                                        onDismiss = { navigateBack() },
                                        onEdit = {
                                            screenStack = screenStack.dropLast(1) + Screen.EditDebt(debtItem.id)
                                        },
                                        onDelete = if (!currentScreen.isReadOnly) {
                                            { showDeleteConfirm = true }
                                        } else null
                                    )
                                    if (showDeleteConfirm) {
                                        AlertDialog(
                                            onDismissRequest = { showDeleteConfirm = false },
                                            title = { Text("Move to Recycle Bin?") },
                                            text = { Text("This transaction will be moved to the Recycle Bin.") },
                                            confirmButton = {
                                                Button(
                                                    onClick = {
                                                        showDeleteConfirm = false
                                                        viewModel.moveDebtToRecycleBin(debtItem)
                                                        navigateBack()
                                                    },
                                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                                                ) {
                                                    Text("Delete")
                                                }
                                            },
                                            dismissButton = {
                                                TextButton(onClick = { showDeleteConfirm = false }) {
                                                    Text("Cancel")
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                            is Screen.EditDebt -> {
                                EditDebtScreen(
                                    debtId = currentScreen.debtId,
                                    viewModel = viewModel,
                                    onNavigateBack = { navigateBack() }
                                )
                            }
                            is Screen.AddPayment -> {
                                AddPaymentScreen(
                                    personId = currentScreen.personId,
                                    targetDebtId = currentScreen.targetDebtId,
                                    viewModel = viewModel,
                                    onNavigateBack = { navigateBack() }
                                )
                            }
                            is Screen.RecycleBin -> {
                                RecycleBinScreen(
                                    viewModel = viewModel,
                                    onNavigateBack = { navigateBack() }
                                )
                            }
                            is Screen.AdvancedSearch -> {
                                AdvancedSearchScreen(
                                    viewModel = viewModel,
                                    onNavigateBack = { navigateBack() },
                                    onNavigateToContact = { id ->
                                        navigateTo(Screen.ContactDetail(id))
                                    },
                                    onNavigateToEditDebt = { debtId ->
                                        navigateTo(Screen.EditDebt(debtId))
                                    }
                                )
                            }
                            is Screen.ArchivedItems -> {
                                ArchivedItemsScreen(
                                    viewModel = viewModel,
                                    onNavigateBack = { navigateBack() },
                                    onNavigateToContact = { id ->
                                        navigateTo(Screen.ContactDetail(id, isReadOnly = true))
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    }
