package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.runtime.key
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.NOTE_REACTION_EMOJIS
import com.example.data.NoteColorPreset
import com.example.data.NoteFontStyle
import com.example.data.NoteNotificationPrefs
import com.example.data.PrivateNote
import com.example.data.SharedNote
import com.example.data.SharedNoteReply
import com.example.data.UserProfile
import com.example.data.formatNoteDateTimeShort
import com.example.ui.components.AnimatedStickyNoteSurface
import com.example.ui.components.WriterAvatar
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.RosePoetry

import com.example.data.NoteChecklistItem
import com.example.data.displayTitleOrSnippet

@Composable
fun SharePrivateNoteDialog(
    note: PrivateNote,
    friends: List<UserProfile>,
    onDismiss: () -> Unit,
    onConfirmShare: (recipients: List<UserProfile>, editorIds: List<String>, allowCopy: Boolean, trackViews: Boolean) -> Unit
) {
    val selectedIds = remember { mutableStateListOf<String>() }
    val editorIds = remember { mutableStateListOf<String>() }
    var allowCopy by remember { mutableStateOf(note.allowRecipientCopy) }
    var trackViews by remember { mutableStateOf(note.trackViews) }
    var search by remember { mutableStateOf("") }

    val filtered = remember(friends, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) friends
        else friends.filter { it.displayName.lowercase().contains(q) || it.username.lowercase().contains(q) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Share Sticky Note", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Recipients see your live updates as View-only by default. Turn on \"Can edit\" for friends you want to co-edit with you.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search friends...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (filtered.isEmpty()) {
                    Text(
                        text = if (friends.isEmpty()) "Add ANGELRYN friends first to share private notes." else "No matching friends found.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 190.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(filtered, key = { it.userId }) { friend ->
                            val checked = friend.userId in selectedIds
                            val canEdit = friend.userId in editorIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        if (checked) {
                                            selectedIds.remove(friend.userId)
                                            editorIds.remove(friend.userId)
                                        } else {
                                            selectedIds.add(friend.userId)
                                        }
                                    }
                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        if (it && !checked) selectedIds.add(friend.userId)
                                        else if (!it) {
                                            selectedIds.remove(friend.userId)
                                            editorIds.remove(friend.userId)
                                        }
                                    }
                                )
                                WriterAvatar(
                                    displayName = friend.displayName,
                                    avatarKey = friend.avatarKey,
                                    avatarData = friend.avatarData,
                                    sizeDp = 32
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(friend.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("@${friend.username}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (checked) {
                                    FilterChip(
                                        selected = canEdit,
                                        onClick = {
                                            if (canEdit) editorIds.remove(friend.userId)
                                            else editorIds.add(friend.userId)
                                        },
                                        label = { Text(if (canEdit) "Can edit" else "View", fontSize = 11.sp) }
                                    )
                                }
                            }
                        }
                    }
                }
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Allow recipient to save own copy", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Switch(checked = allowCopy, onCheckedChange = { allowCopy = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Track who viewed this note", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Switch(checked = trackViews, onCheckedChange = { trackViews = it })
                }
            }
        },
        confirmButton = {
            Button(
                enabled = selectedIds.isNotEmpty(),
                onClick = {
                    val chosen = friends.filter { it.userId in selectedIds }
                    onConfirmShare(chosen, editorIds.toList(), allowCopy, trackViews)
                },
                modifier = Modifier.testTag("confirm_share_private_note_button")
            ) {
                Text("Share (${selectedIds.size})")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostStickyNoteToFeedDialog(
    note: PrivateNote,
    onDismiss: () -> Unit,
    onPublishToFeed: (
        colorKey: String,
        fontStyle: String,
        audience: String,
        caption: String,
        hashtags: List<String>
    ) -> Unit
) {
    var colorKey by remember { mutableStateOf(note.colorKey.takeIf { it != NoteColorPreset.CUSTOM.name } ?: NoteColorPreset.YELLOW.name) }
    var fontStyle by remember { mutableStateOf(note.fontStyle) }
    var audience by remember { mutableStateOf("PUBLIC") }
    var caption by remember { mutableStateOf("") }
    var hashtagsRaw by remember { mutableStateOf("#StickyNote #ANGELRYN") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Post This Note to Feed", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Editing your private note later will NOT change the published News Feed post.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AnimatedStickyNoteSurface(
                    title = note.title,
                    body = listOfNotNull(caption.trim().takeIf { it.isNotEmpty() }, note.body).joinToString("\n\n"),
                    colorKey = colorKey,
                    customColorHex = note.customColorHex,
                    fontStyleKey = fontStyle,
                    paperTextureKey = note.paperTexture,
                    borderStyleKey = note.borderStyle,
                    stickers = note.stickers,
                    emoji = note.emoji,
                    dateLabel = note.noteDateLabel,
                    maxBodyLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Background Color", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NoteColorPreset.entries.filter { it != NoteColorPreset.CUSTOM }.forEach { preset ->
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(preset.bgHex))
                                .border(
                                    width = if (colorKey == preset.name) 3.dp else 1.dp,
                                    color = if (colorKey == preset.name) LavenderAccent else Color.Gray.copy(alpha = 0.4f),
                                    shape = CircleShape
                                )
                                .clickable { colorKey = preset.name },
                            contentAlignment = Alignment.Center
                        ) {
                            if (colorKey == preset.name) {
                                Icon(Icons.Default.Check, contentDescription = preset.label, tint = Color(preset.inkHex), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                Text("Font Style", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    NoteFontStyle.entries.forEach { f ->
                        FilterChip(
                            selected = fontStyle == f.name,
                            onClick = { fontStyle = f.name },
                            label = { Text(f.label) }
                        )
                    }
                }
                Text("Audience", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("PUBLIC" to "Public", "FOLLOWERS" to "Followers", "PRIVATE" to "Only Me").forEach { (key, label) ->
                        FilterChip(
                            selected = audience == key,
                            onClick = { audience = key },
                            label = { Text(label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it.take(280) },
                    label = { Text("Caption (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = hashtagsRaw,
                    onValueChange = { hashtagsRaw = it.take(180) },
                    label = { Text("Hashtags (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val tags = hashtagsRaw.split(Regex("[\\s,]+")).filter { it.isNotBlank() }.take(8)
                    onPublishToFeed(colorKey, fontStyle, audience, caption.trim(), tags)
                },
                modifier = Modifier.testTag("publish_note_to_feed_button")
            ) {
                Text("Post to Feed")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddStickyNoteToStoryDialog(
    note: PrivateNote,
    onDismiss: () -> Unit,
    onPublishToStory: (
        colorKey: String,
        audience: String,
        musicTitle: String,
        musicArtist: String,
        musicVideoId: String
    ) -> Unit
) {
    var colorKey by remember { mutableStateOf(note.colorKey.takeIf { it != NoteColorPreset.CUSTOM.name } ?: NoteColorPreset.YELLOW.name) }
    var audience by remember { mutableStateOf("PUBLIC") }
    var musicTitle by remember { mutableStateOf("") }
    var musicArtist by remember { mutableStateOf("") }
    var musicVideoId by remember { mutableStateOf("") }
    var showMusicPicker by remember { mutableStateOf(false) }
    var isPreviewPlaying by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = {
            isPreviewPlaying = false
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Add Sticky Note to Story", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    IconButton(onClick = {
                        isPreviewPlaying = false
                        onDismiss()
                    }) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 320.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFF0F172A))
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedStickyNoteSurface(
                        title = note.title,
                        body = note.body,
                        colorKey = colorKey,
                        customColorHex = note.customColorHex,
                        fontStyleKey = note.fontStyle,
                        paperTextureKey = note.paperTexture,
                        borderStyleKey = note.borderStyle,
                        stickers = note.stickers,
                        emoji = note.emoji,
                        dateLabel = note.noteDateLabel,
                        subtitleBadge = if (musicTitle.isNotBlank()) "♪ $musicTitle" else "ANGELRYN Story",
                        maxBodyLines = 10,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Text("Story Sticky Color", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NoteColorPreset.entries.filter { it != NoteColorPreset.CUSTOM }.forEach { preset ->
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(preset.bgHex))
                                .border(
                                    width = if (colorKey == preset.name) 3.dp else 1.dp,
                                    color = if (colorKey == preset.name) LavenderAccent else Color.Gray.copy(alpha = 0.4f),
                                    shape = CircleShape
                                )
                                .clickable { colorKey = preset.name },
                            contentAlignment = Alignment.Center
                        ) {
                            if (colorKey == preset.name) {
                                Icon(Icons.Default.Check, contentDescription = preset.label, tint = Color(preset.inkHex), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                Text("Story Audience", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("PUBLIC" to "Public", "FOLLOWERS" to "Followers", "CLOSE_FRIENDS" to "Close Friends").forEach { (key, label) ->
                        FilterChip(
                            selected = audience == key,
                            onClick = { audience = key },
                            label = { Text(label) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.MusicNote, contentDescription = null, tint = LavenderAccent, modifier = Modifier.size(18.dp))
                        Text("Optional Story Music", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(onClick = { showMusicPicker = true }) {
                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Browse YouTube Music")
                    }
                }
                if (musicVideoId.isNotBlank() && isPreviewPlaying) {
                    key(musicVideoId) {
                        com.example.ui.components.YouTubeAudioWebView(
                            videoId = musicVideoId,
                            startSec = 0L,
                            isPlaying = true,
                            maxDurationSec = 50L,
                            title = musicTitle,
                            artist = musicArtist,
                            onEnded = { isPreviewPlaying = false }
                        )
                    }
                }
                if (musicVideoId.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = LavenderAccent.copy(alpha = 0.12f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isPreviewPlaying = !isPreviewPlaying }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(onClick = { isPreviewPlaying = !isPreviewPlaying }) {
                                Icon(
                                    imageVector = if (isPreviewPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isPreviewPlaying) "Pause preview" else "Play preview",
                                    tint = LavenderAccent
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(musicTitle.ifBlank { "YouTube Track" }, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                                Text(
                                    text = "${musicArtist.ifBlank { "YouTube Music" }} • ${if (isPreviewPlaying) "Playing sound" else "Tap to play"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = {
                                isPreviewPlaying = false
                                musicVideoId = ""
                                musicTitle = ""
                                musicArtist = ""
                            }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear music", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = musicTitle,
                    onValueChange = { musicTitle = it.take(80) },
                    label = { Text("Song Title (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = musicArtist,
                    onValueChange = { musicArtist = it.take(60) },
                    label = { Text("Artist (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = musicVideoId,
                    onValueChange = { raw ->
                        val extracted = com.example.ui.components.YouTubeMusicService.extractVideoIdFromUrl(raw)
                        musicVideoId = (extracted ?: raw).trim().take(20)
                    },
                    label = { Text("YouTube Video ID or URL (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = {
                        isPreviewPlaying = false
                        onPublishToStory(colorKey, audience, musicTitle.trim(), musicArtist.trim(), musicVideoId.trim())
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("publish_note_to_story_button")
                ) {
                    Text("Publish to My Story")
                }
            }
        }
    }

    if (showMusicPicker) {
        com.example.ui.components.YouTubeMusicPickerDialog(
            title = "Pick Story Music",
            showStartTimeTrim = false,
            initialSelectedVideoId = musicVideoId,
            onDismiss = { showMusicPicker = false },
            onSelectTrack = { track, _ ->
                musicVideoId = track.videoId
                musicTitle = track.title
                musicArtist = track.artist
                isPreviewPlaying = true
                showMusicPicker = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SharedNoteReaderDialog(
    share: SharedNote,
    currentUserId: String,
    replies: List<SharedNoteReply>,
    onDismiss: () -> Unit,
    onReact: (String) -> Unit,
    onSendReply: (String) -> Unit,
    onSaveCopy: () -> Unit,
    onRevokeAccess: () -> Unit,
    onRemoveRecipient: (String) -> Unit,
    onToggleRecipientEdit: (String, Boolean) -> Unit = { _, _ -> },
    onSaveCollabEdit: (title: String, body: String, checklist: List<NoteChecklistItem>) -> Unit = { _, _, _ -> },
    onSyncLatestFromOriginal: (() -> Unit)? = null
) {
    val isOwner = share.ownerId == currentUserId
    val canEdit = share.canUserEditContent(currentUserId) && !share.revoked
    var flipped by remember { mutableStateOf(false) }
    var editingCollab by remember { mutableStateOf(false) }
    var editTitle by remember(share.id, share.title) { mutableStateOf(share.title) }
    var editBody by remember(share.id, share.body) { mutableStateOf(share.body) }
    var replyText by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        WriterAvatar(
                            displayName = share.ownerName,
                            avatarKey = share.ownerAvatarKey,
                            avatarData = share.ownerAvatarData,
                            sizeDp = 36
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(share.ownerName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                when {
                                    isOwner -> "Shared by you (${share.editorIds.size} editor)"
                                    canEdit -> "Collaborative edit allowed • @${share.ownerUsername}"
                                    else -> "View-only live note • @${share.ownerUsername}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
                }

                AnimatedStickyNoteSurface(
                    title = share.title,
                    body = share.body,
                    colorKey = share.colorKey,
                    customColorHex = share.customColorHex,
                    fontStyleKey = share.fontStyle,
                    paperTextureKey = share.paperTexture,
                    borderStyleKey = share.borderStyle,
                    shadowLevel = share.shadowLevel,
                    textSizeSp = share.textSizeSp,
                    stickers = share.stickers,
                    emoji = share.emoji,
                    dateLabel = share.noteDateLabel,
                    imageData = share.imageData,
                    moodKey = share.mood,
                    subtitleBadge = "Tap note to flip for info",
                    flipped = flipped,
                    maxBodyLines = 18,
                    onClick = { flipped = !flipped },
                    backContent = { ink, muted ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Shared Note Info", fontWeight = FontWeight.Bold, color = ink)
                            Text("Author: ${share.ownerName} (@${share.ownerUsername})", color = muted, style = MaterialTheme.typography.bodySmall)
                            Text("Access: ${if (share.revoked) "Revoked" else "Read-only for recipients"}", color = muted, style = MaterialTheme.typography.bodySmall)
                            Text("Allow copy: ${if (share.allowRecipientCopy) "Yes" else "No"}", color = muted, style = MaterialTheme.typography.bodySmall)
                            if (share.trackViews) {
                                Text("Views recorded: ${share.viewedBy.size}", color = ink, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                share.viewedBy.entries.sortedByDescending { it.value }.take(8).forEach { (uid, ms) ->
                                    Text("• ${share.viewerNames[uid] ?: "Friend"} — ${formatNoteDateTimeShort(ms)}", color = muted, style = MaterialTheme.typography.labelSmall)
                                }
                            } else {
                                Text("View tracking is turned off for this note.", color = muted, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                // Reactions row
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val myReaction = share.reactions[currentUserId]
                    NOTE_REACTION_EMOJIS.forEach { emo ->
                        val count = share.reactions.values.count { it == emo }
                        val selected = myReaction == emo
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) LavenderAccent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (selected) BorderStroke(1.dp, LavenderAccent) else null,
                            modifier = Modifier.clickable(enabled = !share.revoked) { onReact(emo) }
                        ) {
                            Text(
                                text = if (count > 0) "$emo $count" else emo,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                // Collaborative Edit Controls (owner or granted editor)
                if (canEdit) {
                    if (editingCollab) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Co-Edit Shared Note", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                                OutlinedTextField(
                                    value = editTitle,
                                    onValueChange = { editTitle = it.take(160) },
                                    label = { Text("Title (optional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = editBody,
                                    onValueChange = { editBody = it.take(50_000) },
                                    label = { Text("Content") },
                                    minLines = 3,
                                    maxLines = 8,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = {
                                        onSaveCollabEdit(editTitle, editBody, share.checklistItems)
                                        editingCollab = false
                                    }, modifier = Modifier.weight(1f)) { Text("Save Update") }
                                    TextButton(onClick = { editingCollab = false }) { Text("Cancel") }
                                }
                            }
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(onClick = { editingCollab = true }, modifier = Modifier.weight(1f)) {
                                Text(if (isOwner) "Edit Live Note" else "Co-Edit Note")
                            }
                            if (!isOwner && share.allowRecipientCopy) {
                                OutlinedButton(onClick = onSaveCopy, modifier = Modifier.testTag("save_shared_note_copy_button")) {
                                    Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Copy")
                                }
                            }
                        }
                    }
                } else if (!isOwner && share.allowRecipientCopy && !share.revoked) {
                    OutlinedButton(
                        onClick = onSaveCopy,
                        modifier = Modifier.fillMaxWidth().testTag("save_shared_note_copy_button")
                    ) {
                        Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save My Own Private Copy")
                    }
                }
                if (share.lastEditedByName.isNotBlank()) {
                    Text(
                        "Last edited by ${share.lastEditedByName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (isOwner) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp), tint = LavenderAccent)
                                Text("Recipients (${share.recipientIds.size}) • Viewed (${share.viewedBy.size})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            }
                            share.recipientIds.forEach { uid ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    val viewedAt = share.viewedBy[uid]
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(share.recipientNames[uid] ?: "Friend", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            if (viewedAt != null) "Opened ${formatNoteDateTimeShort(viewedAt)}" else "Not opened yet",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (!share.revoked) {
                                        val friendCanEdit = uid in share.editorIds
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            FilterChip(
                                                selected = friendCanEdit,
                                                onClick = { onToggleRecipientEdit(uid, !friendCanEdit) },
                                                label = { Text(if (friendCanEdit) "Can edit" else "View", fontSize = 11.sp) }
                                            )
                                            IconButton(onClick = { onRemoveRecipient(uid) }) {
                                                Icon(Icons.Default.PersonRemove, contentDescription = "Remove recipient", tint = RosePoetry)
                                            }
                                        }
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (onSyncLatestFromOriginal != null && !share.revoked) {
                                    OutlinedButton(onClick = onSyncLatestFromOriginal, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Sync Edit")
                                    }
                                }
                                if (!share.revoked) {
                                    Button(
                                        onClick = onRevokeAccess,
                                        colors = ButtonDefaults.buttonColors(containerColor = RosePoetry),
                                        modifier = Modifier.weight(1f).testTag("revoke_shared_note_button")
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Revoke")
                                    }
                                }
                            }
                        }
                    }
                }

                // Replies thread
                Text("Replies (${replies.size})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                if (replies.isEmpty()) {
                    Text("No replies yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        replies.forEach { rep ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(rep.senderName, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = LavenderAccent)
                                    Text(rep.text, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
                if (!share.revoked) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = replyText,
                            onValueChange = { replyText = it.take(500) },
                            placeholder = { Text("Write a reply...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            enabled = replyText.trim().isNotEmpty(),
                            onClick = {
                                val send = replyText.trim()
                                replyText = ""
                                onSendReply(send)
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send reply", tint = LavenderAccent)
                        }
                    }
                }
            }
        }
    }
}



@Composable
fun NoteNotifSettingsDialog(
    prefs: NoteNotificationPrefs,
    onDismiss: () -> Unit,
    onSave: (NoteNotificationPrefs) -> Unit
) {
    var cur by remember(prefs) { mutableStateOf(prefs) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Notes Notifications") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NotifToggleRow("Shared note received", cur.notifyShareReceived) { cur = cur.copy(notifyShareReceived = it) }
                NotifToggleRow("Someone viewed my shared note", cur.notifyNoteViewed) { cur = cur.copy(notifyNoteViewed = it) }
                NotifToggleRow("Note reminders", cur.notifyReminders) { cur = cur.copy(notifyReminders = it) }
                NotifToggleRow("Reactions on shared notes", cur.notifyReactions) { cur = cur.copy(notifyReactions = it) }
                NotifToggleRow("Replies on shared notes", cur.notifyReplies) { cur = cur.copy(notifyReplies = it) }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(cur); onDismiss() }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun NotifToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
