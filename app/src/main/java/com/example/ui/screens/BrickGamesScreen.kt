package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.UserProfile
import com.example.games.BRICK_COLS
import com.example.games.BRICK_ROWS
import com.example.games.BlockDropGame
import com.example.games.BotOpponentSimulator
import com.example.games.BoxPusherGame
import com.example.games.BrickFrameRecorder
import com.example.games.BrickGameMode
import com.example.games.BrickGamePostMeta
import com.example.games.BrickGameType
import com.example.games.BrickInput
import com.example.games.BrickMatchRoom
import com.example.games.BrickMediaExporter
import com.example.games.BrickReplay
import com.example.games.BrickSnapshot
import com.example.games.BrickSoundEffect
import com.example.games.BrickSoundEngine
import com.example.games.ColorFloodGame
import com.example.games.LaserDeflectorGame
import com.example.games.MAX_BRICK_LEVEL
import com.example.games.MineSweeperGame
import com.example.games.buildBrickScorePostBody
import com.example.games.buildBrickScorePostTitle
import com.example.games.createBrickGameEngine
import com.example.games.encodeBrickPreviewGrid
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RosePoetry
import com.example.util.VoiceNotePlayer
import com.example.util.VoiceNoteRecorder
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private fun loadHighScore(context: Context, game: BrickGameType): Long =
    context.getSharedPreferences("angelryn_brick_scores", Context.MODE_PRIVATE)
        .getLong("best_${game.name}", 0L)

private fun saveHighScore(context: Context, game: BrickGameType, score: Long): Long {
    val prefs = context.getSharedPreferences("angelryn_brick_scores", Context.MODE_PRIVATE)
    val prev = prefs.getLong("best_${game.name}", 0L)
    if (score > prev) {
        prefs.edit().putLong("best_${game.name}", score).apply()
        return score
    }
    return prev
}

private fun loadMaxLevel(context: Context, game: BrickGameType): Int =
    context.getSharedPreferences("angelryn_brick_scores", Context.MODE_PRIVATE)
        .getInt("max_lvl_${game.name}", 1)

