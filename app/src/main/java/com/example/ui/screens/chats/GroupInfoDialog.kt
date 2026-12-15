package com.example.ui.screens.chats

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.local.ChatEntity
import com.example.data.local.ChatMemberEntity
import com.example.data.local.ChatType
import com.example.data.local.MemberRole
import com.example.data.local.UserEntity
import com.example.data.security.SecurityUtils
import com.example.ui.components.AvatarBadge
import com.example.ui.viewmodel.MessengerViewModel

@Composable
fun GroupInfoDialog(
    chat: ChatEntity,
    members: List<ChatMemberEntity>,
    allUsers: List<UserEntity>,
    currentUserId: String,
    viewModel: MessengerViewModel,
    onDismiss: () -> Unit
) {
    val chatType = ChatType.fromId(chat.type)
    val myMember = members.firstOrNull { it.userId == currentUserId }
    val canManage = myMember?.role == MemberRole.OWNER.id || myMember?.role == MemberRole.ADMIN.id

    var editTitle by remember(chat.id) { mutableStateOf(chat.title) }
    var editDesc by remember(chat.id) { mutableStateOf(chat.description) }
    var avatarUri by remember(chat.id) { mutableStateOf(chat.avatarUri) }
    var showAddMember by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            avatarUri = uri.toString()
            viewModel.updateGroupInfo(chat.id, editTitle, editDesc, avatarUri)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("اطلاعات ${chatType.labelFa}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AvatarBadge(
                        name = chat.title,
                        colorHex = chat.avatarColorHex,
                        avatarUri = avatarUri,
                        chatType = chatType,
                        size = 54.dp,
                        modifier = Modifier.clickable(enabled = canManage && chatType != ChatType.PRIVATE) {
                            avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(chat.title, style = MaterialTheme.typography.titleMedium)
                        if (chat.inviteLink.isNotBlank()) {
                            Text(chat.inviteLink, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                if (chatType == ChatType.PRIVATE && chat.peerUserId != null) {
                    val fingerprint = remember(chat.id) {
                        SecurityUtils.generateE2eeFingerprint(chat.id, currentUserId, chat.peerUserId)
                    }
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("کلید رمزنگاری سرتاسری گفتگو", style = MaterialTheme.typography.labelMedium)
                                Text(fingerprint, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                if (canManage && (chatType == ChatType.GROUP || chatType == ChatType.CHANNEL)) {
                    OutlinedTextField(
                        value = editTitle,
                        onValueChange = { editTitle = it },
                        label = { Text("نام گروه / کانال") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editDesc,
                        onValueChange = { editDesc = it },
                        label = { Text("توضیحات") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { viewModel.updateGroupInfo(chat.id, editTitle, editDesc, avatarUri) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("ذخیره تغییرات")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("بی‌صدا کردن اعلان‌ها", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = chat.isMuted, onCheckedChange = { viewModel.toggleMute(chat) })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("آرشیو گفتگو", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = chat.isArchived, onCheckedChange = { viewModel.toggleArchive(chat) })
                }

                if (chatType == ChatType.GROUP || chatType == ChatType.CHANNEL) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("اعضا (${members.size})", style = MaterialTheme.typography.titleSmall)
                        if (canManage) {
                            TextButton(onClick = { showAddMember = !showAddMember }) {
                                Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("افزودن عضو")
                            }
                        }
                    }

                    if (showAddMember) {
                        val existingIds = members.map { it.userId }.toSet()
                        val candidates = allUsers.filter { !existingIds.contains(it.id) }
                        candidates.forEach { cand ->
                            OutlinedButton(
                                onClick = { viewModel.addMemberToChat(chat.id, cand.id) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("افزودن ${cand.fullName} (@${cand.username})")
                            }
                        }
                    }

                    members.forEach { member ->
                        val user = allUsers.firstOrNull { it.id == member.userId }
                        if (user != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(user.fullName, style = MaterialTheme.typography.bodyMedium)
                                    Text(MemberRole.fromId(member.role).labelFa, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                if (canManage && member.userId != currentUserId && member.role != MemberRole.OWNER.id) {
                                    Row {
                                        IconButton(onClick = {
                                            val nextRole = if (member.role == MemberRole.ADMIN.id) MemberRole.MEMBER else MemberRole.ADMIN
                                            viewModel.setMemberRole(chat.id, member.userId, nextRole)
                                        }) {
                                            Icon(Icons.Filled.AdminPanelSettings, contentDescription = "تغییر نقش مدیر")
                                        }
                                        IconButton(onClick = { viewModel.removeMemberFromChat(chat.id, member.userId) }) {
                                            Icon(Icons.Filled.PersonRemove, contentDescription = "حذف عضو")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (chatType != ChatType.SAVED) {
                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = { showReportDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Flag, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("گزارش تخلف")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("بستن") }
        }
    )

    if (showReportDialog) {
        var reason by remember { mutableStateOf("رفتار نامناسب یا اسپم") }
        var details by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text("گزارش تخلف") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("علت گزارش") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = details, onValueChange = { details = it }, label = { Text("توضیحات تکمیلی") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    showReportDialog = false
                    viewModel.reportTarget(chat.peerUserId, chat.id, chat.title, reason, details)
                }) { Text("ارسال گزارش") }
            },
            dismissButton = { TextButton(onClick = { showReportDialog = false }) { Text("انصراف") } }
        )
    }
}
