package com.example.ui.screens.contacts

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ContactStatus
import com.example.data.local.UserEntity
import com.example.ui.components.AvatarBadge
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.formatLastSeen
import com.example.ui.viewmodel.MessengerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsScreen(
    viewModel: MessengerViewModel,
    onOpenChat: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val relations by viewModel.contactRelations.collectAsStateWithLifecycle()

    var usernameSearch by remember { mutableStateOf("") }
    var reportUserTarget by remember { mutableStateOf<UserEntity?>(null) }

    val otherUsers = remember(allUsers, currentUser) {
        allUsers.filter { it.id != currentUser?.id }
    }
    val relationByTarget = remember(relations) { relations.associateBy { it.targetUserId } }

    val incomingRequests = remember(otherUsers, relationByTarget) {
        otherUsers.filter { relationByTarget[it.id]?.status == ContactStatus.PENDING_IN.id }
    }
    val friends = remember(otherUsers, relationByTarget) {
        otherUsers.filter { relationByTarget[it.id]?.status == ContactStatus.FRIEND.id }
    }
    val blockedUsers = remember(otherUsers, relationByTarget) {
        otherUsers.filter { relationByTarget[it.id]?.status == ContactStatus.BLOCKED.id }
    }
    val searchResults = remember(otherUsers, usernameSearch) {
        if (usernameSearch.isBlank()) otherUsers
        else {
            val q = usernameSearch.trim().removePrefix("@")
            otherUsers.filter {
                it.username.contains(q, ignoreCase = true) || it.fullName.contains(q, ignoreCase = true)
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(title = { Text("مخاطبان و دوستان") })
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = usernameSearch,
                    onValueChange = { usernameSearch = it },
                    label = { Text("جستجوی کاربر با نام کاربری (@username) یا نام") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("contacts_search_input")
                )
            }

            if (incomingRequests.isNotEmpty()) {
                item {
                    Text("درخواست‌های دوستی دریافتی (${incomingRequests.size})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                }
                items(incomingRequests, key = { "req_${it.id}" }) { user ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AvatarBadge(name = user.fullName, colorHex = user.avatarColorHex, avatarUri = user.avatarUri, size = 44.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(user.fullName, style = MaterialTheme.typography.titleSmall)
                                Text("@${user.username}", style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(onClick = { viewModel.acceptFriendRequest(user.id) }) {
                                Icon(Icons.Filled.Check, contentDescription = "پذیرش", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { viewModel.removeOrDeclineFriend(user.id) }) {
                                Icon(Icons.Filled.Close, contentDescription = "رد", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            if (friends.isNotEmpty() && usernameSearch.isBlank()) {
                item {
                    Text("فهرست دوستان (${friends.size})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                }
                items(friends, key = { "friend_${it.id}" }) { user ->
                    ContactCard(
                        user = user,
                        status = ContactStatus.FRIEND,
                        onChat = { viewModel.openPrivateChatWith(user, onOpenChat) },
                        onAddFriend = {},
                        onRemoveFriend = { viewModel.removeOrDeclineFriend(user.id) },
                        onBlock = { viewModel.blockUser(user.id) },
                        onUnblock = {},
                        onReport = { reportUserTarget = user }
                    )
                }
            }

            item {
                Text(
                    text = if (usernameSearch.isBlank()) "کاوش همه کاربران" else "نتایج جستجو (${searchResults.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            items(searchResults, key = { "all_${it.id}" }) { user ->
                val status = relationByTarget[user.id]?.status?.let { ContactStatus.fromId(it) }
                ContactCard(
                    user = user,
                    status = status,
                    onChat = { viewModel.openPrivateChatWith(user, onOpenChat) },
                    onAddFriend = { viewModel.sendFriendRequest(user) },
                    onRemoveFriend = { viewModel.removeOrDeclineFriend(user.id) },
                    onBlock = { viewModel.blockUser(user.id) },
                    onUnblock = { viewModel.unblockUser(user.id) },
                    onReport = { reportUserTarget = user }
                )
            }

            if (blockedUsers.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(6.dp))
                    Text("کاربران مسدودشده (${blockedUsers.size})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error)
                }
                items(blockedUsers, key = { "blocked_${it.id}" }) { user ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${user.fullName} (@${user.username})", style = MaterialTheme.typography.bodyMedium)
                            OutlinedButton(onClick = { viewModel.unblockUser(user.id) }) { Text("رفع مسدودیت") }
                        }
                    }
                }
            }
        }
    }

    reportUserTarget?.let { target ->
        var reason by remember { mutableStateOf("مزاحمت یا ارسال هرزنامه") }
        var details by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reportUserTarget = null },
            title = { Text("گزارش حساب متخلف") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("گزارش کاربر: ${target.fullName} (@${target.username})")
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("علت گزارش") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = details, onValueChange = { details = it }, label = { Text("توضیحات") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.reportTarget(target.id, null, "${target.fullName} (@${target.username})", reason, details)
                    reportUserTarget = null
                }) { Text("ثبت گزارش") }
            },
            dismissButton = { TextButton(onClick = { reportUserTarget = null }) { Text("انصراف") } }
        )
    }
}

@Composable
private fun ContactCard(
    user: UserEntity,
    status: ContactStatus?,
    onChat: () -> Unit,
    onAddFriend: () -> Unit,
    onRemoveFriend: () -> Unit,
    onBlock: () -> Unit,
    onUnblock: () -> Unit,
    onReport: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AvatarBadge(
                name = user.fullName,
                colorHex = user.avatarColorHex,
                avatarUri = user.avatarUri,
                isOnline = user.isOnline && !user.hideOnlineStatus,
                size = 48.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(user.fullName, style = MaterialTheme.typography.titleSmall)
                    VerifiedBadge(user.isVerified)
                }
                Text(
                    text = "@${user.username} • ${formatLastSeen(user.isOnline, user.hideOnlineStatus, user.lastSeenMillis)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row {
                if (status != ContactStatus.BLOCKED) {
                    IconButton(onClick = onChat) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "شروع گفتگو", tint = MaterialTheme.colorScheme.primary)
                    }
                }
                when (status) {
                    null -> IconButton(onClick = onAddFriend) {
                        Icon(Icons.Filled.PersonAdd, contentDescription = "افزودن دوست")
                    }
                    ContactStatus.PENDING_OUT -> TextButton(onClick = onRemoveFriend) {
                        Text("در انتظار", style = MaterialTheme.typography.labelSmall)
                    }
                    ContactStatus.FRIEND -> IconButton(onClick = onRemoveFriend) {
                        Icon(Icons.Filled.PersonRemove, contentDescription = "حذف دوست")
                    }
                    ContactStatus.BLOCKED -> TextButton(onClick = onUnblock) { Text("رفع مسدودی") }
                    ContactStatus.PENDING_IN -> Unit
                }
                if (status != ContactStatus.BLOCKED) {
                    IconButton(onClick = onBlock) {
                        Icon(Icons.Filled.Block, contentDescription = "مسدود کردن", modifier = Modifier.size(20.dp))
                    }
                }
                IconButton(onClick = onReport) {
                    Icon(Icons.Filled.Flag, contentDescription = "گزارش", modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}
