package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UserProfile
import com.example.games.BRICK_COLS
import com.example.games.BRICK_ROWS
import com.example.games.BrickGameType
import com.example.games.BrickInput
import com.example.games.BrickMatchRoom
import com.example.games.BrickSnapshot
import com.example.games.decodeBrickPreviewGrid
import com.example.ui.components.WriterAvatar
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RosePoetry

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Brick1v1InviteSheet(
    game: BrickGameType,
    friends: List<UserProfile>,
    subtitle: String = "Choose a friend to invite first. Match starts when they Accept!",
    showOpenRoomOption: Boolean = true,
    onInviteFriend: (UserProfile) -> Unit,
    onCreateOpenRoom: () -> Unit = {},
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "${game.emoji} Invite for 1v1 ${game.shortTitle}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (showOpenRoomOption) {
                OutlinedButton(
                    onClick = onCreateOpenRoom,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("brick_1v1_open_room_button")
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Create Open Room (Any Friend Can Accept)")
                }
            }
            if (friends.isEmpty()) {
                Text(
                    text = "Add friends in the Friends tab to send direct 1v1 challenges.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(minOf(friends.size * 68, 300).dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(friends, key = { it.userId }) { friend ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                .clickable { onInviteFriend(friend) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            WriterAvatar(friend.displayName, friend.avatarKey, friend.avatarData, 40)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(friend.displayName, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("@${friend.username}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(
                                onClick = { onInviteFriend(friend) },
                                modifier = Modifier.height(48.dp).testTag("brick_invite_friend_${friend.userId}")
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

@Composable
internal fun Brick1v1InviteCard(
    match: BrickMatchRoom,
    currentUserId: String,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onOpenLobby: () -> Unit,
    onCancel: () -> Unit
) {
    val game = BrickGameType.fromRaw(match.gameType)
    val isHost = match.hostId == currentUserId
    val isInvitedToMe = match.invitedFriendId == currentUserId
    val isOpenForMe = match.invitedFriendId.isBlank() && !isHost
    val isLive = match.status == "PLAYING"
    val isDeclined = match.status == "DECLINED"

    Card(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = if (isInvitedToMe) 2.dp else 1.dp,
            color = when {
                isInvitedToMe -> LiteraryGold
                isLive -> EmeraldSuccess
                isDeclined -> RosePoetry.copy(alpha = 0.6f)
                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
            }
        ),
        colors = CardDefaults.cardColors(
            containerColor = if (isInvitedToMe) DeepNavy else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
        ),
        modifier = Modifier.fillMaxWidth().testTag("brick_match_card_${match.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(game.emoji, fontSize = 26.sp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${game.shortTitle} 1v1 • Code ${match.inviteCode}",
                        color = if (isInvitedToMe) LiteraryGold else MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            isInvitedToMe -> "${match.hostName} invited you to battle! Accept?"
                            isDeclined -> "${match.guestName.ifBlank { match.invitedFriendName.ifBlank { "Opponent" } }} declined the invite."
                            isLive -> "${match.hostName} ${match.hostScore} vs ${match.guestScore} ${match.guestName}"
                            isHost && match.invitedFriendName.isNotBlank() -> "Waiting for ${match.invitedFriendName} to accept..."
                            isHost -> "Open room • Waiting for opponent to accept..."
                            else -> "Hosted by ${match.hostName} • Open 1v1 challenge"
                        },
                        color = if (isInvitedToMe) PureWhite else MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    (isInvitedToMe || isOpenForMe) && match.status == "WAITING" -> {
                        Button(
                            onClick = onAccept,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = DeepNavy),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("brick_accept_${match.id}")
                        ) {
                            Icon(Icons.Default.Check, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ACCEPT", fontWeight = FontWeight.ExtraBold)
                        }
                        OutlinedButton(
                            onClick = onDecline,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = RosePoetry),
                            border = BorderStroke(1.dp, RosePoetry),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("brick_decline_${match.id}")
                        ) {
                            Icon(Icons.Default.Close, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("DECLINE", fontWeight = FontWeight.Bold)
                        }
                    }
                    isHost && match.status == "WAITING" -> {
                        Button(
                            onClick = onOpenLobby,
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Waiting Room") }
                        OutlinedButton(
                            onClick = onCancel,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = RosePoetry),
                            modifier = Modifier.height(48.dp)
                        ) { Text("Cancel") }
                    }
                    isLive && (isHost || match.guestId == currentUserId) -> {
                        Button(
                            onClick = onOpenLobby,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = DeepNavy),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("Enter Live 1v1 Arena") }
                    }
                    isDeclined && isHost -> {
                        OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                            Text("Dismiss")
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun Brick1v1WaitingRoomView(
    gameType: BrickGameType,
    match: BrickMatchRoom?,
    onInviteAnother: () -> Unit,
    onCancel: () -> Unit,
    onBack: () -> Unit
) {
    val declined = match?.status == "DECLINED"
    val targetName = match?.invitedFriendName?.takeIf { it.isNotBlank() } ?: "an opponent"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(ConsoleBodyDark, ConsoleBodyLight, ConsoleBodyDark)))
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PureWhite)
            }
            Text(
                text = "1v1 LOBBY • ${gameType.shortTitle.uppercase()}",
                color = LiteraryGold,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.size(48.dp))
        }

        Spacer(Modifier.weight(1f))

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0x33FFFFFF),
            border = BorderStroke(2.dp, if (declined) RosePoetry else LiteraryGold),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = LcdBg,
                    border = BorderStroke(3.dp, LcdSolid),
                    modifier = Modifier.size(84.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(gameType.emoji, fontSize = 42.sp)
                    }
                }
                Text(
                    text = if (declined) "INVITE DECLINED" else "INVITE SENT",
                    color = if (declined) RosePoetry else LiteraryGold,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp
                )
                Text(
                    text = if (declined) {
                        "${match?.guestName?.ifBlank { targetName }} declined your 1v1 ${gameType.shortTitle} challenge."
                    } else {
                        "Waiting for $targetName to Accept!\nThe match starts automatically with side-by-side live mirror boards once accepted."
                    },
                    color = PureWhite,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
                if (match != null && match.inviteCode.isNotBlank()) {
                    Surface(shape = RoundedCornerShape(10.dp), color = DeepNavy) {
                        Text(
                            text = "ROOM CODE: ${match.inviteCode}",
                            color = EmeraldSuccess,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = onInviteAnother,
                    colors = ButtonDefaults.buttonColors(containerColor = LiteraryGold, contentColor = DeepNavy),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.PersonAdd, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Invite Another Friend", fontWeight = FontWeight.ExtraBold)
                }
                OutlinedButton(
                    onClick = onCancel,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RosePoetry),
                    border = BorderStroke(1.dp, RosePoetry),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.Cancel, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Cancel & Back to Games")
                }
            }
        }

        Spacer(Modifier.weight(1f))
    }
}

