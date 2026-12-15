package com.example.ui.screens.admin

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ChatType
import com.example.ui.components.AvatarBadge
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.formatBytes
import com.example.ui.theme.OnlineGreen
import com.example.ui.viewmodel.MessengerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    viewModel: MessengerViewModel,
    modifier: Modifier = Modifier
) {
    val users by viewModel.allUsers.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val reports by viewModel.reports.collectAsStateWithLifecycle()
    val allChats by viewModel.allChatsAdmin.collectAsStateWithLifecycle()
    val totalMessages by viewModel.totalMessagesCount.collectAsStateWithLifecycle()
    val totalMediaBytes by viewModel.totalMediaBytes.collectAsStateWithLifecycle()
    val isOffline by viewModel.isEffectiveOffline.collectAsStateWithLifecycle()

    var activeSection by remember { mutableStateOf(0) } // 0=Users, 1=Reports, 2=Groups/Channels

    val onlineCount = remember(users) { users.count { it.isOnline && !it.isBlockedBySystem } }
    val groupsAndChannels = remember(allChats) {
        allChats.filter { it.type == ChatType.GROUP.id || it.type == ChatType.CHANNEL.id }
    }
    val openReportsCount = remember(reports) { reports.count { it.status == "OPEN" } }
    val mediaDiskBytes = remember(totalMediaBytes) { totalMediaBytes + viewModel.mediaHelper.getMediaStorageBytes() }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(title = { Text("پنل مدیریت و نظارت") })
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // KPI Grid
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    AdminKpiCard(
                        icon = Icons.Filled.Person,
                        label = "کل کاربران",
                        value = "${users.size}",
                        sub = "$onlineCount آنلاین",
                        modifier = Modifier.weight(1f)
                    )
                    AdminKpiCard(
                        icon = Icons.Filled.Message,
                        label = "کل پیام‌ها",
                        value = "$totalMessages",
                        sub = "${groupsAndChannels.size} گروه و کانال",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Server Status & Storage Chart
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Dns, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Text("وضعیت سرورها و پایگاه داده", style = MaterialTheme.typography.titleSmall)
                            }
                            Text(
                                text = if (isOffline) "آفلاین (حالت صف)" else "پایدار • ۱۲ms",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isOffline) MaterialTheme.colorScheme.error else OnlineGreen
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(8.dp))
                            Text("فضای ذخیره‌سازی مصرفی: ${formatBytes(mediaDiskBytes)} از ۱۰۰ مگابایت", style = MaterialTheme.typography.bodySmall)
                        }

                        val primaryColor = MaterialTheme.colorScheme.primary
                        val trackColor = MaterialTheme.colorScheme.surfaceVariant
                        val usedFraction = ((mediaDiskBytes.toFloat() / (100f * 1024f * 1024f)).coerceIn(0.06f, 1f))
                        Canvas(modifier = Modifier.fillMaxWidth().height(12.dp)) {
                            drawRoundRect(
                                color = trackColor,
                                size = size,
                                cornerRadius = CornerRadius(12f, 12f)
                            )
                            drawRoundRect(
                                color = primaryColor,
                                size = Size(size.width * usedFraction, size.height),
                                cornerRadius = CornerRadius(12f, 12f)
                            )
                        }
                    }
                }
            }

            // Section Selector
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = activeSection == 0,
                        onClick = { activeSection = 0 },
                        label = { Text("کاربران (${users.size})") },
                        modifier = Modifier.testTag("admin_tab_users")
                    )
                    FilterChip(
                        selected = activeSection == 1,
                        onClick = { activeSection = 1 },
                        label = { Text("گزارش‌ها ($openReportsCount)") },
                        modifier = Modifier.testTag("admin_tab_reports")
                    )
                    FilterChip(
                        selected = activeSection == 2,
                        onClick = { activeSection = 2 },
                        label = { Text("گروه‌ها (${groupsAndChannels.size})") },
                        modifier = Modifier.testTag("admin_tab_groups")
                    )
                }
            }

            when (activeSection) {
                0 -> {
                    items(users, key = { "admin_u_${it.id}" }) { user ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AvatarBadge(name = user.fullName, colorHex = user.avatarColorHex, isOnline = user.isOnline, size = 44.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(user.fullName, style = MaterialTheme.typography.titleSmall)
                                        VerifiedBadge(user.isVerified)
                                    }
                                    Text(
                                        text = "@${user.username} • ${if (user.isBlockedBySystem) "مسدود" else if (user.isAdmin) "مدیر" else "کاربر"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (user.isBlockedBySystem) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (user.id != currentUser?.id) {
                                    IconButton(onClick = { viewModel.adminToggleVerified(user) }) {
                                        Icon(Icons.Filled.Verified, contentDescription = "تیک تأیید", tint = if (user.isVerified) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                                    }
                                    IconButton(onClick = { viewModel.adminSetUserBlocked(user, !user.isBlockedBySystem) }) {
                                        Icon(Icons.Filled.Block, contentDescription = "مسدودسازی", tint = if (user.isBlockedBySystem) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline)
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (reports.isEmpty()) {
                        item { Text("گزارش تخلفی ثبت نشده است.", style = MaterialTheme.typography.bodyMedium) }
                    } else {
                        items(reports, key = { "rep_${it.id}" }) { rep ->
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(rep.targetTitle, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = when (rep.status) {
                                                "RESOLVED" -> "رسیدگی شد"
                                                "DISMISSED" -> "رد شد"
                                                else -> "در انتظار بررسی"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (rep.status == "OPEN") MaterialTheme.colorScheme.error else OnlineGreen
                                        )
                                    }
                                    Text("علت: ${rep.reason}", style = MaterialTheme.typography.bodySmall)
                                    if (rep.details.isNotBlank()) {
                                        Text(rep.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (rep.status == "OPEN") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(onClick = { viewModel.adminResolveReport(rep.id, "RESOLVED") }) {
                                                Icon(Icons.Filled.CheckCircle, contentDescription = null)
                                                Spacer(Modifier.width(4.dp))
                                                Text("تأیید و رسیدگی")
                                            }
                                            OutlinedButton(onClick = { viewModel.adminResolveReport(rep.id, "DISMISSED") }) {
                                                Text("رد گزارش")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    items(groupsAndChannels, key = { "admin_c_${it.id}" }) { chat ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(chat.title, style = MaterialTheme.typography.titleSmall)
                                    Text("${ChatType.fromId(chat.type).labelFa} • ${if (chat.isPublic) "عمومی" else "خصوصی"}", style = MaterialTheme.typography.bodySmall)
                                }
                                IconButton(onClick = { viewModel.adminDeleteChat(chat.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "حذف گفتگو", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminKpiCard(
    icon: ImageVector,
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
