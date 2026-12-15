package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.security.SecurityUtils

@Database(
    entities = [
        UserEntity::class,
        SessionEntity::class,
        ChatEntity::class,
        ChatMemberEntity::class,
        MessageEntity::class,
        ContactRelationEntity::class,
        ReportEntity::class,
        CallLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class RasaDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun sessionDao(): SessionDao
    abstract fun chatDao(): ChatDao
    abstract fun chatMemberDao(): ChatMemberDao
    abstract fun messageDao(): MessageDao
    abstract fun contactDao(): ContactDao
    abstract fun reportDao(): ReportDao
    abstract fun callLogDao(): CallLogDao

    companion object {
        @Volatile
        private var INSTANCE: RasaDatabase? = null

        fun getInstance(context: Context): RasaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RasaDatabase::class.java,
                    "rasa_messenger.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

object DatabaseSeeder {
    suspend fun seedIfEmpty(db: RasaDatabase) {
        if (db.userDao().getUserById("user_admin") != null) return

        val now = System.currentTimeMillis()
        val adminSalt = SecurityUtils.generateSalt()
        val demoSalt = SecurityUtils.generateSalt()
        val peerSalt = SecurityUtils.generateSalt()

        val admin = UserEntity(
            id = "user_admin",
            fullName = "سارا راد (مدیر کل)",
            username = "sara_admin",
            email = "admin@rasa.ir",
            phone = "09120000001",
            bio = "مدیر فنی و امنیت پیام‌رسان رسا",
            passwordHash = SecurityUtils.hashPassword("123456", adminSalt),
            salt = adminSalt,
            avatarColorHex = 0xFF0C5A63,
            isAdmin = true,
            isVerified = true,
            isOnline = true,
            lastSeenMillis = now
        )
        val ali = UserEntity(
            id = "user_ali",
            fullName = "علی کریمی",
            username = "ali_karimi",
            email = "ali@rasa.ir",
            phone = "09121112233",
            bio = "طراح رابط کاربری و توسعه‌دهنده موبایل",
            passwordHash = SecurityUtils.hashPassword("123456", demoSalt),
            salt = demoSalt,
            avatarColorHex = 0xFF2C4BA0,
            isAdmin = false,
            isVerified = true,
            isOnline = true,
            lastSeenMillis = now
        )
        val mina = UserEntity(
            id = "user_mina",
            fullName = "مینا فرهادی",
            username = "mina_farhadi",
            email = "mina@rasa.ir",
            phone = "09123334455",
            bio = "عکاس و تولیدکننده محتوای دیجیتال",
            passwordHash = SecurityUtils.hashPassword("123456", peerSalt),
            salt = peerSalt,
            avatarColorHex = 0xFFB84735,
            isAdmin = false,
            isVerified = true,
            isOnline = false,
            lastSeenMillis = now - 15 * 60_000L
        )
        val reza = UserEntity(
            id = "user_reza",
            fullName = "رضا محمدی",
            username = "reza_m",
            email = "reza@rasa.ir",
            phone = "09127778899",
            bio = "مهندس شبکه و امنیت اطلاعات",
            passwordHash = SecurityUtils.hashPassword("123456", peerSalt),
            salt = peerSalt,
            avatarColorHex = 0xFF0F6B52,
            isAdmin = false,
            isVerified = false,
            isOnline = true,
            lastSeenMillis = now
        )

        listOf(admin, ali, mina, reza).forEach { db.userDao().upsertUser(it) }

        // Seed public community group & channel so newly registered users can also discover & join them
        val techGroup = ChatEntity(
            id = "chat_group_tech",
            title = "گروه برنامه‌نویسان رسا",
            type = ChatType.GROUP.id,
            description = "تبادل نظر درباره توسعه اندروید، کاتلین و طراحی مدرن UI",
            avatarColorHex = 0xFF2C4BA0,
            ownerId = admin.id,
            isPublic = true,
            inviteLink = "https://rasa.ir/join/devs_group",
            lastMessagePreview = "علی کریمی: نسخه جدید رابط کاربری فوق‌العاده شده!",
            lastMessageTime = now - 8 * 60_000L,
            unreadCount = 2,
            createdAt = now - 86_400_000L
        )
        val newsChannel = ChatEntity(
            id = "chat_channel_news",
            title = "کانال رسمی اخبار رسا",
            type = ChatType.CHANNEL.id,
            description = "اطلاعیه‌های به‌روزرسانی، نکات امنیتی و قابلیت‌های تازه پیام‌رسان رسا",
            avatarColorHex = 0xFF0C5A63,
            ownerId = admin.id,
            isPublic = true,
            inviteLink = "https://rasa.ir/c/rasa_official",
            lastMessagePreview = "رمزنگاری سرتاسری و ارسال زمان‌بندی‌شده پیام فعال شد.",
            lastMessageTime = now - 25 * 60_000L,
            unreadCount = 1,
            createdAt = now - 172_800_000L
        )
        val privateAdminAli = ChatEntity(
            id = "chat_priv_admin_ali",
            title = ali.fullName,
            type = ChatType.PRIVATE.id,
            avatarColorHex = ali.avatarColorHex,
            ownerId = admin.id,
            peerUserId = ali.id,
            lastMessagePreview = "سلام! فایل طراحی نهایی رو برات فرستادم.",
            lastMessageTime = now - 3 * 60_000L,
            unreadCount = 1,
            createdAt = now - 50_000_000L
        )
        val savedAdmin = ChatEntity(
            id = "chat_saved_user_admin",
            title = "پیام‌های ذخیره‌شده",
            type = ChatType.SAVED.id,
            description = "فضای امن یادداشت‌ها و فایل‌های شخصی شما",
            avatarColorHex = 0xFF0F6B52,
            ownerId = admin.id,
            lastMessagePreview = "چک‌لیست انتشار نسخه ۱.۰",
            lastMessageTime = now - 40 * 60_000L,
            createdAt = now - 100_000_000L
        )

        listOf(techGroup, newsChannel, privateAdminAli, savedAdmin).forEach { db.chatDao().upsertChat(it) }

        listOf(
            ChatMemberEntity(techGroup.id, admin.id, MemberRole.OWNER.id),
            ChatMemberEntity(techGroup.id, ali.id, MemberRole.ADMIN.id),
            ChatMemberEntity(techGroup.id, mina.id, MemberRole.MEMBER.id),
            ChatMemberEntity(techGroup.id, reza.id, MemberRole.MEMBER.id),
            ChatMemberEntity(newsChannel.id, admin.id, MemberRole.OWNER.id),
            ChatMemberEntity(newsChannel.id, ali.id, MemberRole.MEMBER.id),
            ChatMemberEntity(newsChannel.id, mina.id, MemberRole.MEMBER.id),
            ChatMemberEntity(privateAdminAli.id, admin.id, MemberRole.OWNER.id),
            ChatMemberEntity(privateAdminAli.id, ali.id, MemberRole.MEMBER.id),
            ChatMemberEntity(savedAdmin.id, admin.id, MemberRole.OWNER.id)
        ).forEach { db.chatMemberDao().upsertMember(it) }

        val pollJson = JsonCodec.encodePollOptions(
            listOf(
                PollOption("opt_1", "حالت تاریک فیروزه‌ای", listOf(ali.id, admin.id)),
                PollOption("opt_2", "حالت روشن مینیمال", listOf(mina.id)),
                PollOption("opt_3", "تم لاجوردی مدرن", listOf())
            )
        )

        val starterMessages = listOf(
            MessageEntity(
                id = "msg_1",
                chatId = privateAdminAli.id,
                senderId = admin.id,
                senderName = admin.fullName,
                text = "سلام علی جان، وضعیت طراحی بخش گفتگو چطور پیش میره؟",
                status = MessageStatus.READ.id,
                createdAt = now - 12 * 60_000L
            ),
            MessageEntity(
                id = "msg_2",
                chatId = privateAdminAli.id,
                senderId = ali.id,
                senderName = ali.fullName,
                text = "سلام! عالیه، فونت وزیرمتن و چیدمان راست‌چین با تم جدید کاملاً هماهنگ شده.",
                replyToMessageId = "msg_1",
                replyPreview = "سلام علی جان، وضعیت طراحی بخش گفتگو چطور پیش میره؟",
                reactionsJson = JsonCodec.encodeReactions(mapOf("❤️" to listOf(admin.id), "🔥" to listOf(ali.id))),
                status = MessageStatus.READ.id,
                createdAt = now - 6 * 60_000L
            ),
            MessageEntity(
                id = "msg_3",
                chatId = privateAdminAli.id,
                senderId = ali.id,
                senderName = ali.fullName,
                text = "سلام! فایل طراحی نهایی رو برات فرستادم. لینک پیش‌نمایش: https://rasa.ir/design-system",
                linkUrl = "https://rasa.ir/design-system",
                linkTitle = "سیستم طراحی پیام‌رسان رسا",
                linkSubtitle = "مستندات رابط کاربری، پالت رنگی و آیکون‌های اختصاصی",
                status = MessageStatus.DELIVERED.id,
                createdAt = now - 3 * 60_000L
            ),
            MessageEntity(
                id = "msg_4",
                chatId = techGroup.id,
                senderId = admin.id,
                senderName = admin.fullName,
                type = MessageType.POLL.id,
                text = "نظرسنجی تیم: کدام پالت رنگی را برای پیش‌فرض پیشنهاد می‌کنید؟",
                pollQuestion = "کدام پالت رنگی را بیشتر می‌پسندید؟",
                pollOptionsJson = pollJson,
                isPinned = true,
                status = MessageStatus.READ.id,
                createdAt = now - 20 * 60_000L
            ),
            MessageEntity(
                id = "msg_5",
                chatId = techGroup.id,
                senderId = ali.id,
                senderName = ali.fullName,
                text = "نسخه جدید رابط کاربری فوق‌العاده شده!",
                status = MessageStatus.READ.id,
                createdAt = now - 8 * 60_000L
            ),
            MessageEntity(
                id = "msg_6",
                chatId = newsChannel.id,
                senderId = admin.id,
                senderName = admin.fullName,
                text = "به کانال رسمی پیام‌رسان رسا خوش آمدید! رمزنگاری سرتاسری، ارسال پیام زمان‌بندی‌شده، نظرسنجی و مدیریت مصرف اینترنت اکنون در دسترس است.",
                isPinned = true,
                status = MessageStatus.READ.id,
                createdAt = now - 25 * 60_000L
            ),
            MessageEntity(
                id = "msg_7",
                chatId = savedAdmin.id,
                senderId = admin.id,
                senderName = admin.fullName,
                text = "چک‌لیست انتشار نسخه ۱.۰:\n• تست امنیت و رمزنگاری\n• بررسی عملکرد آفلاین\n• بهینه‌سازی مصرف دیتا",
                status = MessageStatus.READ.id,
                createdAt = now - 40 * 60_000L
            )
        )
        starterMessages.forEach { db.messageDao().upsertMessage(it) }
        db.chatDao().setPinnedMessage(techGroup.id, "msg_4")
        db.chatDao().setPinnedMessage(newsChannel.id, "msg_6")

        // Seed friend relations
        listOf(
            ContactRelationEntity(admin.id, ali.id, ContactStatus.FRIEND.id, now),
            ContactRelationEntity(ali.id, admin.id, ContactStatus.FRIEND.id, now),
            ContactRelationEntity(admin.id, mina.id, ContactStatus.PENDING_IN.id, now),
            ContactRelationEntity(mina.id, admin.id, ContactStatus.PENDING_OUT.id, now)
        ).forEach { db.contactDao().upsertRelation(it) }

        // Seed sample abuse report for Admin Panel
        db.reportDao().insertReport(
            ReportEntity(
                id = "rep_1",
                reporterId = ali.id,
                targetUserId = reza.id,
                targetChatId = null,
                targetTitle = "رضا محمدی (@reza_m)",
                reason = "ارسال پیام تبلیغاتی ناخواسته",
                details = "کاربر لینک‌های تکراری در گروه ارسال کرده است.",
                status = "OPEN",
                createdAt = now - 30 * 60_000L
            )
        )

        // Seed sample call logs
        listOf(
            CallLogEntity("call_1", admin.id, privateAdminAli.id, ali.fullName, "VIDEO", "OUTGOING", 245, now - 3600_000L),
            CallLogEntity("call_2", admin.id, techGroup.id, techGroup.title, "GROUP", "INCOMING", 920, now - 7200_000L)
        ).forEach { db.callLogDao().insertCall(it) }
    }
}
