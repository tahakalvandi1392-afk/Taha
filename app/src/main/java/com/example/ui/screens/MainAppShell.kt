package com.example.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.screens.admin.AdminPanelScreen
import com.example.ui.screens.calls.ActiveCallOverlay
import com.example.ui.screens.calls.CallsScreen
import com.example.ui.screens.chats.ChatDetailScreen
import com.example.ui.screens.chats.ChatListScreen
import com.example.ui.screens.contacts.ContactsScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.viewmodel.MessengerViewModel

enum class MainTab(
    val route: String,
    val labelFa: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    CHATS("chats", "گفتگوها", Icons.AutoMirrored.Filled.Chat, Icons.Outlined.Chat),
    CONTACTS("contacts", "مخاطبان", Icons.Filled.Contacts, Icons.Outlined.Contacts),
    CALLS("calls", "تماس‌ها", Icons.Filled.Call, Icons.Outlined.Call),
    SETTINGS("settings", "تنظیمات", Icons.Filled.Settings, Icons.Outlined.Settings),
    ADMIN("admin", "مدیریت", Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings)
}

@Composable
fun MainAppShell(
    viewModel: MessengerViewModel,
    onLogout: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val selectedChatId by viewModel.selectedChatId.collectAsStateWithLifecycle()
    val activeCall by viewModel.activeCall.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(MainTab.CHATS) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    val visibleTabs = remember(currentUser?.isAdmin) {
        if (currentUser?.isAdmin == true) MainTab.entries
        else listOf(MainTab.CHATS, MainTab.CONTACTS, MainTab.CALLS, MainTab.SETTINGS)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 600.dp
        val showCompactDetail = !isExpanded && currentTab == MainTab.CHATS && selectedChatId != null

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!isExpanded && !showCompactDetail) {
                    NavigationBar {
                        visibleTabs.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.labelFa
                                    )
                                },
                                label = { Text(tab.labelFa, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isExpanded) {
                    NavigationRail {
                        visibleTabs.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.labelFa
                                    )
                                },
                                label = { Text(tab.labelFa) },
                                modifier = Modifier.testTag("rail_${tab.route}")
                            )
                        }
                    }
                    VerticalDivider()
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (currentTab) {
                        MainTab.CHATS -> {
                            if (isExpanded) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    ChatListScreen(
                                        viewModel = viewModel,
                                        onOpenChat = { id -> viewModel.openChat(id) },
                                        modifier = Modifier.width(340.dp).fillMaxHeight()
                                    )
                                    VerticalDivider()
                                    if (selectedChatId != null) {
                                        ChatDetailScreen(
                                            viewModel = viewModel,
                                            showBackButton = false,
                                            onBack = {},
                                            modifier = Modifier.weight(1f).fillMaxHeight()
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier.weight(1f).fillMaxHeight(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "یک گفتگو را برای نمایش انتخاب کنید",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            } else {
                                if (selectedChatId != null) {
                                    ChatDetailScreen(
                                        viewModel = viewModel,
                                        showBackButton = true,
                                        onBack = viewModel::closeChat
                                    )
                                } else {
                                    ChatListScreen(
                                        viewModel = viewModel,
                                        onOpenChat = { id -> viewModel.openChat(id) }
                                    )
                                }
                            }
                        }
                        MainTab.CONTACTS -> ContactsScreen(
                            viewModel = viewModel,
                            onOpenChat = { id ->
                                viewModel.openChat(id)
                                currentTab = MainTab.CHATS
                            }
                        )
                        MainTab.CALLS -> CallsScreen(viewModel = viewModel)
                        MainTab.SETTINGS -> SettingsScreen(
                            viewModel = viewModel,
                            onLogout = onLogout,
                            onDeleteAccount = onDeleteAccount
                        )
                        MainTab.ADMIN -> AdminPanelScreen(viewModel = viewModel)
                    }
                }
            }
        }

        activeCall?.let { call ->
            ActiveCallOverlay(call = call, viewModel = viewModel)
        }
    }
}