@Composable
internal fun Brick1v1DuelScoreBar(
    myScore: Long,
    opponentName: String,
    opponentScore: Long,
    opponentAlive: Boolean,
    iAmAlive: Boolean,
    opponentSpeaking: Boolean,
    oppMuted: Boolean,
    oppAudioSec: Long,
    hasOppAudio: Boolean,
    myMuted: Boolean,
    isTalking1v1: Boolean,
    talkElapsedSec: Int,
    onReplayOppVoice: () -> Unit,
    onToggleMute: () -> Unit,
    onTalkClick: () -> Unit
) {
    val total = (myScore + opponentScore).coerceAtLeast(1L)
    val myFraction = (myScore.toFloat() / total.toFloat()).coerceIn(0.12f, 0.88f)
    val leadText = when {
        !iAmAlive && opponentAlive -> "OUT • Watching $opponentName finish"
        myScore > opponentScore -> "👑 YOU LEAD! (+${myScore - opponentScore})"
        opponentScore > myScore -> "$opponentName leads (+${opponentScore - myScore})"
        else -> "TIED • Highest score wins!"
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0x33FFFFFF),
        border = BorderStroke(1.dp, if (myScore >= opponentScore) EmeraldSuccess.copy(alpha = 0.7f) else RosePoetry.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("YOU: $myScore", color = EmeraldSuccess, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                Text(leadText, color = LiteraryGold, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${opponentName.take(8)}: $opponentScore", color = RosePoetry, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
            }
            // Tug-of-war score bar
            Row(modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))) {
                Box(modifier = Modifier.weight(myFraction).fillMaxHeight().background(EmeraldSuccess))
                Box(modifier = Modifier.weight(1f - myFraction).fillMaxHeight().background(RosePoetry))
            }
            // Compact live voice strip
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (opponentSpeaking) EmeraldSuccess.copy(alpha = 0.25f) else Color(0x22FFFFFF),
                    modifier = Modifier.weight(1f).clickable(enabled = hasOppAudio) { onReplayOppVoice() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (oppMuted) Icons.Default.MicOff else Icons.Default.GraphicEq,
                            contentDescription = null,
                            tint = if (opponentSpeaking) EmeraldSuccess else if (oppMuted) RosePoetry else Color(0xFFCAD4F5),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = when {
                                opponentSpeaking -> "$opponentName speaking..."
                                oppMuted -> "$opponentName muted"
                                oppAudioSec > 0L -> "Replay (${oppAudioSec}s)"
                                else -> "Voice Ready"
                            },
                            color = PureWhite,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("brick_1v1_mute_button")
                ) {
                    Icon(
                        if (myMuted) Icons.Default.MicOff else Icons.Default.Mic,
                        contentDescription = if (myMuted) "Unmute" else "Mute",
                        tint = if (myMuted) RosePoetry else EmeraldSuccess,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Button(
                    onClick = onTalkClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isTalking1v1) RosePoetry else LiteraryGold,
                        contentColor = if (isTalking1v1) PureWhite else DeepNavy
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp).testTag("brick_1v1_talk_button")
                ) {
                    Icon(if (isTalking1v1) Icons.Default.Stop else Icons.Default.Mic, null, Modifier.size(15.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = if (isTalking1v1) "SEND ${talkElapsedSec}s" else "TALK",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

@Composable
internal fun Brick1v1DualMirrorArena(
    mySnapshot: BrickSnapshot,
    myScore: Long,
    opponentName: String,
    opponentScore: Long,
    opponentLevel: Int,
    opponentAlive: Boolean,
    opponentGridEncoded: String,
    opponentSpeaking: Boolean,
    paused: Boolean,
    gameType: BrickGameType,
    onDispatchInput: (BrickInput) -> Unit,
    onGridTap: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val oppSnapshot = remember(opponentGridEncoded, opponentScore, opponentLevel) {
        BrickSnapshot(
            grid = if (opponentGridEncoded.isNotBlank()) decodeBrickPreviewGrid(opponentGridEncoded) else IntArray(BRICK_COLS * BRICK_ROWS),
            score = opponentScore,
            level = opponentLevel
        )
    }
    val currentDispatch by rememberUpdatedState(onDispatchInput)
    val currentTap by rememberUpdatedState(onGridTap)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF141827),
        border = BorderStroke(2.5.dp, Color(0xFF4F5E88)),
        modifier = modifier.fillMaxWidth()
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().padding(6.dp),
            contentAlignment = Alignment.Center
        ) {
            val labelH = 18.dp
            val gap = 8.dp
            val availWPerBoard = ((maxWidth - gap) / 2f).coerceAtLeast(60.dp)
            val availH = (maxHeight - labelH - 4.dp).coerceAtLeast(120.dp)
            val cellSize = minOf(availWPerBoard / BRICK_COLS, availH / BRICK_ROWS)
            val boardW = cellSize * BRICK_COLS
            val boardH = cellSize * BRICK_ROWS

            Row(
                horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // LEFT: Player's live interactive LCD board
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "YOU • L${mySnapshot.level}",
                        color = if (myScore >= opponentScore) EmeraldSuccess else PureWhite,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 9.sp,
                        maxLines = 1
                    )
                    Box(
                        modifier = Modifier
                            .size(width = boardW, height = boardH)
                            .clip(RoundedCornerShape(7.dp))
                            .background(LcdBg)
                            .border(2.dp, if (myScore >= opponentScore) EmeraldSuccess else LcdSolid, RoundedCornerShape(7.dp))
                            .pointerInput(gameType, paused) {
                                detectTapGestures { offset ->
                                    val c = (offset.x / size.width * BRICK_COLS).toInt().coerceIn(0, BRICK_COLS - 1)
                                    val r = (offset.y / size.height * BRICK_ROWS).toInt().coerceIn(0, BRICK_ROWS - 1)
                                    currentTap(c, r)
                                }
                            }
                            .pointerInput(gameType, paused) {
                                var dragX = 0f; var dragY = 0f; val step = 30f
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
                            .padding(2.dp)
                            .testTag("brick_1v1_my_board")
                    ) {
                        LcdMatrixCanvas(snapshot = mySnapshot, modifier = Modifier.fillMaxSize())
                        if (paused || mySnapshot.gameOver) {
                            Box(
                                modifier = Modifier.fillMaxSize().background(LcdBg.copy(alpha = 0.72f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (mySnapshot.gameOver) "OUT\n$myScore" else "PAUSED",
                                    color = LcdActive,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                // RIGHT: Opponent's live MIRROR LCD board
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${opponentName.take(7).uppercase()} • L$opponentLevel${if (opponentSpeaking) " 🎙" else ""}",
                        color = if (opponentScore > myScore) LiteraryGold else Color(0xFFD5DCF8),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 9.sp,
                        maxLines = 1
                    )
                    Box(
                        modifier = Modifier
                            .size(width = boardW, height = boardH)
                            .clip(RoundedCornerShape(7.dp))
                            .background(LcdBg.copy(alpha = 0.94f))
                            .border(
                                width = 2.dp,
                                color = when {
                                    opponentSpeaking -> EmeraldSuccess
                                    opponentScore > myScore -> LiteraryGold
                                    else -> RosePoetry
                                },
                                shape = RoundedCornerShape(7.dp)
                            )
                            .padding(2.dp)
                            .testTag("brick_1v1_opponent_mirror_board")
                    ) {
                        LcdMatrixCanvas(snapshot = oppSnapshot, modifier = Modifier.fillMaxSize())
                        if (!opponentAlive) {
                            Box(
                                modifier = Modifier.fillMaxSize().background(LcdBg.copy(alpha = 0.74f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "OUT\n$opponentScore",
                                    color = LcdActive,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else if (opponentGridEncoded.isBlank()) {
                            Box(
                                modifier = Modifier.fillMaxSize().background(LcdBg.copy(alpha = 0.55f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "LIVE\nMIRROR",
                                    color = LcdActive,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
