package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HowToVote
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Conversation
import com.example.data.DirectMessage
import com.example.data.GroupPoll
import com.example.data.UserProfile
import com.example.data.formatMmSs
import com.example.data.isClosedNow
import com.example.data.isCurrentlyOnline
import com.example.data.isGroupAdmin
import com.example.data.isGroupStaff
import com.example.data.memberDisplayName
import com.example.data.shortChatDisplayName
import com.example.ui.components.WriterAvatar
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.PureWhite
import com.example.util.MediaUtils
import kotlinx.coroutines.launch

@Composable
fun CreateGroupDialog(
    currentUserId: String,
    writers: List<UserProfile>,
    friendIds: Set<String>,
    onDismiss: () -> Unit,
    onCreateGroup: (name: String, description: String, avatarData: String?, members: List<UserProfile>) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var groupName by remember { mutableStateOf("") }
    var groupDescription by remember { mutableStateOf("") }
    var groupAvatarData by remember { mutableStateOf<String?>(null) }
    var memberSearch by remember { mutableStateOf("") }
    val selectedMemberIds = remember { mutableStateListOf<String>() }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                groupAvatarData = MediaUtils.uriToCompressedBase64(context, uri, maxDim = 480, quality = 72)
            }
        }
    }

    val candidates = remember(writers, friendIds, memberSearch, currentUserId) {
        val q = memberSearch.trim().lowercase()
        writers.filter {
            it.userId != currentUserId &&
                (q.isEmpty() || it.displayName.lowercase().contains(q) || it.username.lowercase().contains(q))
        }.sortedByDescending { it.userId in friendIds }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Group Circle") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val bmp = MediaUtils.rememberBase64Bitmap(groupAvatarData)
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(LavenderAccent.copy(alpha = 0.2f))
                            .clickable {
                                avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Group picture",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.matchParentSize()
                            )
                        } else {
                            Icon(Icons.Default.Group, contentDescription = "Pick group photo", tint = LavenderAccent)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    ) {
                        Text(if (groupAvatarData == null) "Add Group Photo" else "Change Photo")
                    }
                }

                OutlinedTextField(
                    value = groupName,
                    onValueChange = { groupName = it },
                    label = { Text("Group Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("create_group_name_input")
                )
                OutlinedTextField(
                    value = groupDescription,
                    onValueChange = { groupDescription = it },
                    label = { Text("Group Description (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = memberSearch,
                    onValueChange = { memberSearch = it },
                    label = { Text("Add Members (${selectedMemberIds.size} selected)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 180.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    candidates.take(25).forEach { w ->
                        val checked = w.userId in selectedMemberIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    if (checked) selectedMemberIds.remove(w.userId)
                                    else selectedMemberIds.add(w.userId)
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    if (isChecked && w.userId !in selectedMemberIds) selectedMemberIds.add(w.userId)
                                    else if (!isChecked) selectedMemberIds.remove(w.userId)
                                }
                            )
                            WriterAvatar(
                                displayName = w.displayName,
                                avatarKey = w.avatarKey,
                                avatarData = w.avatarData,
                                sizeDp = 32,
                                isOnline = w.isCurrentlyOnline()
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(w.displayName, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("@${w.username}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val chosen = writers.filter { it.userId in selectedMemberIds }
                    onCreateGroup(groupName.trim(), groupDescription.trim(), groupAvatarData, chosen)
                },
                enabled = groupName.trim().isNotEmpty(),
                modifier = Modifier.testTag("confirm_create_group_button")
            ) {
                Text("Create Group")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun JoinGroupInviteDialog(
    onDismiss: () -> Unit,
    onJoinByCode: (String) -> Unit
) {
    var codeOrLink by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Join Group by Link or Code") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Paste an invite code (e.g., ANG-9X4K2M) or a shareable link (https://angelryn.app/group/...).",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = codeOrLink,
                    onValueChange = { codeOrLink = it },
                    label = { Text("Invite Code or Group Link") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("join_group_code_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onJoinByCode(codeOrLink.trim()) },
                enabled = codeOrLink.trim().length >= 4,
                modifier = Modifier.testTag("confirm_join_group_button")
            ) {
                Text("Join Group")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GroupInfoDialog(
    conversation: Conversation,
    currentUserId: String,
    writers: List<UserProfile>,
    writersById: Map<String, UserProfile>,
    onDismiss: () -> Unit,
    onUpdateGroupDetails: (name: String, description: String, announcement: String, avatarData: String?) -> Unit,
    onUpdateGroupAvatar: (avatarData: String) -> Unit = {},
    onUpdateMemberNickname: (targetUid: String, nickname: String) -> Unit = { _, _ -> },
    onAddMember: (UserProfile) -> Unit,
    onRemoveMember: (String) -> Unit,
    onSetMemberRole: (String, String) -> Unit,
    onToggleMute: () -> Unit,
    onReportGroup: () -> Unit,
    onLeaveGroup: () -> Unit,
    onCopyFeedback: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val isStaff = conversation.isGroupStaff(currentUserId)
    val isAdmin = conversation.isGroupAdmin(currentUserId)
    val isMuted = currentUserId in conversation.mutedBy

    var editName by remember(conversation.groupName) { mutableStateOf(conversation.groupName) }
    var editDesc by remember(conversation.groupDescription) { mutableStateOf(conversation.groupDescription) }
    var editAnn by remember(conversation.groupAnnouncement) { mutableStateOf(conversation.groupAnnouncement) }
    var editAvatar by remember(conversation.groupAvatarData) { mutableStateOf(conversation.groupAvatarData) }
    var showAddMemberPicker by remember { mutableStateOf(false) }
    var showNicknamesDialog by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val encoded = MediaUtils.uriToCompressedBase64(context, uri, maxDim = 480, quality = 72)
                if (!encoded.isNullOrBlank()) {
                    editAvatar = encoded
                    onUpdateGroupAvatar(encoded)
                }
            }
        }
    }

    val inviteLink = "https://angelryn.app/group/${conversation.inviteCode}"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Group, contentDescription = null, tint = LavenderAccent)
                Text(conversation.groupName.ifBlank { "Group Info" }, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (conversation.featuredGroup) {
                    Icon(Icons.Default.Star, contentDescription = "Featured Group", tint = LiteraryGold, modifier = Modifier.size(18.dp))
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Group Photo Header — any group member can tap to change the group picture
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val gBmp = MediaUtils.rememberBase64Bitmap(editAvatar)
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clickable {
                                avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                            .testTag("group_info_change_photo_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .clip(CircleShape)
                                .background(LavenderAccent.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (gBmp != null) {
                                Image(
                                    bitmap = gBmp.asImageBitmap(),
                                    contentDescription = "Group chat photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.matchParentSize()
                                )
                            } else {
                                Icon(Icons.Default.Group, contentDescription = "Group chat photo", tint = LavenderAccent, modifier = Modifier.size(38.dp))
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.CameraAlt, contentDescription = "Change group photo", tint = PureWhite, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.testTag("group_info_upload_photo_button")
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Change Group Photo")
                    }
                    TextButton(
                        onClick = { showNicknamesDialog = true },
                        modifier = Modifier.testTag("group_info_nicknames_button")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Edit Chat Nicknames")
                    }
                }

                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Shareable Invite Link & Code", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = "Code: ${conversation.inviteCode.ifBlank { "—" }} • $inviteLink",
                            style = MaterialTheme.typography.bodySmall,
                            color = LavenderAccent
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(inviteLink))
                                    onCopyFeedback()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.ContentCopy, null, Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Copy Link")
                            }
                            OutlinedButton(
                                onClick = {
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "Join \"${conversation.groupName}\" on ANGELRYN Chat Sya Ohh! Invite Code: ${conversation.inviteCode} ($inviteLink)")
                                    }
                                    context.startActivity(Intent.createChooser(share, "Share Group Invite"))
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Share, null, Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Share")
                            }
                        }
                    }
                }

                if (isStaff) {
                    Text("Group Details & Announcement", style = MaterialTheme.typography.labelLarge)
                    OutlinedTextField(value = editName, onValueChange = { editName = it }, label = { Text("Group Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = editDesc, onValueChange = { editDesc = it }, label = { Text("Description") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = editAnn, onValueChange = { editAnn = it }, label = { Text("Pinned Group Announcement") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.weight(1f)
                        ) { Text("Update Photo") }
                        Button(
                            onClick = { onUpdateGroupDetails(editName, editDesc, editAnn, editAvatar) },
                            enabled = editName.trim().isNotEmpty(),
                            modifier = Modifier.weight(1f)
                        ) { Text("Save") }
                    }
                } else {
                    if (conversation.groupDescription.isNotBlank()) {
                        Text(conversation.groupDescription, style = MaterialTheme.typography.bodySmall)
                    }
                    if (conversation.groupAnnouncement.isNotBlank()) {
                        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                            Text("📢 ${conversation.groupAnnouncement}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                        }
                    }
                }

                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Members (${conversation.participantIds.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    if (isStaff) {
                        TextButton(onClick = { showAddMemberPicker = !showAddMemberPicker }) {
                            Icon(Icons.Default.PersonAdd, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (showAddMemberPicker) "Hide Add" else "Add")
                        }
                    }
                }

                if (showAddMemberPicker && isStaff) {
                    val addable = writers.filter { it.userId !in conversation.participantIds }
                    if (addable.isEmpty()) {
                        Text("All writers are already in this group.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            addable.take(12).forEach { w ->
                                FilterChip(
                                    selected = false,
                                    onClick = { onAddMember(w) },
                                    label = { Text("+ ${w.displayName}") }
                                )
                            }
                        }
                    }
                }

                conversation.participantIds.forEach { uid ->
                    val w = writersById[uid]
                    val name = conversation.memberDisplayName(uid, writersById)
                    val realShortName = (w?.displayName ?: conversation.participantNames[uid] ?: "Writer").shortChatDisplayName()
                    val hasNick = !conversation.memberNicknames[uid].isNullOrBlank()
                    val isCreator = uid == conversation.createdBy
                    val isMemberAdmin = uid in conversation.adminIds || isCreator
                    val isMemberMod = uid in conversation.moderatorIds && !isMemberAdmin
                    val roleLabel = when {
                        isCreator -> "Creator"
                        isMemberAdmin -> "Admin"
                        isMemberMod -> "Moderator"
                        else -> "Member"
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            WriterAvatar(
                                displayName = name,
                                avatarKey = w?.avatarKey ?: "quill_navy",
                                avatarData = w?.avatarData,
                                sizeDp = 32,
                                isOnline = w?.isCurrentlyOnline() == true
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = if (hasNick) "$roleLabel • $realShortName" else roleLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LavenderAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (uid != currentUserId && !isCreator) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (isAdmin) {
                                    TextButton(
                                        onClick = {
                                            val nextRole = when {
                                                !isMemberAdmin && !isMemberMod -> "MODERATOR"
                                                isMemberMod -> "ADMIN"
                                                else -> "MEMBER"
                                            }
                                            onSetMemberRole(uid, nextRole)
                                        }
                                    ) {
                                        Text(
                                            when {
                                                !isMemberAdmin && !isMemberMod -> "Make Mod"
                                                isMemberMod -> "Make Admin"
                                                else -> "Demote"
                                            },
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                                if (isAdmin || (isStaff && !isMemberAdmin)) {
                                    IconButton(
                                        onClick = { onRemoveMember(uid) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Remove member", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onToggleMute) {
                        Icon(if (isMuted) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff, null, Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isMuted) "Unmute Group" else "Mute Group")
                    }
                    OutlinedButton(onClick = onReportGroup) {
                        Icon(Icons.Default.Flag, null, Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Report Group")
                    }
                    Button(
                        onClick = onLeaveGroup,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Leave Group")
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )

    if (showNicknamesDialog) {
        ChatNicknamesDialog(
            conversation = conversation,
            currentUserId = currentUserId,
            writersById = writersById,
            onSaveNickname = onUpdateMemberNickname,
            onDismiss = { showNicknamesDialog = false }
        )
    }
}

@Composable
fun ChatNicknamesDialog(
    conversation: Conversation,
    currentUserId: String,
    writersById: Map<String, UserProfile>,
    onSaveNickname: (targetUid: String, nickname: String) -> Unit,
    onDismiss: () -> Unit
) {
    var editingUid by remember { mutableStateOf<String?>(null) }
    var draftNickname by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Edit, contentDescription = null, tint = LavenderAccent)
                Text("Chat Nicknames")
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Set custom nicknames shown only inside this conversation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                conversation.participantIds.forEach { uid ->
                    val profile = writersById[uid]
                    val realShortName = (profile?.displayName?.takeIf { it.isNotBlank() }
                        ?: conversation.participantNames[uid]
                        ?: if (uid == currentUserId) "You" else "Writer").shortChatDisplayName()
                    val currentNick = conversation.memberNicknames[uid].orEmpty()
                    val isEditing = editingUid == uid

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                WriterAvatar(
                                    displayName = currentNick.ifBlank { realShortName },
                                    avatarKey = profile?.avatarKey ?: "quill_navy",
                                    avatarData = profile?.avatarData,
                                    sizeDp = 36,
                                    isOnline = false
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = currentNick.ifBlank { realShortName },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (currentNick.isNotBlank()) {
                                            "Real name: $realShortName"
                                        } else {
                                            if (uid == currentUserId) "You • Set nickname" else "Set nickname"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (!isEditing) {
                                    IconButton(
                                        onClick = {
                                            editingUid = uid
                                            draftNickname = currentNick
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("edit_nickname_button_$uid")
                                    ) {
                                        Icon(
                                            Icons.Default.Edit,
                                            contentDescription = "Edit nickname for $realShortName",
                                            tint = LavenderAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            if (isEditing) {
                                OutlinedTextField(
                                    value = draftNickname,
                                    onValueChange = { if (it.length <= 32) draftNickname = it },
                                    label = { Text("Nickname (max 32)") },
                                    placeholder = { Text(realShortName) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("nickname_input_$uid")
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (currentNick.isNotBlank()) {
                                        TextButton(
                                            onClick = {
                                                onSaveNickname(uid, "")
                                                editingUid = null
                                            }
                                        ) { Text("Reset") }
                                    }
                                    Spacer(Modifier.weight(1f))
                                    TextButton(onClick = { editingUid = null }) { Text("Cancel") }
                                    Button(
                                        onClick = {
                                            onSaveNickname(uid, draftNickname.trim())
                                            editingUid = null
                                        },
                                        modifier = Modifier.testTag("save_nickname_button_$uid")
                                    ) { Text("Save") }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
fun GroupMediaGalleryDialog(
    messages: List<DirectMessage>,
    onInspectImage: (String) -> Unit,
    onSaveDocument: (DirectMessage) -> Unit,
    onDismiss: () -> Unit
) {
    var tab by remember { mutableStateOf("Photos") }
    val photos = remember(messages) { messages.filter { it.messageType == "IMAGE" && !it.mediaData.isNullOrBlank() } }
    val videos = remember(messages) { messages.filter { it.messageType == "VIDEO" } }
    val docs = remember(messages) { messages.filter { it.messageType == "DOCUMENT" } }
    val audios = remember(messages) { messages.filter { it.messageType == "VOICE" || it.messageType == "VOICE_POETRY" } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Group Media & Files Gallery") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "Photos" to "Photos (${photos.size})",
                        "Videos" to "Videos (${videos.size})",
                        "Docs" to "Docs (${docs.size})",
                        "Audio" to "Audio (${audios.size})"
                    ).forEach { (k, l) ->
                        FilterChip(selected = tab == k, onClick = { tab = k }, label = { Text(l) })
                    }
                }

                LazyColumn(
                    modifier = Modifier.heightIn(min = 120.dp, max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (tab) {
                        "Photos" -> {
                            if (photos.isEmpty()) item { Text("No photos shared in this chat yet.", style = MaterialTheme.typography.bodySmall) }
                            items(photos, key = { "gal_p_${it.id}" }) { m ->
                                val bmp = MediaUtils.rememberBase64Bitmap(m.mediaData)
                                if (bmp != null) {
                                    Card(
                                        modifier = Modifier.fillMaxWidth().clickable { m.mediaData?.let(onInspectImage) },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = "Shared photo by ${m.senderName}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxWidth().height(130.dp)
                                        )
                                        Text("Shared by ${m.senderName}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(8.dp))
                                    }
                                }
                            }
                        }
                        "Videos" -> {
                            if (videos.isEmpty()) item { Text("No videos shared yet.", style = MaterialTheme.typography.bodySmall) }
                            items(videos, key = { "gal_v_${it.id}" }) { m ->
                                Card(shape = RoundedCornerShape(12.dp)) {
                                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.PlayArrow, null, tint = LavenderAccent)
                                        Spacer(Modifier.width(8.dp))
                                        Column {
                                            Text(m.text.ifBlank { "Video clip" }, style = MaterialTheme.typography.titleSmall)
                                            Text("By ${m.senderName} • ${m.audioDurationSec.formatMmSs()}", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                        "Docs" -> {
                            if (docs.isEmpty()) item { Text("No documents shared yet.", style = MaterialTheme.typography.bodySmall) }
                            items(docs, key = { "gal_d_${it.id}" }) { m ->
                                Card(shape = RoundedCornerShape(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.AttachFile, null, tint = LavenderAccent)
                                            Spacer(Modifier.width(8.dp))
                                            Column {
                                                Text(m.documentName ?: "Document", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("By ${m.senderName}", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                        TextButton(onClick = { onSaveDocument(m) }) { Text("Save") }
                                    }
                                }
                            }
                        }
                        else -> {
                            if (audios.isEmpty()) item { Text("No voice notes or voice poetry shared yet.", style = MaterialTheme.typography.bodySmall) }
                            items(audios, key = { "gal_a_${it.id}" }) { m ->
                                Card(shape = RoundedCornerShape(12.dp)) {
                                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.GraphicEq, null, tint = LavenderAccent)
                                        Spacer(Modifier.width(8.dp))
                                        Column {
                                            Text(m.voiceTitle?.takeIf { it.isNotBlank() } ?: "Voice Recording", style = MaterialTheme.typography.titleSmall)
                                            Text("By ${m.senderName} • ${m.audioDurationSec.formatMmSs()}", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun CreatePollDialog(
    onDismiss: () -> Unit,
    onCreatePoll: (question: String, options: List<String>, allowMultiple: Boolean, isAnonymous: Boolean, durationHours: Long) -> Unit
) {
    var question by remember { mutableStateOf("") }
    val options = remember { mutableStateListOf("", "") }
    var allowMultiple by remember { mutableStateOf(false) }
    var isAnonymous by remember { mutableStateOf(false) }
    var durationHours by remember { mutableLongStateOf(24L) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.HowToVote, null, tint = LavenderAccent)
                Text("Create Group Poll")
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    label = { Text("Poll Question *") },
                    modifier = Modifier.fillMaxWidth().testTag("poll_question_input")
                )
                options.forEachIndexed { idx, opt ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = opt,
                            onValueChange = { options[idx] = it },
                            label = { Text("Option ${idx + 1}") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        if (options.size > 2) {
                            IconButton(
                                onClick = { options.removeAt(idx) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Remove option")
                            }
                        }
                    }
                }
                if (options.size < 8) {
                    TextButton(onClick = { options.add("") }) {
                        Icon(Icons.Default.Add, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Option")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Allow multiple choices", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = allowMultiple, onCheckedChange = { allowMultiple = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Anonymous voting", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isAnonymous, onCheckedChange = { isAnonymous = it })
                }
                Text("Poll Deadline", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(6L to "6h", 24L to "24h", 72L to "3d", 168L to "7d").forEach { (h, label) ->
                        FilterChip(
                            selected = durationHours == h,
                            onClick = { durationHours = h },
                            label = { Text(label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            val cleanOpts = options.map { it.trim() }.filter { it.isNotEmpty() }
            Button(
                onClick = { onCreatePoll(question.trim(), cleanOpts, allowMultiple, isAnonymous, durationHours) },
                enabled = question.trim().isNotEmpty() && cleanOpts.size >= 2,
                modifier = Modifier.testTag("confirm_create_poll_button")
            ) {
                Text("Launch Poll")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun GroupPollCard(
    poll: GroupPoll,
    currentUserId: String,
    canClose: Boolean,
    onVote: (List<Int>) -> Unit,
    onClosePoll: () -> Unit
) {
    val alreadyVoted = currentUserId in poll.votesByUser
    val isClosed = poll.isClosedNow()
    val totalVotes = poll.votesByUser.size.coerceAtLeast(0)
    val selectedDraft = remember(poll.id) { mutableStateListOf<Int>() }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
        border = BorderStroke(1.dp, LavenderAccent.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.HowToVote, null, tint = LavenderAccent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = buildString {
                            append(if (poll.isAnonymous) "Anonymous Poll" else "Group Poll")
                            if (poll.allowMultiple) append(" • Multi-choice")
                            if (isClosed) append(" • Closed")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = LavenderAccent
                    )
                }
                Text("$totalVotes vote(s)", style = MaterialTheme.typography.labelSmall)
            }

            Text(poll.question, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

            poll.options.forEachIndexed { idx, opt ->
                val count = poll.votesByUser.values.count { idx in it }
                val pct = if (totalVotes > 0) count.toFloat() / totalVotes.toFloat() else 0f
                val isUserVote = poll.votesByUser[currentUserId]?.contains(idx) == true
                val isPickedDraft = idx in selectedDraft

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isUserVote || isPickedDraft) LavenderAccent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !alreadyVoted && !isClosed) {
                            if (poll.allowMultiple) {
                                if (idx in selectedDraft) selectedDraft.remove(idx) else selectedDraft.add(idx)
                            } else {
                                onVote(listOf(idx))
                            }
                        }
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                if (!alreadyVoted && !isClosed) {
                                    if (poll.allowMultiple) {
                                        Checkbox(
                                            checked = isPickedDraft,
                                            onCheckedChange = { c ->
                                                if (c && idx !in selectedDraft) selectedDraft.add(idx) else if (!c) selectedDraft.remove(idx)
                                            }
                                        )
                                    } else {
                                        RadioButton(selected = false, onClick = { onVote(listOf(idx)) })
                                    }
                                } else if (isUserVote) {
                                    Icon(Icons.Default.Check, null, tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                }
                                Text(opt, style = MaterialTheme.typography.bodyMedium)
                            }
                            Text(
                                text = "$count (${(pct * 100).toInt()}%)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (alreadyVoted || isClosed || totalVotes > 0) {
                            LinearProgressIndicator(
                                progress = { pct },
                                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp)),
                                color = if (isUserVote) EmeraldSuccess else LavenderAccent
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (poll.allowMultiple && !alreadyVoted && !isClosed) {
                    Button(
                        onClick = { onVote(selectedDraft.toList()) },
                        enabled = selectedDraft.isNotEmpty()
                    ) { Text("Submit Vote") }
                } else {
                    Text(
                        text = if (alreadyVoted) "You voted • Duplicate votes prevented" else if (isClosed) "Voting closed" else "Tap option to vote",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (canClose && !isClosed) {
                    TextButton(onClick = onClosePoll) { Text("Close Poll") }
                }
            }
        }
    }
}
