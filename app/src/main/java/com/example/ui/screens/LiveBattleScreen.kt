package com.example.ui.screens

import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LiveChatMessage
import com.example.data.LiveGiftType
import com.example.data.LiveRoom
import com.example.data.LiveRoomStatus
import com.example.data.LiveRoomType
import com.example.data.PyramidChatMessage
import com.example.data.PyramidCheerGift
import com.example.data.PyramidJoinRequest
import com.example.data.PyramidRoom
import com.example.data.PyramidSeat
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.formatMmSs
import com.example.ui.components.WriterAvatar
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.LoraSerifFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RosePoetry
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun LiveBattleScreen(
    currentUserId: String,
    categories: List<String>,
    roomsState: UiState<List<LiveRoom>>,
    selectedRoomId: String?,
    roomMessages: List<LiveChatMessage>,
    writersById: Map<String, UserProfile> = emptyMap(),
    onSelectRoom: (String?) -> Unit,
    onCreateRoom: (
        title: String,
        category: String,
        roomType: LiveRoomType,
        initialVerse: String,
        roundDurationSec: Long
    ) -> Unit,
    onJoinBattle: (LiveRoom, String) -> Unit,
    onUpdateVerse: (LiveRoom, String) -> Unit,
    onSendGift: (LiveRoom, String, LiveGiftType) -> Unit,
    onFinalizeBattle: (LiveRoom) -> Unit,
    onStartRematch: (LiveRoom) -> Unit,
    onEndLive: (LiveRoom) -> Unit,
    onSendChat: (String, String) -> Unit,
    onAdjustViewerCount: (LiveRoom, Long) -> Unit,
    onAuthorClick: (String) -> Unit,
    onRetry: () -> Unit = {},
    // --- 12-Seat Voice Pyramid ("Tatsulok") Competition ---
    pyramidRoomsState: UiState<List<PyramidRoom>> = UiState.Success(emptyList()),
    selectedPyramidRoomId: String? = null,
    pyramidSeats: List<PyramidSeat> = emptyList(),
    pyramidMessages: List<PyramidChatMessage> = emptyList(),
    onSelectPyramidRoom: (String?) -> Unit = {},
    onCreatePyramidRoom: (title: String, category: String, roundDurationSec: Long) -> Unit = { _, _, _ -> },
    onTakePyramidSeat: (roomId: String, seatNumber: Int, previousSeatNumber: Int?) -> Unit = { _, _, _ -> },
    onLeavePyramidSeat: (roomId: String, seatNumber: Int) -> Unit = { _, _ -> },
    onUpdatePyramidMicState: (roomId: String, seatNumber: Int, muted: Boolean, speaking: Boolean) -> Unit = { _, _, _, _ -> },
    onPublishPyramidVoiceClip: (roomId: String, seatNumber: Int, audioBase64: String, durationSec: Long) -> Unit = { _, _, _, _ -> },
    onCheerPyramidSeat: (PyramidRoom, PyramidSeat, PyramidCheerGift) -> Unit = { _, _, _ -> },
    onFinishPyramidRound: (PyramidRoom, List<PyramidSeat>) -> Unit = { _, _ -> },
    onStartNextPyramidRound: (PyramidRoom, List<PyramidSeat>) -> Unit = { _, _ -> },
    onSendPyramidChat: (String, String) -> Unit = { _, _ -> },
    onAdjustPyramidViewerCount: (String, Long) -> Unit = { _, _ -> },
    pyramidJoinRequests: List<PyramidJoinRequest> = emptyList(),
    pyramidInviteCandidates: List<UserProfile> = emptyList(),
    onSubmitPyramidJoinRequest: (roomId: String, preferredSeatNumber: Long) -> Unit = { _, _ -> },
    onRespondPyramidJoinRequest: (roomId: String, request: PyramidJoinRequest, approved: Boolean, seats: List<PyramidSeat>) -> Unit = { _, _, _, _ -> },
    onInviteFriendToPyramid: (PyramidRoom, UserProfile) -> Unit = { _, _ -> },
    onEndPyramidRoom: (String) -> Unit = {},
    onSetPyramidHostActive: (String, Boolean) -> Unit = { _, _ -> },
    onDeletePyramidRoom: (String) -> Unit = {}
) {
    val rooms = (roomsState as? UiState.Success)?.data ?: emptyList()
    val activeRoom = remember(rooms, selectedRoomId) {
        selectedRoomId?.let { id -> rooms.firstOrNull { it.id == id } }
    }
    val pyrRooms = (pyramidRoomsState as? UiState.Success)?.data.orEmpty()
    val activePyramidRoom = remember(pyrRooms, selectedPyramidRoomId) {
        selectedPyramidRoomId?.let { id -> pyrRooms.firstOrNull { it.id == id } }
    }

    when {
        activePyramidRoom != null -> ActivePyramidStageView(
            room = activePyramidRoom,
            currentUserId = currentUserId,
            seats = pyramidSeats,
            messages = pyramidMessages,
            writersById = writersById,
            joinRequests = pyramidJoinRequests,
            friends = pyramidInviteCandidates,
            onBack = { onSelectPyramidRoom(null) },
            onTakeSeat = { seatNum, prev -> onTakePyramidSeat(activePyramidRoom.id, seatNum, prev) },
            onLeaveSeat = { seatNum -> onLeavePyramidSeat(activePyramidRoom.id, seatNum) },
            onUpdateMicState = { seatNum, muted, speaking -> onUpdatePyramidMicState(activePyramidRoom.id, seatNum, muted, speaking) },
            onPublishVoiceClip = { seatNum, b64, dur -> onPublishPyramidVoiceClip(activePyramidRoom.id, seatNum, b64, dur) },
            onCheerSeat = { seat, gift -> onCheerPyramidSeat(activePyramidRoom, seat, gift) },
            onFinishRound = { onFinishPyramidRound(activePyramidRoom, pyramidSeats) },
            onStartNextRound = { onStartNextPyramidRound(activePyramidRoom, pyramidSeats) },
            onSendChat = { text -> onSendPyramidChat(activePyramidRoom.id, text) },
            onAdjustViewerCount = { delta -> onAdjustPyramidViewerCount(activePyramidRoom.id, delta) },
            onAuthorClick = onAuthorClick,
            onSubmitJoinRequest = { seatNo -> onSubmitPyramidJoinRequest(activePyramidRoom.id, seatNo) },
            onRespondJoinRequest = { req, ok -> onRespondPyramidJoinRequest(activePyramidRoom.id, req, ok, pyramidSeats) },
            onInviteFriend = { friend -> onInviteFriendToPyramid(activePyramidRoom, friend) },
            onEndRoom = { onEndPyramidRoom(activePyramidRoom.id) },
            onSetHostActive = { active -> onSetPyramidHostActive(activePyramidRoom.id, active) }
        )
        activeRoom != null -> ActiveLiveStageView(
            room = activeRoom,
            currentUserId = currentUserId,
            messages = roomMessages,
            writersById = writersById,
            onBack = { onSelectRoom(null) },
            onJoinBattle = { verse -> onJoinBattle(activeRoom, verse) },
            onUpdateVerse = { verse -> onUpdateVerse(activeRoom, verse) },
            onSendGift = { side, gift -> onSendGift(activeRoom, side, gift) },
            onFinalizeBattle = { onFinalizeBattle(activeRoom) },
            onStartRematch = { onStartRematch(activeRoom) },
            onEndLive = { onEndLive(activeRoom) },
            onSendChat = { text -> onSendChat(activeRoom.id, text) },
            onAdjustViewerCount = { delta -> onAdjustViewerCount(activeRoom, delta) },
            onAuthorClick = onAuthorClick
        )
        else -> LiveArenaLobbyView(
            currentUserId = currentUserId,
            roomsState = roomsState,
            pyramidRoomsState = pyramidRoomsState,
            categories = categories,
            writersById = writersById,
            onEnterRoom = { room -> onSelectRoom(room.id) },
            onEnterPyramidRoom = { room -> onSelectPyramidRoom(room.id) },
            onCreateRoom = onCreateRoom,
            onCreatePyramidRoom = onCreatePyramidRoom,
            onEndPyramidRoom = onEndPyramidRoom,
            onDeletePyramidRoom = onDeletePyramidRoom,
            onRetry = onRetry
        )
    }
}

