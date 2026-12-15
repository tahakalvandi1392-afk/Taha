package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.PreferencesManager
import com.example.data.local.RasaDatabase
import com.example.data.repository.AuthRepository
import com.example.data.repository.MessengerRepository
import com.example.data.system.MediaHelper
import com.example.data.system.NetworkMonitor
import com.example.data.system.NotificationHelper
import com.example.ui.screens.MainAppShell
import com.example.ui.screens.auth.AuthFlowRoot
import com.example.ui.theme.RasaTheme
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.MessengerViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RasaAppRoot()
        }
    }
}

@Composable
fun RasaAppRoot() {
    val authViewModel: AuthViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = RasaDatabase.getInstance(app)
                val prefs = PreferencesManager(app)
                AuthViewModel(db, prefs, AuthRepository(db, prefs))
            }
        }
    )

    val appPreferences by authViewModel.appPreferences.collectAsStateWithLifecycle()
    val authUiState by authViewModel.uiState.collectAsStateWithLifecycle()
    val authenticatedUserId by authViewModel.authenticatedUserId.collectAsStateWithLifecycle()

    RasaTheme(
        themeMode = appPreferences.themeMode,
        accentPreset = appPreferences.accentPreset
    ) {
        if (authUiState.isInitializing) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            val uid = authenticatedUserId
            if (uid == null) {
                AuthFlowRoot(uiState = authUiState, viewModel = authViewModel)
            } else {
                key(uid) {
                    val messengerViewModel: MessengerViewModel = viewModel(
                        key = uid,
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val db = RasaDatabase.getInstance(app)
                                val prefs = PreferencesManager(app)
                                MessengerViewModel(
                                    currentUserId = uid,
                                    authRepository = AuthRepository(db, prefs),
                                    repo = MessengerRepository(db),
                                    prefs = prefs,
                                    networkMonitor = NetworkMonitor(app),
                                    notificationHelper = NotificationHelper(app),
                                    mediaHelper = MediaHelper(app)
                                )
                            }
                        }
                    )
                    MainAppShell(
                        viewModel = messengerViewModel,
                        onLogout = authViewModel::logout,
                        onDeleteAccount = authViewModel::deleteAccount
                    )
                }
            }
        }
    }
}
