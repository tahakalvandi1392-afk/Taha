package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppPreferences
import com.example.data.local.CallLogEntity
import com.example.data.local.ChatEntity
import com.example.data.local.ChatMemberEntity
import com.example.data.local.ChatType
import com.example.data.local.ContactRelationEntity
import com.example.data.local.MemberRole
import com.example.data.local.MessageEntity
import com.example.data.local.MessageStatus
import com.example.data.local.MessageType
import com.example.data.local.PreferencesManager
import com.example.data.local.ProfileVisibility
import com.example.data.local.ReportEntity
import com.example.data.local.SessionEntity
import com.example.data.local.UserEntity
import com.example.data.repository.AuthRepository
import com.example.data.repository.MessengerRepository
import com.example.data.system.ImportedMedia
import com.example.data.system.MediaHelper
import com.example.data.system.NetworkMonitor
import com.example.data.system.NetworkType
import com.example.data.system.NotificationHelper
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class ChatFilter(val labelFa: String) {
    ALL("همه"),
    PRIVATE("شخصی"),
    GROUPS("گروه‌ها"),
    CHANNELS("کانال‌ها"),
    ARCHIVED("آرشیو")
}

data class ActiveCallState(
    val chatId: String,
    val peerName: String,
    val isVideo: Boolean,
    val isGroup: Boolean,
    val isMuted: Boolean = false,
    val isCameraOn: Boolean = isVideo,
    val isSpeakerOn: Boolean = isVideo,
    val elapsedSeconds: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
class MessengerViewModel(
    private val currentUserId: String,
    private val authRepository: AuthRepository,
    private val repo: MessengerRepository,
    private val prefs: PreferencesManager,
    private val networkMonitor: NetworkMonitor,
    private val notificationHelper: NotificationHelper,
    val mediaHelper: MediaHelper
) : ViewModel() {

    val currentUser: StateFlow<UserEntity?> = authRepository.observeUser(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val preferences: StateFlow<AppPreferences> = prefs.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferences())

    val networkType: StateFlow<NetworkType> = networkMonitor.networkTypeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), networkMonitor.currentNetworkType())

    val chats: StateFlow<List<ChatEntity>> = repo.observeUserChats(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allUsers: StateFlow<List<UserEntity>> = repo.observeAllUsers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val contactRelations: StateFlow<List<ContactRelationEntity>> = repo.observeContactRelations(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sessions: StateFlow<List<SessionEntity>> = authRepository.observeSessions(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val callLogs: StateFlow<List<CallLogEntity>> = repo.observeCalls(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mediaMessages: StateFlow<List<MessageEntity>> = repo.observeMediaMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reports: StateFlow<List<ReportEntity>> = repo.observeAllReports()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allChatsAdmin: StateFlow<List<ChatEntity>> = repo.observeAllChatsAdmin()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalMessagesCount: StateFlow<Int> = repo.observeTotalMessageCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val totalMediaBytes: StateFlow<Long> = repo.observeTotalMediaBytes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    private val _selectedChatId = MutableStateFlow<String?>(null)
    val selectedChatId: StateFlow<String?> = _selectedChatId.asStateFlow()

    private val _chatFilter = MutableStateFlow(ChatFilter.ALL)
    val chatFilter: StateFlow<ChatFilter> = _chatFilter.asStateFlow()

    private val _chatSearchQuery = MutableStateFlow("")
    val chatSearchQuery: StateFlow<String> = _chatSearchQuery.asStateFlow()

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())

    val selectedChat: StateFlow<ChatEntity?> = _selectedChatId
        .flatMapLatest { id -> if (id == null) flowOf(null) else repo.observeChat(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val selectedChatMembers: StateFlow<List<ChatMemberEntity>> = _selectedChatId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repo.observeMembers(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedChatMessages: StateFlow<List<MessageEntity>> = combine(_selectedChatId, _nowMillis) { id, now ->
        id to now
    }.flatMapLatest { (id, now) ->
        if (id == null) flowOf(emptyList()) else repo.observeLiveMessages(id, now)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val scheduledChatMessages: StateFlow<List<MessageEntity>> = combine(_selectedChatId, _nowMillis) { id, now ->
        id to now
    }.flatMapLatest { (id, now) ->
        if (id == null) flowOf(emptyList()) else repo.observeScheduledMessages(id, now)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pinnedMessage: StateFlow<MessageEntity?> = _selectedChatId
        .flatMapLatest { id -> if (id == null) flowOf(null) else repo.observePinnedMessage(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _globalSearchQuery = MutableStateFlow("")
    val globalSearchQuery: StateFlow<String> = _globalSearchQuery.asStateFlow()

    val searchedUsers: StateFlow<List<UserEntity>> = _globalSearchQuery
        .flatMapLatest { q ->
            if (q.isBlank()) repo.searchUsers("", currentUserId)
            else repo.searchUsers(q.removePrefix("@"), currentUserId)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchedPublicChats: StateFlow<List<ChatEntity>> = _globalSearchQuery
        .flatMapLatest { q -> repo.searchPublicChats(q) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchedMessages: StateFlow<List<MessageEntity>> = _globalSearchQuery
        .flatMapLatest { q ->
            if (q.isBlank()) flowOf(emptyList()) else repo.searchMessages(currentUserId, q)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeCall = MutableStateFlow<ActiveCallState?>(null)
    val activeCall: StateFlow<ActiveCallState?> = _activeCall.asStateFlow()

    private val _isRecordingVoice = MutableStateFlow(false)
    val isRecordingVoice: StateFlow<Boolean> = _isRecordingVoice.asStateFlow()

    private val _playingMessageId = MutableStateFlow<String?>(null)
    val playingMessageId: StateFlow<String?> = _playingMessageId.asStateFlow()

    private val _replyingTo = MutableStateFlow<MessageEntity?>(null)
    val replyingTo: StateFlow<MessageEntity?> = _replyingTo.asStateFlow()

    private val _editingMessage = MutableStateFlow<MessageEntity?>(null)
    val editingMessage: StateFlow<MessageEntity?> = _editingMessage.asStateFlow()

    private val _forwardingMessage = MutableStateFlow<MessageEntity?>(null)
    val forwardingMessage: StateFlow<MessageEntity?> = _forwardingMessage.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val isEffectiveOffline: StateFlow<Boolean> = combine(networkType, preferences) { net, p ->
        net == NetworkType.OFFLINE || p.simulatedOfflineMode
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    init {
        viewModelScope.launch {
            while (isActive) {
                delay(1500L)
                val now = System.currentTimeMillis()
                _nowMillis.value = now
                val released = repo.flushQueuedAndScheduledMessages(isOnline = !isEffectiveOffline.value)
                if (released > 0) {
                    val p = preferences.value
                    notificationHelper.showMessageNotification(
                        title = "پیام‌های در صف و زمان‌بندی‌شده",
                        body = "$released پیام با موفقیت ارسال شد",
                        hidePreview = p.hideNotificationPreview,
                        enabled = p.notificationsEnabled
                    )
                }
                _activeCall.update { call -> call?.copy(elapsedSeconds = call.elapsedSeconds + 1) }
            }
        }
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun showToast(msg: String) {
        _snackbarMessage.value = msg
    }

    fun setFilter(filter: ChatFilter) {
        _chatFilter.value = filter
    }

    fun setChatSearch(query: String) {
        _chatSearchQuery.value = query
    }

    fun setGlobalSearch(query: String) {
        _globalSearchQuery.value = query
    }

    fun openChat(chatId: String) {
        _selectedChatId.value = chatId
        _replyingTo.value = null
        _editingMessage.value = null
        viewModelScope.launch { repo.markChatRead(chatId, currentUserId) }
    }

    fun closeChat() {
        _selectedChatId.value = null
        _replyingTo.value = null
        _editingMessage.value = null
        mediaHelper.stopPlayback()
        _playingMessageId.value = null
    }

    fun openPrivateChatWith(peer: UserEntity, onOpened: (String) -> Unit = {}) {
        viewModelScope.launch {
            val chat = repo.getOrCreatePrivateChat(currentUserId, peer)
            openChat(chat.id)
            onOpened(chat.id)
        }
    }

    fun openSavedMessages(onOpened: (String) -> Unit = {}) {
        val saved = chats.value.firstOrNull { it.type == ChatType.SAVED.id }
        if (saved != null) {
            openChat(saved.id)
            onOpened(saved.id)
        }
    }

    fun startReply(message: MessageEntity) {
        _editingMessage.value = null
        _replyingTo.value = message
    }

    fun startEdit(message: MessageEntity) {
        _replyingTo.value = null
        _editingMessage.value = message
    }

    fun cancelComposerContext() {
        _replyingTo.value = null
        _editingMessage.value = null
    }

    fun startForward(message: MessageEntity) {
        _forwardingMessage.value = message
    }

    fun cancelForward() {
        _forwardingMessage.value = null
    }

    fun confirmForwardTo(targetChatId: String) {
        val msg = _forwardingMessage.value ?: return
        val me = currentUser.value ?: return
        _forwardingMessage.value = null
        viewModelScope.launch {
            repo.sendMessage(
                chatId = targetChatId,
                sender = me,
                text = msg.text,
                type = MessageType.fromId(msg.type),
                mediaUri = msg.mediaUri,
                mediaName = msg.mediaName,
                mediaMime = msg.mediaMime,
                mediaSizeBytes = msg.mediaSizeBytes,
                voiceDurationSec = msg.voiceDurationSec,
                forwardedFromName = msg.senderName,
                pollQuestion = msg.pollQuestion,
                isOffline = isEffectiveOffline.value
            )
            _snackbarMessage.value = "پیام فوروارد شد"
        }
    }

    fun sendTextOrSaveEdit(text: String, scheduledDelayMinutes: Int? = null) {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return
        val editing = _editingMessage.value
        if (editing != null) {
            _editingMessage.value = null
            viewModelScope.launch { repo.editMessage(editing.id, trimmed) }
            return
        }
        val chatId = _selectedChatId.value ?: return
        val me = currentUser.value ?: return
        val reply = _replyingTo.value
        _replyingTo.value = null

        val scheduledMillis = scheduledDelayMinutes?.let {
            System.currentTimeMillis() + it * 60_000L
        }

        viewModelScope.launch {
            val sent = repo.sendMessage(
                chatId = chatId,
                sender = me,
                text = trimmed,
                type = MessageType.TEXT,
                replyTo = reply,
                scheduledForMillis = scheduledMillis,
                isOffline = isEffectiveOffline.value
            )
            if (scheduledMillis != null) {
                _snackbarMessage.value = "پیام برای $scheduledDelayMinutes دقیقه دیگر زمان‌بندی شد"
            } else {
                simulateDeliveryAndPeerReply(chatId, sent)
            }
        }
    }

    private fun simulateDeliveryAndPeerReply(chatId: String, sent: MessageEntity) {
        val chat = chats.value.firstOrNull { it.id == chatId } ?: return
        if (isEffectiveOffline.value) return
        viewModelScope.launch {
            delay(650L)
            if (!isEffectiveOffline.value) {
                repo.markMessageDeliveredAndRead(sent.id)
            }
            if (chat.type == ChatType.PRIVATE.id && chat.peerUserId != null) {
                val peer = allUsers.value.firstOrNull { it.id == chat.peerUserId }
                if (peer != null && !peer.isBlockedBySystem) {
                    delay(1200L)
                    val replyText = when {
                        sent.text.contains("سلام") -> "سلام! خوشحالم ازت می‌شنوم 🌟"
                        sent.text.contains("؟") -> "بله، الان بررسی می‌کنم و خبرت می‌دم."
                        else -> "پیامت دریافت شد: «${sent.text.take(36)}»"
                    }
                    repo.sendMessage(
                        chatId = chatId,
                        sender = peer,
                        text = replyText,
                        type = MessageType.TEXT,
                        isOffline = false
                    )
                    if (_selectedChatId.value != chatId && !chat.isMuted) {
                        val p = preferences.value
                        notificationHelper.showMessageNotification(
                            title = peer.fullName,
                            body = replyText,
                            hidePreview = p.hideNotificationPreview,
                            enabled = p.notificationsEnabled
                        )
                    } else {
                        repo.markChatRead(chatId, currentUserId)
                    }
                }
            }
        }
    }

    fun sendSelectedMedia(uris: List<Uri>, caption: String = "") {
        val chatId = _selectedChatId.value ?: return
        val me = currentUser.value ?: return
        val p = preferences.value
        viewModelScope.launch {
            var count = 0
            uris.forEach { uri ->
                val imported: ImportedMedia? = mediaHelper.importUri(
                    uri = uri,
                    compressImages = p.compressMedia && !p.dataSaverMode,
                    qualityLabel = p.mediaQuality
                )
                if (imported != null) {
                    val msgType = when {
                        imported.mimeType.startsWith("image/") -> MessageType.IMAGE
                        imported.mimeType.startsWith("video/") -> MessageType.VIDEO
                        else -> MessageType.FILE
                    }
                    repo.sendMessage(
                        chatId = chatId,
                        sender = me,
                        text = if (count == 0) caption else "",
                        type = msgType,
                        mediaUri = imported.uriString,
                        mediaName = imported.fileName,
                        mediaMime = imported.mimeType,
                        mediaSizeBytes = imported.sizeBytes,
                        isOffline = isEffectiveOffline.value
                    )
                    count++
                }
            }
            if (count > 0) _snackbarMessage.value = "$count فایل ارسال شد"
        }
    }

    fun toggleVoiceRecording() {
        if (!_isRecordingVoice.value) {
            if (mediaHelper.startVoiceRecording()) {
                _isRecordingVoice.value = true
            } else {
                _snackbarMessage.value = "شروع ضبط صدا ممکن نشد"
            }
        } else {
            _isRecordingVoice.value = false
            val result = mediaHelper.stopVoiceRecording(save = true) ?: return
            val (media, durationSec) = result
            val chatId = _selectedChatId.value ?: return
            val me = currentUser.value ?: return
            viewModelScope.launch {
                repo.sendMessage(
                    chatId = chatId,
                    sender = me,
                    text = "پیام صوتی",
                    type = MessageType.VOICE,
                    mediaUri = media.uriString,
                    mediaName = media.fileName,
                    mediaMime = media.mimeType,
                    mediaSizeBytes = media.sizeBytes,
                    voiceDurationSec = durationSec,
                    isOffline = isEffectiveOffline.value
                )
            }
        }
    }

    fun togglePlayVoice(message: MessageEntity) {
        val uri = message.mediaUri ?: return
        val started = mediaHelper.toggleVoicePlayback(message.id, uri) {
            _playingMessageId.value = null
        }
        _playingMessageId.value = if (started) message.id else null
    }

    fun sendPoll(question: String, options: List<String>) {
        val chatId = _selectedChatId.value ?: return
        val me = currentUser.value ?: return
        val cleanOpts = options.map { it.trim() }.filter { it.isNotBlank() }
        if (question.isBlank() || cleanOpts.size < 2) {
            _snackbarMessage.value = "عنوان نظرسنجی و حداقل ۲ گزینه لازم است"
            return
        }
        viewModelScope.launch {
            repo.sendMessage(
                chatId = chatId,
                sender = me,
                text = question.trim(),
                type = MessageType.POLL,
                pollQuestion = question.trim(),
                pollOptions = cleanOpts,
                isOffline = isEffectiveOffline.value
            )
        }
    }

    fun sendLocation(lat: Double, lng: Double, label: String) {
        val chatId = _selectedChatId.value ?: return
        val me = currentUser.value ?: return
        viewModelScope.launch {
            repo.sendMessage(
                chatId = chatId,
                sender = me,
                text = label,
                type = MessageType.LOCATION,
                locationLat = lat,
                locationLng = lng,
                locationLabel = label,
                isOffline = isEffectiveOffline.value
            )
        }
    }

    fun votePoll(message: MessageEntity, optionId: String) {
        viewModelScope.launch { repo.votePoll(message, optionId, currentUserId) }
    }

    fun toggleReaction(message: MessageEntity, emoji: String) {
        viewModelScope.launch { repo.toggleReaction(message, emoji, currentUserId) }
    }

    fun togglePin(message: MessageEntity) {
        val chatId = _selectedChatId.value ?: return
        viewModelScope.launch { repo.togglePinMessage(chatId, message) }
    }

    fun deleteMessage(messageId: String) {
        viewModelScope.launch { repo.deleteMessage(messageId) }
    }

    fun createGroupOrChannel(
        title: String,
        description: String,
        isChannel: Boolean,
        isPublic: Boolean,
        memberIds: List<String>,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            repo.createGroupOrChannel(currentUserId, title, description, isChannel, isPublic, memberIds)
                .onSuccess { chat ->
                    openChat(chat.id)
                    onCreated(chat.id)
                }
                .onFailure { _snackbarMessage.value = it.message }
        }
    }

    fun joinPublicChat(chat: ChatEntity) {
        viewModelScope.launch {
            repo.joinPublicChat(chat.id, currentUserId)
            openChat(chat.id)
        }
    }

    fun toggleMute(chat: ChatEntity) {
        viewModelScope.launch { repo.toggleMute(chat.id, !chat.isMuted) }
    }

    fun toggleArchive(chat: ChatEntity) {
        viewModelScope.launch { repo.toggleArchive(chat.id, !chat.isArchived) }
    }

    fun updateGroupInfo(chatId: String, title: String, description: String, avatarUri: String?) {
        viewModelScope.launch {
            repo.updateChatInfo(chatId, title, description, avatarUri)
            _snackbarMessage.value = "اطلاعات گفتگو به‌روزرسانی شد"
        }
    }

    fun addMemberToChat(chatId: String, userId: String) {
        viewModelScope.launch { repo.addMember(chatId, userId) }
    }

    fun removeMemberFromChat(chatId: String, userId: String) {
        viewModelScope.launch { repo.removeMember(chatId, userId) }
    }

    fun setMemberRole(chatId: String, userId: String, role: MemberRole) {
        viewModelScope.launch { repo.setMemberRole(chatId, userId, role) }
    }

    // Contacts & Friends
    fun sendFriendRequest(target: UserEntity) {
        viewModelScope.launch {
            repo.sendFriendRequest(currentUserId, target.id)
            _snackbarMessage.value = "درخواست دوستی برای ${target.fullName} ارسال شد"
        }
    }

    fun acceptFriendRequest(targetId: String) {
        viewModelScope.launch {
            repo.acceptFriendRequest(currentUserId, targetId)
            _snackbarMessage.value = "درخواست دوستی پذیرفته شد"
        }
    }

    fun removeOrDeclineFriend(targetId: String) {
        viewModelScope.launch { repo.removeOrDeclineFriend(currentUserId, targetId) }
    }

    fun blockUser(targetId: String) {
        viewModelScope.launch {
            repo.blockUser(currentUserId, targetId)
            _snackbarMessage.value = "کاربر مسدود شد"
        }
    }

    fun unblockUser(targetId: String) {
        viewModelScope.launch {
            repo.unblockUser(currentUserId, targetId)
            _snackbarMessage.value = "کاربر از حالت مسدود خارج شد"
        }
    }

    fun reportTarget(targetUserId: String?, targetChatId: String?, title: String, reason: String, details: String) {
        viewModelScope.launch {
            repo.submitReport(currentUserId, targetUserId, targetChatId, title, reason, details)
            _snackbarMessage.value = "گزارش تخلف ثبت و به پنل مدیریت ارسال شد"
        }
    }

    // Calls
    fun startCall(chatId: String, peerName: String, isVideo: Boolean, isGroup: Boolean) {
        _activeCall.value = ActiveCallState(
            chatId = chatId,
            peerName = peerName,
            isVideo = isVideo,
            isGroup = isGroup
        )
    }

    fun toggleCallMute() = _activeCall.update { it?.copy(isMuted = !it.isMuted) }
    fun toggleCallCamera() = _activeCall.update { it?.copy(isCameraOn = !it.isCameraOn) }
    fun toggleCallSpeaker() = _activeCall.update { it?.copy(isSpeakerOn = !it.isSpeakerOn) }

    fun endActiveCall() {
        val call = _activeCall.value ?: return
        _activeCall.value = null
        val me = currentUser.value ?: return
        val callType = when {
            call.isGroup -> "GROUP"
            call.isVideo -> "VIDEO"
            else -> "VOICE"
        }
        viewModelScope.launch {
            repo.logCall(currentUserId, call.chatId, call.peerName, callType, call.elapsedSeconds)
            repo.sendMessage(
                chatId = call.chatId,
                sender = me,
                text = "تماس ${if (call.isVideo) "تصویری" else "صوتی"} (${call.elapsedSeconds} ثانیه)",
                type = MessageType.CALL_EVENT,
                isOffline = isEffectiveOffline.value
            )
        }
    }

    // Settings
    fun updateProfile(fullName: String, username: String, bio: String, avatarUri: String?) {
        viewModelScope.launch {
            authRepository.updateProfile(currentUserId, fullName, username, bio, avatarUri)
                .onSuccess { _snackbarMessage.value = "پروفایل با موفقیت ذخیره شد" }
                .onFailure { _snackbarMessage.value = it.message }
        }
    }

    fun changePassword(oldPass: String, newPass: String) {
        viewModelScope.launch {
            authRepository.changePassword(currentUserId, oldPass, newPass)
                .onSuccess { _snackbarMessage.value = "رمز عبور تغییر یافت" }
                .onFailure { _snackbarMessage.value = it.message }
        }
    }

    fun updatePrivacy(visibility: ProfileVisibility, hideOnline: Boolean, twoFa: Boolean, pin: String) {
        viewModelScope.launch {
            authRepository.updatePrivacy(currentUserId, visibility, hideOnline, twoFa, pin)
                .onSuccess { _snackbarMessage.value = "تنظیمات امنیت و حریم خصوصی ذخیره شد" }
                .onFailure { _snackbarMessage.value = it.message }
        }
    }

    fun terminateSession(sessionId: String) {
        viewModelScope.launch { authRepository.terminateSession(sessionId) }
    }

    fun terminateOtherSessions() {
        viewModelScope.launch {
            authRepository.terminateOtherSessions(currentUserId)
            _snackbarMessage.value = "سایر نشست‌های فعال بسته شدند"
        }
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { prefs.setThemeMode(mode) }
    fun setAccentPreset(preset: AccentPreset) = viewModelScope.launch { prefs.setAccentPreset(preset) }
    fun updateNotifications(enabled: Boolean, sound: String, hidePreview: Boolean) =
        viewModelScope.launch { prefs.updateNotifications(enabled, sound, hidePreview) }

    fun updateDataSettings(wifi: Boolean, cell: Boolean, quality: String, compress: Boolean, saver: Boolean) =
        viewModelScope.launch { prefs.updateDataSettings(wifi, cell, quality, compress, saver) }

    fun setSimulatedOffline(offline: Boolean) = viewModelScope.launch {
        prefs.setSimulatedOffline(offline)
        if (!offline) {
            repo.flushQueuedAndScheduledMessages(isOnline = true)
        }
    }

    fun clearMediaCache() {
        val freed = mediaHelper.clearCachedMedia()
        _snackbarMessage.value = "${freed / 1024} کیلوبایت حافظه پاک‌سازی شد"
    }

    // Admin actions
    fun adminSetUserBlocked(user: UserEntity, blocked: Boolean) =
        viewModelScope.launch { repo.adminSetUserBlocked(user, blocked) }

    fun adminToggleVerified(user: UserEntity) =
        viewModelScope.launch { repo.adminToggleVerified(user) }

    fun adminToggleAdmin(user: UserEntity) =
        viewModelScope.launch { repo.adminToggleAdmin(user) }

    fun adminResolveReport(reportId: String, status: String) =
        viewModelScope.launch { repo.adminResolveReport(reportId, status) }

    fun adminDeleteChat(chatId: String) =
        viewModelScope.launch { repo.adminDeleteChat(chatId) }
}
