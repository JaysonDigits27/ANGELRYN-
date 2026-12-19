package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.data.LITERARY_EVENT_TYPES
import com.example.data.LiteraryEvent
import com.example.data.VoiceComment
import com.example.data.VoicePost
import com.example.ui.components.WriterAvatar
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LavenderContainer
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RosePoetry
import com.example.util.VoiceNotePlayer
import com.example.util.VoiceNoteRecorder
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceScreen(
    voicePosts: List<VoicePost>,
    comments: List<VoiceComment>,
    currentUserId: String,
    followingIds: Set<String>,
    isAdmin: Boolean,
    onSelectVoiceComments: (String?) -> Unit,
    onPublishVoice: (title: String, desc: String, category: String, audioData: String, durationSec: Long) -> Unit,
    onToggleLike: (VoicePost) -> Unit,
    onAddComment: (VoicePost, String) -> Unit,
    onDeleteVoice: (String) -> Unit,
    onFollowAuthor: (String) -> Unit,
    onAuthorClick: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val player = remember { VoiceNotePlayer() }
    var playingId by remember { mutableStateOf<String?>(null) }
    var showRecordDialog by remember { mutableStateOf(false) }
    var commentTarget by remember { mutableStateOf<VoicePost?>(null) }
    var selectedCategory by remember { mutableStateOf("All") }
    var playerError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { player.stop() }
    }

    val filtered = remember(voicePosts, selectedCategory) {
        if (selectedCategory == "All") voicePosts else voicePosts.filter { it.category == selectedCategory }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("ANGELRYN Voice", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("voice_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showRecordDialog = true },
                containerColor = LavenderAccent,
                contentColor = PureWhite,
                modifier = Modifier.testTag("record_voice_fab")
            ) {
                Icon(Icons.Default.Mic, contentDescription = "Record voice post")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("All", "Spoken Word", "Poetry Reading", "Voice Intro").forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }
            playerError?.let {
                Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.bodySmall)
            }
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (filtered.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.GraphicEq, null, tint = LavenderAccent, modifier = Modifier.size(36.dp))
                                Text("No voice recordings yet", fontWeight = FontWeight.SemiBold)
                                Text("Tap the mic button to share a spoken-word piece, poetry reading, or voice intro.", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                items(filtered, key = { it.id }) { post ->
                    val isPlaying = playingId == post.id
                    val liked = currentUserId in post.likedBy
                    val isFollowing = post.authorId in followingIds
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onAuthorClick(post.authorId) }
                                ) {
                                    WriterAvatar(post.authorName, post.authorAvatarKey, post.authorAvatarData, sizeDp = 40)
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(post.authorName, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                        Text("${post.category} • ${post.durationSec}s", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                if (post.authorId != currentUserId) {
                                    OutlinedButton(onClick = { onFollowAuthor(post.authorId) }) {
                                        Text(if (isFollowing) "Following" else "Follow")
                                    }
                                } else if (isAdmin || post.authorId == currentUserId) {
                                    IconButton(onClick = { onDeleteVoice(post.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete voice post", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                            Text(post.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            if (post.description.isNotBlank()) {
                                Text(post.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            // Player control bar
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = LavenderContainer.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            playerError = null
                                            scope.launch {
                                                val started = player.playOrPauseAsync(
                                                    context = context,
                                                    id = post.id,
                                                    base64Audio = post.audioData,
                                                    onCompletion = { playingId = null },
                                                    onError = { playerError = it; playingId = null }
                                                )
                                                playingId = if (started) post.id else null
                                            }
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(DeepNavy)
                                    ) {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                            contentDescription = if (isPlaying) "Pause audio" else "Play audio",
                                            tint = PureWhite
                                        )
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(if (isPlaying) "Playing..." else "Tap to listen", fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodyMedium)
                                        Text("Duration: ${post.durationSec}s", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Icon(Icons.Default.GraphicEq, null, tint = LavenderAccent)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onToggleLike(post) }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (liked) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = "Like voice post",
                                        tint = if (liked) RosePoetry else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("${post.likedBy.size}", style = MaterialTheme.typography.labelMedium)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            commentTarget = post
                                            onSelectVoiceComments(post.id)
                                        }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = "Comments")
                                    Spacer(Modifier.width(4.dp))
                                    Text("${post.commentsCount}", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRecordDialog) {
        RecordVoicePostDialog(
            onDismiss = { showRecordDialog = false },
            onPublish = { t, d, c, b64, dur ->
                onPublishVoice(t, d, c, b64, dur)
                showRecordDialog = false
            }
        )
    }

    commentTarget?.let { target ->
        VoiceCommentsDialog(
            post = target,
            comments = comments,
            onDismiss = {
                commentTarget = null
                onSelectVoiceComments(null)
            },
            onSend = { body -> onAddComment(target, body) }
        )
    }
}

@Composable
private fun RecordVoicePostDialog(
    onDismiss: () -> Unit,
    onPublish: (title: String, desc: String, category: String, audioData: String, durationSec: Long) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val recorder = remember(context) { VoiceNoteRecorder(context) }
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Spoken Word") }
    var isRecording by remember { mutableStateOf(false) }
    var encoded by remember { mutableStateOf<String?>(null) }
    var durationSec by remember { mutableStateOf(0L) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val startRec = {
        errorMsg = null
        recorder.startRecording()
            .onSuccess { isRecording = true }
            .onFailure { errorMsg = it.localizedMessage ?: "Microphone error." }
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startRec() else errorMsg = "Microphone permission is needed to record audio."
    }

    DisposableEffect(Unit) {
        onDispose { if (isRecording) recorder.stopAndEncode() }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Record Voice Post", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, "Close") }
                }
                OutlinedTextField(value = title, onValueChange = { title = it.take(120) }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it.take(400) }, label = { Text("Short note or verse summary") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Spoken Word", "Poetry Reading", "Voice Intro").forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
                errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                Button(
                    onClick = {
                        if (isRecording) {
                            scope.launch {
                                val res = recorder.stopAndEncodeAsync()
                                isRecording = false
                                if (res != null) {
                                    encoded = res.first
                                    durationSec = res.second
                                } else {
                                    errorMsg = "Recording too short. Try again."
                                }
                            }
                        } else {
                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                            if (granted) startRec() else permLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (isRecording) RosePoetry else LavenderAccent, contentColor = PureWhite)
                ) {
                    Icon(if (isRecording) Icons.Default.Stop else Icons.Default.Mic, null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (isRecording) "Stop Recording" else if (encoded == null) "Start Recording" else "Re-record")
                }
                if (encoded != null && !isRecording) {
                    Text("Audio ready (${durationSec}s)", color = EmeraldSuccess, style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = { encoded?.let { onPublish(title.trim().ifBlank { "Spoken Verse" }, desc, category, it, durationSec) } },
                    enabled = encoded != null && !isRecording,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepNavy, contentColor = PureWhite)
                ) {
                    Text("Publish to Voice")
                }
            }
        }
    }
}

@Composable
private fun VoiceCommentsDialog(
    post: VoicePost,
    comments: List<VoiceComment>,
    onDismiss: () -> Unit,
    onSend: (String) -> Unit
) {
    var draft by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Comments • ${post.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, "Close") }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (comments.isEmpty()) {
                        item { Text("No comments yet. Leave a kind note!", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                    items(comments, key = { it.id }) { c ->
                        Column {
                            Text(c.authorName, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelMedium)
                            Text(c.body, style = MaterialTheme.typography.bodySmall)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it.take(400) },
                        placeholder = { Text("Add a comment...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (draft.isNotBlank()) {
                                onSend(draft)
                                draft = ""
                            }
                        },
                        modifier = Modifier.size(48.dp).clip(CircleShape).background(DeepNavy)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, "Send comment", tint = PureWhite)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventsScreen(
    events: List<LiteraryEvent>,
    currentUserId: String,
    isAdmin: Boolean,
    onCreateEvent: (title: String, desc: String, type: String, dateLabel: String, dateMillis: Long, location: String, announcement: String) -> Unit,
    onToggleRsvp: (LiteraryEvent) -> Unit,
    onDeleteEvent: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var filterType by remember { mutableStateOf("All") }
    var showCreate by remember { mutableStateOf(false) }

    val filtered = remember(events, filterType) {
        if (filterType == "All") events else events.filter { it.eventType == filterType }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("ANGELRYN Events", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("events_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreate = true },
                containerColor = DeepNavy,
                contentColor = PureWhite,
                modifier = Modifier.testTag("create_event_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Create literary event")
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (listOf("All") + LITERARY_EVENT_TYPES).forEach { type ->
                    FilterChip(selected = filterType == type, onClick = { filterType = type }, label = { Text(type) })
                }
            }
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (filtered.isEmpty()) {
                    item {
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Event, null, tint = LiteraryGold, modifier = Modifier.size(36.dp))
                                Text("No upcoming literary events", fontWeight = FontWeight.SemiBold)
                                Text("Host a poetry competition, writing workshop, or spoken-word session!", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                items(filtered, key = { it.id }) { ev ->
                    val registered = currentUserId in ev.attendeeIds
                    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Surface(shape = RoundedCornerShape(12.dp), color = LavenderContainer) {
                                    Text(ev.eventType, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, color = DeepNavy, fontWeight = FontWeight.SemiBold)
                                }
                                if (isAdmin || ev.organizerId == currentUserId) {
                                    IconButton(onClick = { onDeleteEvent(ev.id) }) {
                                        Icon(Icons.Default.Delete, "Delete event", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                            Text(ev.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Hosted by ${ev.organizerName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (ev.description.isNotBlank()) Text(ev.description, style = MaterialTheme.typography.bodySmall)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.CalendarMonth, null, Modifier.size(16.dp), tint = LavenderAccent)
                                Text(ev.dateLabel.ifBlank { "Date TBA" }, style = MaterialTheme.typography.labelMedium)
                            }
                            if (ev.locationOrLink.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.LocationOn, null, Modifier.size(16.dp), tint = LiteraryGold)
                                    Text(ev.locationOrLink, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            if (ev.announcement.isNotBlank()) {
                                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)) {
                                    Text("Announcement: ${ev.announcement}", modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("${ev.attendeeIds.size} registered", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (registered) {
                                    OutlinedButton(onClick = { onToggleRsvp(ev) }) {
                                        Icon(Icons.Default.CheckCircle, null, tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Registered")
                                    }
                                } else {
                                    Button(
                                        onClick = { onToggleRsvp(ev) },
                                        colors = ButtonDefaults.buttonColors(containerColor = DeepNavy, contentColor = PureWhite)
                                    ) {
                                        Text("Register & Remind")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var eventType by remember { mutableStateOf(LITERARY_EVENT_TYPES.first()) }
        var dateLabel by remember { mutableStateOf("") }
        var location by remember { mutableStateOf("") }
        var announcement by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showCreate = false }) {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Create Literary Event", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { showCreate = false }) { Icon(Icons.Default.Close, "Close") }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it.take(120) }, label = { Text("Event title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LITERARY_EVENT_TYPES.forEach { t ->
                            FilterChip(selected = eventType == t, onClick = { eventType = t }, label = { Text(t) })
                        }
                    }
                    OutlinedTextField(value = dateLabel, onValueChange = { dateLabel = it.take(80) }, label = { Text("Date & Time (e.g., Dec 20, 7:00 PM PHT)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = location, onValueChange = { location = it.take(200) }, label = { Text("Room / Location / Link") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it.take(600) }, label = { Text("Description & mechanics") }, minLines = 2, maxLines = 4, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = announcement, onValueChange = { announcement = it.take(300) }, label = { Text("Announcement note (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onCreateEvent(title, desc, eventType, dateLabel, System.currentTimeMillis() + 86_400_000L, location, announcement)
                            showCreate = false
                        },
                        enabled = title.trim().length >= 3,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepNavy, contentColor = PureWhite)
                    ) {
                        Text("Publish Event")
                    }
                }
            }
        }
    }
}
