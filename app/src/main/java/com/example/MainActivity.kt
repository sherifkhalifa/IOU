package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.ui.DebtViewModel
import com.example.ui.screens.AddDebtScreen
import com.example.ui.screens.AddPaymentScreen
import com.example.ui.screens.AddPersonScreen
import com.example.ui.screens.AdvancedSearchScreen
import com.example.ui.screens.AppLockScreen
import com.example.ui.screens.ContactDetailScreen
import com.example.ui.screens.EditDebtScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.RecycleBinScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.util.GoogleDriveSyncHelper
import com.example.util.ThemeHelper

sealed interface Screen {
    data object Home : Screen
    data class ContactDetail(val contactId: Long) : Screen
    data object Settings : Screen
    data class AddPerson(val prefilledFolderId: Long? = null) : Screen
    data class AddDebt(val preselectedPersonId: Long? = null) : Screen
    data class EditDebt(val debtId: Long) : Screen
    data class AddPayment(val personId: Long, val targetDebtId: Long? = null) : Screen
    data object RecycleBin : Screen
    data object AdvancedSearch : Screen
}

class MainActivity : ComponentActivity() {
    private val viewModel: DebtViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Sync on app start if enabled
        if (ThemeHelper.isSyncOnAppStart(this)) {
            GoogleDriveSyncHelper.recordSyncCompleted(this)
        }

        setContent {
            val isLockEnabled = remember { ThemeHelper.isAppLockEnabled(this@MainActivity) }
            var isUnlocked by remember { mutableStateOf(!isLockEnabled) }

            val darkMode by viewModel.darkMode.collectAsState()
            val themeOption by viewModel.themeOption.collectAsState()

            MyApplicationTheme(darkMode = darkMode, themeOption = themeOption) {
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

                    val snackbarHostState = remember { SnackbarHostState() }
                    val snackbarMessage by viewModel.snackbarMessage.collectAsState()

                    LaunchedEffect(snackbarMessage) {
                        snackbarMessage?.let { msg ->
                            snackbarHostState.showSnackbar(msg)
                            viewModel.clearSnackbar()
                        }
                    }

                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        snackbarHost = { SnackbarHost(snackbarHostState) }
                    ) { innerPadding ->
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
                                    onNavigateToSettings = {
                                        navigateTo(Screen.Settings)
                                    }
                                )
                            }
                            is Screen.ContactDetail -> {
                                ContactDetailScreen(
                                    contactId = currentScreen.contactId,
                                    viewModel = viewModel,
                                    onNavigateBack = { navigateBack() },
                                    onNavigateToAddDebt = { personId ->
                                        navigateTo(Screen.AddDebt(personId))
                                    },
                                    onNavigateToEditDebt = { debtId ->
                                        navigateTo(Screen.EditDebt(debtId))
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
                                    onNavigateBack = { navigateBack() }
                                )
                            }
                            is Screen.AddPerson -> {
                                AddPersonScreen(
                                    viewModel = viewModel,
                                    prefilledFolderId = currentScreen.prefilledFolderId,
                                    onNavigateBack = { navigateBack() }
                                )
                            }
                            is Screen.AddDebt -> {
                                AddDebtScreen(
                                    viewModel = viewModel,
                                    preselectedPersonId = currentScreen.preselectedPersonId,
                                    onNavigateBack = { navigateBack() }
                                )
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
