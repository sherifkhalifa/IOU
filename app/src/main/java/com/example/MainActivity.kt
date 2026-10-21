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
import com.example.ui.screens.AppLockScreen
import com.example.ui.screens.ContactDetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.util.GoogleDriveSyncHelper
import com.example.util.ThemeHelper

sealed interface Screen {
    data object Home : Screen
    data class ContactDetail(val contactId: Long) : Screen
    data object Settings : Screen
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

            MyApplicationTheme {
                if (!isUnlocked) {
                    AppLockScreen(
                        onUnlockSuccess = {
                            isUnlocked = true
                        }
                    )
                } else {
                    var currentScreen by remember { mutableStateOf<Screen>(Screen.Home) }
                    var screenBeforeSettings by remember { mutableStateOf<Screen>(Screen.Home) }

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
                        when (val screen = currentScreen) {
                            is Screen.Home -> {
                                HomeScreen(
                                    viewModel = viewModel,
                                    onNavigateToContact = { id ->
                                        currentScreen = Screen.ContactDetail(id)
                                    },
                                    onNavigateToSettings = {
                                        screenBeforeSettings = Screen.Home
                                        currentScreen = Screen.Settings
                                    }
                                )
                            }
                            is Screen.ContactDetail -> {
                                ContactDetailScreen(
                                    contactId = screen.contactId,
                                    viewModel = viewModel,
                                    onNavigateBack = {
                                        currentScreen = Screen.Home
                                    },
                                    onNavigateToSettings = {
                                        screenBeforeSettings = screen
                                        currentScreen = Screen.Settings
                                    }
                                )
                            }
                            is Screen.Settings -> {
                                SettingsScreen(
                                    viewModel = viewModel,
                                    onNavigateBack = {
                                        currentScreen = screenBeforeSettings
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
