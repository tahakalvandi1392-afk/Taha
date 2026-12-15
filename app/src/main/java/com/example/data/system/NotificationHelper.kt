package com.example.data.system

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R

class NotificationHelper(private val context: Context) {
    companion object {
        const val CHANNEL_MESSAGES = "rasa_messages"
        const val CHANNEL_CALLS = "rasa_calls"
        const val CHANNEL_FRIENDS = "rasa_friends"
    }

    init {
        createChannels()
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channels = listOf(
                NotificationChannel(
                    CHANNEL_MESSAGES,
                    "پیام‌های جدید",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = "اعلان دریافت پیام جدید در گفتگوها" },
                NotificationChannel(
                    CHANNEL_CALLS,
                    "تماس‌های ورودی",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = "اعلان تماس صوتی و تصویری" },
                NotificationChannel(
                    CHANNEL_FRIENDS,
                    "درخواست‌های دوستی",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = "اعلان درخواست‌های دوستی و مخاطبان" }
            )
            channels.forEach { manager.createNotificationChannel(it) }
        }
    }

    private fun postNotification(id: Int, notification: android.app.Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        runCatching {
            NotificationManagerCompat.from(context).notify(id, notification)
        }
    }

    fun showMessageNotification(
        title: String,
        body: String,
        hidePreview: Boolean,
        enabled: Boolean
    ) {
        if (!enabled) return
        val content = if (hidePreview) "یک پیام جدید دریافت شد (متن مخفی است)" else body
        val notification = NotificationCompat.Builder(context, CHANNEL_MESSAGES)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(content)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        postNotification((System.currentTimeMillis() % 10000).toInt(), notification)
    }

    fun showCallNotification(callerName: String, isVideo: Boolean, enabled: Boolean) {
        if (!enabled) return
        val typeText = if (isVideo) "تماس تصویری ورودی" else "تماس صوتی ورودی"
        val notification = NotificationCompat.Builder(context, CHANNEL_CALLS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(callerName)
            .setContentText(typeText)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        postNotification(9001, notification)
    }

    fun showFriendNotification(fromName: String, enabled: Boolean) {
        if (!enabled) return
        val notification = NotificationCompat.Builder(context, CHANNEL_FRIENDS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("درخواست دوستی جدید")
            .setContentText("$fromName برای شما درخواست دوستی ارسال کرد")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        postNotification(9002, notification)
    }
}
