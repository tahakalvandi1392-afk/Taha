package com.example.ui.screens.chats

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.ChatEntity
import com.example.data.local.ChatType
import com.example.data.local.UserEntity
import com.example.ui.components.AvatarBadge
import com.example.ui.components.RasaBrandMark
import com.example.ui.components.formatTimeShort
import com.example.ui.viewmodel.ChatFilter
import com.example.ui.viewmodel.MessengerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatListScreen(
    viewModel: MessengerViewModel,
    onOpenChat: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val chats by viewModel.chats.collectAsStateWithLifecycle()
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.chatFilter.collectAsStateWithLifecycle()
    val selectedChatId by viewModel.selectedChatId.collectAsStateWithLifecycle()
    val isOffline by viewModel.isEffectiveOffline.collectAsStateWithLifecycle()
    val networkType by viewModel.networkType.collectAsStateWithLifecycle()
    val globalQuery by viewModel.globalSearchQuery.collectAsStateWithLifecycle()
    val searchedUsers by viewModel.searchedUsers.collectAsStateWithLifecycle()
    val searchedPublicChats by viewModel.searchedPublicChats.collectAsStateWithLifecycle()
    val searchedMessages by viewModel.searchedMessages.collectAsStateWithLifecycle()

    var showGlobalSearch by remember { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val usersById = remember(allUsers) { allUsers.associateBy { it.id } }

    val filteredChats = remember(chats, selectedFilter, globalQuery) {
        chats.filter { chat ->
            val matchesFilter = when (selectedFilter) {
                ChatFilter.ALL -> !chat.isArchived
                ChatFilter.PRIVATE -> !chat.isArchived && (chat.type == ChatType.PRIVATE.id || chat.type == ChatType.SAVED.id)
                ChatFilter.GROUPS -> !chat.isArchived && chat.type == ChatType.GROUP.id
                ChatFilter.CHANNELS -> !chat.isArchived && chat.type == ChatType.CHANNEL.id
                ChatFilter.ARCHIVED -> chat.isArchived
            }
            val matchesQuery = globalQuery.isBlank() ||
                chat.title.contains(globalQuery, ignoreCase = true) ||
                chat.lastMessagePreview.contains(globalQuery, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    if (showGlobalSearch) {
                        OutlinedTextField(
                            value = globalQuery,
                            onValueChange = viewModel::setGlobalSearch,
                            placeholder = { Text("جستجوی گفتگو، کاربر (@)، کانال و پیام...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("global_search_input")
                        )
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RasaBrandMark(size = 34.dp)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("پیام‌رسان رسا", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = if (isOffline) "حالت آفلاین" else "متصل (${networkType.labelFa})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isOffline) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.openSavedMessages(onOpenChat) },
                        modifier = Modifier.testTag("saved_messages_shortcut")
                    ) {
                        Icon(Icons.Filled.Bookmark, contentDescription = "پیام‌های ذخیره‌شده")
                    }
                    IconButton(
                        onClick = {
                            showGlobalSearch = !showGlobalSearch
                            if (!showGlobalSearch) viewModel.setGlobalSearch("")
                        },
                        modifier = Modifier.testTag("toggle_search_button")
                    ) {
                        Icon(
                            if (showGlobalSearch) Icons.Filled.Close else Icons.Filled.Search,
                            contentDescription = "جستجوی سراسری"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier.testTag("new_chat_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "گفتگو یا گروه جدید")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedVisibility(visible = isOffline) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.errorContainer)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.WifiOff, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "اتصال اینترنت قطع است — پیام‌ها در صف قرار می‌گیرند و پس از اتصال ارسال می‌شوند",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }

            // Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChatFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { viewModel.setFilter(filter) },
                        label = { Text(filter.labelFa) },
                        modifier = Modifier.testTag("filter_${filter.name.lowercase()}")
                    )
                }
            }

            if (showGlobalSearch && globalQuery.isNotBlank()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (filteredChats.isNotEmpty()) {
                        item { Text("گفتگوهای شما", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary) }
                        items(filteredChats, key = { "search_chat_${it.id}" }) { chat ->
                            ChatRow(
                                chat = chat,
                                peer = chat.peerUserId?.let { usersById[it] },
                                isSelected = chat.id == selectedChatId,
                                onClick = { onOpenChat(chat.id) },
                                onToggleMute = { viewModel.toggleMute(chat) },
                                onToggleArchive = { viewModel.toggleArchive(chat) }
                            )
                        }
                    }
                    if (searchedUsers.isNotEmpty()) {
                        item { Text("کاربران یافت‌شده", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary) }
                        items(searchedUsers, key = { "search_user_${it.id}" }) { user ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.openPrivateChatWith(user, onOpenChat) },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    AvatarBadge(name = user.fullName, colorHex = user.avatarColorHex, avatarUri = user.avatarUri, isOnline = user.isOnline && !user.hideOnlineStatus, size = 40.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(user.fullName, style = MaterialTheme.typography.titleSmall)
                                        Text("@${user.username}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                    if (searchedPublicChats.isNotEmpty()) {
                        item { Text("کانال‌ها و گروه‌های عمومی", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary) }
                        items(searchedPublicChats, key = { "pub_${it.id}" }) { pubChat ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        AvatarBadge(name = pubChat.title, colorHex = pubChat.avatarColorHex, chatType = ChatType.fromId(pubChat.type), size = 40.dp)
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            Text(pubChat.title, style = MaterialTheme.typography.titleSmall)
                                            Text(pubChat.description, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    Button(onClick = { viewModel.joinPublicChat(pubChat); onOpenChat(pubChat.id) }) {
                                        Text("عضویت")
                                    }
                                }
                            }
                        }
                    }
                    if (searchedMessages.isNotEmpty()) {
                        item { Text("پیام‌های منطبق", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary) }
                        items(searchedMessages, key = { "msg_hit_${it.id}" }) { msg ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenChat(msg.chatId) },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(msg.senderName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    Text(msg.text, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            } else if (filteredChats.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(
                            painter = painterResource(id = R.drawable.img_empty_chats),
                            contentDescription = "بدون گفتگو",
                            modifier = Modifier
                                .size(190.dp)
                                .clip(RoundedCornerShape(24.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(Modifier.height(16.dp))
                        Text("هنوز گفتگویی در این بخش ندارید", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "برای شروع یک گفتگوی خصوصی، گروه یا کانال جدید، دکمه + را لمس کنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    items(filteredChats, key = { it.id }) { chat ->
                        ChatRow(
                            chat = chat,
                            peer = chat.peerUserId?.let { usersById[it] },
                            isSelected = chat.id == selectedChatId,
                            onClick = { onOpenChat(chat.id) },
                            onToggleMute = { viewModel.toggleMute(chat) },
                            onToggleArchive = { viewModel.toggleArchive(chat) }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 78.dp, end = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        NewConversationDialog(
            allUsers = allUsers.filter { it.id != currentUser?.id },
            onDismiss = { showCreateDialog = false },
            onStartPrivateChat = { user ->
                showCreateDialog = false
                viewModel.openPrivateChatWith(user, onOpenChat)
            },
            onCreateGroupOrChannel = { title, desc, isChannel, isPublic, memberIds ->
                showCreateDialog = false
                viewModel.createGroupOrChannel(title, desc, isChannel, isPublic, memberIds, onOpenChat)
            }
        )
    }
}

@Composable
private fun ChatRow(
    chat: ChatEntity,
    peer: UserEntity?,
    isSelected: Boolean,
    onClick: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleArchive: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    val chatType = ChatType.fromId(chat.type)
    val displayTitle = peer?.fullName ?: chat.title
    val avatarUri = peer?.avatarUri ?: chat.avatarUri
    val isOnline = peer != null && peer.isOnline && !peer.hideOnlineStatus

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                else MaterialTheme.colorScheme.surface
            )
            .clickable(onClick = onClick)
            .testTag("chat_item_${chat.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AvatarBadge(
                name = displayTitle,
                colorHex = peer?.avatarColorHex ?: chat.avatarColorHex,
                avatarUri = avatarUri,
                chatType = chatType,
                isOnline = isOnline,
                size = 52.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (chat.isMuted) {
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                Icons.Filled.NotificationsOff,
                                contentDescription = "بی‌صدا",
                                modifier = Modifier.size(15.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = formatTimeShort(chat.lastMessageTime),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = chat.lastMessagePreview.ifBlank { chatType.labelFa },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (chat.unreadCount > 0) {
                        Spacer(Modifier.width(8.dp))
                        Badge(containerColor = MaterialTheme.colorScheme.primary) {
                            Text(chat.unreadCount.toString(), modifier = Modifier.padding(horizontal = 4.dp))
                        }
                    }
                }
            }
            TextButton(onClick = { showMenu = true }) {
                Text("•••", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
            DropdownMenuItem(
                text = { Text(if (chat.isMuted) "فعال‌سازی صدا" else "بی‌صدا کردن") },
                leadingIcon = { Icon(Icons.Filled.NotificationsOff, contentDescription = null) },
                onClick = { showMenu = false; onToggleMute() }
            )
            DropdownMenuItem(
                text = { Text(if (chat.isArchived) "خروج از آرشیو" else "آرشیو گفتگو") },
                leadingIcon = { Icon(if (chat.isArchived) Icons.Filled.Unarchive else Icons.Filled.Archive, contentDescription = null) },
                onClick = { showMenu = false; onToggleArchive() }
            )
        }
    }
}

@Composable
private fun NewConversationDialog(
    allUsers: List<UserEntity>,
    onDismiss: () -> Unit,
    onStartPrivateChat: (UserEntity) -> Unit,
    onCreateGroupOrChannel: (String, String, Boolean, Boolean, List<String>) -> Unit
) {
    var mode by remember { mutableStateOf(0) } // 0 = Private, 1 = Group, 2 = Channel
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var isPublic by remember { mutableStateOf(true) }
    var selectedMembers by remember { mutableStateOf(setOf<String>()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("شروع گفتگوی جدید") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = mode == 0,
                        onClick = { mode = 0 },
                        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("خصوصی") }
                    )
                    FilterChip(
                        selected = mode == 1,
                        onClick = { mode = 1 },
                        leadingIcon = { Icon(Icons.Filled.Group, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("گروه") }
                    )
                    FilterChip(
                        selected = mode == 2,
                        onClick = { mode = 2 },
                        leadingIcon = { Icon(Icons.Filled.Campaign, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("کانال") }
                    )
                }

                if (mode == 0) {
                    Text("یک کاربر را برای گفتگوی خصوصی انتخاب کنید:", style = MaterialTheme.typography.bodySmall)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        allUsers.forEach { user ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onStartPrivateChat(user) },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                            ) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    AvatarBadge(name = user.fullName, colorHex = user.avatarColorHex, size = 34.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(user.fullName, style = MaterialTheme.typography.titleSmall)
                                        Text("@${user.username}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(if (mode == 1) "نام گروه" else "نام کانال") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("new_group_title_input")
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("توضیحات") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isPublic) "عمومی (قابل جستجو)" else "خصوصی (با لینک دعوت)", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = isPublic, onCheckedChange = { isPublic = it })
                    }
                    Text("انتخاب اعضای اولیه:", style = MaterialTheme.typography.labelMedium)
                    allUsers.forEach { user ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedMembers = if (selectedMembers.contains(user.id)) {
                                        selectedMembers - user.id
                                    } else selectedMembers + user.id
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = selectedMembers.contains(user.id),
                                onCheckedChange = { checked ->
                                    selectedMembers = if (checked) selectedMembers + user.id else selectedMembers - user.id
                                }
                            )
                            Text("${user.fullName} (@${user.username})", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (mode != 0) {
                Button(
                    onClick = {
                        onCreateGroupOrChannel(title, description, mode == 2, isPublic, selectedMembers.toList())
                    },
                    modifier = Modifier.testTag("confirm_create_group")
                ) {
                    Text(if (mode == 1) "ساخت گروه" else "ساخت کانال")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("بستن") }
        }
    )
}
