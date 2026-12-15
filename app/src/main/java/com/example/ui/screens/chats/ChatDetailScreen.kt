package com.example.ui.screens.chats

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.ChatType
import com.example.data.local.JsonCodec
import com.example.data.local.MessageEntity
import com.example.data.local.MessageStatus
import com.example.data.local.MessageType
import com.example.ui.components.AvatarBadge
import com.example.ui.components.MessageStatusIcon
import com.example.ui.components.formatBytes
import com.example.ui.components.formatLastSeen
import com.example.ui.components.formatTimeShort
import com.example.ui.theme.LocalRasaColors
import com.example.ui.viewmodel.MessengerViewModel
import com.google.android.gms.location.LocationServices

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatDetailScreen(
    viewModel: MessengerViewModel,
    showBackButton: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val chat by viewModel.selectedChat.collectAsStateWithLifecycle()
    val messages by viewModel.selectedChatMessages.collectAsStateWithLifecycle()
    val scheduledMessages by viewModel.scheduledChatMessages.collectAsStateWithLifecycle()
    val pinnedMessage by viewModel.pinnedMessage.collectAsStateWithLifecycle()
    val members by viewModel.selectedChatMembers.collectAsStateWithLifecycle()
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val allChats by viewModel.chats.collectAsStateWithLifecycle()

    val isRecording by viewModel.isRecordingVoice.collectAsStateWithLifecycle()
    val playingMessageId by viewModel.playingMessageId.collectAsStateWithLifecycle()
    val replyingTo by viewModel.replyingTo.collectAsStateWithLifecycle()
    val editingMessage by viewModel.editingMessage.collectAsStateWithLifecycle()
    val forwardingMessage by viewModel.forwardingMessage.collectAsStateWithLifecycle()

    var composerText by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showAttachMenu by remember { mutableStateOf(false) }
    var showPollDialog by remember { mutableStateOf(false) }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var showGroupInfo by remember { mutableStateOf(false) }

    if (showBackButton) {
        BackHandler { onBack() }
    }

    LaunchedEffect(editingMessage) {
        editingMessage?.let { composerText = it.text }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    // Zero-permission Photo Picker (multiple images/videos)
    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8)
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.sendSelectedMedia(uris)
        }
    }

    // Zero-permission Storage Access Framework multi-file picker
    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.sendSelectedMedia(uris)
        }
    }

    // Runtime permission for Voice Recording
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.toggleVoiceRecording()
        else viewModel.showToast("برای ضبط پیام صوتی، مجوز میکروفون لازم است")
    }

    // Runtime permission for Coarse Location
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            fetchAndSendLocation(context, viewModel)
        } else {
            viewModel.showToast("برای ارسال موقعیت مکانی، مجوز دسترسی به مکان لازم است")
        }
    }

    val currentChat = chat ?: return
    val chatType = ChatType.fromId(currentChat.type)
    val peer = currentChat.peerUserId?.let { pid -> allUsers.firstOrNull { it.id == pid } }
    val displayTitle = peer?.fullName ?: currentChat.title
    val subtitle = when (chatType) {
        ChatType.PRIVATE -> peer?.let { formatLastSeen(it.isOnline, it.hideOnlineStatus, it.lastSeenMillis) } ?: "گفتگوی خصوصی"
        ChatType.GROUP -> "${members.size} عضو"
        ChatType.CHANNEL -> "${members.size} مشترک • کانال"
        ChatType.SAVED -> "یادداشت‌ها و فایل‌های شخصی"
    }

    val displayedMessages = remember(messages, searchQuery) {
        if (searchQuery.isBlank()) messages
        else messages.filter { it.text.contains(searchQuery, ignoreCase = true) }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    if (showBackButton) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
                        }
                    }
                },
                title = {
                    if (showSearch) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("جستجو در پیام‌های این گفتگو...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("chat_search_input")
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { showGroupInfo = true }
                        ) {
                            AvatarBadge(
                                name = displayTitle,
                                colorHex = peer?.avatarColorHex ?: currentChat.avatarColorHex,
                                avatarUri = peer?.avatarUri ?: currentChat.avatarUri,
                                chatType = chatType,
                                isOnline = peer != null && peer.isOnline && !peer.hideOnlineStatus,
                                size = 40.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(displayTitle, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                },
                actions = {
                    if (chatType != ChatType.SAVED && chatType != ChatType.CHANNEL) {
                        IconButton(
                            onClick = { viewModel.startCall(currentChat.id, displayTitle, isVideo = false, isGroup = chatType == ChatType.GROUP) },
                            modifier = Modifier.testTag("voice_call_button")
                        ) {
                            Icon(Icons.Filled.Call, contentDescription = "تماس صوتی")
                        }
                        IconButton(
                            onClick = { viewModel.startCall(currentChat.id, displayTitle, isVideo = true, isGroup = chatType == ChatType.GROUP) },
                            modifier = Modifier.testTag("video_call_button")
                        ) {
                            Icon(Icons.Filled.Videocam, contentDescription = "تماس تصویری")
                        }
                    }
                    IconButton(onClick = { showSearch = !showSearch; if (!showSearch) searchQuery = "" }) {
                        Icon(if (showSearch) Icons.Filled.Close else Icons.Filled.Search, contentDescription = "جستجو در گفتگو")
                    }
                    IconButton(onClick = { showGroupInfo = true }, modifier = Modifier.testTag("chat_info_button")) {
                        Icon(Icons.Filled.Info, contentDescription = "اطلاعات گفتگو")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
        ) {
            // Pinned Message Banner
            AnimatedVisibility(visible = pinnedMessage != null) {
                pinnedMessage?.let { pinned ->
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.PushPin, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("پیام سنجاق‌شده", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                Text(pinned.text, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { viewModel.togglePin(pinned) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Filled.Close, contentDescription = "حذف سنجاق", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            // Scheduled Messages Indicator
            AnimatedVisibility(visible = scheduledMessages.isNotEmpty()) {
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${scheduledMessages.size} پیام زمان‌بندی‌شده در صف ارسال خودکار است",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            // Messages Feed
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(displayedMessages, key = { it.id }) { msg ->
                    val isMine = msg.senderId == currentUser?.id
                    MessageBubble(
                        message = msg,
                        isMine = isMine,
                        currentUserId = currentUser?.id.orEmpty(),
                        isPlayingVoice = playingMessageId == msg.id,
                        onReply = { viewModel.startReply(msg) },
                        onEdit = { viewModel.startEdit(msg) },
                        onDelete = { viewModel.deleteMessage(msg.id) },
                        onForward = { viewModel.startForward(msg) },
                        onTogglePin = { viewModel.togglePin(msg) },
                        onReact = { emoji -> viewModel.toggleReaction(msg, emoji) },
                        onVotePoll = { optId -> viewModel.votePoll(msg, optId) },
                        onToggleVoice = { viewModel.togglePlayVoice(msg) },
                        onOpenLocation = { lat, lng, label ->
                            val geo = Uri.parse("geo:$lat,$lng?q=$lat,$lng(${Uri.encode(label)})")
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, geo)) }
                        },
                        onOpenUrl = { url ->
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                        }
                    )
                }
            }

            // Reply / Edit Context Strip
            AnimatedVisibility(visible = replyingTo != null || editingMessage != null) {
                Surface(color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (editingMessage != null) Icons.Filled.Edit else Icons.AutoMirrored.Filled.Reply,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (editingMessage != null) "در حال ویرایش پیام" else "پاسخ به ${replyingTo?.senderName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = (editingMessage?.text ?: replyingTo?.text).orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = {
                            viewModel.cancelComposerContext()
                            if (editingMessage != null) composerText = ""
                        }) {
                            Icon(Icons.Filled.Close, contentDescription = "لغو")
                        }
                    }
                }
            }

            // Bottom Message Composer
            Surface(tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        IconButton(onClick = { showAttachMenu = true }, modifier = Modifier.testTag("attach_button")) {
                            Icon(Icons.Filled.AttachFile, contentDescription = "پیوست و ابزارها")
                        }
                        DropdownMenu(expanded = showAttachMenu, onDismissRequest = { showAttachMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("ارسال عکس و ویدئو (چندتایی)") },
                                leadingIcon = { Icon(Icons.Filled.Image, contentDescription = null) },
                                onClick = {
                                    showAttachMenu = false
                                    mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("ارسال فایل و سند (چندتایی)") },
                                leadingIcon = { Icon(Icons.Filled.Description, contentDescription = null) },
                                onClick = {
                                    showAttachMenu = false
                                    documentPicker.launch(arrayOf("*/*"))
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("ساخت نظرسنجی") },
                                leadingIcon = { Icon(Icons.Filled.Poll, contentDescription = null) },
                                onClick = { showAttachMenu = false; showPollDialog = true }
                            )
                            DropdownMenuItem(
                                text = { Text("ارسال زمان‌بندی‌شده") },
                                leadingIcon = { Icon(Icons.Filled.Schedule, contentDescription = null) },
                                onClick = { showAttachMenu = false; showScheduleDialog = true }
                            )
                            DropdownMenuItem(
                                text = { Text("ارسال موقعیت مکانی") },
                                leadingIcon = { Icon(Icons.Filled.LocationOn, contentDescription = null) },
                                onClick = {
                                    showAttachMenu = false
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) fetchAndSendLocation(context, viewModel)
                                    else locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = composerText,
                        onValueChange = { composerText = it },
                        placeholder = { Text(if (isRecording) "در حال ضبط صدا..." else "پیام خود را بنویسید...") },
                        maxLines = 4,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("message_input")
                    )

                    Spacer(Modifier.width(6.dp))

                    if (composerText.isNotBlank()) {
                        IconButton(
                            onClick = {
                                val text = composerText
                                composerText = ""
                                viewModel.sendTextOrSaveEdit(text)
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .testTag("send_message_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Send,
                                contentDescription = "ارسال پیام",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    } else {
                        IconButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) viewModel.toggleVoiceRecording()
                                else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isRecording) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.primaryContainer
                                )
                                .testTag("voice_record_button")
                        ) {
                            Icon(
                                imageVector = if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                                contentDescription = if (isRecording) "توقف ضبط" else "پیام صوتی",
                                tint = if (isRecording) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPollDialog) {
        PollCreatorDialog(
            onDismiss = { showPollDialog = false },
            onCreatePoll = { q, opts ->
                showPollDialog = false
                viewModel.sendPoll(q, opts)
            }
        )
    }

    if (showScheduleDialog) {
        ScheduleMessageDialog(
            initialText = composerText,
            onDismiss = { showScheduleDialog = false },
            onSchedule = { text, delayMinutes ->
                showScheduleDialog = false
                composerText = ""
                viewModel.sendTextOrSaveEdit(text, scheduledDelayMinutes = delayMinutes)
            }
        )
    }

    forwardingMessage?.let {
        AlertDialog(
            onDismissRequest = viewModel::cancelForward,
            title = { Text("فوروارد پیام به...") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    allChats.forEach { targetChat ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.confirmForwardTo(targetChat.id) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                        ) {
                            Text(targetChat.title, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = viewModel::cancelForward) { Text("بستن") } }
        )
    }

    if (showGroupInfo) {
        GroupInfoDialog(
            chat = currentChat,
            members = members,
            allUsers = allUsers,
            currentUserId = currentUser?.id.orEmpty(),
            viewModel = viewModel,
            onDismiss = { showGroupInfo = false }
        )
    }
}

@SuppressLint("MissingPermission")
private fun fetchAndSendLocation(context: android.content.Context, viewModel: MessengerViewModel) {
    val client = LocationServices.getFusedLocationProviderClient(context)
    client.lastLocation
        .addOnSuccessListener { loc ->
            if (loc != null) {
                viewModel.sendLocation(loc.latitude, loc.longitude, "موقعیت مکانی فعلی من")
            } else {
                viewModel.sendLocation(35.6892, 51.3890, "تهران (موقعیت تقریبی)")
            }
        }
        .addOnFailureListener {
            viewModel.sendLocation(35.6892, 51.3890, "موقعیت مکانی ثبت‌شده")
        }
}

@Composable
private fun MessageBubble(
    message: MessageEntity,
    isMine: Boolean,
    currentUserId: String,
    isPlayingVoice: Boolean,
    onReply: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onForward: () -> Unit,
    onTogglePin: () -> Unit,
    onReact: (String) -> Unit,
    onVotePoll: (String) -> Unit,
    onToggleVoice: () -> Unit,
    onOpenLocation: (Double, Double, String) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val colors = LocalRasaColors.current
    val bubbleColor = if (isMine) colors.outgoingBubble else colors.incomingBubble
    val contentColor = if (isMine) colors.onOutgoingBubble else colors.onIncomingBubble
    val msgType = MessageType.fromId(message.type)
    val reactions = remember(message.reactionsJson) { JsonCodec.parseReactions(message.reactionsJson) }
    val pollOptions = remember(message.pollOptionsJson) { JsonCodec.parsePollOptions(message.pollOptionsJson) }
    var showMenu by remember { mutableStateOf(false) }

    val shape = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = if (isMine) 18.dp else 4.dp,
        bottomEnd = if (isMine) 4.dp else 18.dp
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine) Alignment.Start else Alignment.End
    ) {
        Box {
            Surface(
                color = bubbleColor,
                contentColor = contentColor,
                shape = shape,
                tonalElevation = if (isMine) 0.dp else 2.dp,
                modifier = Modifier
                    .widthIn(min = 120.dp, max = 320.dp)
                    .clickable { if (!message.isDeleted) showMenu = true }
                    .testTag("message_bubble_${message.id}")
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                    if (!isMine) {
                        Text(
                            text = message.senderName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(2.dp))
                    }

                    message.forwardedFromName?.let { from ->
                        Text(
                            text = "فورواردشده از $from",
                            style = MaterialTheme.typography.labelSmall,
                            color = contentColor.copy(alpha = 0.78f)
                        )
                        Spacer(Modifier.height(3.dp))
                    }

                    message.replyPreview?.let { replyText ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(contentColor.copy(alpha = 0.14f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = replyText,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = contentColor.copy(alpha = 0.9f)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                    }

                    if (!message.isDeleted) {
                        when (msgType) {
                            MessageType.IMAGE -> {
                                message.mediaUri?.let { uriStr ->
                                    AsyncImage(
                                        model = Uri.parse(uriStr),
                                        contentDescription = message.mediaName ?: "تصویر",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(190.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                    Spacer(Modifier.height(6.dp))
                                }
                            }
                            MessageType.VIDEO, MessageType.FILE -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(contentColor.copy(alpha = 0.12f))
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.Description, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(message.mediaName ?: "فایل پیوست", style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(formatBytes(message.mediaSizeBytes), style = MaterialTheme.typography.labelSmall, color = contentColor.copy(alpha = 0.78f))
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                            }
                            MessageType.VOICE -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(contentColor.copy(alpha = 0.12f))
                                        .clickable { onToggleVoice() }
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        if (isPlayingVoice) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = "پخش پیام صوتی"
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        LinearProgressIndicator(
                                            progress = { if (isPlayingVoice) 0.65f else 0.15f },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Text("پیام صوتی • ${message.voiceDurationSec} ثانیه", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                            }
                            MessageType.LOCATION -> {
                                val lat = message.locationLat ?: 35.6892
                                val lng = message.locationLng ?: 51.3890
                                val label = message.locationLabel ?: "موقعیت مکانی"
                                Card(
                                    onClick = { onOpenLocation(lat, lng, label) },
                                    colors = CardDefaults.cardColors(containerColor = contentColor.copy(alpha = 0.14f))
                                ) {
                                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.LocationOn, contentDescription = null, tint = contentColor)
                                        Spacer(Modifier.width(8.dp))
                                        Column {
                                            Text(label, style = MaterialTheme.typography.labelLarge, color = contentColor)
                                            Text(
                                                "${String.format(java.util.Locale.US, "%.4f", lat)}, ${String.format(java.util.Locale.US, "%.4f", lng)} (بازکردن نقشه)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = contentColor.copy(alpha = 0.8f)
                                            )
                                        }
                                    }
                                }
                            }
                            MessageType.POLL -> {
                                Text(message.pollQuestion ?: message.text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(6.dp))
                                val totalVotes = pollOptions.sumOf { it.voterIds.size }.coerceAtLeast(1)
                                pollOptions.forEach { opt ->
                                    val voted = opt.voterIds.contains(currentUserId)
                                    val fraction = opt.voterIds.size.toFloat() / totalVotes.toFloat()
                                    Card(
                                        onClick = { onVotePoll(opt.id) },
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (voted) contentColor.copy(alpha = 0.24f) else contentColor.copy(alpha = 0.10f)
                                        ),
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(8.dp)) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text(opt.text, style = MaterialTheme.typography.bodySmall, color = contentColor)
                                                Text("${opt.voterIds.size} رأی", style = MaterialTheme.typography.labelSmall, color = contentColor)
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
                                        }
                                    }
                                }
                            }
                            else -> Unit
                        }

                        if (msgType != MessageType.POLL && msgType != MessageType.LOCATION && message.text.isNotBlank()) {
                            Text(text = message.text, style = MaterialTheme.typography.bodyMedium)
                        }

                        message.linkUrl?.let { url ->
                            Spacer(Modifier.height(6.dp))
                            Card(
                                onClick = { onOpenUrl(url) },
                                colors = CardDefaults.cardColors(containerColor = contentColor.copy(alpha = 0.12f))
                            ) {
                                Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(16.dp), tint = contentColor)
                                    Spacer(Modifier.width(6.dp))
                                    Column {
                                        Text(message.linkTitle ?: "پیوند وب", style = MaterialTheme.typography.labelMedium, color = contentColor)
                                        Text(url, style = MaterialTheme.typography.labelSmall, color = contentColor.copy(alpha = 0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "این پیام حذف شده است",
                            style = MaterialTheme.typography.bodySmall,
                            color = contentColor.copy(alpha = 0.7f)
                        )
                    }

                    // Reactions row
                    if (reactions.isNotEmpty()) {
                        Spacer(Modifier.height(5.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            reactions.forEach { (emoji, users) ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = contentColor.copy(alpha = if (users.contains(currentUserId)) 0.28f else 0.14f),
                                    modifier = Modifier.clickable { onReact(emoji) }
                                ) {
                                    Text(
                                        text = "$emoji ${users.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = contentColor,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Footer: Timestamp + Edited + Status tick
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.align(Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (message.isPinned) {
                            Icon(Icons.Filled.PushPin, contentDescription = null, modifier = Modifier.size(12.dp), tint = contentColor.copy(alpha = 0.8f))
                        }
                        if (message.isEdited) {
                            Text("ویرایش‌شده", style = MaterialTheme.typography.labelSmall, color = contentColor.copy(alpha = 0.7f))
                        }
                        Text(
                            text = formatTimeShort(message.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = contentColor.copy(alpha = 0.75f)
                        )
                        if (isMine) {
                            MessageStatusIcon(status = MessageStatus.fromId(message.status), tint = contentColor)
                        }
                    }
                }
            }

            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("❤️", "👍", "🔥", "😂", "👏", "🎉").forEach { emoji ->
                        Text(
                            text = emoji,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { showMenu = false; onReact(emoji) }
                                .padding(4.dp),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
                DropdownMenuItem(
                    text = { Text("پاسخ (Reply)") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = null) },
                    onClick = { showMenu = false; onReply() }
                )
                DropdownMenuItem(
                    text = { Text("فوروارد") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.Forward, contentDescription = null) },
                    onClick = { showMenu = false; onForward() }
                )
                DropdownMenuItem(
                    text = { Text(if (message.isPinned) "برداشتن سنجاق" else "سنجاق کردن") },
                    leadingIcon = { Icon(Icons.Filled.PushPin, contentDescription = null) },
                    onClick = { showMenu = false; onTogglePin() }
                )
                if (isMine && msgType == MessageType.TEXT) {
                    DropdownMenuItem(
                        text = { Text("ویرایش") },
                        leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                        onClick = { showMenu = false; onEdit() }
                    )
                }
                if (isMine) {
                    DropdownMenuItem(
                        text = { Text("حذف پیام") },
                        leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                        onClick = { showMenu = false; onDelete() }
                    )
                }
            }
        }
    }
}

@Composable
private fun PollCreatorDialog(
    onDismiss: () -> Unit,
    onCreatePoll: (String, List<String>) -> Unit
) {
    var question by remember { mutableStateOf("") }
    var opt1 by remember { mutableStateOf("") }
    var opt2 by remember { mutableStateOf("") }
    var opt3 by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ساخت نظرسنجی جدید") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = question, onValueChange = { question = it }, label = { Text("سؤال نظرسنجی") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = opt1, onValueChange = { opt1 = it }, label = { Text("گزینه ۱") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = opt2, onValueChange = { opt2 = it }, label = { Text("گزینه ۲") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = opt3, onValueChange = { opt3 = it }, label = { Text("گزینه ۳ (اختیاری)") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = { onCreatePoll(question, listOf(opt1, opt2, opt3)) }) { Text("ارسال نظرسنجی") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
private fun ScheduleMessageDialog(
    initialText: String,
    onDismiss: () -> Unit,
    onSchedule: (String, Int) -> Unit
) {
    var text by remember { mutableStateOf(initialText) }
    var delayMin by remember { mutableStateOf(1) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ارسال پیام زمان‌بندی‌شده") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("متن پیام") }, modifier = Modifier.fillMaxWidth())
                Text("زمان ارسال:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1, 5, 15, 60).forEach { m ->
                        FilterChip(
                            selected = delayMin == m,
                            onClick = { delayMin = m },
                            label = { Text("$m دقیقه دیگر") }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { if (text.isNotBlank()) onSchedule(text, delayMin) }) { Text("زمان‌بندی") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}
