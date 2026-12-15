package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.ChatType
import com.example.data.local.MessageStatus
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.ReadTickBlue
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RasaBrandMark(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawCircle(color = tint.copy(alpha = 0.14f))
        val plane = Path().apply {
            moveTo(w * 0.22f, h * 0.50f)
            lineTo(w * 0.78f, h * 0.24f)
            lineTo(w * 0.58f, h * 0.76f)
            lineTo(w * 0.45f, h * 0.56f)
            close()
        }
        drawPath(plane, color = tint)
        val wave = Path().apply {
            moveTo(w * 0.20f, h * 0.72f)
            quadraticTo(w * 0.36f, h * 0.60f, w * 0.50f, h * 0.73f)
            quadraticTo(w * 0.64f, h * 0.86f, w * 0.80f, h * 0.68f)
        }
        drawPath(wave, color = Color(0xFFD9644A), style = Stroke(width = w * 0.065f, cap = StrokeCap.Round))
        drawCircle(color = Color(0xFFD9644A), radius = w * 0.055f, center = Offset(w * 0.24f, h * 0.30f))
    }
}

@Composable
fun AvatarBadge(
    name: String,
    colorHex: Long,
    avatarUri: String? = null,
    chatType: ChatType? = null,
    isOnline: Boolean = false,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(Color(colorHex)),
            contentAlignment = Alignment.Center
        ) {
            if (!avatarUri.isNullOrBlank()) {
                AsyncImage(
                    model = Uri.parse(avatarUri),
                    contentDescription = name,
                    modifier = Modifier.size(size),
                    contentScale = ContentScale.Crop
                )
            } else {
                when (chatType) {
                    ChatType.SAVED -> Icon(Icons.Filled.Bookmark, contentDescription = name, tint = Color.White, modifier = Modifier.size(size * 0.5f))
                    ChatType.GROUP -> Icon(Icons.Filled.Group, contentDescription = name, tint = Color.White, modifier = Modifier.size(size * 0.52f))
                    ChatType.CHANNEL -> Icon(Icons.Filled.Campaign, contentDescription = name, tint = Color.White, modifier = Modifier.size(size * 0.52f))
                    else -> {
                        val initial = name.trim().firstOrNull()?.toString() ?: "ر"
                        Text(
                            text = initial,
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        if (isOnline) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .size(size * 0.28f)
                    .clip(CircleShape)
                    .background(OnlineGreen)
                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
            )
        }
    }
}

@Composable
fun VerifiedBadge(isVerified: Boolean) {
    if (isVerified) {
        Spacer(Modifier.width(4.dp))
        Icon(
            imageVector = Icons.Filled.Verified,
            contentDescription = "تأییدشده",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
fun MessageStatusIcon(status: MessageStatus, tint: Color) {
    val (icon, color) = when (status) {
        MessageStatus.QUEUED -> Icons.Filled.Schedule to tint.copy(alpha = 0.75f)
        MessageStatus.SENT -> Icons.Filled.Done to tint.copy(alpha = 0.85f)
        MessageStatus.DELIVERED -> Icons.Filled.DoneAll to tint.copy(alpha = 0.85f)
        MessageStatus.READ -> Icons.Filled.DoneAll to ReadTickBlue
    }
    Icon(
        imageVector = icon,
        contentDescription = status.id,
        tint = color,
        modifier = Modifier.size(15.dp)
    )
}

fun formatTimeShort(millis: Long): String {
    val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
    return fmt.format(Date(millis))
}

fun formatLastSeen(isOnline: Boolean, hideOnline: Boolean, lastSeenMillis: Long): String {
    if (hideOnline) return "آخرین بازدید اخیراً"
    if (isOnline) return "آنلاین"
    val diffMin = ((System.currentTimeMillis() - lastSeenMillis) / 60_000L).coerceAtLeast(1)
    return when {
        diffMin < 60 -> "آخرین بازدید $diffMin دقیقه پیش"
        diffMin < 1440 -> "آخرین بازدید ${diffMin / 60} ساعت پیش"
        else -> "آخرین بازدید ${diffMin / 1440} روز پیش"
    }
}

fun formatBytes(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes بایت"
        bytes < 1024 * 1024 -> "${bytes / 1024} کیلوبایت"
        else -> String.format(Locale.US, "%.1f مگابایت", bytes / (1024f * 1024f))
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Row(modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
}
