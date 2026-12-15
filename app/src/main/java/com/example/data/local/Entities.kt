package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.json.JSONArray
import org.json.JSONObject

enum class ProfileVisibility(val id: String, val labelFa: String) {
    EVERYONE("EVERYONE", "همه کاربران"),
    CONTACTS("CONTACTS", "فقط مخاطبان"),
    NOBODY("NOBODY", "هیچ‌کس");

    companion object {
        fun fromId(id: String): ProfileVisibility = entries.firstOrNull { it.id == id } ?: EVERYONE
    }
}

enum class ChatType(val id: String, val labelFa: String) {
    PRIVATE("PRIVATE", "گفتگوی خصوصی"),
    GROUP("GROUP", "گروه"),
    CHANNEL("CHANNEL", "کانال"),
    SAVED("SAVED", "پیام‌های ذخیره‌شده");

    companion object {
        fun fromId(id: String): ChatType = entries.firstOrNull { it.id == id } ?: PRIVATE
    }
}

enum class MemberRole(val id: String, val labelFa: String) {
    OWNER("OWNER", "مالک"),
    ADMIN("ADMIN", "مدیر"),
    MEMBER("MEMBER", "عضو");

    companion object {
        fun fromId(id: String): MemberRole = entries.firstOrNull { it.id == id } ?: MEMBER
    }
}

enum class MessageType(val id: String) {
    TEXT("TEXT"),
    IMAGE("IMAGE"),
    VIDEO("VIDEO"),
    FILE("FILE"),
    VOICE("VOICE"),
    POLL("POLL"),
    LOCATION("LOCATION"),
    CALL_EVENT("CALL_EVENT");

    companion object {
        fun fromId(id: String): MessageType = entries.firstOrNull { it.id == id } ?: TEXT
    }
}

enum class MessageStatus(val id: String) {
    QUEUED("QUEUED"),
    SENT("SENT"),
    DELIVERED("DELIVERED"),
    READ("READ");

    companion object {
        fun fromId(id: String): MessageStatus = entries.firstOrNull { it.id == id } ?: SENT
    }
}

enum class ContactStatus(val id: String) {
    FRIEND("FRIEND"),
    PENDING_OUT("PENDING_OUT"),
    PENDING_IN("PENDING_IN"),
    BLOCKED("BLOCKED");

    companion object {
        fun fromId(id: String): ContactStatus = entries.firstOrNull { it.id == id } ?: FRIEND
    }
}

data class PollOption(
    val id: String,
    val text: String,
    val voterIds: List<String>
)

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val fullName: String,
    val username: String,
    val email: String?,
    val phone: String?,
    val bio: String = "",
    val passwordHash: String,
    val salt: String,
    val avatarUri: String? = null,
    val avatarColorHex: Long = 0xFF0C5A63,
    val isAdmin: Boolean = false,
    val isVerified: Boolean = true,
    val isBlockedBySystem: Boolean = false,
    val isOnline: Boolean = true,
    val lastSeenMillis: Long = System.currentTimeMillis(),
    val profileVisibility: String = ProfileVisibility.EVERYONE.id,
    val hideOnlineStatus: Boolean = false,
    val twoFactorEnabled: Boolean = false,
    val twoFactorPin: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val deviceName: String,
    val platform: String,
    val ipLabel: String,
    val isCurrent: Boolean,
    val lastActiveMillis: Long,
    val createdAt: Long
)

@Entity(tableName = "chats")
data class ChatEntity(
    @PrimaryKey val id: String,
    val title: String,
    val type: String,
    val description: String = "",
    val avatarColorHex: Long = 0xFF0C5A63,
    val avatarUri: String? = null,
    val ownerId: String,
    val peerUserId: String? = null,
    val isPublic: Boolean = false,
    val inviteLink: String = "",
    val isMuted: Boolean = false,
    val isArchived: Boolean = false,
    val unreadCount: Int = 0,
    val lastMessagePreview: String = "",
    val lastMessageTime: Long = System.currentTimeMillis(),
    val pinnedMessageId: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "chat_members", primaryKeys = ["chatId", "userId"])
data class ChatMemberEntity(
    val chatId: String,
    val userId: String,
    val role: String = MemberRole.MEMBER.id,
    val joinedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey val id: String,
    val chatId: String,
    val senderId: String,
    val senderName: String,
    val type: String = MessageType.TEXT.id,
    val text: String = "",
    val mediaUri: String? = null,
    val mediaName: String? = null,
    val mediaMime: String? = null,
    val mediaSizeBytes: Long = 0L,
    val voiceDurationSec: Int = 0,
    val replyToMessageId: String? = null,
    val replyPreview: String? = null,
    val forwardedFromName: String? = null,
    val reactionsJson: String = "{}",
    val status: String = MessageStatus.SENT.id,
    val isEdited: Boolean = false,
    val isDeleted: Boolean = false,
    val isPinned: Boolean = false,
    val scheduledForMillis: Long? = null,
    val linkUrl: String? = null,
    val linkTitle: String? = null,
    val linkSubtitle: String? = null,
    val locationLat: Double? = null,
    val locationLng: Double? = null,
    val locationLabel: String? = null,
    val pollQuestion: String? = null,
    val pollOptionsJson: String = "[]",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "contact_relations", primaryKeys = ["ownerUserId", "targetUserId"])
data class ContactRelationEntity(
    val ownerUserId: String,
    val targetUserId: String,
    val status: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reports")
data class ReportEntity(
    @PrimaryKey val id: String,
    val reporterId: String,
    val targetUserId: String?,
    val targetChatId: String?,
    val targetTitle: String,
    val reason: String,
    val details: String,
    val status: String = "OPEN",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "call_logs")
data class CallLogEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val chatId: String,
    val peerName: String,
    val callType: String,
    val direction: String,
    val durationSec: Int,
    val createdAt: Long = System.currentTimeMillis()
)

object JsonCodec {
    fun parseReactions(json: String): Map<String, List<String>> {
        if (json.isBlank() || json == "{}") return emptyMap()
        return runCatching {
            val obj = JSONObject(json)
            val result = mutableMapOf<String, List<String>>()
            obj.keys().forEach { key ->
                val arr = obj.getJSONArray(key)
                val list = buildList {
                    for (i in 0 until arr.length()) add(arr.getString(i))
                }
                if (list.isNotEmpty()) result[key] = list
            }
            result
        }.getOrDefault(emptyMap())
    }

    fun encodeReactions(map: Map<String, List<String>>): String {
        val obj = JSONObject()
        map.forEach { (emoji, users) ->
            if (users.isNotEmpty()) {
                obj.put(emoji, JSONArray(users))
            }
        }
        return obj.toString()
    }

    fun parsePollOptions(json: String): List<PollOption> {
        if (json.isBlank() || json == "[]") return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val votersArr = obj.optJSONArray("voters") ?: JSONArray()
                    val voters = buildList {
                        for (j in 0 until votersArr.length()) add(votersArr.getString(j))
                    }
                    add(
                        PollOption(
                            id = obj.getString("id"),
                            text = obj.getString("text"),
                            voterIds = voters
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodePollOptions(options: List<PollOption>): String {
        val arr = JSONArray()
        options.forEach { opt ->
            val obj = JSONObject()
            obj.put("id", opt.id)
            obj.put("text", opt.text)
            obj.put("voters", JSONArray(opt.voterIds))
            arr.put(obj)
        }
        return arr.toString()
    }
}
