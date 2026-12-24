package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChangeHistory
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.PYRAMID_ROW_SEAT_NUMBERS
import com.example.data.PYRAMID_SEAT_COUNT
import com.example.data.PyramidChatMessage
import com.example.data.PyramidCheerGift
import com.example.data.PyramidJoinRequest
import com.example.data.PyramidRoom
import com.example.data.PyramidSeat
import com.example.data.PyramidStatus
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.formatMmSs
import com.example.data.pyramidTierLabel
import com.example.data.rankPyramidSeats
import com.example.data.formatPyramidDurationLabel
import com.example.games.BrickSoundEffect
import com.example.games.BrickSoundEngine
import com.example.ui.components.WriterAvatar
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RosePoetry
import com.example.util.VoiceNotePlayer
import com.example.util.VoiceNoteRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.sqrt

@Composable
fun PyramidLobbySection(
    roomsState: UiState<List<PyramidRoom>>,
    currentUserId: String = "",
    onEnterRoom: (PyramidRoom) -> Unit,
    onOpenCreate: () -> Unit,
    onEndRoom: (PyramidRoom) -> Unit = {},
    onDeleteRoom: (PyramidRoom) -> Unit = {}
) {
    val rooms = (roomsState as? UiState.Success)?.data.orEmpty()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = DeepNavy)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(DeepNavy, Color(0xFF28205A))
                        )
                    )
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(shape = RoundedCornerShape(10.dp), color = LiteraryGold) {
                            Text(
                                text = "▲ 12-SEAT TATSULOK",
                                color = DeepNavy,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = "Voice Competition Arena",
                            color = Color(0xFFD5C9FF),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    Text(
                        text = "Pyramid Voice Battle (12 Profiles)",
                        style = MaterialTheme.typography.titleLarge,
                        color = PureWhite,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "12 seats arranged in a triangle (1 Apex + 2 Royal + 4 Challengers + 5 Stage). Claim a seat, go live via voice, earn votes & claim the crown!",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFE3DCFA)
                    )
                    Button(
                        onClick = onOpenCreate,
                        colors = ButtonDefaults.buttonColors(containerColor = LiteraryGold, contentColor = DeepNavy),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_pyramid_room_button")
                    ) {
                        Icon(Icons.Default.ChangeHistory, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Create 12-Seat Voice Pyramid", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (rooms.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "No active Pyramid Voice Competitions yet. Tap above to open the first 12-seat Tatsulok stage!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            rooms.forEach { room ->
                val isLive = room.status == PyramidStatus.LIVE.name
                Card(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onEnterRoom(room) }
                        .testTag("pyramid_room_card_${room.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        WriterAvatar(
                            displayName = room.hostName,
                            avatarKey = room.hostAvatarKey,
                            avatarData = room.hostAvatarData,
                            sizeDp = 46,
                            isOnline = isLive
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isLive) RosePoetry else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = if (isLive) "● LIVE R${room.roundNumber}" else "ENDED",
                                        color = if (isLive) PureWhite else MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = room.category,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LavenderAccent
                                )
                            }
                            Text(
                                text = room.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Host: ${room.hostName} • ${room.viewerCount.coerceAtLeast(1L)} • ${formatPyramidDurationLabel(room.roundDurationSec)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (currentUserId.isNotBlank() && room.hostId == currentUserId) {
                            IconButton(
                                onClick = {
                                    if (isLive) onEndRoom(room) else onDeleteRoom(room)
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("pyramid_lobby_remove_${room.id}")
                            ) {
                                Icon(
                                    imageVector = if (isLive) Icons.Default.Stop else Icons.Default.DeleteOutline,
                                    contentDescription = if (isLive) "End stream" else "Delete room",
                                    tint = if (isLive) RosePoetry else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "Join",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CreatePyramidRoomDialog(
    categories: List<String>,
    onDismiss: () -> Unit,
    onCreate: (title: String, category: String, roundDurationSec: Long) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(categories.firstOrNull() ?: "Voice Battle") }
    var durationSec by remember { mutableLongStateOf(0L) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Open 12-Seat Voice Pyramid") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Launch a live Tatsulok stage with 12 voice seats. Choose No Limit for open hangouts or up to 5 hours for competitions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Competition Title") },
                    placeholder = { Text("e.g., Gabi ng Tinig at Tula") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("pyramid_title_input")
                )
                Text("Stream Duration (Optional)", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        0L to "No Limit",
                        300L to "5m",
                        1800L to "30m",
                        3600L to "1h",
                        7200L to "2h",
                        18000L to "5h"
                    ).forEach { (sec, label) ->
                        FilterChip(
                            selected = durationSec == sec,
                            onClick = { durationSec = sec },
                            label = { Text(label) }
                        )
                    }
                }
                Text("Theme", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Voice Battle", "Spoken Word", "Singing").forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(
                        title.trim().ifBlank { "Tatsulok Voice Arena" },
                        category,
                        durationSec
                    )
                },
                modifier = Modifier.testTag("confirm_create_pyramid_button")
            ) {
                Text("Go Live")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivePyramidStageView(
    room: PyramidRoom,
    currentUserId: String,
    seats: List<PyramidSeat>,
    messages: List<PyramidChatMessage>,
    writersById: Map<String, UserProfile> = emptyMap(),
    joinRequests: List<PyramidJoinRequest> = emptyList(),
    friends: List<UserProfile> = emptyList(),
    onBack: () -> Unit,
    onTakeSeat: (seatNumber: Int, previousSeatNumber: Int?) -> Unit,
    onLeaveSeat: (seatNumber: Int) -> Unit,
    onUpdateMicState: (seatNumber: Int, muted: Boolean, speaking: Boolean) -> Unit,
    onPublishVoiceClip: (seatNumber: Int, audioBase64: String, durationSec: Long) -> Unit,
    onCheerSeat: (PyramidSeat, PyramidCheerGift) -> Unit,
    onFinishRound: () -> Unit,
    onStartNextRound: () -> Unit,
    onSendChat: (String) -> Unit,
    onAdjustViewerCount: (Long) -> Unit,
    onAuthorClick: (String) -> Unit,
    onSubmitJoinRequest: (Long) -> Unit = {},
    onRespondJoinRequest: (PyramidJoinRequest, Boolean) -> Unit = { _, _ -> },
    onInviteFriend: (UserProfile) -> Unit = {},
    onEndRoom: () -> Unit = {},
    onSetHostActive: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var showLeaveDialog by remember { mutableStateOf(false) }

    val seatsByNumber = remember(seats) {
        seats.distinctBy { it.seatNumber }.associateBy { it.seatNumber.toInt() }
    }
    val mySeat = remember(seats, currentUserId) {
        seats.firstOrNull { it.userId == currentUserId }
    }
    val myJoinRequest = remember(joinRequests, currentUserId) {
        joinRequests.firstOrNull { it.userId == currentUserId }
    }
    val pendingRequests = remember(joinRequests) {
        joinRequests.filter { it.status == "PENDING" }
    }
    val ranked = remember(seats) { rankPyramidSeats(seats) }
    val championSeatNumber = remember(ranked) {
        ranked.firstOrNull { it.score > 0L }?.seatNumber?.toInt()
    }
    val isHost = room.hostId == currentUserId
    val isLive = room.status == PyramidStatus.LIVE.name
    val handleLeaveRequest = {
        if (isHost && isLive) {
            showLeaveDialog = true
        } else {
            onBack()
        }
    }
    BackHandler { handleLeaveRequest() }

    if (showLeaveDialog) {
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            title = { Text("Leave Voice Pyramid?") },
            text = {
                Text(
                    "Do you want to end this stream and remove it from the News Feed, or just step out and hide it while you're away?",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLeaveDialog = false
                        onEndRoom()
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RosePoetry, contentColor = PureWhite),
                    modifier = Modifier.testTag("pyramid_confirm_end_stream_button")
                ) {
                    Text("End Stream & Leave", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            showLeaveDialog = false
                            onSetHostActive(false)
                            onBack()
                        },
                        modifier = Modifier.testTag("pyramid_step_out_button")
                    ) {
                        Text("Step Out")
                    }
                    TextButton(onClick = { showLeaveDialog = false }) {
                        Text("Cancel")
                    }
                }
            }
        )
    }

    var remainingSec by remember(room.roundEndsAtMs, room.status) { mutableLongStateOf(0L) }
    var selectedSeatForSheet by remember { mutableStateOf<PyramidSeat?>(null) }
    var showInviteSheet by remember { mutableStateOf(false) }
    var showRequestsSheet by remember { mutableStateOf(false) }
    var autoPlayVoice by remember { mutableStateOf(true) }
    var lastAutoPlayedKey by remember(room.id) { mutableStateOf("") }
    var lastMsgCount by remember(room.id) { mutableLongStateOf(0L) }
    var lastPendingCount by remember(room.id) { mutableLongStateOf(0L) }
    var chatDraft by remember { mutableStateOf("") }
    var isRecordingClip by remember { mutableStateOf(false) }
    var recordingSec by remember { mutableLongStateOf(0L) }
    var playingSeatId by remember { mutableStateOf<String?>(null) }
    var audioStatusMsg by remember { mutableStateOf<String?>(null) }
    var micLiveEnabled by remember { mutableStateOf(false) }

    val voiceRecorder = remember(context) { VoiceNoteRecorder(context) }
    val voicePlayer = remember { VoiceNotePlayer() }

    // Auto-play newly arrived voice drops from other speakers so everyone hears live voice clearly
    val latestClipSeat = remember(seats) {
        seats.filter { !it.latestAudioData.isNullOrBlank() && it.latestAudioAtMs > 0L }
            .maxByOrNull { it.latestAudioAtMs }
    }
    LaunchedEffect(latestClipSeat?.seatNumber, latestClipSeat?.latestAudioAtMs, autoPlayVoice) {
        val seat = latestClipSeat ?: return@LaunchedEffect
        val key = "${seat.seatNumber}_${seat.latestAudioAtMs}"
        if (!autoPlayVoice || key == lastAutoPlayedKey) return@LaunchedEffect
        if (lastAutoPlayedKey.isEmpty()) {
            // Skip auto-playing historical clip on initial room join
            lastAutoPlayedKey = key
            return@LaunchedEffect
        }
        lastAutoPlayedKey = key
        if (seat.userId != currentUserId) {
            val started = voicePlayer.playOrPauseAsync(
                context = context,
                id = "seat_${seat.seatNumber}",
                base64Audio = seat.latestAudioData.orEmpty(),
                onCompletion = { playingSeatId = null },
                onError = { err -> audioStatusMsg = err }
            )
            playingSeatId = if (started) "seat_${seat.seatNumber}" else null
        }
    }

    // Subtle sound feedback on new cheers & join requests + auto-scroll chat
    LaunchedEffect(messages.size) {
        if (messages.size > lastMsgCount && lastMsgCount > 0L) {
            val newest = messages.lastOrNull()
            if (newest?.messageType == "CHEER" || newest?.messageType == "VOICE") {
                BrickSoundEngine.play(BrickSoundEffect.UI_CHIME)
            }
            if (chatDraft.isEmpty()) {
                val targetIndex = (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
                runCatching { listState.animateScrollToItem(targetIndex) }
            }
        }
        lastMsgCount = messages.size.toLong()
    }
    LaunchedEffect(pendingRequests.size) {
        if (isHost && pendingRequests.size > lastPendingCount && lastPendingCount >= 0L && pendingRequests.isNotEmpty()) {
            BrickSoundEngine.play(BrickSoundEffect.UI_CHIME)
        }
        lastPendingCount = pendingRequests.size.toLong()
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micLiveEnabled = true
            mySeat?.let { onUpdateMicState(it.seatNumber.toInt(), false, false) }
        } else {
            audioStatusMsg = "Microphone permission is required for Live Voice."
        }
    }

    val recordClipPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceRecorder.startRecording().onSuccess {
                isRecordingClip = true
                recordingSec = 0L
                audioStatusMsg = null
            }.onFailure { audioStatusMsg = it.localizedMessage ?: "Mic start failed." }
        } else {
            audioStatusMsg = "Microphone permission is required to broadcast voice."
        }
    }

    DisposableEffect(room.id, isHost) {
        onAdjustViewerCount(1L)
        if (isHost) {
            onSetHostActive(true)
        }
        onDispose {
            onAdjustViewerCount(-1L)
            voiceRecorder.release()
            voicePlayer.stop()
        }
    }

    // Live countdown timer
    LaunchedEffect(room.roundEndsAtMs, room.status) {
        while (isLive && room.roundEndsAtMs > 0L) {
            val left = ((room.roundEndsAtMs - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
            remainingSec = left
            delay(1000L)
        }
        remainingSec = 0L
    }

    // Recording elapsed counter (max 30s so clip stays crisp and fast)
    LaunchedEffect(isRecordingClip) {
        while (isRecordingClip) {
            delay(1000L)
            recordingSec += 1L
            if (recordingSec >= 25L && mySeat != null) {
                isRecordingClip = false
                val encoded = voiceRecorder.stopAndEncodeAsync()
                if (encoded != null) {
                    onPublishVoiceClip(mySeat.seatNumber.toInt(), encoded.first, encoded.second)
                }
            }
        }
    }

    // Real microphone amplitude detector when seated & mic is live (not recording clip)
    LaunchedEffect(micLiveEnabled, isRecordingClip, mySeat?.seatNumber) {
        val activeSeat = mySeat
        if (!micLiveEnabled || isRecordingClip || activeSeat == null) return@LaunchedEffect
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (!hasPerm) {
            micLiveEnabled = false
            return@LaunchedEffect
        }
        withContext(Dispatchers.IO) {
            val sampleRate = 8000
            val minBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf <= 0) return@withContext
            val buffer = ShortArray(minBuf)
            var audioRecord: AudioRecord? = null
            var lastSpeakingState = false
            var lastPushMs = 0L
            try {
                @SuppressLint("MissingPermission")
                val rec = AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf
                )
                audioRecord = rec
                if (rec.state != AudioRecord.STATE_INITIALIZED) return@withContext
                rec.startRecording()
                while (isActive) {
                    val read = rec.read(buffer, 0, buffer.size)
                    if (read > 0) {
                        var sumSq = 0.0
                        for (i in 0 until read) {
                            val s = buffer[i].toDouble()
                            sumSq += s * s
                        }
                        val rms = sqrt(sumSq / read)
                        val nowSpeaking = rms > 1400.0
                        val nowMs = System.currentTimeMillis()
                        if (nowSpeaking != lastSpeakingState && nowMs - lastPushMs > 650L) {
                            lastSpeakingState = nowSpeaking
                            lastPushMs = nowMs
                            onUpdateMicState(activeSeat.seatNumber.toInt(), false, nowSpeaking)
                        }
                    }
                    delay(180L)
                }
            } catch (_: Throwable) {
            } finally {
                runCatching { audioRecord?.stop() }
                runCatching { audioRecord?.release() }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        // Top Header Bar
        Surface(
            color = DeepNavy,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(onClick = handleLeaveRequest, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PureWhite)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(shape = RoundedCornerShape(8.dp), color = if (isLive) RosePoetry else Color(0xFF4F467A)) {
                            Text(
                                text = if (isLive) "● LIVE R${room.roundNumber}" else "ENDED",
                                color = PureWhite,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (isLive) {
                            Text(
                                text = if (room.roundEndsAtMs > 0L) remainingSec.formatMmSs() else "∞ OPEN LIVE",
                                color = LiteraryGold,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Visibility, contentDescription = null, tint = Color(0xFFD5C9FF), modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = "${room.viewerCount.coerceAtLeast(1L)}",
                                color = Color(0xFFD5C9FF),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                    Text(
                        text = room.title,
                        color = PureWhite,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                // Sound auto-play toggle
                IconButton(
                    onClick = {
                        autoPlayVoice = !autoPlayVoice
                        if (!autoPlayVoice) {
                            voicePlayer.stop()
                            playingSeatId = null
                        }
                    },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("pyramid_audio_toggle")
                ) {
                    Icon(
                        if (autoPlayVoice) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                        contentDescription = if (autoPlayVoice) "Mute voice auto-play" else "Unmute voice auto-play",
                        tint = if (autoPlayVoice) LiteraryGold else Color(0xFFB5B0CF)
                    )
                }
                // Invite friends button
                IconButton(
                    onClick = { showInviteSheet = true },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("pyramid_invite_button")
                ) {
                    Icon(
                        Icons.Default.PersonAdd,
                        contentDescription = "Invite friends to Voice Pyramid",
                        tint = PureWhite
                    )
                }
                // King / Host Join Requests badge button
                if (isHost) {
                    IconButton(
                        onClick = { showRequestsSheet = true },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("pyramid_requests_button")
                    ) {
                        BadgedBox(badge = {
                            if (pendingRequests.isNotEmpty()) {
                                Badge { Text("${pendingRequests.size}") }
                            }
                        }) {
                            Icon(
                                Icons.Default.PanTool,
                                contentDescription = "View join requests",
                                tint = if (pendingRequests.isNotEmpty()) LiteraryGold else PureWhite
                            )
                        }
                    }
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Winner banner if round ended
            if (!isLive && room.winnerName.isNotBlank()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = LiteraryGold.copy(alpha = 0.2f)),
                        border = BorderStroke(1.5.dp, LiteraryGold)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = LiteraryGold, modifier = Modifier.size(28.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Round ${room.roundNumber} Champion!", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Text(room.winnerName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }

            // 12-SEAT PYRAMID ("TATSULOK") STAGE
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = DeepNavy),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF141736), Color(0xFF231C52), Color(0xFF11152C))
                                )
                            )
                            .padding(vertical = 14.dp, horizontal = 8.dp)
                    ) {
                        val widthDp = maxWidth
                        // Decorative triangle outline behind the 12 seats
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val padX = size.width * 0.06f
                            val topY = size.height * 0.07f
                            val bottomY = size.height * 0.96f
                            val triPath = Path().apply {
                                moveTo(size.width / 2f, topY)
                                lineTo(size.width - padX, bottomY)
                                lineTo(padX, bottomY)
                                close()
                            }
                            drawPath(
                                path = triPath,
                                color = Color(0x22B4A0FF),
                                style = Stroke(width = 3f)
                            )
                            drawPath(
                                path = triPath,
                                brush = Brush.verticalGradient(
                                    listOf(Color(0x28FFD166), Color(0x0CB4A0FF), Color(0x05FFFFFF))
                                )
                            )
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "▲ TATSULOK VOICE STAGE • ${seats.size}/$PYRAMID_SEAT_COUNT",
                                style = MaterialTheme.typography.labelSmall,
                                color = LiteraryGold,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )

                            PYRAMID_ROW_SEAT_NUMBERS.forEachIndexed { rowIdx, seatNumbers ->
                                val avatarSize: Dp = when (rowIdx) {
                                    0 -> 58.dp
                                    1 -> 50.dp
                                    2 -> 44.dp
                                    else -> if (widthDp < 360.dp) 38.dp else 42.dp
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    seatNumbers.forEach { seatNum ->
                                        val occupant = seatsByNumber[seatNum]
                                        val profile = occupant?.let { writersById[it.userId] }
                                        val isChampion = occupant != null && championSeatNumber == seatNum
                                        val isMe = occupant?.userId == currentUserId
                                        PyramidSeatNode(
                                            seatNumber = seatNum,
                                            seat = occupant,
                                            profile = profile,
                                            avatarSize = avatarSize,
                                            isApex = seatNum == 1,
                                            isChampion = isChampion,
                                            isMe = isMe,
                                            isPlaying = occupant != null && playingSeatId == "seat_${seatNum}",
                                            onClick = {
                                                if (occupant != null) {
                                                    selectedSeatForSheet = occupant
                                                } else {
                                                    onTakeSeat(seatNum, mySeat?.seatNumber?.toInt())
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Non-seated viewer "Request to Join" / King Approval Banner
            if (mySeat == null && !isHost && isLive) {
                item {
                    val reqStatus = myJoinRequest?.status
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = when (reqStatus) {
                                "APPROVED" -> EmeraldSuccess.copy(alpha = 0.16f)
                                "PENDING" -> LiteraryGold.copy(alpha = 0.16f)
                                else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            }
                        ),
                        border = BorderStroke(
                            1.dp,
                            when (reqStatus) {
                                "APPROVED" -> EmeraldSuccess
                                "PENDING" -> LiteraryGold
                                else -> LavenderAccent
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = when (reqStatus) {
                                    "APPROVED" -> Icons.Default.Check
                                    else -> Icons.Default.PanTool
                                },
                                contentDescription = null,
                                tint = when (reqStatus) {
                                    "APPROVED" -> EmeraldSuccess
                                    "PENDING" -> LiteraryGold
                                    else -> MaterialTheme.colorScheme.primary
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when (reqStatus) {
                                        "APPROVED" -> "Approved by Host / King!"
                                        "PENDING" -> "Join Request Pending"
                                        "DECLINED" -> "Request Declined"
                                        else -> "Want to join the voice battle?"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = when (reqStatus) {
                                        "APPROVED" -> "Tap any open + seat on the triangle to speak!"
                                        "PENDING" -> "Waiting for ${room.hostName} to approve your mic entry."
                                        else -> "Send a request so the King / Host can enter you on stage."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (reqStatus != "APPROVED") {
                                Button(
                                    onClick = { onSubmitJoinRequest(0L) },
                                    enabled = reqStatus != "PENDING",
                                    modifier = Modifier.testTag("pyramid_request_join_button")
                                ) {
                                    Text(if (reqStatus == "PENDING") "Sent" else "Request")
                                }
                            }
                        }
                    }
                }
            }

            // Seated Voice Controls Bar
            mySeat?.let { mine ->
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "You're on Seat #${mine.seatNumber} • ${mine.score} pts",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(onClick = {
                                    micLiveEnabled = false
                                    onLeaveSeat(mine.seatNumber.toInt())
                                }) {
                                    Text("Leave Seat", color = MaterialTheme.colorScheme.error)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (micLiveEnabled) {
                                            micLiveEnabled = false
                                            onUpdateMicState(mine.seatNumber.toInt(), true, false)
                                        } else {
                                            val hasMic = ContextCompat.checkSelfPermission(
                                                context, Manifest.permission.RECORD_AUDIO
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (hasMic) {
                                                micLiveEnabled = true
                                                onUpdateMicState(mine.seatNumber.toInt(), false, false)
                                            } else {
                                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f).testTag("pyramid_mic_toggle_button")
                                ) {
                                    Icon(
                                        if (micLiveEnabled) Icons.Default.Mic else Icons.Default.MicOff,
                                        contentDescription = null,
                                        tint = if (micLiveEnabled) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (micLiveEnabled) "Mic ON" else "Mic OFF")
                                }

                                Button(
                                    onClick = {
                                        if (isRecordingClip) {
                                            isRecordingClip = false
                                            scope.launch {
                                                val encoded = voiceRecorder.stopAndEncodeAsync()
                                                if (encoded != null) {
                                                    onPublishVoiceClip(mine.seatNumber.toInt(), encoded.first, encoded.second)
                                                }
                                            }
                                        } else {
                                            val hasMic = ContextCompat.checkSelfPermission(
                                                context, Manifest.permission.RECORD_AUDIO
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (hasMic) {
                                                voiceRecorder.startRecording().onSuccess {
                                                    isRecordingClip = true
                                                    recordingSec = 0L
                                                    audioStatusMsg = null
                                                }.onFailure { audioStatusMsg = it.localizedMessage }
                                            } else {
                                                recordClipPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isRecordingClip) RosePoetry else LavenderAccent
                                    ),
                                    modifier = Modifier.weight(1.2f).testTag("pyramid_voice_drop_button")
                                ) {
                                    Icon(
                                        if (isRecordingClip) Icons.Default.Stop else Icons.Default.GraphicEq,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isRecordingClip) "Send ${recordingSec}s" else "Speak / Drop")
                                }
                            }
                            audioStatusMsg?.let { msg ->
                                Text(msg, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            // Host / Viewer Exit & Competition Controls
            if (isHost) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isLive) {
                            Button(
                                onClick = onFinishRound,
                                colors = ButtonDefaults.buttonColors(containerColor = LiteraryGold, contentColor = DeepNavy),
                                modifier = Modifier.weight(1f).testTag("pyramid_finish_round_button")
                            ) {
                                Icon(Icons.Default.EmojiEvents, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Crown Winner", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { showLeaveDialog = true },
                                border = BorderStroke(1.dp, RosePoetry),
                                modifier = Modifier.weight(0.9f).testTag("pyramid_end_quit_button")
                            ) {
                                Icon(Icons.Default.Stop, null, tint = RosePoetry, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("End / Quit", color = RosePoetry, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        } else {
                            Button(
                                onClick = onStartNextRound,
                                modifier = Modifier.weight(1f).testTag("pyramid_next_round_button")
                            ) {
                                Icon(Icons.Default.Refresh, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Next Round", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onBack,
                                modifier = Modifier.weight(0.8f).testTag("pyramid_leave_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ExitToApp, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Leave", maxLines = 1)
                            }
                        }
                    }
                }
            } else {
                item {
                    OutlinedButton(
                        onClick = {
                            mySeat?.let { onLeaveSeat(it.seatNumber.toInt()) }
                            onBack()
                        },
                        modifier = Modifier.fillMaxWidth().testTag("pyramid_viewer_leave_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Leave Voice Pyramid")
                    }
                }
            }

            // Live Standings Leaderboard (Top 5)
            if (ranked.isNotEmpty()) {
                item {
                    Card(shape = RoundedCornerShape(16.dp)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Live Standings",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            ranked.take(5).forEachIndexed { idx, s ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { selectedSeatForSheet = s }
                                        .padding(vertical = 4.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = when (idx) {
                                            0 -> "👑"
                                            1 -> "🥈"
                                            2 -> "🥉"
                                            else -> "#${idx + 1}"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.width(28.dp)
                                    )
                                    val seatProfile = writersById[s.userId]
                                    WriterAvatar(
                                        displayName = s.displayName,
                                        avatarKey = com.example.data.resolveLiveAvatarKey(seatProfile?.avatarKey, s.avatarKey),
                                        avatarData = com.example.data.resolveLiveAvatarData(
                                            hasLiveProfile = seatProfile != null,
                                            liveAvatarData = seatProfile?.avatarData,
                                            snapshotAvatarData = s.avatarData
                                        ),
                                        sizeDp = 28
                                    )
                                    Text(
                                        text = "${s.displayName} (S${s.seatNumber})",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${s.score} pts",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = LiteraryGold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Room Chat Header
            item {
                Text(
                    text = "Stage Chat (${messages.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            if (messages.isEmpty()) {
                item {
                    Text(
                        text = "Cheer a contestant or say hi in the stage chat!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(messages.takeLast(40), key = { it.id }) { m ->
                    val isSys = m.messageType == "SYSTEM" || m.messageType == "CHEER" || m.messageType == "VOICE"
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = when (m.messageType) {
                            "CHEER" -> LiteraryGold.copy(alpha = 0.16f)
                            "VOICE" -> LavenderAccent.copy(alpha = 0.16f)
                            "SYSTEM" -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                            else -> MaterialTheme.colorScheme.surface
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isSys) m.text else "${m.senderName}: ${m.text}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (isSys) FontWeight.Medium else FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        // Chat Input Bar
        Surface(tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = chatDraft,
                    onValueChange = { chatDraft = it },
                    placeholder = { Text("Cheer or comment...") },
                    singleLine = true,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.weight(1f).testTag("pyramid_chat_input")
                )
                Spacer(Modifier.width(6.dp))
                IconButton(
                    onClick = {
                        if (chatDraft.trim().isNotEmpty()) {
                            onSendChat(chatDraft.trim())
                            chatDraft = ""
                        }
                    },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("pyramid_chat_send")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send chat")
                }
            }
        }
    }

    // Seat Detail / Cheer / Listen Bottom Sheet
    selectedSeatForSheet?.let { seat ->
        val freshSeat = seatsByNumber[seat.seatNumber.toInt()] ?: seat
        val profile = writersById[freshSeat.userId]
        val hasAudio = !freshSeat.latestAudioData.isNullOrBlank()
        val isSeatPlaying = playingSeatId == "seat_${freshSeat.seatNumber}"
        ModalBottomSheet(onDismissRequest = { selectedSeatForSheet = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                WriterAvatar(
                    displayName = freshSeat.displayName,
                    avatarKey = com.example.data.resolveLiveAvatarKey(profile?.avatarKey, freshSeat.avatarKey),
                    avatarData = com.example.data.resolveLiveAvatarData(
                        hasLiveProfile = profile != null,
                        liveAvatarData = profile?.avatarData,
                        snapshotAvatarData = freshSeat.avatarData
                    ),
                    sizeDp = 64,
                    isOnline = !freshSeat.muted
                )
                Text(
                    text = freshSeat.displayName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Seat #${freshSeat.seatNumber} • ${pyramidTierLabel(freshSeat.seatNumber.toInt())} • ${freshSeat.score} pts",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (hasAudio) {
                    Button(
                        onClick = {
                            scope.launch {
                                val started = voicePlayer.playOrPauseAsync(
                                    context = context,
                                    id = "seat_${freshSeat.seatNumber}",
                                    base64Audio = freshSeat.latestAudioData.orEmpty(),
                                    onCompletion = { playingSeatId = null },
                                    onError = { err -> audioStatusMsg = err }
                                )
                                playingSeatId = if (started) "seat_${freshSeat.seatNumber}" else null
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(if (isSeatPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (isSeatPlaying) "Pause Voice Drop" else "Play Voice Drop (${freshSeat.latestAudioSec}s)")
                    }
                }

                Text("Send Votes / Cheer", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PyramidCheerGift.entries.forEach { gift ->
                        OutlinedButton(
                            onClick = {
                                onCheerSeat(freshSeat, gift)
                                selectedSeatForSheet = null
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f).testTag("pyramid_cheer_${gift.name}")
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(gift.emoji, fontSize = 16.sp)
                                Text("+${gift.points}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            selectedSeatForSheet = null
                            onAuthorClick(freshSeat.userId)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Person, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("View Profile")
                    }
                    if (isHost && freshSeat.userId != currentUserId) {
                        OutlinedButton(
                            onClick = {
                                onLeaveSeat(freshSeat.seatNumber.toInt())
                                selectedSeatForSheet = null
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Remove", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    // Invite Friends Bottom Sheet
    if (showInviteSheet) {
        ModalBottomSheet(onDismissRequest = { showInviteSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Invite Friends to Voice Pyramid",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Friends get a live sound invite notification to join \"${room.title}\".",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val candidates = friends.filter { it.userId != currentUserId }
                if (candidates.isEmpty()) {
                    Text(
                        text = "Add friends first in the Friends hub to send direct invites.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(candidates, key = { it.userId }) { friend ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    WriterAvatar(
                                        displayName = friend.displayName,
                                        avatarKey = friend.avatarKey,
                                        avatarData = friend.avatarData,
                                        sizeDp = 38,
                                        isOnline = friend.online
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(friend.displayName, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("@${friend.username}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Button(
                                        onClick = {
                                            onInviteFriend(friend)
                                            BrickSoundEngine.play(BrickSoundEffect.UI_CHIME)
                                            showInviteSheet = false
                                        },
                                        modifier = Modifier.testTag("pyramid_send_invite_${friend.userId}")
                                    ) {
                                        Text("Invite")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Host / King Join Requests Approval Bottom Sheet
    if (showRequestsSheet && isHost) {
        ModalBottomSheet(onDismissRequest = { showRequestsSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Join Requests (${pendingRequests.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Approve users as Host / King so they can enter the Tatsulok voice stage.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (pendingRequests.isEmpty()) {
                    Text(
                        text = "No pending requests right now.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(pendingRequests, key = { it.userId }) { req ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    WriterAvatar(
                                        displayName = req.displayName,
                                        avatarKey = req.avatarKey,
                                        avatarData = req.avatarData,
                                        sizeDp = 38
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(req.displayName, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            text = if (req.preferredSeatNumber > 0L) "Seat #${req.preferredSeatNumber}" else "Any open seat",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { onRespondJoinRequest(req, false) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Decline", tint = MaterialTheme.colorScheme.error)
                                    }
                                    Button(
                                        onClick = {
                                            onRespondJoinRequest(req, true)
                                            BrickSoundEngine.play(BrickSoundEffect.UI_CHIME)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                        modifier = Modifier.testTag("pyramid_approve_req_${req.userId}")
                                    ) {
                                        Icon(Icons.Default.Check, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Approve")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PyramidSeatNode(
    seatNumber: Int,
    seat: PyramidSeat?,
    profile: UserProfile?,
    avatarSize: Dp,
    isApex: Boolean,
    isChampion: Boolean,
    isMe: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "pyramid_pulse_$seatNumber")
    val pulseAlpha by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "pulse_alpha_$seatNumber"
    )
    val ringColor = when {
        seat?.speaking == true || isPlaying -> EmeraldSuccess.copy(alpha = pulseAlpha)
        isChampion || isApex -> LiteraryGold
        isMe -> LavenderAccent
        seat != null -> Color(0xFF9F8BFF)
        else -> Color(0x55FFFFFF)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable { onClick() }
            .padding(horizontal = 2.dp)
            .testTag("pyramid_seat_$seatNumber")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(avatarSize + 6.dp)
                    .border(
                        width = if (isChampion || seat?.speaking == true || isPlaying) 2.5.dp else 1.5.dp,
                        color = ringColor,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (seat != null) {
                    WriterAvatar(
                        displayName = seat.displayName,
                        avatarKey = com.example.data.resolveLiveAvatarKey(profile?.avatarKey, seat.avatarKey),
                        avatarData = com.example.data.resolveLiveAvatarData(
                            hasLiveProfile = profile != null,
                            liveAvatarData = profile?.avatarData,
                            snapshotAvatarData = seat.avatarData
                        ),
                        sizeDp = avatarSize.value.toInt()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(avatarSize)
                            .clip(CircleShape)
                            .background(Color(0x28FFFFFF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Join seat $seatNumber",
                            tint = Color(0xCCFFFFFF),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Crown badge for Apex or Current Champion
            if (isChampion || (isApex && seat != null)) {
                Text(
                    text = "👑",
                    fontSize = 13.sp,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }

            // Seat number or mic badge
            Surface(
                shape = CircleShape,
                color = when {
                    seat == null -> Color(0xAA1F2347)
                    seat.muted -> RosePoetry
                    seat.speaking || isPlaying -> EmeraldSuccess
                    else -> DeepNavy
                },
                border = BorderStroke(1.dp, Color(0x88FFFFFF)),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(18.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (seat != null && !seat.latestAudioData.isNullOrBlank()) {
                        Icon(Icons.Default.GraphicEq, null, tint = PureWhite, modifier = Modifier.size(11.dp))
                    } else if (seat?.muted == true) {
                        Icon(Icons.Default.MicOff, null, tint = PureWhite, modifier = Modifier.size(10.dp))
                    } else {
                        Text(
                            text = "$seatNumber",
                            color = PureWhite,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = seat?.displayName?.substringBefore(' ')?.take(9) ?: "Seat $seatNumber",
            color = if (seat != null) PureWhite else Color(0xB3E3DCFA),
            fontSize = 10.sp,
            fontWeight = if (isMe || isChampion) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        if (seat != null && seat.score > 0L) {
            Text(
                text = "${seat.score}★",
                color = LiteraryGold,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
