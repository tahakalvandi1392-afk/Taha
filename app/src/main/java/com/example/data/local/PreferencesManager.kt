package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "rasa_preferences")

data class AppPreferences(
    val activeUserId: String? = null,
    val rememberMe: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentPreset: AccentPreset = AccentPreset.TURQUOISE,
    val notificationsEnabled: Boolean = true,
    val notificationSound: String = "نغمه فیروزه‌ای",
    val hideNotificationPreview: Boolean = false,
    val autoDownloadWifi: Boolean = true,
    val autoDownloadCellular: Boolean = false,
    val mediaQuality: String = "متعادل (پیشنهادی)",
    val compressMedia: Boolean = true,
    val dataSaverMode: Boolean = false,
    val simulatedOfflineMode: Boolean = false
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val ACTIVE_USER_ID = stringPreferencesKey("active_user_id")
        val REMEMBER_ME = booleanPreferencesKey("remember_me")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_ID = stringPreferencesKey("accent_id")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val NOTIFICATION_SOUND = stringPreferencesKey("notification_sound")
        val HIDE_NOTIFICATION_PREVIEW = booleanPreferencesKey("hide_notification_preview")
        val AUTO_DOWNLOAD_WIFI = booleanPreferencesKey("auto_download_wifi")
        val AUTO_DOWNLOAD_CELLULAR = booleanPreferencesKey("auto_download_cellular")
        val MEDIA_QUALITY = stringPreferencesKey("media_quality")
        val COMPRESS_MEDIA = booleanPreferencesKey("compress_media")
        val DATA_SAVER = booleanPreferencesKey("data_saver")
        val SIMULATED_OFFLINE = booleanPreferencesKey("simulated_offline")
    }

    val preferencesFlow: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        AppPreferences(
            activeUserId = prefs[Keys.ACTIVE_USER_ID],
            rememberMe = prefs[Keys.REMEMBER_ME] ?: true,
            themeMode = ThemeMode.fromId(prefs[Keys.THEME_MODE]),
            accentPreset = AccentPreset.fromId(prefs[Keys.ACCENT_ID]),
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            notificationSound = prefs[Keys.NOTIFICATION_SOUND] ?: "نغمه فیروزه‌ای",
            hideNotificationPreview = prefs[Keys.HIDE_NOTIFICATION_PREVIEW] ?: false,
            autoDownloadWifi = prefs[Keys.AUTO_DOWNLOAD_WIFI] ?: true,
            autoDownloadCellular = prefs[Keys.AUTO_DOWNLOAD_CELLULAR] ?: false,
            mediaQuality = prefs[Keys.MEDIA_QUALITY] ?: "متعادل (پیشنهادی)",
            compressMedia = prefs[Keys.COMPRESS_MEDIA] ?: true,
            dataSaverMode = prefs[Keys.DATA_SAVER] ?: false,
            simulatedOfflineMode = prefs[Keys.SIMULATED_OFFLINE] ?: false
        )
    }

    suspend fun setSession(userId: String?, rememberMe: Boolean) {
        context.dataStore.edit { prefs ->
            if (userId != null) prefs[Keys.ACTIVE_USER_ID] = userId else prefs.remove(Keys.ACTIVE_USER_ID)
            prefs[Keys.REMEMBER_ME] = rememberMe
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.id }
    }

    suspend fun setAccentPreset(preset: AccentPreset) {
        context.dataStore.edit { it[Keys.ACCENT_ID] = preset.id }
    }

    suspend fun updateNotifications(enabled: Boolean, sound: String, hidePreview: Boolean) {
        context.dataStore.edit {
            it[Keys.NOTIFICATIONS_ENABLED] = enabled
            it[Keys.NOTIFICATION_SOUND] = sound
            it[Keys.HIDE_NOTIFICATION_PREVIEW] = hidePreview
        }
    }

    suspend fun updateDataSettings(
        autoWifi: Boolean,
        autoCellular: Boolean,
        quality: String,
        compress: Boolean,
        dataSaver: Boolean
    ) {
        context.dataStore.edit {
            it[Keys.AUTO_DOWNLOAD_WIFI] = autoWifi
            it[Keys.AUTO_DOWNLOAD_CELLULAR] = autoCellular
            it[Keys.MEDIA_QUALITY] = quality
            it[Keys.COMPRESS_MEDIA] = compress
            it[Keys.DATA_SAVER] = dataSaver
        }
    }

    suspend fun setSimulatedOffline(offline: Boolean) {
        context.dataStore.edit { it[Keys.SIMULATED_OFFLINE] = offline }
    }
}
