package com.example.data.repository

import com.example.data.local.CallLogEntity
import com.example.data.local.ChatEntity
import com.example.data.local.ChatMemberEntity
import com.example.data.local.ChatType
import com.example.data.local.ContactRelationEntity
import com.example.data.local.ContactStatus
import com.example.data.local.JsonCodec
import com.example.data.local.MemberRole
import com.example.data.local.MessageEntity
import com.example.data.local.MessageStatus
import com.example.data.local.MessageType
import com.example.data.local.PollOption
import com.example.data.local.RasaDatabase
import com.example.data.local.ReportEntity
import com.example.data.local.UserEntity
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class MessengerRepository(private val db: RasaDatabase) {
    private val userDao = db.userDao()
    private val chatDao = db.chatDao()
    private val memberDao = db.chatMemberDao()
    private val messageDao = db.messageDao()
    private val contactDao = db.contactDao()
    private val reportDao = db.reportDao()
    private val callLogDao = db.callLogDao()

    fun observeUserChats(userId: String): Flow<List<ChatEntity>> = chatDao.observeUserChats(userId)
    fun observeAllChatsAdmin(): Flow<List<ChatEntity>> = chatDao.observeAllChatsAdmin()
    fun observeChat(chatId: String): Flow<ChatEntity?> = chatDao.observeChat(chatId)
    fun observeMembers(chatId: String): Flow<List<ChatMemberEntity>> = memberDao.observeMembers(chatId)
    fun observeMessages(chatId: String): Flow<List<MessageEntity>> =
        messageDao.observeChatMessages(chatId, System.currentTimeMillis() + 60_000_000L) // filtered in VM by current time for scheduled

    fun observeLiveMessages(chatId: String, nowMillis: Long): Flow<List<MessageEntity>> =
        messageDao.observeChatMessages(chatId, nowMillis)

    fun observeScheduledMessages(chatId: String, nowMillis: Long): Flow<List<MessageEntity>> =
        messageDao.observeScheduledMessages(chatId, nowMillis)

    fun observePinnedMessage(chatId: String): Flow<MessageEntity?> = messageDao.observePinnedMessage(chatId)
    fun observeMediaMessages(): Flow<List<MessageEntity>> = messageDao.observeMediaMessages()
    fun searchMessages(userId: String, query: String): Flow<List<MessageEntity>> = messageDao.searchMessages(userId, query)
    fun searchPublicChats(query: String): Flow<List<ChatEntity>> = chatDao.searchPublicChats(query)
    fun observeAllUsers(): Flow<List<UserEntity>> = userDao.observeAllUsers()
    fun searchUsers(query: String, excludeUserId: String): Flow<List<UserEntity>> = userDao.searchUsers(query, excludeUserId)
    fun observeContactRelations(userId: String): Flow<List<ContactRelationEntity>> = contactDao.observeRelations(userId)
    fun observeAllReports(): Flow<List<ReportEntity>> = reportDao.observeAllReports()
    fun observeCalls(userId: String): Flow<List<CallLogEntity>> = callLogDao.observeCalls(userId)
    fun observeTotalMessageCount(): Flow<Int> = messageDao.observeTotalMessageCount()
    fun observeTotalMediaBytes(): Flow<Long> = messageDao.observeTotalMediaBytes()

    suspend fun getOrCreatePrivateChat(currentUserId: String, peerUser: UserEntity): ChatEntity {
        chatDao.findPrivateChat(currentUserId, peerUser.id)?.let { return it }
        val now = System.currentTimeMillis()
        val chat = ChatEntity(
            id = "chat_priv_${UUID.randomUUID().toString().take(8)}",
            title = peerUser.fullName,
            type = ChatType.PRIVATE.id,
            description = peerUser.bio,
            avatarColorHex = peerUser.avatarColorHex,
            avatarUri = peerUser.avatarUri,
            ownerId = currentUserId,
            peerUserId = peerUser.id,
            lastMessagePreview = "گفتگو آغاز شد",
            lastMessageTime = now,
            createdAt = now
        )
        chatDao.upsertChat(chat)
        memberDao.upsertMember(ChatMemberEntity(chat.id, currentUserId, MemberRole.OWNER.id, now))
        memberDao.upsertMember(ChatMemberEntity(chat.id, peerUser.id, MemberRole.MEMBER.id, now))
        return chat
    }

    suspend fun createGroupOrChannel(
        ownerId: String,
        title: String,
        description: String,
        isChannel: Boolean,
        isPublic: Boolean,
        memberIds: List<String>
    ): Result<ChatEntity> {
        val cleanTitle = title.trim()
        if (cleanTitle.length < 2) {
            return Result.failure(IllegalArgumentException("نام گروه یا کانال باید حداقل ۲ حرف باشد"))
        }
        val now = System.currentTimeMillis()
        val type = if (isChannel) ChatType.CHANNEL else ChatType.GROUP
        val slug = UUID.randomUUID().toString().take(6)
        val chat = ChatEntity(
            id = "chat_${type.id.lowercase()}_$slug",
            title = cleanTitle,
            type = type.id,
            description = description.trim(),
            avatarColorHex = if (isChannel) 0xFF0C5A63 else 0xFF2C4BA0,
            ownerId = ownerId,
            isPublic = isPublic,
            inviteLink = if (isPublic) "https://rasa.ir/join/$slug" else "https://rasa.ir/invite/priv_$slug",
            lastMessagePreview = "${type.labelFa} ساخته شد",
            lastMessageTime = now,
            createdAt = now
        )
        chatDao.upsertChat(chat)
        memberDao.upsertMember(ChatMemberEntity(chat.id, ownerId, MemberRole.OWNER.id, now))
        memberIds.distinct().filter { it != ownerId }.forEach { uid ->
            memberDao.upsertMember(ChatMemberEntity(chat.id, uid, MemberRole.MEMBER.id, now))
        }
        return Result.success(chat)
    }

    suspend fun joinPublicChat(chatId: String, userId: String) {
        memberDao.upsertMember(ChatMemberEntity(chatId, userId, MemberRole.MEMBER.id, System.currentTimeMillis()))
    }

    suspend fun sendMessage(
        chatId: String,
        sender: UserEntity,
        text: String,
        type: MessageType = MessageType.TEXT,
        mediaUri: String? = null,
        mediaName: String? = null,
        mediaMime: String? = null,
        mediaSizeBytes: Long = 0L,
        voiceDurationSec: Int = 0,
        replyTo: MessageEntity? = null,
        forwardedFromName: String? = null,
        scheduledForMillis: Long? = null,
        locationLat: Double? = null,
        locationLng: Double? = null,
        locationLabel: String? = null,
        pollQuestion: String? = null,
        pollOptions: List<String> = emptyList(),
        isOffline: Boolean
    ): MessageEntity {
        val now = System.currentTimeMillis()
        val status = if (isOffline) MessageStatus.QUEUED else MessageStatus.SENT
        val extractedUrl = Regex("https?://\\S+").find(text)?.value
        val pollOptionsJson = if (type == MessageType.POLL && pollOptions.isNotEmpty()) {
            JsonCodec.encodePollOptions(
                pollOptions.mapIndexed { index, opt -> PollOption("opt_${index + 1}", opt, emptyList()) }
            )
        } else "[]"

        val msg = MessageEntity(
            id = "msg_${UUID.randomUUID().toString().take(10)}",
            chatId = chatId,
            senderId = sender.id,
            senderName = sender.fullName,
            type = type.id,
            text = text,
            mediaUri = mediaUri,
            mediaName = mediaName,
            mediaMime = mediaMime,
            mediaSizeBytes = mediaSizeBytes,
            voiceDurationSec = voiceDurationSec,
            replyToMessageId = replyTo?.id,
            replyPreview = replyTo?.text?.take(70),
            forwardedFromName = forwardedFromName,
            status = status.id,
            scheduledForMillis = scheduledForMillis,
            linkUrl = extractedUrl,
            linkTitle = extractedUrl?.let { "پیش‌نمایش پیوند وب" },
            linkSubtitle = extractedUrl,
            locationLat = locationLat,
            locationLng = locationLng,
            locationLabel = locationLabel,
            pollQuestion = pollQuestion,
            pollOptionsJson = pollOptionsJson,
            createdAt = now
        )
        messageDao.upsertMessage(msg)

        if (scheduledForMillis == null) {
            val preview = when (type) {
                MessageType.IMAGE -> "تصویر${if (text.isNotBlank()) ": $text" else ""}"
                MessageType.VIDEO -> "ویدئو"
                MessageType.FILE -> "فایل: ${mediaName ?: "سند"}"
                MessageType.VOICE -> "پیام صوتی (${voiceDurationSec} ثانیه)"
                MessageType.POLL -> "نظرسنجی: ${pollQuestion ?: text}"
                MessageType.LOCATION -> "موقعیت مکانی: ${locationLabel ?: "نقشه"}"
                MessageType.CALL_EVENT -> text
                MessageType.TEXT -> text
            }
            chatDao.updateLastMessage(chatId, preview, now, unreadDelta = 0)
        }
        return msg
    }

    suspend fun flushQueuedAndScheduledMessages(isOnline: Boolean): Int {
        val now = System.currentTimeMillis()
        var released = 0
        val dueScheduled = messageDao.getDueScheduledMessages(now)
        dueScheduled.forEach { msg ->
            messageDao.releaseScheduledMessage(msg.id, now)
            chatDao.updateLastMessage(msg.chatId, msg.text.ifBlank { "پیام زمان‌بندی‌شده" }, now, unreadDelta = 0)
            released++
        }
        if (isOnline) {
            val queued = messageDao.getQueuedMessages()
            queued.forEach { msg ->
                messageDao.updateStatus(msg.id, MessageStatus.DELIVERED.id)
                released++
            }
        }
        return released
    }

    suspend fun markMessageDeliveredAndRead(messageId: String) {
        messageDao.updateStatus(messageId, MessageStatus.READ.id)
    }

    suspend fun markChatRead(chatId: String, readerId: String) {
        chatDao.markChatRead(chatId)
        messageDao.markIncomingRead(chatId, readerId)
    }

    suspend fun editMessage(messageId: String, newText: String) {
        if (newText.isBlank()) return
        messageDao.editMessage(messageId, newText.trim())
    }

    suspend fun deleteMessage(messageId: String) {
        messageDao.softDeleteMessage(messageId)
    }

    suspend fun togglePinMessage(chatId: String, message: MessageEntity) {
        val newPin = !message.isPinned
        messageDao.setPinned(message.id, newPin)
        chatDao.setPinnedMessage(chatId, if (newPin) message.id else null)
    }

    suspend fun toggleReaction(message: MessageEntity, emoji: String, userId: String) {
        val map = JsonCodec.parseReactions(message.reactionsJson).toMutableMap()
        val currentUsers = map[emoji]?.toMutableList() ?: mutableListOf()
        if (currentUsers.contains(userId)) currentUsers.remove(userId) else currentUsers.add(userId)
        if (currentUsers.isEmpty()) map.remove(emoji) else map[emoji] = currentUsers
        messageDao.updateReactions(message.id, JsonCodec.encodeReactions(map))
    }

    suspend fun votePoll(message: MessageEntity, optionId: String, userId: String) {
        val options = JsonCodec.parsePollOptions(message.pollOptionsJson).map { opt ->
            val cleaned = opt.voterIds.filterNot { it == userId }
            if (opt.id == optionId) {
                opt.copy(voterIds = if (opt.voterIds.contains(userId)) cleaned else cleaned + userId)
            } else {
                opt.copy(voterIds = cleaned)
            }
        }
        messageDao.updatePollOptions(message.id, JsonCodec.encodePollOptions(options))
    }

    suspend fun toggleMute(chatId: String, muted: Boolean) = chatDao.setMuted(chatId, muted)
    suspend fun toggleArchive(chatId: String, archived: Boolean) = chatDao.setArchived(chatId, archived)
    suspend fun updateChatInfo(chatId: String, title: String, description: String, avatarUri: String?) =
        chatDao.updateChatInfo(chatId, title.trim(), description.trim(), avatarUri)

    suspend fun addMember(chatId: String, userId: String) =
        memberDao.upsertMember(ChatMemberEntity(chatId, userId, MemberRole.MEMBER.id))

    suspend fun removeMember(chatId: String, userId: String) =
        memberDao.removeMember(chatId, userId)

    suspend fun setMemberRole(chatId: String, userId: String, role: MemberRole) =
        memberDao.updateRole(chatId, userId, role.id)

    suspend fun sendFriendRequest(ownerId: String, targetId: String) {
        val now = System.currentTimeMillis()
        contactDao.upsertRelation(ContactRelationEntity(ownerId, targetId, ContactStatus.PENDING_OUT.id, now))
        contactDao.upsertRelation(ContactRelationEntity(targetId, ownerId, ContactStatus.PENDING_IN.id, now))
    }

    suspend fun acceptFriendRequest(ownerId: String, targetId: String) {
        val now = System.currentTimeMillis()
        contactDao.upsertRelation(ContactRelationEntity(ownerId, targetId, ContactStatus.FRIEND.id, now))
        contactDao.upsertRelation(ContactRelationEntity(targetId, ownerId, ContactStatus.FRIEND.id, now))
    }

    suspend fun removeOrDeclineFriend(ownerId: String, targetId: String) {
        contactDao.deleteRelation(ownerId, targetId)
        contactDao.deleteRelation(targetId, ownerId)
    }

    suspend fun blockUser(ownerId: String, targetId: String) {
        contactDao.upsertRelation(
            ContactRelationEntity(ownerId, targetId, ContactStatus.BLOCKED.id, System.currentTimeMillis())
        )
    }

    suspend fun unblockUser(ownerId: String, targetId: String) {
        contactDao.deleteRelation(ownerId, targetId)
    }

    suspend fun submitReport(
        reporterId: String,
        targetUserId: String?,
        targetChatId: String?,
        targetTitle: String,
        reason: String,
        details: String
    ) {
        reportDao.insertReport(
            ReportEntity(
                id = "rep_${UUID.randomUUID().toString().take(8)}",
                reporterId = reporterId,
                targetUserId = targetUserId,
                targetChatId = targetChatId,
                targetTitle = targetTitle,
                reason = reason,
                details = details.trim(),
                status = "OPEN",
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun logCall(userId: String, chatId: String, peerName: String, callType: String, durationSec: Int) {
        callLogDao.insertCall(
            CallLogEntity(
                id = "call_${UUID.randomUUID().toString().take(8)}",
                userId = userId,
                chatId = chatId,
                peerName = peerName,
                callType = callType,
                direction = "OUTGOING",
                durationSec = durationSec,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    // Admin actions
    suspend fun adminSetUserBlocked(user: UserEntity, blocked: Boolean) {
        userDao.updateUser(user.copy(isBlockedBySystem = blocked))
    }

    suspend fun adminToggleVerified(user: UserEntity) {
        userDao.updateUser(user.copy(isVerified = !user.isVerified))
    }

    suspend fun adminToggleAdmin(user: UserEntity) {
        userDao.updateUser(user.copy(isAdmin = !user.isAdmin))
    }

    suspend fun adminResolveReport(reportId: String, status: String) {
        reportDao.updateReportStatus(reportId, status)
    }

    suspend fun adminDeleteChat(chatId: String) {
        chatDao.deleteChat(chatId)
    }
}
