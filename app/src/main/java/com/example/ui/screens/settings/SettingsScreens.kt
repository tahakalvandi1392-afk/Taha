package com.example.ui.screens.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ProfileVisibility
import com.example.ui.components.AvatarBadge
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.formatBytes
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.MessengerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: MessengerViewModel,
    onLogout: () -> Unit,
    onDeleteAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    val user by viewModel.currentUser.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val mediaMessages by viewModel.mediaMessages.collectAsStateWithLifecycle()
    val networkType by viewModel.networkType.collectAsStateWithLifecycle()

    var showEditProfile by remember { mutableStateOf(false) }
    var showChangePass by remember { mutableStateOf(false) }
    var showSessions by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showFilesManager by remember { mutableStateOf(false) }
    var showPinPrompt by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val me = user ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            viewModel.updateProfile(me.fullName, me.username, me.bio, uri.toString())
        }
    }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.updateNotifications(granted, prefs.notificationSound, prefs.hideNotificationPreview)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = { TopAppBar(title = { Text("تنظیمات و حساب کاربری") }) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Account Profile Card
            item {
                user?.let { me ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AvatarBadge(
                                    name = me.fullName,
                                    colorHex = me.avatarColorHex,
                                    avatarUri = me.avatarUri,
                                    isOnline = true,
                                    size = 64.dp,
                                    modifier = Modifier.clickable {
                                        avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    }
                                )
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(me.fullName, style = MaterialTheme.typography.titleMedium)
                                        VerifiedBadge(me.isVerified)
                                    }
                                    Text("@${me.username}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    Text(me.bio, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { showEditProfile = true }, modifier = Modifier.testTag("edit_profile_button")) {
                                    Icon(Icons.Filled.Edit, contentDescription = "ویرایش پروفایل")
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { showChangePass = true }, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Filled.Password, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("تغییر رمز")
                                }
                                OutlinedButton(onClick = { showSessions = true }, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Filled.Devices, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("دستگاه‌ها (${sessions.size})")
                                }
                            }
                        }
                    }
                }
            }

            // Appearance & Accent Color Customization
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("ظاهر و شخصی‌سازی رنگ برنامه", style = MaterialTheme.typography.titleSmall)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = prefs.themeMode == mode,
                                    onClick = { viewModel.setThemeMode(mode) },
                                    label = { Text(mode.labelFa) }
                                )
                            }
                        }
                        Text("رنگ اصلی پیام‌رسان:", style = MaterialTheme.typography.labelMedium)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AccentPreset.entries.forEach { preset ->
                                val selected = prefs.accentPreset == preset
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(preset.primaryLight)
                                        .border(
                                            width = if (selected) 3.dp else 0.dp,
                                            color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                            shape = CircleShape
                                        )
                                        .clickable { viewModel.setAccentPreset(preset) }
                                        .testTag("accent_${preset.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(Icons.Filled.Check, contentDescription = preset.labelFa, tint = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Security & Privacy
            item {
                user?.let { me ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Text("امنیت و حریم خصوصی", style = MaterialTheme.typography.titleSmall)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("تأیید هویت دومرحله‌ای (2FA)", style = MaterialTheme.typography.bodyMedium)
                                Switch(
                                    checked = me.twoFactorEnabled,
                                    onCheckedChange = { enabled ->
                                        if (enabled) showPinPrompt = true
                                        else viewModel.updatePrivacy(ProfileVisibility.fromId(me.profileVisibility), me.hideOnlineStatus, false, "")
                                    }
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("مخفی‌کردن وضعیت آنلاین", style = MaterialTheme.typography.bodyMedium)
                                Switch(
                                    checked = me.hideOnlineStatus,
                                    onCheckedChange = { hide ->
                                        viewModel.updatePrivacy(ProfileVisibility.fromId(me.profileVisibility), hide, me.twoFactorEnabled, me.twoFactorPin)
                                    }
                                )
                            }
                            Text("سطح دسترسی به پروفایل:", style = MaterialTheme.typography.labelMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ProfileVisibility.entries.forEach { vis ->
                                    FilterChip(
                                        selected = me.profileVisibility == vis.id,
                                        onClick = {
                                            viewModel.updatePrivacy(vis, me.hideOnlineStatus, me.twoFactorEnabled, me.twoFactorPin)
                                        },
                                        label = { Text(vis.labelFa) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Notifications
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("اعلان‌ها و صدا", style = MaterialTheme.typography.titleSmall)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("دریافت اعلان پیام و تماس", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = prefs.notificationsEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        viewModel.updateNotifications(enabled, prefs.notificationSound, prefs.hideNotificationPreview)
                                    }
                                }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("مخفی‌کردن متن پیام در اعلان‌ها", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = prefs.hideNotificationPreview,
                                onCheckedChange = { hide ->
                                    viewModel.updateNotifications(prefs.notificationsEnabled, prefs.notificationSound, hide)
                                }
                            )
                        }
                        Text("صدای اعلان:", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("نغمه فیروزه‌ای", "زنگ کوتاه", "بی‌صدا").forEach { sound ->
                                FilterChip(
                                    selected = prefs.notificationSound == sound,
                                    onClick = { viewModel.updateNotifications(prefs.notificationsEnabled, sound, prefs.hideNotificationPreview) },
                                    label = { Text(sound) }
                                )
                            }
                        }
                    }
                }
            }

            // Data Usage & Storage Management
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Wifi, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("مدیریت مصرف اینترنت و فایل‌ها (${networkType.labelFa})", style = MaterialTheme.typography.titleSmall)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("دانلود خودکار در وای‌فای", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = prefs.autoDownloadWifi, onCheckedChange = {
                                viewModel.updateDataSettings(it, prefs.autoDownloadCellular, prefs.mediaQuality, prefs.compressMedia, prefs.dataSaverMode)
                            })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("دانلود خودکار با اینترنت همراه", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = prefs.autoDownloadCellular, onCheckedChange = {
                                viewModel.updateDataSettings(prefs.autoDownloadWifi, it, prefs.mediaQuality, prefs.compressMedia, prefs.dataSaverMode)
                            })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("فشرده‌سازی تصاویر و ویدئوها", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = prefs.compressMedia, onCheckedChange = {
                                viewModel.updateDataSettings(prefs.autoDownloadWifi, prefs.autoDownloadCellular, prefs.mediaQuality, it, prefs.dataSaverMode)
                            })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("حالت مصرف بهینه اینترنت", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = prefs.dataSaverMode, onCheckedChange = {
                                viewModel.updateDataSettings(prefs.autoDownloadWifi, prefs.autoDownloadCellular, prefs.mediaQuality, prefs.compressMedia, it)
                            })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("آزمایش حالت قطعی اینترنت (صف پیام)", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = prefs.simulatedOfflineMode, onCheckedChange = viewModel::setSimulatedOffline)
                        }
                        Text("کیفیت ارسال رسانه:", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("عالی", "متعادل (پیشنهادی)", "صرفه‌جویی").forEach { q ->
                                FilterChip(
                                    selected = prefs.mediaQuality == q,
                                    onClick = {
                                        viewModel.updateDataSettings(prefs.autoDownloadWifi, prefs.autoDownloadCellular, q, prefs.compressMedia, prefs.dataSaverMode)
                                    },
                                    label = { Text(q) }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { showFilesManager = true }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.Folder, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("فایل‌ها (${mediaMessages.size})")
                            }
                            OutlinedButton(onClick = viewModel::clearMediaCache, modifier = Modifier.weight(1f)) {
                                Text("پاک‌سازی حافظه")
                            }
                        }
                    }
                }
            }

            // Logout & Delete Account
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onLogout,
                        modifier = Modifier.weight(1f).testTag("logout_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("خروج از حساب")
                    }
                    Button(
                        onClick = { showDeleteConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.DeleteForever, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("حذف حساب")
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showEditProfile && user != null) {
        val me = user!!
        var name by remember { mutableStateOf(me.fullName) }
        var username by remember { mutableStateOf(me.username) }
        var bio by remember { mutableStateOf(me.bio) }
        AlertDialog(
            onDismissRequest = { showEditProfile = false },
            title = { Text("ویرایش حساب کاربری") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام کامل") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("نام کاربری") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("بیوگرافی") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateProfile(name, username, bio, me.avatarUri)
                    showEditProfile = false
                }) { Text("ذخیره") }
            },
            dismissButton = { TextButton(onClick = { showEditProfile = false }) { Text("انصراف") } }
        )
    }

    if (showChangePass) {
        var oldPass by remember { mutableStateOf("") }
        var newPass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showChangePass = false },
            title = { Text("تغییر رمز عبور") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = oldPass, onValueChange = { oldPass = it }, label = { Text("رمز فعلی") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = newPass, onValueChange = { newPass = it }, label = { Text("رمز جدید") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.changePassword(oldPass, newPass); showChangePass = false }) { Text("ثبت رمز جدید") }
            },
            dismissButton = { TextButton(onClick = { showChangePass = false }) { Text("بستن") } }
        )
    }

    if (showPinPrompt && user != null) {
        val me = user!!
        var pin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinPrompt = false },
            title = { Text("فعال‌سازی تأیید دومرحله‌ای") },
            text = {
                OutlinedTextField(value = pin, onValueChange = { pin = it }, label = { Text("پین ۴ تا ۸ رقمی") }, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updatePrivacy(ProfileVisibility.fromId(me.profileVisibility), me.hideOnlineStatus, true, pin)
                    showPinPrompt = false
                }) { Text("فعال‌سازی") }
            },
            dismissButton = { TextButton(onClick = { showPinPrompt = false }) { Text("انصراف") } }
        )
    }

    if (showSessions) {
        AlertDialog(
            onDismissRequest = { showSessions = false },
            title = { Text("دستگاه‌ها و نشست‌های متصل") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    sessions.forEach { sess ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                            Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(sess.deviceName, style = MaterialTheme.typography.titleSmall)
                                    Text("${sess.platform} • ${sess.ipLabel}", style = MaterialTheme.typography.bodySmall)
                                }
                                if (!sess.isCurrent) {
                                    TextButton(onClick = { viewModel.terminateSession(sess.id) }) { Text("قطع") }
                                } else {
                                    Text("فعلی", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                    OutlinedButton(onClick = viewModel::terminateOtherSessions, modifier = Modifier.fillMaxWidth()) {
                        Text("خروج از سایر دستگاه‌ها")
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSessions = false }) { Text("بستن") } }
        )
    }

    if (showFilesManager) {
        AlertDialog(
            onDismissRequest = { showFilesManager = false },
            title = { Text("مدیریت فایل‌های دریافتی و ارسالی") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (mediaMessages.isEmpty()) {
                        Text("فایلی ثبت نشده است.")
                    } else {
                        mediaMessages.take(8).forEach { m ->
                            Text("• ${m.mediaName ?: m.type} (${formatBytes(m.mediaSizeBytes)})", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showFilesManager = false }) { Text("بستن") } }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("حذف دائمی حساب کاربری") },
            text = { Text("آیا مطمئن هستید که می‌خواهید حساب کاربری و اطلاعات خود را حذف کنید؟ این عملیات بازگشت‌پذیر نیست.") },
            confirmButton = {
                Button(
                    onClick = { showDeleteConfirm = false; onDeleteAccount() },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("بله، حذف شود") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("انصراف") } }
        )
    }
}
