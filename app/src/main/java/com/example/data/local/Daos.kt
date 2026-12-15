package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    fun observeUser(id: String): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: String): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(username) = LOWER(:username) LIMIT 1")
    suspend fun getUserByUsername(username: String): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:identifier) OR LOWER(username) = LOWER(:identifier) OR phone = :identifier LIMIT 1")
    suspend fun findUserForLogin(identifier: String): UserEntity?

    @Query("SELECT * FROM users ORDER BY isOnline DESC, fullName ASC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE (LOWER(username) LIKE '%' || LOWER(:query) || '%' OR LOWER(fullName) LIKE '%' || LOWER(:query) || '%') AND id != :excludeUserId")
    fun searchUsers(query: String, excludeUserId: String): Flow<List<UserEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUser(user: UserEntity)

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("DELETE FROM users WHERE id = :userId")
    suspend fun deleteUser(userId: String)
}

@Dao
interface SessionDao {
    @Query("SELECT * FROM sessions WHERE userId = :userId ORDER BY isCurrent DESC, lastActiveMillis DESC")
    fun observeSessions(userId: String): Flow<List<SessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: SessionEntity)

    @Query("DELETE FROM sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: String)

    @Query("DELETE FROM sessions WHERE userId = :userId AND isCurrent = 0")
    suspend fun terminateOtherSessions(userId: String)
}

@Dao
interface ChatDao {
    @Query("""
        SELECT c.* FROM chats c
        INNER JOIN chat_members m ON c.id = m.chatId
        WHERE m.userId = :userId
        ORDER BY (c.type = 'SAVED') DESC, c.lastMessageTime DESC
    """)
    fun observeUserChats(userId: String): Flow<List<ChatEntity>>

    @Query("SELECT * FROM chats ORDER BY lastMessageTime DESC")
    fun observeAllChatsAdmin(): Flow<List<ChatEntity>>

    @Query("SELECT * FROM chats WHERE id = :chatId LIMIT 1")
    fun observeChat(chatId: String): Flow<ChatEntity?>

    @Query("SELECT * FROM chats WHERE id = :chatId LIMIT 1")
    suspend fun getChatById(chatId: String): ChatEntity?

    @Query("SELECT * FROM chats WHERE type = 'PRIVATE' AND ((ownerId = :userA AND peerUserId = :userB) OR (ownerId = :userB AND peerUserId = :userA)) LIMIT 1")
    suspend fun findPrivateChat(userA: String, userB: String): ChatEntity?

    @Query("SELECT * FROM chats WHERE type = 'SAVED' AND ownerId = :userId LIMIT 1")
    suspend fun findSavedChat(userId: String): ChatEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChat(chat: ChatEntity)

    @Query("UPDATE chats SET isMuted = :muted WHERE id = :chatId")
    suspend fun setMuted(chatId: String, muted: Boolean)

    @Query("UPDATE chats SET isArchived = :archived WHERE id = :chatId")
    suspend fun setArchived(chatId: String, archived: Boolean)

    @Query("UPDATE chats SET unreadCount = 0 WHERE id = :chatId")
    suspend fun markChatRead(chatId: String)

    @Query("UPDATE chats SET pinnedMessageId = :messageId WHERE id = :chatId")
    suspend fun setPinnedMessage(chatId: String, messageId: String?)

    @Query("UPDATE chats SET lastMessagePreview = :preview, lastMessageTime = :time, unreadCount = unreadCount + :unreadDelta WHERE id = :chatId")
    suspend fun updateLastMessage(chatId: String, preview: String, time: Long, unreadDelta: Int)

    @Query("UPDATE chats SET title = :title, description = :description, avatarUri = :avatarUri WHERE id = :chatId")
    suspend fun updateChatInfo(chatId: String, title: String, description: String, avatarUri: String?)

    @Query("SELECT * FROM chats WHERE isPublic = 1 AND (LOWER(title) LIKE '%' || LOWER(:query) || '%' OR LOWER(description) LIKE '%' || LOWER(:query) || '%')")
    fun searchPublicChats(query: String): Flow<List<ChatEntity>>

    @Query("DELETE FROM chats WHERE id = :chatId")
    suspend fun deleteChat(chatId: String)
}

@Dao
interface ChatMemberDao {
    @Query("SELECT * FROM chat_members WHERE chatId = :chatId")
    fun observeMembers(chatId: String): Flow<List<ChatMemberEntity>>

    @Query("SELECT * FROM chat_members WHERE chatId = :chatId")
    suspend fun getMembersOnce(chatId: String): List<ChatMemberEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMember(member: ChatMemberEntity)

    @Query("UPDATE chat_members SET role = :role WHERE chatId = :chatId AND userId = :userId")
    suspend fun updateRole(chatId: String, userId: String, role: String)

    @Query("DELETE FROM chat_members WHERE chatId = :chatId AND userId = :userId")
    suspend fun removeMember(chatId: String, userId: String)
}