@Composable
private fun LiveArenaLobbyView(
    currentUserId: String = "",
    roomsState: UiState<List<LiveRoom>>,
    pyramidRoomsState: UiState<List<PyramidRoom>> = UiState.Success(emptyList()),
    categories: List<String>,
    writersById: Map<String, UserProfile>,
    onEnterRoom: (LiveRoom) -> Unit,
    onEnterPyramidRoom: (PyramidRoom) -> Unit = {},
    onCreateRoom: (String, String, LiveRoomType, String, Long) -> Unit,
    onCreatePyramidRoom: (String, String, Long) -> Unit = { _, _, _ -> },
    onEndPyramidRoom: (String) -> Unit = {},
    onDeletePyramidRoom: (String) -> Unit = {},
    onRetry: () -> Unit = {}
) {
    var filter by remember { mutableStateOf("All Stages") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showCreatePyramidDialog by remember { mutableStateOf(false) }
    var presetRoomType by remember { mutableStateOf(LiveRoomType.PK_BATTLE) }

    if (showCreatePyramidDialog) {
        CreatePyramidRoomDialog(
            categories = categories,
            onDismiss = { showCreatePyramidDialog = false },
            onCreate = { title, cat, dur ->
                showCreatePyramidDialog = false
                onCreatePyramidRoom(title, cat, dur)
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            PyramidLobbySection(
                roomsState = pyramidRoomsState,
                currentUserId = currentUserId,
                onEnterRoom = onEnterPyramidRoom,
                onOpenCreate = { showCreatePyramidDialog = true },
                onEndRoom = { room -> onEndPyramidRoom(room.id) },
                onDeleteRoom = { room -> onDeletePyramidRoom(room.id) }
            )
        }
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = DeepNavy)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = RosePoetry
                        ) {
                            Text(
                                text = "● LIVE ARENA",
                                color = PureWhite,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "TikTok-Style Poetry PK & Stages",
                            color = Color(0xFFD5C9FF),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Recite Live. Battle Poets 1v1.",
                        style = MaterialTheme.typography.headlineSmall,
                        color = PureWhite
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Go Live solo or challenge another poet to a timed PK verse showdown with live cheers, gifts & chat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFE3DCFA)
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                presetRoomType = LiveRoomType.PK_BATTLE
                                showCreateDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RosePoetry),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("start_pk_battle_button")
                        ) {
                            Icon(Icons.Default.FlashOn, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Start 1v1 PK")
                        }
                        OutlinedButton(
                            onClick = {
                                presetRoomType = LiveRoomType.SOLO
                                showCreateDialog = true
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                            border = BorderStroke(1.dp, Color(0x88D5C9FF)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("go_live_solo_button")
                        ) {
                            Icon(Icons.Default.LiveTv, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Go Live Solo")
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("All Stages", "Live Now", "Open PK", "Ended").forEach { tab ->
                    FilterChip(
                        selected = filter == tab,
                        onClick = { filter = tab },
                        label = { Text(tab) }
                    )
                }
            }
        }

        when (roomsState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                item {
                    ErrorLiteraryCard(
                        message = roomsState.message,
                        onRetry = onRetry
                    )
                }
            }
            is UiState.Success -> {
                val filtered = roomsState.data.filter { room ->
                    when (filter) {
                        "Live Now" -> room.status == LiveRoomStatus.LIVE.name
                        "Open PK" -> room.status == LiveRoomStatus.WAITING_OPPONENT.name && room.roomType == LiveRoomType.PK_BATTLE.name
                        "Ended" -> room.status == LiveRoomStatus.ENDED.name
                        else -> true
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        EmptyLiteraryState(
                            title = "No Active Live Stages Yet",
                            subtitle = "Start a 1v1 Live Poetry PK Battle or Solo Spoken-Word Broadcast for poets to join!",
                            actionLabel = "Launch Live PK Stage",
                            onAction = {
                                presetRoomType = LiveRoomType.PK_BATTLE
                                showCreateDialog = true
                            }
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { room ->
                        val isOpenPk = room.roomType == LiveRoomType.PK_BATTLE.name &&
                            room.status == LiveRoomStatus.WAITING_OPPONENT.name
                        val isLive = room.status == LiveRoomStatus.LIVE.name

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onEnterRoom(room) }
                                .testTag("live_room_card_${room.id}"),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isLive) RosePoetry.copy(alpha = 0.55f)
                                else if (isOpenPk) LavenderAccent.copy(alpha = 0.6f)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = when {
                                            isLive -> RosePoetry
                                            isOpenPk -> LavenderAccent
                                            else -> MaterialTheme.colorScheme.surfaceVariant
                                        }
                                    ) {
                                        Text(
                                            text = when {
                                                isLive -> "🔴 LIVE"
                                                isOpenPk -> "⚔️ OPEN PK BATTLE"
                                                else -> "ENDED"
                                            },
                                            color = if (isLive || isOpenPk) PureWhite else MaterialTheme.colorScheme.onSurfaceVariant,
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Text(
                                        text = "👁 ${room.viewerCount} • ${room.roundDurationSec.formatMmSs()} • ${room.category}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Text(room.title, style = MaterialTheme.typography.titleMedium)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        WriterAvatar(
                                            displayName = room.hostName,
                                            avatarKey = room.hostAvatarKey,
                                            avatarData = writersById[room.hostId]?.avatarData,
                                            sizeDp = 38,
                                            isOnline = isLive || isOpenPk
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Column {
                                            Text(room.hostName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${room.hostScore} pts", style = MaterialTheme.typography.labelSmall, color = LavenderAccent)
                                        }
                                    }

                                    if (room.roomType == LiveRoomType.PK_BATTLE.name) {
                                        Text("VS", style = MaterialTheme.typography.titleSmall, color = RosePoetry, fontWeight = FontWeight.Bold)
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.End,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = room.opponentName.ifBlank { "Open Slot" },
                                                    style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (room.opponentId.isNotBlank()) "${room.opponentScore} pts" else "Tap to challenge",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = RosePoetry
                                                )
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            WriterAvatar(
                                                displayName = room.opponentName.ifBlank { "?" },
                                                avatarKey = room.opponentAvatarKey,
                                                avatarData = writersById[room.opponentId]?.avatarData,
                                                sizeDp = 38,
                                                isOnline = room.opponentId.isNotBlank() && isLive
                                            )
                                        }
                                    }
                                }

                                Button(
                                    onClick = { onEnterRoom(room) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        when {
                                            isOpenPk -> "Watch or Join PK Battle"
                                            isLive -> "Enter Live Stage"
                                            else -> "View Battle Results"
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateLiveRoomDialog(
            initialType = presetRoomType,
            categories = categories,
            onDismiss = { showCreateDialog = false },
            onCreate = { title, cat, type, verse, durationSec ->
                onCreateRoom(title, cat, type, verse, durationSec)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun ActiveLiveStageView(
    room: LiveRoom,
    currentUserId: String,
    messages: List<LiveChatMessage>,
    writersById: Map<String, UserProfile>,
    onBack: () -> Unit,
    onJoinBattle: (String) -> Unit,
    onUpdateVerse: (String) -> Unit,
    onSendGift: (String, LiveGiftType) -> Unit,
    onFinalizeBattle: () -> Unit,
    onStartRematch: () -> Unit,
    onEndLive: () -> Unit,
    onSendChat: (String) -> Unit,
    onAdjustViewerCount: (Long) -> Unit,
    onAuthorClick: (String) -> Unit
) {
    val context = LocalContext.current
    val isHost = currentUserId == room.hostId
    val isOpponent = currentUserId == room.opponentId
    val isPk = room.roomType == LiveRoomType.PK_BATTLE.name

    var chatDraft by remember { mutableStateOf("") }
    var cheerTargetSide by remember(room.id) { mutableStateOf("HOST") }
    var showEditVerseDialog by remember { mutableStateOf(false) }
    var showJoinBattleDialog by remember { mutableStateOf(false) }
    var speakingSide by remember { mutableStateOf<String?>(null) }

    BackHandler { onBack() }

    DisposableEffect(room.id) {
        onAdjustViewerCount(1L)
        onDispose {
            onAdjustViewerCount(-1L)
        }
    }

    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsInitialized by remember { mutableStateOf(false) }
    var pendingSpeakTarget by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    val ttsFocusToken = remember(room.id) { "live_tts_${room.id}" }

    fun configureTtsEngine(engine: TextToSpeech) {
        val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
        engine.language = Locale.US
        engine.setAudioAttributes(
            android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
        engine.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) {
                mainHandler.post {
                    com.example.util.AngelrynAudioCoordinator.releaseMediaFocus(context, ttsFocusToken)
                    speakingSide = null
                }
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                mainHandler.post {
                    com.example.util.AngelrynAudioCoordinator.releaseMediaFocus(context, ttsFocusToken)
                    speakingSide = null
                }
            }
            override fun onError(utteranceId: String?, errorCode: Int) {
                mainHandler.post {
                    com.example.util.AngelrynAudioCoordinator.releaseMediaFocus(context, ttsFocusToken)
                    speakingSide = null
                }
            }
            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                mainHandler.post {
                    com.example.util.AngelrynAudioCoordinator.releaseMediaFocus(context, ttsFocusToken)
                    if (!interrupted) speakingSide = null
                }
            }
        })
    }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(150L)
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.let { configureTtsEngine(it) }
                ttsInitialized = true
                val pending = pendingSpeakTarget
                if (pending != null) {
                    pendingSpeakTarget = null
                    com.example.util.AngelrynAudioCoordinator.requestMediaFocus(context, ttsFocusToken) {
                        engine?.stop()
                        speakingSide = null
                    }
                    speakingSide = pending.first
                    val res = engine?.speak(pending.second, TextToSpeech.QUEUE_FLUSH, null, pending.third)
                    if (res != TextToSpeech.SUCCESS) {
                        com.example.util.AngelrynAudioCoordinator.releaseMediaFocus(context, ttsFocusToken)
                        speakingSide = null
                    }
                }
            } else {
                pendingSpeakTarget = null
                com.example.util.AngelrynAudioCoordinator.releaseMediaFocus(context, ttsFocusToken)
                speakingSide = null
            }
        }
        tts = engine
    }
    DisposableEffect(Unit) {
        onDispose {
            pendingSpeakTarget = null
            ttsInitialized = false
            com.example.util.AngelrynAudioCoordinator.releaseMediaFocus(context, ttsFocusToken)
            tts?.stop()
            tts?.shutdown()
            tts = null
        }
    }

    var remainingSec by remember(room.id, room.battleEndsAtMs, room.status) {
        val diff = if (room.status == LiveRoomStatus.LIVE.name && room.battleEndsAtMs > 0L) {
            ((room.battleEndsAtMs - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
        } else {
            room.roundDurationSec
        }
        mutableLongStateOf(diff)
    }

    LaunchedEffect(room.id, room.status, room.battleEndsAtMs) {
        if (room.status == LiveRoomStatus.LIVE.name && room.battleEndsAtMs > 0L) {
            var finalized = false
            while (room.status == LiveRoomStatus.LIVE.name) {
                val left = ((room.battleEndsAtMs - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
                remainingSec = left
                if (left == 0L && !finalized) {
                    finalized = true
                    onFinalizeBattle()
                    break
                }
                delay(500L)
            }
        } else {
            remainingSec = if (room.status == LiveRoomStatus.ENDED.name) 0L else room.roundDurationSec
        }
    }

    val totalPoints = (room.hostScore + room.opponentScore).coerceAtLeast(1L)
    val rawRatio = if (room.hostScore == 0L && room.opponentScore == 0L) 0.5f
    else (room.hostScore.toFloat() / totalPoints.toFloat()).coerceIn(0.12f, 0.88f)
    val animatedRatio by animateFloatAsState(targetValue = rawRatio, label = "pk_bar_ratio")

    val chatListState = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            runCatching { chatListState.animateScrollToItem(messages.lastIndex) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF0A1226), Color(0xFF1A163A), Color(0xFF0B1020)))
            )
            .imePadding()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("live_stage_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Leave stage", tint = PureWhite)
                }
                Column {
                    Text(
                        text = room.title,
                        color = PureWhite,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = when (room.status) {
                                LiveRoomStatus.LIVE.name -> "🔴 LIVE"
                                LiveRoomStatus.WAITING_OPPONENT.name -> "⚔️ OPEN PK"
                                else -> "ENDED"
                            },
                            color = if (room.status == LiveRoomStatus.LIVE.name) RosePoetry else Color(0xFFD5C9FF),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Visibility, null, tint = Color(0xFFD5C9FF), modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("${room.viewerCount}", color = Color(0xFFD5C9FF), style = MaterialTheme.typography.labelSmall)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Favorite, null, tint = RosePoetry, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("${room.likesCount}", color = PureWhite, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            if (isHost && room.status != LiveRoomStatus.ENDED.name) {
                OutlinedButton(
                    onClick = onEndLive,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                    border = BorderStroke(1.dp, RosePoetry),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("End Live", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // PK Countdown & Animated Tug-of-War Meter
        if (isPk) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${room.hostScore} pts",
                        color = Color(0xFF91B8FF),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (room.status == LiveRoomStatus.LIVE.name) RosePoetry else LavenderAccent.copy(alpha = 0.4f)
                    ) {
                        Text(
                            text = when (room.status) {
                                LiveRoomStatus.WAITING_OPPONENT.name -> "WAITING CHALLENGER • ${room.roundDurationSec.formatMmSs()}"
                                LiveRoomStatus.ENDED.name -> "FINAL SCORE"
                                else -> "⚔️ PK TIME ${remainingSec.formatMmSs()}"
                            },
                            color = PureWhite,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "${room.opponentScore} pts",
                        color = Color(0xFFFF9EC4),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(RosePoetry)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(animatedRatio)
                            .background(
                                Brush.horizontalGradient(listOf(Color(0xFF2B6BFF), LavenderAccent))
                            )
                    )
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = LavenderAccent.copy(alpha = 0.25f)
            ) {
                Text(
                    text = if (room.status == LiveRoomStatus.ENDED.name) "Live Stage Ended • ❤️ ${room.likesCount} Cheers"
                    else "🎙️ Solo Poetry Live • Time Left ${remainingSec.formatMmSs()}",
                    color = PureWhite,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    textAlign = TextAlign.Center
                )
            }
        }

        // Winner / Rematch Banner
        if (room.status == LiveRoomStatus.ENDED.name) {
            val winnerMessage = when (room.winnerSide) {
                "HOST" -> if (isPk) "🏆 ${room.hostName} wins this Poetry PK Battle!" else "✨ Thank you for watching ${room.hostName}'s Live Stage!"
                "OPPONENT" -> "🏆 ${room.opponentName} wins this Poetry PK Battle!"
                "DRAW" -> "🤝 Epic Tie! Both poets shone brightly!"
                else -> "Live Session Concluded"
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = LiteraryGold.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, LiteraryGold)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.EmojiEvents, null, tint = LiteraryGold)
                        Spacer(Modifier.width(8.dp))
                        Text(winnerMessage, color = PureWhite, style = MaterialTheme.typography.titleSmall)
                    }
                    if (isHost) {
                        Button(
                            onClick = onStartRematch,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.Refresh, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Rematch")
                        }
                    }
                }
            }
        }

        // Split-Screen 1v1 Performer Stage
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 190.dp, max = 235.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PerformerStageCard(
                sideLabel = if (isPk) "CHALLENGER A" else "LIVE POET",
                userId = room.hostId,
                name = room.hostName,
                username = room.hostUsername,
                avatarKey = room.hostAvatarKey,
                avatarData = writersById[room.hostId]?.avatarData,
                verse = room.hostVerse,
                isWinner = room.winnerSide == "HOST",
                isSelf = isHost,
                isSpeaking = speakingSide == "HOST",
                accentColor = Color(0xFF4D88FF),
                modifier = Modifier.weight(1f),
                onAvatarClick = { onAuthorClick(room.hostId) },
                onEditVerse = { showEditVerseDialog = true },
                onToggleSpeak = {
                    val verse = room.hostVerse.ifBlank { "${room.hostName} is performing live on ANGELRYN." }
                    if (speakingSide == "HOST") {
                        pendingSpeakTarget = null
                        tts?.stop()
                        com.example.util.AngelrynAudioCoordinator.releaseMediaFocus(context, ttsFocusToken)
                        speakingSide = null
                    } else if (tts != null && ttsInitialized) {
                        com.example.util.AngelrynAudioCoordinator.requestMediaFocus(context, ttsFocusToken) {
                            tts?.stop()
                            speakingSide = null
                        }
                        speakingSide = "HOST"
                        val res = tts?.speak(verse, TextToSpeech.QUEUE_FLUSH, null, "live_host")
                        if (res != TextToSpeech.SUCCESS) {
                            com.example.util.AngelrynAudioCoordinator.releaseMediaFocus(context, ttsFocusToken)
                            speakingSide = null
                        }
                    } else {
                        pendingSpeakTarget = Triple("HOST", verse, "live_host")
                        speakingSide = "HOST"
                        if (tts == null) {
                            var engine: TextToSpeech? = null
                            engine = TextToSpeech(context.applicationContext) { status ->
                                if (status == TextToSpeech.SUCCESS) {
                                    engine?.let { configureTtsEngine(it) }
                                    ttsInitialized = true
                                    val pending = pendingSpeakTarget
                                    if (pending != null) {
                                        pendingSpeakTarget = null
                                        com.example.util.AngelrynAudioCoordinator.requestMediaFocus(context, ttsFocusToken) {
                                            engine?.stop()
                                            speakingSide = null
                                        }
                                        speakingSide = pending.first
                                        val res = engine?.speak(pending.second, TextToSpeech.QUEUE_FLUSH, null, pending.third)
                                        if (res != TextToSpeech.SUCCESS) {
                                            com.example.util.AngelrynAudioCoordinator.releaseMediaFocus(context, ttsFocusToken)
                                            speakingSide = null
                                        }
                                    }
                                } else {
                                    pendingSpeakTarget = null
                                    com.example.util.AngelrynAudioCoordinator.releaseMediaFocus(context, ttsFocusToken)
                                    speakingSide = null
                                }
                            }
                            tts = engine
                        }
                    }
                }
            )

            if (isPk) {
                if (room.opponentId.isBlank()) {
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF20183D)),
                        border = BorderStroke(1.dp, RosePoetry.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.FlashOn, null, tint = RosePoetry, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Challenger B Slot Open",
                                color = PureWhite,
                                style = MaterialTheme.typography.titleSmall,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Step up & battle ${room.hostName} with live poetry!",
                                color = Color(0xFFD5C9FF),
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center
                            )
                            if (!isHost && room.status == LiveRoomStatus.WAITING_OPPONENT.name) {
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = { showJoinBattleDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = RosePoetry),
                                    modifier = Modifier.testTag("join_pk_battle_button")
                                ) {
                                    Text("Join Battle")
                                }
                            }
                        }
                    }
                } else {
                    PerformerStageCard(
                        sideLabel = "CHALLENGER B",
                        userId = room.opponentId,
                        name = room.opponentName,
                        username = room.opponentUsername,
                        avatarKey = room.opponentAvatarKey,
                        avatarData = writersById[room.opponentId]?.avatarData,
                        verse = room.opponentVerse,
                        isWinner = room.winnerSide == "OPPONENT",
                        isSelf = isOpponent,
                        isSpeaking = speakingSide == "OPPONENT",
                        accentColor = RosePoetry,
                        modifier = Modifier.weight(1f),
                        onAvatarClick = { onAuthorClick(room.opponentId) },
                        onEditVerse = { showEditVerseDialog = true },
                        onToggleSpeak = {
                            val verse = room.opponentVerse.ifBlank { "${room.opponentName} is battling live on ANGELRYN." }
                            if (speakingSide == "OPPONENT") {
                                pendingSpeakTarget = null
                                tts?.stop()
                                com.example.util.AngelrynAudioCoordinator.releaseMediaFocus(context, ttsFocusToken)
                                speakingSide = null
                            } else if (tts != null && ttsInitialized) {
                                com.example.util.AngelrynAudioCoordinator.requestMediaFocus(context, ttsFocusToken) {
                                    tts?.stop()
                                    speakingSide = null
                                }
                                speakingSide = "OPPONENT"
                                val res = tts?.speak(verse, TextToSpeech.QUEUE_FLUSH, null, "live_opp")
                                if (res != TextToSpeech.SUCCESS) {
                                    com.example.util.AngelrynAudioCoordinator.releaseMediaFocus(context, ttsFocusToken)
                                    speakingSide = null
                                }
                            } else {
                                pendingSpeakTarget = Triple("OPPONENT", verse, "live_opp")
                                speakingSide = "OPPONENT"
                                if (tts == null) {
                                    var engine: TextToSpeech? = null
                                    engine = TextToSpeech(context.applicationContext) { status ->
                                        if (status == TextToSpeech.SUCCESS) {
                                            engine?.let { configureTtsEngine(it) }
                                            ttsInitialized = true
                                            val pending = pendingSpeakTarget
                                            if (pending != null) {
                                                pendingSpeakTarget = null
                                                com.example.util.AngelrynAudioCoordinator.requestMediaFocus(context, ttsFocusToken) {
                                                    engine?.stop()
                                                    speakingSide = null
                                                }
                                                speakingSide = pending.first
                                                val res = engine?.speak(pending.second, TextToSpeech.QUEUE_FLUSH, null, pending.third)
                                                if (res != TextToSpeech.SUCCESS) {
                                                    com.example.util.AngelrynAudioCoordinator.releaseMediaFocus(context, ttsFocusToken)
                                                    speakingSide = null
                                                }
                                            }
                                        } else {
                                            pendingSpeakTarget = null
                                            com.example.util.AngelrynAudioCoordinator.releaseMediaFocus(context, ttsFocusToken)
                                            speakingSide = null
                                        }
                                    }
                                    tts = engine
                                }
                            }
                        }
                    )
                }
            }
        }

        // Cheer & Literary Gift Bar
        if (room.status != LiveRoomStatus.ENDED.name) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (isPk && room.opponentId.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = cheerTargetSide == "HOST",
                            onClick = { cheerTargetSide = "HOST" },
                            label = { Text("Cheer ${room.hostName.substringBefore(" ")}") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = cheerTargetSide == "OPPONENT",
                            onClick = { cheerTargetSide = "OPPONENT" },
                            label = { Text("Cheer ${room.opponentName.substringBefore(" ")}") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LiveGiftType.entries.forEach { gift ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (gift == LiveGiftType.TAP_BOOST) RosePoetry else Color(0xFF232B4A),
                            border = BorderStroke(1.dp, Color(0x55D5C9FF)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onSendGift(cheerTargetSide, gift) }
                                .testTag("live_gift_${gift.name}")
                        ) {
                            Text(
                                text = "${gift.emoji} ${gift.label} +${gift.points}",
                                color = PureWhite,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        // Live Audience Chat Feed
        LazyColumn(
            state = chatListState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val bgColor = when (msg.messageType) {
                    "GIFT" -> LiteraryGold.copy(alpha = 0.25f)
                    "SYSTEM" -> LavenderAccent.copy(alpha = 0.25f)
                    else -> Color(0x33FFFFFF)
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = bgColor
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (msg.messageType == "CHAT") "${msg.senderName}: ${msg.text}" else msg.text,
                            color = PureWhite,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        // Live Chat Input
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = chatDraft,
                onValueChange = { chatDraft = it },
                placeholder = { Text("Cheer a poet or comment live...", color = Color(0xFFA9B2CC)) },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("live_chat_input")
            )
            IconButton(
                onClick = {
                    if (chatDraft.isNotBlank()) {
                        onSendChat(chatDraft)
                        chatDraft = ""
                    }
                },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(LavenderAccent)
                    .testTag("live_chat_send_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send live chat", tint = PureWhite)
            }
        }
    }

    if (showEditVerseDialog) {
        val currentVerse = if (isHost) room.hostVerse else room.opponentVerse
        var draftVerse by remember(currentVerse) { mutableStateOf(currentVerse) }
        AlertDialog(
            onDismissRequest = { showEditVerseDialog = false },
            title = { Text("Recite / Update Your Live Poem") },
            text = {
                OutlinedTextField(
                    value = draftVerse,
                    onValueChange = { draftVerse = it },
                    label = { Text("Lines shown on live stage") },
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateVerse(draftVerse)
                    showEditVerseDialog = false
                }) {
                    Text("Update Stage")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditVerseDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showJoinBattleDialog) {
        var openingVerse by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showJoinBattleDialog = false },
            title = { Text("Enter 1v1 Poetry PK Battle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "You're challenging ${room.hostName} for a ${room.roundDurationSec.formatMmSs()} battle! Drop your opening stanza:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = openingVerse,
                        onValueChange = { openingVerse = it },
                        label = { Text("Opening Poem / Verse (optional)") },
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onJoinBattle(openingVerse.ifBlank { "My pen answers your challenge tonight!" })
                        showJoinBattleDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RosePoetry)
                ) {
                    Text("Start PK Battle!")
                }
            },
            dismissButton = {
                TextButton(onClick = { showJoinBattleDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PerformerStageCard(
    sideLabel: String,
    userId: String,
    name: String,
    username: String,
    avatarKey: String,
    avatarData: String?,
    verse: String,
    isWinner: Boolean,
    isSelf: Boolean,
    isSpeaking: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onAvatarClick: () -> Unit,
    onEditVerse: () -> Unit,
    onToggleSpeak: () -> Unit
) {
    Card(
        modifier = modifier.fillMaxHeight(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF17223D)),
        border = BorderStroke(if (isWinner) 2.dp else 1.dp, if (isWinner) LiteraryGold else accentColor.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onAvatarClick() },
                verticalAlignment = Alignment.CenterVertically
            ) {
                WriterAvatar(
                    displayName = name,
                    avatarKey = avatarKey,
                    avatarData = avatarData,
                    sizeDp = 32,
                    isOnline = true
                )
                Spacer(Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isWinner) "👑 $sideLabel" else sideLabel,
                        color = if (isWinner) LiteraryGold else accentColor,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = name,
                        color = PureWhite,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 6.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = verse.ifBlank { "@$username is reciting live..." },
                    fontFamily = LoraSerifFamily,
                    fontStyle = if (verse.isBlank()) FontStyle.Italic else FontStyle.Normal,
                    color = Color(0xFFF3EFFB),
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0x44FFFFFF),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onToggleSpeak() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Default.Stop else Icons.Default.RecordVoiceOver,
                            contentDescription = "Speak verse",
                            tint = PureWhite,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (isSpeaking) "Stop" else "Recite", color = PureWhite, style = MaterialTheme.typography.labelSmall)
                    }
                }
                if (isSelf) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = accentColor,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onEditVerse() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Edit, null, tint = PureWhite, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Verse", color = PureWhite, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateLiveRoomDialog(
    initialType: LiveRoomType,
    categories: List<String>,
    onDismiss: () -> Unit,
    onCreate: (title: String, category: String, roomType: LiveRoomType, verse: String, durationSec: Long) -> Unit
) {
    var roomType by remember { mutableStateOf(initialType) }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(categories.firstOrNull() ?: "Filipino Poetry") }
    var initialVerse by remember { mutableStateOf("") }
    var durationSec by remember { mutableLongStateOf(120L) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Go Live on ANGELRYN") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiveRoomType.entries.forEach { t ->
                        FilterChip(
                            selected = roomType == t,
                            onClick = { roomType = t },
                            label = { Text(t.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Live Title (e.g. Midnight Hugot PK)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = initialVerse,
                    onValueChange = { initialVerse = it },
                    label = { Text("Opening Poem / Verse on Stage") },
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Battle / Stage Length (min:sec): ${durationSec.formatMmSs()}", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(60L to "1:00", 120L to "2:00", 180L to "3:00", 300L to "5:00").forEach { (sec, label) ->
                        FilterChip(
                            selected = durationSec == sec,
                            onClick = { durationSec = sec },
                            label = { Text(label) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(title, category, roomType, initialVerse, durationSec) },
                enabled = title.trim().isNotEmpty(),
                modifier = Modifier.testTag("confirm_go_live_button")
            ) {
                Text(if (roomType == LiveRoomType.PK_BATTLE) "Open PK Stage" else "Go Live Now")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
