package com.example.data.repository

import android.os.Build
import com.example.data.local.ChatEntity
import com.example.data.local.ChatMemberEntity
import com.example.data.local.ChatType
import com.example.data.local.MemberRole
import com.example.data.local.MessageEntity
import com.example.data.local.MessageStatus
import com.example.data.local.PreferencesManager
import com.example.data.local.ProfileVisibility
import com.example.data.local.RasaDatabase
import com.example.data.local.SessionEntity
import com.example.data.local.UserEntity
import com.example.data.security.SecurityUtils
import kotlinx.coroutines.flow.Flow
import java.util.UUID

sealed interface LoginOutcome {
    data class Success(val user: UserEntity) : LoginOutcome
    data class NeedsTwoFactor(val user: UserEntity) : LoginOutcome
    data class Failure(val message: String) : LoginOutcome
}

data class PendingSignUp(
    val fullName: String,
    val username: String,
    val email: String?,
    val phone: String?,
    val password: String,
    val verificationCode: String
)

class AuthRepository(
    private val db: RasaDatabase,
    private val prefs: PreferencesManager
) {
    private val userDao = db.userDao()
    private val sessionDao = db.sessionDao()

    fun observeUser(userId: String): Flow<UserEntity?> = userDao.observeUser(userId)

    fun observeSessions(userId: String): Flow<List<SessionEntity>> = sessionDao.observeSessions(userId)

    suspend fun prepareSignUp(
        fullName: String,
        rawUsername: String,
        email: String?,
        phone: String?,
        password: String,
        confirmPassword: String
    ): Result<PendingSignUp> {
        val name = fullName.trim()
        val username = rawUsername.trim().removePrefix("@").lowercase()
        val cleanEmail = email?.trim()?.takeIf { it.isNotBlank() }
        val cleanPhone = phone?.trim()?.takeIf { it.isNotBlank() }

        if (name.length < 2) return Result.failure(IllegalArgumentException("نام و نام خانوادگی باید حداقل ۲ حرف باشد"))
        if (!username.matches(Regex("^[a-z0-9_]{3,24}$"))) {
            return Result.failure(IllegalArgumentException("نام کاربری باید ۳ تا ۲۴ کاراکتر انگلیسی، عدد یا _ باشد"))
        }
        if (cleanEmail == null && cleanPhone == null) {
            return Result.failure(IllegalArgumentException("لطفاً ایمیل یا شماره تلفن معتبر وارد کنید"))
        }
        if (cleanEmail != null && !cleanEmail.contains("@")) {
            return Result.failure(IllegalArgumentException("فرمت ایمیل وارد شده صحیح نیست"))
        }
        if (cleanPhone != null && cleanPhone.length < 10) {
            return Result.failure(IllegalArgumentException("شماره تلفن باید حداقل ۱۰ رقم باشد"))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("رمز عبور باید حداقل ۶ کاراکتر باشد"))
        }
        if (password != confirmPassword) {
            return Result.failure(IllegalArgumentException("رمز عبور و تکرار آن یکسان نیستند"))
        }
        if (userDao.getUserByUsername(username) != null) {
            return Result.failure(IllegalArgumentException("این نام کاربری قبلاً انتخاب شده است"))
        }
        val existingContact = cleanEmail?.let { userDao.findUserForLogin(it) }
            ?: cleanPhone?.let { userDao.findUserForLogin(it) }
        if (existingContact != null) {
            return Result.failure(IllegalArgumentException("حسابی با این ایمیل یا شماره تلفن قبلاً ثبت شده است"))
        }

        val otp = SecurityUtils.generateOtpCode()
        return Result.success(
            PendingSignUp(
                fullName = name,
                username = username,
                email = cleanEmail,
                phone = cleanPhone,
                password = password,
                verificationCode = otp
            )
        )
    }

    suspend fun completeSignUp(pending: PendingSignUp, enteredCode: String): Result<UserEntity> {
        if (enteredCode.trim() != pending.verificationCode) {
            return Result.failure(IllegalArgumentException("کد تأیید واردشده نادرست است"))
        }
        val now = System.currentTimeMillis()
        val salt = SecurityUtils.generateSalt()
        val palette = listOf(0xFF0C5A63, 0xFF0F6B52, 0xFF2C4BA0, 0xFFB84735, 0xFF623AB7)
        val userId = "user_${UUID.randomUUID().toString().take(8)}"
        val user = UserEntity(
            id = userId,
            fullName = pending.fullName,
            username = pending.username,
            email = pending.email,
            phone = pending.phone,
            bio = "سلام! من از پیام‌رسان رسا استفاده می‌کنم.",
            passwordHash = SecurityUtils.hashPassword(pending.password, salt),
            salt = salt,
            avatarColorHex = palette.random(),
            isAdmin = false,
            isVerified = true,
            isOnline = true,
            lastSeenMillis = now,
            createdAt = now
        )
        userDao.upsertUser(user)
        createDefaultUserWorkspace(user)
        registerCurrentSession(user.id)
        prefs.setSession(user.id, rememberMe = true)
        return Result.success(user)
    }

    private suspend fun createDefaultUserWorkspace(user: UserEntity) {
        val now = System.currentTimeMillis()
        val savedChat = ChatEntity(
            id = "chat_saved_${user.id}",
            title = "پیام‌های ذخیره‌شده",
            type = ChatType.SAVED.id,
            description = "فضای امن یادداشت‌ها و فایل‌های شخصی شما",
            avatarColorHex = 0xFF0F6B52,
            ownerId = user.id,
            lastMessagePreview = "به پیام‌های ذخیره‌شده خوش آمدید",
            lastMessageTime = now,
            createdAt = now
        )
        db.chatDao().upsertChat(savedChat)
        db.chatMemberDao().upsertMember(ChatMemberEntity(savedChat.id, user.id, MemberRole.OWNER.id))
        db.messageDao().upsertMessage(
            MessageEntity(
                id = "msg_welcome_${user.id}",
                chatId = savedChat.id,
                senderId = user.id,
                senderName = user.fullName,
                text = "سلام ${user.fullName}! اینجا فضای پیام‌های ذخیره‌شده شماست. می‌توانید یادداشت‌ها، لینک‌ها و فایل‌های مهم خود را در اینجا نگه دارید.",
                status = MessageStatus.READ.id,
                createdAt = now
            )
        )
        // Auto-join official Rasa announcement channel
        db.chatDao().getChatById("chat_channel_news")?.let {
            db.chatMemberDao().upsertMember(ChatMemberEntity(it.id, user.id, MemberRole.MEMBER.id))
        }
    }

    suspend fun login(identifier: String, password: String, rememberMe: Boolean): LoginOutcome {
        val cleanId = identifier.trim().removePrefix("@")
        if (cleanId.isBlank() || password.isBlank()) {
            return LoginOutcome.Failure("لطفاً شناسه کاربری و رمز عبور را وارد کنید")
        }
        val user = userDao.findUserForLogin(cleanId)
            ?: return LoginOutcome.Failure("حساب کاربری با این مشخصات یافت نشد")
        if (user.isBlockedBySystem) {
            return LoginOutcome.Failure("این حساب کاربری توسط مدیریت مسدود شده است")
        }
        if (!SecurityUtils.verifyPassword(password, user.salt, user.passwordHash)) {
            return LoginOutcome.Failure("رمز عبور اشتباه است")
        }
        if (user.twoFactorEnabled) {
            return LoginOutcome.NeedsTwoFactor(user)
        }
        finalizeLogin(user, rememberMe)
        return LoginOutcome.Success(user)
    }

    suspend fun verifyTwoFactorAndLogin(user: UserEntity, pin: String, rememberMe: Boolean): LoginOutcome {
        if (pin.trim() != user.twoFactorPin) {
            return LoginOutcome.Failure("کد تأیید دومرحله‌ای نادرست است")
        }
        finalizeLogin(user, rememberMe)
        return LoginOutcome.Success(user)
    }

    private suspend fun finalizeLogin(user: UserEntity, rememberMe: Boolean) {
        userDao.updateUser(user.copy(isOnline = true, lastSeenMillis = System.currentTimeMillis()))
        registerCurrentSession(user.id)
        prefs.setSession(user.id, rememberMe)
    }

    private suspend fun registerCurrentSession(userId: String) {
        val now = System.currentTimeMillis()
        val device = "${Build.MANUFACTURER} ${Build.MODEL}".trim()
        sessionDao.insertSession(
            SessionEntity(
                id = "sess_current_$userId",
                userId = userId,
                deviceName = if (device.isNotBlank()) device else "دستگاه اندروید فعلی",
                platform = "Android ${Build.VERSION.RELEASE}",
                ipLabel = "نشست فعال ایمن",
                isCurrent = true,
                lastActiveMillis = now,
                createdAt = now
            )
        )
    }

    suspend fun resetPassword(identifier: String, newPassword: String): Result<Unit> {
        val cleanId = identifier.trim().removePrefix("@")
        val user = userDao.findUserForLogin(cleanId)
            ?: return Result.failure(IllegalArgumentException("کاربری با این مشخصات یافت نشد"))
        if (newPassword.length < 6) {
            return Result.failure(IllegalArgumentException("رمز عبور جدید باید حداقل ۶ کاراکتر باشد"))
        }
        val newSalt = SecurityUtils.generateSalt()
        userDao.updateUser(
            user.copy(
                salt = newSalt,
                passwordHash = SecurityUtils.hashPassword(newPassword, newSalt)
            )
        )
        return Result.success(Unit)
    }

    suspend fun changePassword(userId: String, oldPass: String, newPass: String): Result<Unit> {
        val user = userDao.getUserById(userId)
            ?: return Result.failure(IllegalStateException("کاربر یافت نشد"))
        if (!SecurityUtils.verifyPassword(oldPass, user.salt, user.passwordHash)) {
            return Result.failure(IllegalArgumentException("رمز عبور فعلی نادرست است"))
        }
        if (newPass.length < 6) {
            return Result.failure(IllegalArgumentException("رمز عبور جدید باید حداقل ۶ کاراکتر باشد"))
        }
        val newSalt = SecurityUtils.generateSalt()
        userDao.updateUser(
            user.copy(
                salt = newSalt,
                passwordHash = SecurityUtils.hashPassword(newPass, newSalt)
            )
        )
        return Result.success(Unit)
    }

    suspend fun updateProfile(
        userId: String,
        fullName: String,
        rawUsername: String,
        bio: String,
        avatarUri: String?
    ): Result<Unit> {
        val user = userDao.getUserById(userId)
            ?: return Result.failure(IllegalStateException("کاربر یافت نشد"))
        val cleanUsername = rawUsername.trim().removePrefix("@").lowercase()
        if (!cleanUsername.matches(Regex("^[a-z0-9_]{3,24}$"))) {
            return Result.failure(IllegalArgumentException("فرمت نام کاربری نامعتبر است"))
        }
        val existing = userDao.getUserByUsername(cleanUsername)
        if (existing != null && existing.id != userId) {
            return Result.failure(IllegalArgumentException("این نام کاربری متعلق به کاربر دیگری است"))
        }
        userDao.updateUser(
            user.copy(
                fullName = fullName.trim().ifBlank { user.fullName },
                username = cleanUsername,
                bio = bio.trim(),
                avatarUri = avatarUri
            )
        )
        return Result.success(Unit)
    }

    suspend fun updatePrivacy(
        userId: String,
        visibility: ProfileVisibility,
        hideOnline: Boolean,
        twoFactorEnabled: Boolean,
        twoFactorPin: String
    ): Result<Unit> {
        val user = userDao.getUserById(userId)
            ?: return Result.failure(IllegalStateException("کاربر یافت نشد"))
        if (twoFactorEnabled && twoFactorPin.length < 4) {
            return Result.failure(IllegalArgumentException("پین تأیید دومرحله‌ای باید حداقل ۴ رقم باشد"))
        }
        userDao.updateUser(
            user.copy(
                profileVisibility = visibility.id,
                hideOnlineStatus = hideOnline,
                twoFactorEnabled = twoFactorEnabled,
                twoFactorPin = if (twoFactorEnabled) twoFactorPin else ""
            )
        )
        return Result.success(Unit)
    }

    suspend fun terminateSession(sessionId: String) {
        sessionDao.deleteSession(sessionId)
    }

    suspend fun terminateOtherSessions(userId: String) {
        sessionDao.terminateOtherSessions(userId)
    }

    suspend fun logout(userId: String?) {
        if (userId != null) {
            userDao.getUserById(userId)?.let {
                userDao.updateUser(it.copy(isOnline = false, lastSeenMillis = System.currentTimeMillis()))
            }
        }
        prefs.setSession(null, rememberMe = false)
    }

    suspend fun deleteAccount(userId: String) {
        prefs.setSession(null, rememberMe = false)
        userDao.deleteUser(userId)
    }
}