@Dao
interface MessageDao {
    @Query("""
        SELECT * FROM messages
        WHERE chatId = :chatId AND (scheduledForMillis IS NULL OR scheduledForMillis <= :nowMillis)
        ORDER BY createdAt ASC
    """)
    fun observeChatMessages(chatId: String, nowMillis: Long): Flow<List<MessageEntity>>

    @Query("""
        SELECT * FROM messages
        WHERE chatId = :chatId AND scheduledForMillis IS NOT NULL AND scheduledForMillis > :nowMillis
        ORDER BY scheduledForMillis ASC
    """)
    fun observeScheduledMessages(chatId: String, nowMillis: Long): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE scheduledForMillis IS NOT NULL AND scheduledForMillis <= :nowMillis")
    suspend fun getDueScheduledMessages(nowMillis: Long): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE status = 'QUEUED' ORDER BY createdAt ASC")
    suspend fun getQueuedMessages(): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE id = :messageId LIMIT 1")
    suspend fun getMessageById(messageId: String): MessageEntity?

    @Query("SELECT * FROM messages WHERE chatId = :chatId AND isPinned = 1 AND isDeleted = 0 ORDER BY createdAt DESC LIMIT 1")
    fun observePinnedMessage(chatId: String): Flow<MessageEntity?>

    @Query("SELECT * FROM messages WHERE mediaUri IS NOT NULL AND isDeleted = 0 ORDER BY createdAt DESC")
    fun observeMediaMessages(): Flow<List<MessageEntity>>

    @Query("""
        SELECT m.* FROM messages m
        INNER JOIN chat_members cm ON m.chatId = cm.chatId
        WHERE cm.userId = :userId AND m.isDeleted = 0 AND LOWER(m.text) LIKE '%' || LOWER(:query) || '%'
        ORDER BY m.createdAt DESC LIMIT 40
    """)
    fun searchMessages(userId: String, query: String): Flow<List<MessageEntity>>

    @Query("SELECT COUNT(*) FROM messages")
    fun observeTotalMessageCount(): Flow<Int>

    @Query("SELECT COALESCE(SUM(mediaSizeBytes), 0) FROM messages WHERE isDeleted = 0")
    fun observeTotalMediaBytes(): Flow<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(message: MessageEntity)

    @Query("UPDATE messages SET text = :newText, isEdited = 1 WHERE id = :messageId")
    suspend fun editMessage(messageId: String, newText: String)

    @Query("UPDATE messages SET isDeleted = 1, text = 'این پیام حذف شد', mediaUri = NULL WHERE id = :messageId")
    suspend fun softDeleteMessage(messageId: String)

    @Query("UPDATE messages SET isPinned = :pinned WHERE id = :messageId")
    suspend fun setPinned(messageId: String, pinned: Boolean)

    @Query("UPDATE messages SET reactionsJson = :reactionsJson WHERE id = :messageId")
    suspend fun updateReactions(messageId: String, reactionsJson: String)

    @Query("UPDATE messages SET pollOptionsJson = :pollOptionsJson WHERE id = :messageId")
    suspend fun updatePollOptions(messageId: String, pollOptionsJson: String)

    @Query("UPDATE messages SET status = :status WHERE id = :messageId")
    suspend fun updateStatus(messageId: String, status: String)

    @Query("UPDATE messages SET scheduledForMillis = NULL, createdAt = :deliveredAt, status = 'SENT' WHERE id = :messageId")
    suspend fun releaseScheduledMessage(messageId: String, deliveredAt: Long)

    @Query("UPDATE messages SET status = 'READ' WHERE chatId = :chatId AND senderId != :readerId AND status != 'QUEUED'")
    suspend fun markIncomingRead(chatId: String, readerId: String)
}

@Dao
interface ContactDao {
    @Query("SELECT * FROM contact_relations WHERE ownerUserId = :userId ORDER BY updatedAt DESC")
    fun observeRelations(userId: String): Flow<List<ContactRelationEntity>>

    @Query("SELECT * FROM contact_relations WHERE ownerUserId = :ownerId AND targetUserId = :targetId LIMIT 1")
    suspend fun getRelation(ownerId: String, targetId: String): ContactRelationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRelation(relation: ContactRelationEntity)

    @Query("DELETE FROM contact_relations WHERE ownerUserId = :ownerId AND targetUserId = :targetId")
    suspend fun deleteRelation(ownerId: String, targetId: String)
}

@Dao
interface ReportDao {
    @Query("SELECT * FROM reports ORDER BY createdAt DESC")
    fun observeAllReports(): Flow<List<ReportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: ReportEntity)

    @Query("UPDATE reports SET status = :status WHERE id = :reportId")
    suspend fun updateReportStatus(reportId: String, status: String)
}

@Dao
interface CallLogDao {
    @Query("SELECT * FROM call_logs WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeCalls(userId: String): Flow<List<CallLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCall(callLog: CallLogEntity)
}