private fun saveMaxLevel(context: Context, game: BrickGameType, level: Int): Int {
    val prefs = context.getSharedPreferences("angelryn_brick_scores", Context.MODE_PRIVATE)
    val prev = prefs.getInt("max_lvl_${game.name}", 1)
    val clamped = level.coerceIn(1, MAX_BRICK_LEVEL)
    if (clamped > prev) {
        prefs.edit().putInt("max_lvl_${game.name}", clamped).apply()
        return clamped
    }
    return prev
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrickGamesScreen(
    currentUser: UserProfile?,
    friends: List<UserProfile>,
    matches: List<BrickMatchRoom>,
    initialGameToLaunch: BrickGameType? = null,
    onConsumeInitialGame: () -> Unit = {},
    onCreateMatch: (BrickGameType, UserProfile?, (String) -> Unit) -> Unit,
    onJoinMatch: (BrickMatchRoom) -> Unit,
    onDeclineMatch: (BrickMatchRoom) -> Unit = {},
    onCancelMatch: (String) -> Unit = {},
    onUpdateMatchScore: (BrickMatchRoom, Long, Boolean, String, Int) -> Unit,
    onPublishMatchVoiceClip: (BrickMatchRoom, String, Long) -> Unit = { _, _, _ -> },
    onSetMatchMuted: (BrickMatchRoom, Boolean) -> Unit = { _, _ -> },
    onInviteFriendToMatch: (UserProfile, String, BrickGameType) -> Unit,
    onPostScoreToFeed: (title: String, body: String, meta: BrickGamePostMeta, mediaData: String?) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val myUid = currentUser?.userId.orEmpty()
    val myName = currentUser?.displayName?.ifBlank { "Player" } ?: "Player"
    var selectedGame by remember { mutableStateOf<BrickGameType?>(null) }
    var selectedMode by remember { mutableStateOf(BrickGameMode.SOLO) }
    var selectedStartLevel by remember { mutableIntStateOf(1) }
    var selectedCategory by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var activeMatchId by remember { mutableStateOf<String?>(null) }
    var soundEnabled by remember { mutableStateOf(BrickSoundEngine.soundEnabled) }
    var inviteBeforeStartGame by remember { mutableStateOf<BrickGameType?>(null) }
    var inviteMatchTarget by remember { mutableStateOf<BrickMatchRoom?>(null) }
    var lastReplay by remember { mutableStateOf<BrickReplay?>(null) }
    var showReplayDialog by remember { mutableStateOf(false) }

    LaunchedEffect(initialGameToLaunch) {
        if (initialGameToLaunch != null) {
            selectedMode = BrickGameMode.SOLO
            activeMatchId = null
            selectedGame = initialGameToLaunch
            onConsumeInitialGame()
            BrickSoundEngine.play(BrickSoundEffect.START)
        }
    }

    val activeMatch = remember(matches, activeMatchId) {
        matches.firstOrNull { it.id == activeMatchId }
    }

    if (selectedGame != null) {
        val game = selectedGame!!
        val isWaitingFor1v1Accept = selectedMode == BrickGameMode.VS_PLAYER &&
            (activeMatch == null || activeMatch.status == "WAITING" || activeMatch.status == "DECLINED")

        if (isWaitingFor1v1Accept) {
            BackHandler {
                selectedGame = null
                activeMatchId = null
            }
            Brick1v1WaitingRoomView(
                gameType = game,
                match = activeMatch,
                onInviteAnother = {
                    if (activeMatch != null && activeMatch.status == "WAITING") {
                        inviteMatchTarget = activeMatch
                    } else {
                        inviteBeforeStartGame = game
                    }
                },
                onCancel = {
                    activeMatch?.let { onCancelMatch(it.id) }
                    selectedGame = null
                    activeMatchId = null
                },
                onBack = {
                    selectedGame = null
                    activeMatchId = null
                }
            )
        } else {
            BackHandler {
                selectedGame = null
                activeMatchId = null
            }
            BrickGameConsoleView(
                gameType = game,
                mode = selectedMode,
                initialLevel = selectedStartLevel,
                currentUserId = myUid,
                playerName = myName,
                activeMatch = activeMatch,
                soundEnabled = soundEnabled,
                onToggleSound = {
                    soundEnabled = !soundEnabled
                    BrickSoundEngine.soundEnabled = soundEnabled
                },
                onUpdateMatchScore = onUpdateMatchScore,
                onPublishMatchVoiceClip = onPublishMatchVoiceClip,
                onSetMatchMuted = onSetMatchMuted,
                onReplayReady = { replay -> lastReplay = replay },
                onWatchReplay = { replay ->
                    lastReplay = replay
                    showReplayDialog = true
                },
                onPostScore = { finalSnap, best, oppName, oppScore, replay, screenshotBase64 ->
                    val title = buildBrickScorePostTitle(game, finalSnap.score, selectedMode)
                    val body = buildBrickScorePostBody(
                        game = game,
                        score = finalSnap.score,
                        bestScore = best,
                        level = finalSnap.level,
                        mode = selectedMode,
                        opponentName = oppName,
                        opponentScore = oppScore,
                        recordedFrames = replay?.frames?.size ?: 0,
                        voiceDurationSec = replay?.voiceDurationSec ?: 0L
                    )
                    val meta = BrickGamePostMeta(
                        gameType = game,
                        score = finalSnap.score,
                        bestScore = best,
                        level = finalSnap.level,
                        mode = selectedMode,
                        opponentName = oppName,
                        opponentScore = oppScore,
                        recordedFrames = replay?.frames?.size ?: 0,
                        previewGrid = encodeBrickPreviewGrid(finalSnap.grid),
                        voiceAudioBase64 = replay?.voiceAudioBase64,
                        voiceDurationSec = replay?.voiceDurationSec ?: 0L
                    )
                    onPostScoreToFeed(title, body, meta, screenshotBase64)
                },
                onExit = {
                    selectedGame = null
                    activeMatchId = null
                }
            )
        }
    } else {
        BackHandler { onBack() }
        val filteredGames = remember(selectedCategory, searchQuery) {
            val q = searchQuery.trim().lowercase()
            BrickGameType.entries.filter { g ->
                val catOk = when (selectedCategory) {
                    "All" -> true
                    "VS" -> g.bestForVs
                    else -> g.category.equals(selectedCategory, ignoreCase = true)
                }
                val searchOk = q.isEmpty() || g.title.lowercase().contains(q) || g.description.lowercase().contains(q)
                catOk && searchOk
            }
        }
        val relevantMatches = remember(matches, myUid) {
            matches.filter { m ->
                when (m.status) {
                    "WAITING" -> m.hostId == myUid || m.invitedFriendId == myUid || m.invitedFriendId.isBlank()
                    "PLAYING" -> m.hostId == myUid || m.guestId == myUid
                    "DECLINED" -> m.hostId == myUid
                    else -> false
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            Surface(color = DeepNavy, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PureWhite)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "BRICK GAME 9999",
                            color = LiteraryGold,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "30 Classics • Lv 1–$MAX_BRICK_LEVEL • 1v1 Dual Mirror • Screenshot & REC",
                            color = Color(0xFFD5DCF8),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    IconButton(
                        onClick = {
                            soundEnabled = !soundEnabled
                            BrickSoundEngine.soundEnabled = soundEnabled
                            if (soundEnabled) BrickSoundEngine.play(BrickSoundEffect.UI_CHIME)
                        },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("brick_lobby_sound_toggle")
                    ) {
                        Icon(
                            if (soundEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                            contentDescription = "Toggle game sound",
                            tint = if (soundEnabled) EmeraldSuccess else Color(0xFF9EA8C7)
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Incoming & Active 1v1 Challenges right at the top!
                if (relevantMatches.isNotEmpty() || selectedMode == BrickGameMode.VS_PLAYER) {
                    item {
                        Text("1v1 Invites & Live Matches (${relevantMatches.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    if (relevantMatches.isEmpty()) {
                        item {
                            Text(
                                text = "Tap any game below in 1P vs 1P mode to invite a friend first. The side-by-side live mirror duel starts once they Accept!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(relevantMatches.take(8), key = { "bm_${it.id}" }) { match ->
                            val game = BrickGameType.fromRaw(match.gameType)
                            Brick1v1InviteCard(
                                match = match,
                                currentUserId = myUid,
                                onAccept = {
                                    selectedMode = BrickGameMode.VS_PLAYER
                                    onJoinMatch(match)
                                    activeMatchId = match.id
                                    selectedGame = game
                                    BrickSoundEngine.play(BrickSoundEffect.START)
                                },
                                onDecline = { onDeclineMatch(match) },
                                onOpenLobby = {
                                    selectedMode = BrickGameMode.VS_PLAYER
                                    activeMatchId = match.id
                                    selectedGame = game
                                },
                                onCancel = { onCancelMatch(match.id) }
                            )
                        }
                    }
                }

                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Choose Play Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                BrickGameMode.entries.forEach { m ->
                                    FilterChip(
                                        selected = selectedMode == m,
                                        onClick = {
                                            selectedMode = m
                                            BrickSoundEngine.play(BrickSoundEffect.MOVE)
                                        },
                                        label = { Text(m.label, maxLines = 1) },
                                        modifier = Modifier.weight(1f).testTag("brick_mode_${m.name}")
                                    )
                                }
                            }
                            BrickLevelSelectorCard(
                                selectedLevel = selectedStartLevel,
                                onSelectLevel = { selectedStartLevel = it }
                            )
                            if (lastReplay != null) {
                                OutlinedButton(
                                    onClick = { showReplayDialog = true },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.PlayArrow, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    val voiceTag = if (!lastReplay!!.voiceAudioBase64.isNullOrBlank()) " • 🎙️" else ""
                                    Text("Watch Last Replay / Save (${lastReplay!!.gameType.shortTitle}$voiceTag)")
                                }
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "All ${BrickGameType.entries.size} Brick Game Classics (Lv 1–$MAX_BRICK_LEVEL)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search games (e.g., Brick Match, Tetris, Pinball)...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("brick_search_input")
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("All", "Arcade", "Puzzle", "Action", "Sports", "VS").forEach { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(if (cat == "VS") "Top 1v1 / VS" else cat) },
                                    modifier = Modifier.testTag("brick_cat_$cat")
                                )
                            }
                        }
                    }
                }

                items(filteredGames, key = { it.name }) { game ->
                    val best = remember(game, selectedGame) { loadHighScore(context, game) }
                    val maxLvl = remember(game, selectedGame) { loadMaxLevel(context, game) }
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            1.dp,
                            if (game.bestForVs) LiteraryGold.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                BrickSoundEngine.play(BrickSoundEffect.START)
                                if (selectedMode == BrickGameMode.VS_PLAYER) {
                                    // Invite-first flow: pick a friend before the match launches!
                                    inviteBeforeStartGame = game
                                } else {
                                    activeMatchId = null
                                    selectedGame = game
                                }
                            }
                            .testTag("brick_game_card_${game.name}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = LcdBg,
                                border = BorderStroke(2.dp, LcdSolid),
                                modifier = Modifier.size(50.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(game.emoji, fontSize = 24.sp)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "${game.number}. ${game.title}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (game.bestForVs) {
                                        Surface(shape = RoundedCornerShape(6.dp), color = LiteraryGold) {
                                            Text(
                                                "VS",
                                                color = DeepNavy,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = game.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${game.category} • Max Lv $maxLvl/$MAX_BRICK_LEVEL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LavenderAccent
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (best > 0L) "$best" else "NEW",
                                    color = if (best > 0L) LiteraryGold else LavenderAccent,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.ExtraBold,
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text("BEST", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    // Invite-First sheet when tapping a game in 1v1 mode
    inviteBeforeStartGame?.let { game ->
        Brick1v1InviteSheet(
            game = game,
            friends = friends,
            onInviteFriend = { friend ->
                inviteBeforeStartGame = null
                onCreateMatch(game, friend) { createdId ->
                    activeMatchId = createdId
                    selectedMode = BrickGameMode.VS_PLAYER
                    selectedGame = game
                }
            },
            onCreateOpenRoom = {
                inviteBeforeStartGame = null
                onCreateMatch(game, null) { createdId ->
                    activeMatchId = createdId
                    selectedMode = BrickGameMode.VS_PLAYER
                    selectedGame = game
                }
            },
            onDismiss = { inviteBeforeStartGame = null }
        )
    }

    // Invite another friend into an existing WAITING match
    inviteMatchTarget?.let { match ->
        val game = BrickGameType.fromRaw(match.gameType)
        Brick1v1InviteSheet(
            game = game,
            friends = friends,
            subtitle = "Send a challenge notification for room ${match.inviteCode}:",
            showOpenRoomOption = false,
            onInviteFriend = { friend ->
                onInviteFriendToMatch(friend, match.id, game)
                inviteMatchTarget = null
            },
            onDismiss = { inviteMatchTarget = null }
        )
    }

    if (showReplayDialog && lastReplay != null) {
        BrickReplayDialog(
            replay = lastReplay!!,
            playerName = myName,
            onPostSnapshot = { snap, rep, screenshotB64 ->
                val title = buildBrickScorePostTitle(rep.gameType, rep.finalScore, rep.mode)
                val body = buildBrickScorePostBody(
                    game = rep.gameType,
                    score = rep.finalScore,
                    bestScore = maxOf(loadHighScore(context, rep.gameType), rep.finalScore),
                    level = snap.level,
                    mode = rep.mode,
                    recordedFrames = rep.frames.size,
                    voiceDurationSec = rep.voiceDurationSec
                )
                val meta = BrickGamePostMeta(
                    gameType = rep.gameType,
                    score = rep.finalScore,
                    bestScore = maxOf(loadHighScore(context, rep.gameType), rep.finalScore),
                    level = snap.level,
                    mode = rep.mode,
                    recordedFrames = rep.frames.size,
                    previewGrid = encodeBrickPreviewGrid(snap.grid),
                    voiceAudioBase64 = rep.voiceAudioBase64,
                    voiceDurationSec = rep.voiceDurationSec
                )
                onPostScoreToFeed(title, body, meta, screenshotB64)
            },
            onDismiss = { showReplayDialog = false }
        )
    }
}

@Composable
private fun BrickGameConsoleView(
    gameType: BrickGameType,
    mode: BrickGameMode,
    initialLevel: Int,
    currentUserId: String,
    playerName: String,
    activeMatch: BrickMatchRoom?,
    soundEnabled: Boolean,
    onToggleSound: () -> Unit,
    onUpdateMatchScore: (BrickMatchRoom, Long, Boolean, String, Int) -> Unit,
    onPublishMatchVoiceClip: (BrickMatchRoom, String, Long) -> Unit,
    onSetMatchMuted: (BrickMatchRoom, Boolean) -> Unit,
    onReplayReady: (BrickReplay) -> Unit,
    onWatchReplay: (BrickReplay) -> Unit,
    onPostScore: (finalSnap: BrickSnapshot, best: Long, oppName: String?, oppScore: Long?, replay: BrickReplay?, screenshotBase64: String?) -> Unit,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val engine = remember(gameType, initialLevel) {
        createBrickGameEngine(gameType).apply { setStartLevel(initialLevel) }
    }
    val bot = remember(gameType) { BotOpponentSimulator(gameType) }
    val recorder = remember(gameType) { BrickFrameRecorder() }
    val commentVoiceRecorder = remember(gameType) { VoiceNoteRecorder(context) }
    val vsVoiceRecorder = remember(gameType) { VoiceNoteRecorder(context) }
    val vsVoicePlayer = remember(gameType) { VoiceNotePlayer() }

    // Always read the FRESHEST activeMatch inside coroutines/loops!
    val latestMatch by rememberUpdatedState(activeMatch)

    var snapshot by remember(gameType, initialLevel) { mutableStateOf(engine.snapshot()) }
    var bestScore by remember(gameType) { mutableLongStateOf(loadHighScore(context, gameType)) }
    var maxSavedLevel by remember(gameType) { mutableIntStateOf(loadMaxLevel(context, gameType)) }
    var botScore by remember(gameType) { mutableLongStateOf(0L) }
    var paused by remember { mutableStateOf(false) }

    // Recording + Voice Commentary state
    var isRecording by remember { mutableStateOf(false) }
    var recordWithVoice by remember { mutableStateOf(true) }
    var voiceActiveDuringRec by remember { mutableStateOf(false) }
    var recElapsedSec by remember { mutableIntStateOf(0) }
    var recordedReplay by remember { mutableStateOf<BrickReplay?>(null) }

    // 1v1 Live Voice Chat state
    var isTalking1v1 by remember { mutableStateOf(false) }
    var talkElapsedSec by remember { mutableIntStateOf(0) }
    var opponentSpeaking by remember { mutableStateOf(false) }
    var lastPlayedOppAudioAt by remember(activeMatch?.id) { mutableLongStateOf(0L) }
    var statusHint by remember { mutableStateOf<String?>(null) }

    var postedThisRound by remember { mutableStateOf(false) }
    var savingMedia by remember { mutableStateOf(false) }
    var showGameOverDialog by remember { mutableStateOf(false) }
    var lastSyncedAtMs by remember { mutableLongStateOf(0L) }
    var lastSyncedGrid by remember { mutableStateOf("") }

    val hasMicPermission = remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission.value = granted
        if (!granted) {
            recordWithVoice = false
            statusHint = "Mic permission denied — screen-only recording enabled."
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            commentVoiceRecorder.release()
            vsVoiceRecorder.release()
            vsVoicePlayer.stop()
            BrickSoundEngine.reducedVolumeForVoice = false
        }
    }

    LaunchedEffect(voiceActiveDuringRec, isTalking1v1, opponentSpeaking) {
        BrickSoundEngine.reducedVolumeForVoice = voiceActiveDuringRec || isTalking1v1 || opponentSpeaking
    }

    LaunchedEffect(isRecording) {
        if (!isRecording) { recElapsedSec = 0; return@LaunchedEffect }
        recElapsedSec = 0
        while (isRecording) {
            delay(1000L)
            recElapsedSec++
        }
    }

    LaunchedEffect(isTalking1v1) {
        if (!isTalking1v1) { talkElapsedSec = 0; return@LaunchedEffect }
        talkElapsedSec = 0
        while (isTalking1v1) {
            delay(1000L)
            talkElapsedSec++
            val m = latestMatch
            if (talkElapsedSec >= 30 && m != null) {
                isTalking1v1 = false
                val res = vsVoiceRecorder.stopAndEncodeAsync()
                if (res != null) onPublishMatchVoiceClip(m, res.first, res.second)
                break
            }
        }
    }

    val isHost = activeMatch != null && activeMatch.hostId == currentUserId
    val isLive1v1 = mode == BrickGameMode.VS_PLAYER && activeMatch != null
    val opponentName = when {
        mode == BrickGameMode.VS_BOT -> "ANGELRYN Bot"
        isLive1v1 && activeMatch != null ->
            if (isHost) activeMatch.guestName.ifBlank { "Opponent" } else activeMatch.hostName.ifBlank { "Host" }
        else -> null
    }
    val opponentScore = when {
        mode == BrickGameMode.VS_BOT -> botScore
        isLive1v1 && activeMatch != null -> if (isHost) activeMatch.guestScore else activeMatch.hostScore
        else -> null
    }
    val opponentLevel = if (isLive1v1 && activeMatch != null) {
        (if (isHost) activeMatch.guestLevel else activeMatch.hostLevel).toInt().coerceAtLeast(1)
    } else 1
    val opponentAlive = if (isLive1v1 && activeMatch != null) {
        if (isHost) activeMatch.guestAlive else activeMatch.hostAlive
    } else true
    val opponentGridEncoded = if (isLive1v1 && activeMatch != null) {
        if (isHost) activeMatch.guestGrid else activeMatch.hostGrid
    } else ""
    val myMuted = if (isHost) activeMatch?.hostMuted == true else activeMatch?.guestMuted == true
    val oppMuted = if (isHost) activeMatch?.guestMuted == true else activeMatch?.hostMuted == true
    val oppAudioData = if (isHost) activeMatch?.guestAudioData else activeMatch?.hostAudioData
    val oppAudioSec = if (isHost) (activeMatch?.guestAudioSec ?: 0L) else (activeMatch?.hostAudioSec ?: 0L)
    val oppAudioAtMs = if (isHost) (activeMatch?.guestAudioAtMs ?: 0L) else (activeMatch?.hostAudioAtMs ?: 0L)

    // Auto-play incoming opponent 1v1 live voice clips
    LaunchedEffect(oppAudioAtMs, oppAudioData) {
        if (isLive1v1 && !oppAudioData.isNullOrBlank() && oppAudioAtMs > 0L && oppAudioAtMs != lastPlayedOppAudioAt) {
            lastPlayedOppAudioAt = oppAudioAtMs
            opponentSpeaking = true
            val played = vsVoicePlayer.playOrPauseAsync(
                context = context,
                id = "vs_${activeMatch?.id}_$oppAudioAtMs",
                base64Audio = oppAudioData,
                onCompletion = { opponentSpeaking = false },
                onError = { opponentSpeaking = false }
            )
            if (!played) opponentSpeaking = false
        }
    }

    // Pop final result automatically when a 1v1 match finishes on both sides
    LaunchedEffect(activeMatch?.status) {
        if (isLive1v1 && activeMatch?.status == "FINISHED" && snapshot.gameOver) {
            showGameOverDialog = true
        }
    }

    fun startRecording() {
        isRecording = true
        recorder.start()
        recorder.capture(snapshot)
        if (recordWithVoice && hasMicPermission.value && !isTalking1v1) {
            commentVoiceRecorder.startRecording()
                .onSuccess { voiceActiveDuringRec = true }
                .onFailure { voiceActiveDuringRec = false }
        } else {
            voiceActiveDuringRec = false
        }
        BrickSoundEngine.play(BrickSoundEffect.UI_CHIME)
    }

    fun stopRecordingAsync(finalSnap: BrickSnapshot, onDone: (BrickReplay?) -> Unit = {}) {
        if (!isRecording) { onDone(recordedReplay); return }
        isRecording = false
        val hadVoice = voiceActiveDuringRec
        voiceActiveDuringRec = false
        recorder.capture(finalSnap)
        scope.launch {
            val encoded = if (hadVoice) commentVoiceRecorder.stopAndEncodeAsync() else null
            val rep = recorder.buildReplay(
                type = gameType,
                mode = mode,
                finalScore = finalSnap.score,
                voiceAudioBase64 = encoded?.first,
                voiceDurationSec = encoded?.second ?: 0L
            )
            recordedReplay = rep
            if (rep != null) {
                onReplayReady(rep)
                statusHint = "Replay ready (${rep.frames.size} frames). Tap Watch/Save!"
            }
            onDone(rep)
        }
    }

    fun saveScreenshotNow(snap: BrickSnapshot = snapshot) {
        if (savingMedia) return
        savingMedia = true
        statusHint = "Saving screenshot..."
        scope.launch {
            val bmp = BrickMediaExporter.renderBrickArcadeBitmap(
                snapshot = snap,
                gameType = gameType,
                mode = mode,
                bestScore = maxOf(bestScore, snap.score),
                playerName = playerName,
                opponentName = opponentName,
                opponentScore = opponentScore
            )
            val res = BrickMediaExporter.saveBitmapToGallery(context, bmp, gameType)
            bmp.recycle()
            statusHint = res.fold(
                onSuccess = { "✓ $it" },
                onFailure = { "Could not save screenshot: ${it.localizedMessage}" }
            )
            savingMedia = false
        }
    }

    fun finishRound(finalSnap: BrickSnapshot) {
        bestScore = saveHighScore(context, gameType, finalSnap.score)
        if (finalSnap.level > maxSavedLevel) {
            maxSavedLevel = saveMaxLevel(context, gameType, finalSnap.level)
        }
        if (isRecording) stopRecordingAsync(finalSnap)
        val m = latestMatch
        if (isLive1v1 && m != null) {
            onUpdateMatchScore(m, finalSnap.score, false, encodeBrickPreviewGrid(finalSnap.grid), finalSnap.level)
        }
        showGameOverDialog = true
    }

    fun restartGame() {
        engine.setStartLevel(initialLevel)
        bot.reset(); botScore = 0L; paused = false; postedThisRound = false
        showGameOverDialog = false; lastSyncedAtMs = 0L; lastSyncedGrid = ""
        val fresh = engine.snapshot()
        snapshot = fresh
        if (isRecording) { recorder.start(); recorder.capture(fresh) }
        BrickSoundEngine.play(BrickSoundEffect.START)
    }

    fun applySnapshot(sfx: BrickSoundEffect?) {
        if (sfx != null) BrickSoundEngine.play(sfx)
        val next = engine.snapshot()
        snapshot = next
        if (next.level > maxSavedLevel) {
            maxSavedLevel = saveMaxLevel(context, gameType, next.level)
        }
        if (isRecording) recorder.capture(next)
        if (next.gameOver) finishRound(next)
    }

    fun dispatchInput(cmd: BrickInput) {
        if (paused || snapshot.gameOver) return
        applySnapshot(engine.input(cmd))
    }

    fun dispatchGridTap(col: Int, row: Int) {
        if (paused || snapshot.gameOver) return
        applySnapshot(engine.onGridTap(col, row))
    }

    fun dispatchSecondaryAction() {
        if (paused || snapshot.gameOver) return
        when (val e = engine) {
            is BlockDropGame -> applySnapshot(e.hardDrop())
            is MineSweeperGame -> applySnapshot(e.toggleFlag())
            else -> dispatchInput(BrickInput.DOWN)
        }
    }

    // Drift-compensated game loop + live 1v1 mirror LCD board sync (~1x/sec)
    LaunchedEffect(gameType, initialLevel, paused, snapshot.gameOver) {
        var botAccum = 0L
        while (!paused && !snapshot.gameOver) {
            val interval = engine.tickIntervalMs()
            val frameStart = System.currentTimeMillis()
            delay(interval)
            if (paused || snapshot.gameOver) break
            val sfx = engine.tick()
            if (sfx != null) BrickSoundEngine.play(sfx)
            val next = engine.snapshot()
            snapshot = next
            if (next.level > maxSavedLevel) {
                maxSavedLevel = saveMaxLevel(context, gameType, next.level)
            }
            if (isRecording) recorder.capture(next)

            if (mode == BrickGameMode.VS_BOT) {
                botAccum += (System.currentTimeMillis() - frameStart).coerceAtLeast(interval)
                if (botAccum >= 900L) { botAccum = 0L; botScore = bot.step(next.score) }
            } else if (isLive1v1) {
                val m = latestMatch
                val now = System.currentTimeMillis()
                if (m != null && (now - lastSyncedAtMs) >= 950L) {
                    val enc = encodeBrickPreviewGrid(next.grid)
                    if (enc != lastSyncedGrid) {
                        lastSyncedAtMs = now
                        lastSyncedGrid = enc
                        onUpdateMatchScore(m, next.score, true, enc, next.level)
                    }
                }
            }
            if (next.gameOver) { finishRound(next); break }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(ConsoleBodyDark, ConsoleBodyLight, ConsoleBodyDark)))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Console Top Bar
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onExit, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Exit game", tint = PureWhite)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Text(
                    text = "${gameType.emoji} ${gameType.shortTitle.uppercase()}",
                    color = LiteraryGold, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${mode.badge} • ${if (paused) "PAUSED" else snapshot.statusText}",
                    color = Color(0xFFCAD4F5), style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace
                )
            }
            IconButton(
                onClick = { saveScreenshotNow() },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("brick_quick_screenshot_button")
            ) {
                Icon(Icons.Default.CameraAlt, contentDescription = "Save screenshot", tint = LiteraryGold)
            }
            IconButton(onClick = onToggleSound, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(
                    if (soundEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                    contentDescription = "Sound toggle",
                    tint = if (soundEnabled) EmeraldSuccess else Color(0xFF8C97B8)
                )
            }
        }

        // VS Scoreboard & Live Mirror Arena (1v1) vs Single Console (1P / VS BOT)
        if (isLive1v1 && activeMatch != null && opponentName != null && opponentScore != null) {
            Brick1v1DuelScoreBar(
                myScore = snapshot.score,
                opponentName = opponentName,
                opponentScore = opponentScore,
                opponentAlive = opponentAlive,
                iAmAlive = !snapshot.gameOver,
                opponentSpeaking = opponentSpeaking,
                oppMuted = oppMuted,
                oppAudioSec = oppAudioSec,
                hasOppAudio = !oppAudioData.isNullOrBlank(),
                myMuted = myMuted,
                isTalking1v1 = isTalking1v1,
                talkElapsedSec = talkElapsedSec,
                onReplayOppVoice = {
                    if (!oppAudioData.isNullOrBlank()) {
                        scope.launch {
                            opponentSpeaking = true
                            val ok = vsVoicePlayer.playOrPauseAsync(
                                context = context,
                                id = "vs_${activeMatch.id}_$oppAudioAtMs",
                                base64Audio = oppAudioData,
                                onCompletion = { opponentSpeaking = false },
                                onError = { opponentSpeaking = false }
                            )
                            if (!ok) opponentSpeaking = false
                        }
                    }
                },
                onToggleMute = { onSetMatchMuted(activeMatch, !myMuted) },
                onTalkClick = {
                    if (!hasMicPermission.value) {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        return@Brick1v1DuelScoreBar
                    }
                    if (!isTalking1v1) {
                        if (voiceActiveDuringRec) {
                            statusHint = "Stop gameplay REC before sending 1v1 voice."
                            return@Brick1v1DuelScoreBar
                        }
                        vsVoiceRecorder.startRecording()
                            .onSuccess { isTalking1v1 = true; statusHint = null }
                            .onFailure { statusHint = "Mic busy. Try again." }
                    } else {
                        isTalking1v1 = false
                        scope.launch {
                            val encoded = vsVoiceRecorder.stopAndEncodeAsync()
                            if (encoded != null) {
                                onPublishMatchVoiceClip(activeMatch, encoded.first, encoded.second)
                            }
                        }
                    }
                }
            )
            statusHint?.let { hint ->
                Text(hint, color = LiteraryGold, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Brick1v1DualMirrorArena(
                mySnapshot = snapshot,
                myScore = snapshot.score,
                opponentName = opponentName,
                opponentScore = opponentScore,
                opponentLevel = opponentLevel,
                opponentAlive = opponentAlive,
                opponentGridEncoded = opponentGridEncoded,
                opponentSpeaking = opponentSpeaking,
                paused = paused,
                gameType = gameType,
                onDispatchInput = ::dispatchInput,
                onGridTap = ::dispatchGridTap,
                modifier = Modifier.weight(1f)
            )
        } else {
            if (opponentName != null && opponentScore != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0x33FFFFFF),
                    border = BorderStroke(1.dp, LiteraryGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("YOU: ${snapshot.score}", color = EmeraldSuccess, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("VS", color = LiteraryGold, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                        Text("${opponentName.take(10)}: $opponentScore", color = RosePoetry, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
            statusHint?.let { hint ->
                Text(hint, color = LiteraryGold, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF141827),
                border = BorderStroke(3.dp, Color(0xFF4F5E88)),
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize().padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val statsPanelW = 86.dp
                    val innerGap = 8.dp
                    val maxMatrixW = (maxWidth - statsPanelW - innerGap).coerceAtLeast(80.dp)
                    val maxMatrixH = maxHeight.coerceAtLeast(160.dp)
                    val cellSize = minOf(maxMatrixW / BRICK_COLS, maxMatrixH / BRICK_ROWS)
                    val matrixW = cellSize * BRICK_COLS
                    val matrixH = cellSize * BRICK_ROWS

                    val currentDispatch by rememberUpdatedState(::dispatchInput)
                    val currentGridTap by rememberUpdatedState(::dispatchGridTap)

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(innerGap, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = matrixW, height = matrixH)
                                .clip(RoundedCornerShape(8.dp))
                                .background(LcdBg)
                                .border(2.dp, LcdSolid, RoundedCornerShape(8.dp))
                                .pointerInput(gameType, paused) {
                                    detectTapGestures { offset ->
                                        val c = (offset.x / size.width * BRICK_COLS).toInt().coerceIn(0, BRICK_COLS - 1)
                                        val r = (offset.y / size.height * BRICK_ROWS).toInt().coerceIn(0, BRICK_ROWS - 1)
                                        currentGridTap(c, r)
                                    }
                                }
                                .pointerInput(gameType, paused) {
                                    var dragX = 0f; var dragY = 0f; val step = 34f
                                    detectDragGestures(
                                        onDragStart = { dragX = 0f; dragY = 0f },
                                        onDrag = { change, amt ->
                                            change.consume()
                                            dragX += amt.x; dragY += amt.y
                                            while (dragX >= step) { currentDispatch(BrickInput.RIGHT); dragX -= step }
                                            while (dragX <= -step) { currentDispatch(BrickInput.LEFT); dragX += step }
                                            while (dragY >= step * 1.15f) { currentDispatch(BrickInput.DOWN); dragY -= step * 1.15f }
                                            if (dragY <= -step * 1.8f) { currentDispatch(BrickInput.UP); dragY = 0f }
                                        }
                                    )
                                }
                                .padding(3.dp)
                                .testTag("brick_lcd_matrix")
                        ) {
                            LcdMatrixCanvas(snapshot = snapshot, modifier = Modifier.fillMaxSize())
                            if (paused) {
                                Box(
                                    modifier = Modifier.fillMaxSize().background(LcdBg.copy(alpha = 0.72f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("PAUSED", color = LcdActive, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .width(statsPanelW)
                                .height(matrixH.coerceAtMost(maxMatrixH))
                                .clip(RoundedCornerShape(8.dp))
                                .background(LcdBg)
                                .border(2.dp, LcdSolid, RoundedCornerShape(8.dp))
                                .padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            LcdStatLabel("SCORE", "${snapshot.score}")
                            LcdStatLabel("BEST", "${maxOf(bestScore, snapshot.score)}")
                            LcdStatLabel("LVL", "${snapshot.level}/$MAX_BRICK_LEVEL")
                            LcdStatLabel("LIVES", "♥".repeat(snapshot.lives.coerceIn(0, 3)).ifEmpty { "0" })
                            if (snapshot.nextPreview.isNotEmpty()) {
                                Text("NEXT", color = LcdSolid, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                                Canvas(modifier = Modifier.size(38.dp)) {
                                    val cell = size.width / 4f
                                    snapshot.nextPreview.forEach { (px, py) ->
                                        drawRect(color = LcdActive, topLeft = Offset(px * cell + 1f, py * cell + 1f), size = Size(cell - 2f, cell - 2f))
                                    }
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            if (isRecording) {
                                val mm = recElapsedSec / 60
                                val ss = recElapsedSec % 60
                                Text(
                                    text = "● %02d:%02d%s".format(mm, ss, if (voiceActiveDuringRec) "🎙" else ""),
                                    color = RosePoetry,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 9.sp
                                )
                            } else {
                                Text("TAP / SWIPE", color = LcdSolid.copy(alpha = 0.7f), fontFamily = FontFamily.Monospace, fontSize = 7.sp, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }
        }

        // Utility Row: Voice Mic + Record + Pause + Reset
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (!recordWithVoice && !hasMicPermission.value) {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    } else {
                        recordWithVoice = !recordWithVoice
                        statusHint = if (recordWithVoice) "Voice commentary ON for next REC." else "Voice commentary OFF."
                    }
                },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("brick_rec_mic_toggle")
            ) {
                Icon(
                    imageVector = if (recordWithVoice && hasMicPermission.value) Icons.Default.Mic else Icons.Default.MicOff,
                    contentDescription = "Toggle voice commentary during recording",
                    tint = if (voiceActiveDuringRec) RosePoetry else if (recordWithVoice && hasMicPermission.value) EmeraldSuccess else Color(0xFF9EA8C7)
                )
            }
            OutlinedButton(
                onClick = {
                    if (!isRecording) {
                        if (recordWithVoice && !hasMicPermission.value) {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                        startRecording()
                    } else {
                        stopRecordingAsync(snapshot)
                    }
                },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = if (isRecording) RosePoetry else PureWhite),
                border = BorderStroke(1.dp, if (isRecording) RosePoetry else Color(0x66FFFFFF)),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.testTag("brick_rec_button")
            ) {
                Icon(Icons.Default.FiberManualRecord, null, Modifier.size(14.dp), tint = if (isRecording) RosePoetry else Color(0xFFFF8A8A))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (isRecording) "STOP ${recElapsedSec}s" else if (recordWithVoice && hasMicPermission.value) "REC+MIC" else "RECORD",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
            OutlinedButton(
                onClick = { paused = !paused },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                border = BorderStroke(1.dp, Color(0x66FFFFFF)),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.testTag("brick_pause_button")
            ) {
                Icon(if (paused) Icons.Default.PlayArrow else Icons.Default.Pause, null, Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (paused) "RESUME" else "PAUSE", fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            }
            if (!isLive1v1) {
                OutlinedButton(
                    onClick = {
                        when (val e = engine) {
                            is BoxPusherGame -> { e.restartLevel(); snapshot = e.snapshot(); BrickSoundEngine.play(BrickSoundEffect.ROTATE) }
                            is ColorFloodGame -> { e.restartLevel(); snapshot = e.snapshot(); BrickSoundEngine.play(BrickSoundEffect.ROTATE) }
                            is LaserDeflectorGame -> { e.restartLevel(); snapshot = e.snapshot(); BrickSoundEngine.play(BrickSoundEffect.ROTATE) }
                            is MineSweeperGame -> { e.restartLevel(); snapshot = e.snapshot(); BrickSoundEngine.play(BrickSoundEffect.ROTATE) }
                            else -> restartGame()
                        }
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                    border = BorderStroke(1.dp, Color(0x66FFFFFF)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("brick_reset_button")
                ) {
                    Icon(Icons.Default.Refresh, null, Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    val isPuzzle = gameType in listOf(
                        BrickGameType.BOX_PUSHER, BrickGameType.COLOR_FLOOD,
                        BrickGameType.LASER_DEFLECTOR, BrickGameType.MINE_SWEEPER
                    )
                    Text(if (isPuzzle) "RST LVL" else "RESET", fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                }
            }
        }

        // Controls Row: Hold-to-repeat D-Pad + Secondary + Big Gold Action Button
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                DPadButton(Icons.Default.ArrowUpward, "Up", "dpad_up") { dispatchInput(BrickInput.UP) }
                Row(horizontalArrangement = Arrangement.spacedBy(38.dp)) {
                    DPadButton(Icons.AutoMirrored.Filled.ArrowBack, "Left", "dpad_left") { dispatchInput(BrickInput.LEFT) }
                    DPadButton(Icons.AutoMirrored.Filled.ArrowForward, "Right", "dpad_right") { dispatchInput(BrickInput.RIGHT) }
                }
                DPadButton(Icons.Default.ArrowDownward, "Down", "dpad_down") { dispatchInput(BrickInput.DOWN) }
            }

            val secondaryLabel = when (gameType) {
                BrickGameType.BLOCK_DROP -> "▼ DROP"
                BrickGameType.MINE_SWEEPER -> "⚑ FLAG"
                BrickGameType.BRIDGE_BUILDER -> "CROSS →"
                else -> null
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (secondaryLabel != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = RosePoetry,
                        shadowElevation = 4.dp,
                        border = BorderStroke(2.dp, Color(0xFFFFB2C2)),
                        modifier = Modifier
                            .size(width = 92.dp, height = 48.dp)
                            .clickable { dispatchSecondaryAction() }
                            .testTag("brick_secondary_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(secondaryLabel, color = PureWhite, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                        }
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = LiteraryGold,
                    shadowElevation = 6.dp,
                    border = BorderStroke(3.dp, Color(0xFFFFE69A)),
                    modifier = Modifier
                        .size(if (secondaryLabel != null) 80.dp else 92.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { dispatchInput(BrickInput.ACTION) }
                        .testTag("brick_action_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = gameType.actionLabel,
                            color = DeepNavy,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }

    if (showGameOverDialog) {
        val resultBanner = when {
            opponentScore == null -> "Final Score"
            isLive1v1 && opponentAlive -> "You Finished! Watching opponent..."
            snapshot.score > opponentScore -> "🏆 VICTORY!"
            snapshot.score < opponentScore -> "Good Game!"
            else -> "🤝 DRAW!"
        }
        AlertDialog(
            onDismissRequest = { showGameOverDialog = false },
            title = { Text(if (snapshot.victory) "🎉 YOU WIN!" else resultBanner, fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${gameType.emoji} ${gameType.title}", fontWeight = FontWeight.Bold)
                    Text("Score: ${snapshot.score} pts", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Level Reached: ${snapshot.level} / $MAX_BRICK_LEVEL", style = MaterialTheme.typography.bodySmall)
                    Text("Personal Best: $bestScore pts", style = MaterialTheme.typography.bodySmall)
                    if (opponentName != null && opponentScore != null) {
                        Text("vs $opponentName: $opponentScore pts", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    }
                    if (recordedReplay != null) {
                        val voiceLabel = if (!recordedReplay!!.voiceAudioBase64.isNullOrBlank()) " + ${recordedReplay!!.voiceDurationSec}s voice 🎙️" else ""
                        Text("Replay ready: ${recordedReplay!!.frames.size} frames$voiceLabel!", style = MaterialTheme.typography.labelSmall, color = EmeraldSuccess)
                    }
                }
            },
            confirmButton = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    if (!postedThisRound) {
                        Button(
                            enabled = !savingMedia,
                            onClick = {
                                postedThisRound = true
                                savingMedia = true
                                scope.launch {
                                    val bmp = BrickMediaExporter.renderBrickArcadeBitmap(
                                        snapshot = snapshot,
                                        gameType = gameType,
                                        mode = mode,
                                        bestScore = bestScore,
                                        playerName = playerName,
                                        opponentName = opponentName,
                                        opponentScore = opponentScore
                                    )
                                    val b64 = BrickMediaExporter.bitmapToPostJpegBase64(bmp)
                                    bmp.recycle()
                                    savingMedia = false
                                    onPostScore(snapshot, bestScore, opponentName, opponentScore, recordedReplay, b64)
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("brick_post_score_button")
                        ) {
                            Icon(Icons.Default.Share, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Post Screenshot + Game Card")
                        }
                    }
                    OutlinedButton(
                        enabled = !savingMedia,
                        onClick = { saveScreenshotNow(snapshot) },
                        modifier = Modifier.fillMaxWidth().testTag("brick_save_screenshot_gameover")
                    ) {
                        Icon(Icons.Default.CameraAlt, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Screenshot to Device")
                    }
                    if (recordedReplay != null) {
                        OutlinedButton(onClick = { onWatchReplay(recordedReplay!!) }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.PlayArrow, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (!recordedReplay!!.voiceAudioBase64.isNullOrBlank()) "Watch Replay / Save MP4" else "Watch Replay / Save MP4")
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onExit, modifier = Modifier.weight(1f)) { Text("Games Menu") }
                        if (!isLive1v1) {
                            Button(onClick = { restartGame() }, modifier = Modifier.weight(1f)) { Text("Play Again") }
                        } else {
                            OutlinedButton(onClick = { showGameOverDialog = false }, modifier = Modifier.weight(1f)) { Text("Watch Mirror") }
                        }
                    }
                }
            }
        )
    }
}
