package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.HowToVote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DEFAULT_IMPOSTOR_DURATION_MIN
import com.example.data.ImpostorGameMessage
import com.example.data.ImpostorGameRoom
import com.example.data.MAX_IMPOSTOR_DURATION_MIN
import com.example.data.MIN_IMPOSTOR_DURATION_MIN
import com.example.data.MIN_IMPOSTOR_PLAYERS
import com.example.data.UserProfile
import com.example.data.buildImpostorPyramidRows
import com.example.data.detectLiteralWordLeak
import com.example.data.formatImpostorTimerMmSs
import com.example.data.isCurrentlyOnline
import com.example.ui.components.WriterAvatar
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RosePoetry
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MerlitaImpostorPyramidSection(
    currentUserId: String,
    ownerName: String,
    candidateFriends: List<UserProfile>,
    writersById: Map<String, UserProfile>,
    activeGames: List<ImpostorGameRoom>,
    selectedGameId: String?,
    gameMessages: List<ImpostorGameMessage>,
    accentColor: Color,
    textColor: Color,
    subTextColor: Color,
    borderColor: Color,
    isBusy: Boolean = false,
    errorMessage: String? = null,
    onSelectGame: (String?) -> Unit,
    onCreateLobby: (invitedFriends: List<UserProfile>, topicHint: String, durationMinutes: Int) -> Unit,
    onAcceptInvite: (ImpostorGameRoom) -> Unit,
    onStartRound: (ImpostorGameRoom, String, Int) -> Unit,
    onSubmitNoteCard: (ImpostorGameRoom, String) -> Unit = { _, _ -> },
    onFinishCluePhase: (ImpostorGameRoom) -> Unit = {},
    onJudgeWithMerlita: (ImpostorGameRoom) -> Unit = {},
    onStopGame: (ImpostorGameRoom) -> Unit = {},
    onCastVote: (ImpostorGameRoom, String) -> Unit,
    onLeaveGame: (ImpostorGameRoom) -> Unit,
    onSendClueMessage: (ImpostorGameRoom, String) -> Unit,
    onClearError: () -> Unit = {}
) {
    val selectedGame = remember(activeGames, selectedGameId) {
        activeGames.firstOrNull { it.id == selectedGameId } ?: activeGames.firstOrNull()
    }
    var showCreateForm by remember { mutableStateOf(false) }
    var topicDraft by remember { mutableStateOf("") }
    var selectedDurationMin by remember { mutableIntStateOf(DEFAULT_IMPOSTOR_DURATION_MIN) }
    var nextRoundTopicDraft by remember { mutableStateOf("") }
    var nextRoundDurationMin by remember(selectedGame?.id) {
        mutableIntStateOf(selectedGame?.clampedDurationMinutes() ?: DEFAULT_IMPOSTOR_DURATION_MIN)
    }
    var clueDraft by remember { mutableStateOf("") }
    val invitedIds = remember { mutableStateListOf<String>() }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Merlita AI Header Banner
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = accentColor.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.25f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = "Merlita AI",
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Merlita AI • Guess the Impostor",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                    Text(
                        text = "Note Card Pyramid • 1–5 min timer • AI judges clues & leaks",
                        style = MaterialTheme.typography.labelSmall,
                        color = subTextColor
                    )
                }
                OutlinedButton(
                    onClick = {
                        onClearError()
                        showCreateForm = !showCreateForm
                    },
                    border = BorderStroke(1.dp, accentColor),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("impostor_toggle_create_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (showCreateForm) "Close" else "New", color = accentColor, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Error Banner (transparent AI / network errors, never hidden!)
        if (!errorMessage.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = RosePoetry.copy(alpha = 0.2f),
                border = BorderStroke(1.dp, RosePoetry.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth().testTag("impostor_error_banner")
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onClearError, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Dismiss", color = LiteraryGold, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Active / Recent Rooms Switcher
        if (activeGames.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                activeGames.forEach { g ->
                    val isSel = selectedGame?.id == g.id
                    FilterChip(
                        selected = isSel,
                        onClick = { onSelectGame(g.id) },
                        label = {
                            val badge = when (g.status) {
                                "LOBBY" -> "Lobby"
                                "PLAYING" -> "R${g.roundNumber}"
                                else -> "Done"
                            }
                            Text(
                                text = "${g.topic.ifBlank { "Pyramid" }} • $badge",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accentColor,
                            selectedLabelColor = DeepNavy,
                            labelColor = textColor
                        )
                    )
                }
            }
        }

        // Create Lobby Form (STRICT 3+ players total: host + 2+ friends, 1–5 min timer)
        if (showCreateForm || selectedGame == null) {
            val needMoreCount = (MIN_IMPOSTOR_PLAYERS - 1 - invitedIds.size).coerceAtLeast(0)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PureWhite.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, borderColor.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Invite friends to $ownerName's Pyramid Lobby",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                    Text(
                        text = if (needMoreCount > 0) {
                            "Select at least 2 friends ($needMoreCount more needed) — 3+ players required!"
                        } else {
                            "${invitedIds.size + 1} players selected (You + ${invitedIds.size} friends). Ready!"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (needMoreCount > 0) LiteraryGold else EmeraldSuccess
                    )
                    // 1–5 Minute Timer Selector
                    Text(
                        text = "Note Card Timer (max 5 minutes):",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (MIN_IMPOSTOR_DURATION_MIN..MAX_IMPOSTOR_DURATION_MIN).forEach { mins ->
                            FilterChip(
                                selected = selectedDurationMin == mins,
                                onClick = { selectedDurationMin = mins },
                                label = { Text("${mins}m", fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accentColor,
                                    selectedLabelColor = DeepNavy,
                                    labelColor = textColor
                                ),
                                modifier = Modifier.testTag("impostor_timer_${mins}m")
                            )
                        }
                    }
                    OutlinedTextField(
                        value = topicDraft,
                        onValueChange = { if (it.length <= 50) topicDraft = it },
                        placeholder = {
                            Text(
                                "Topic hint (optional: Animals, Food, Pets, School...)",
                                color = subTextColor,
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("impostor_topic_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = textColor,
                            unfocusedTextColor = textColor,
                            focusedBorderColor = accentColor,
                            unfocusedBorderColor = borderColor
                        )
                    )
                    if (candidateFriends.size < 2) {
                        Text(
                            text = "Add at least 2 friends to your Pyramid first to play Guess the Impostor (3+ players minimum).",
                            style = MaterialTheme.typography.bodySmall,
                            color = subTextColor
                        )
                    } else {
                        Text(
                            text = "Pick 2–11 friends (${invitedIds.size} invited):",
                            style = MaterialTheme.typography.labelSmall,
                            color = subTextColor
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            candidateFriends.take(24).forEach { friend ->
                                val picked = friend.userId in invitedIds
                                FilterChip(
                                    selected = picked,
                                    onClick = {
                                        if (picked) invitedIds.remove(friend.userId)
                                        else if (invitedIds.size < 11) invitedIds.add(friend.userId)
                                    },
                                    label = {
                                        Text(
                                            text = friend.displayName.substringBefore(" ") +
                                                if (friend.isCurrentlyOnline()) " •" else "",
                                            maxLines = 1
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = accentColor,
                                        selectedLabelColor = DeepNavy,
                                        labelColor = textColor
                                    ),
                                    modifier = Modifier.testTag("impostor_invite_${friend.userId}")
                                )
                            }
                        }
                    }
                    Button(
                        onClick = {
                            val chosen = candidateFriends.filter { it.userId in invitedIds }
                            onCreateLobby(chosen, topicDraft, selectedDurationMin)
                            showCreateForm = false
                            topicDraft = ""
                            invitedIds.clear()
                        },
                        enabled = !isBusy && invitedIds.size >= (MIN_IMPOSTOR_PLAYERS - 1),
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = DeepNavy),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("impostor_create_lobby_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = DeepNavy)
                            Spacer(Modifier.width(8.dp))
                            Text("Creating Lobby...")
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Create Lobby (${invitedIds.size + 1}P • ${selectedDurationMin}m)")
                        }
                    }
                }
            }
        }

        // Selected Room View (LOBBY | PLAYING | FINISHED)
        if (selectedGame != null && !showCreateForm) {
            val isParticipant = currentUserId in selectedGame.playerIds
            val isHost = currentUserId == selectedGame.hostId
            val isWatcher = selectedGame.isWatcher(currentUserId)
            val isImpostor = currentUserId == selectedGame.impostorId
            val hasAccepted = selectedGame.hasAccepted(currentUserId)
            val acceptedIds = selectedGame.effectiveAcceptedIds()
            val phase = selectedGame.effectivePhase()
            val myWord = if (selectedGame.status == "LOBBY") "" else if (isImpostor) selectedGame.impostorWord else selectedGame.crewWord
            val activeIds = selectedGame.activePlayerIds()
            val pyramidPlayerIds = if (selectedGame.status == "LOBBY") selectedGame.playerIds else acceptedIds
            val pyramidRows = remember(pyramidPlayerIds) { buildImpostorPyramidRows(pyramidPlayerIds) }
            val myVote = selectedGame.votes[currentUserId]
            val mySavedCard = selectedGame.noteCards[currentUserId].orEmpty()
            var noteCardDraft by remember(selectedGame.id, selectedGame.roundNumber, mySavedCard) {
                mutableStateOf(mySavedCard)
            }
            val draftWouldLeak = remember(noteCardDraft, myWord) {
                myWord.isNotBlank() && detectLiteralWordLeak(noteCardDraft, myWord)
            }

            // Live 1–5 min countdown timer at the TOP during PLAYING
            var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
            var autoEndedRoundKey by remember(selectedGame.id, selectedGame.roundNumber) { mutableStateOf("") }
            LaunchedEffect(selectedGame.id, selectedGame.status, selectedGame.roundEndsAtMs, phase) {
                while (selectedGame.status == "PLAYING" && selectedGame.roundEndsAtMs > 0L) {
                    val t = System.currentTimeMillis()
                    nowMs = t
                    if (phase == "NOTE_CARDS" && t >= selectedGame.roundEndsAtMs && isHost) {
                        val key = "${selectedGame.id}_${selectedGame.roundNumber}"
                        if (autoEndedRoundKey != key) {
                            autoEndedRoundKey = key
                            onFinishCluePhase(selectedGame)
                        }
                        break
                    }
                    delay(1000L)
                }
            }
            val totalDurationMs = (selectedGame.clampedDurationMinutes() * 60_000L).coerceAtLeast(60_000L)
            val remainingMs = if (selectedGame.roundEndsAtMs > 0L) {
                (selectedGame.roundEndsAtMs - nowMs).coerceAtLeast(0L)
            } else totalDurationMs
            val progressFraction = (remainingMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)
            val isTimeLow = remainingMs <= 30_000L && selectedGame.roundEndsAtMs > 0L

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = PureWhite.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth().testTag("impostor_room_card_${selectedGame.id}")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Header Status Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when (selectedGame.status) {
                                    "LOBBY" -> "Lobby • ${acceptedIds.size}/${selectedGame.playerIds.size} Ready • ${selectedGame.clampedDurationMinutes()}m"
                                    "PLAYING" -> "Round ${selectedGame.roundNumber} • ${selectedGame.topic.ifBlank { "Mystery" }}"
                                    else -> "Round ${selectedGame.roundNumber} Ended"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = textColor
                            )
                            Text(
                                text = "Host: ${selectedGame.hostName} • ${selectedGame.generatedBy}",
                                style = MaterialTheme.typography.labelSmall,
                                color = subTextColor
                            )
                        }
                        if (isParticipant) {
                            OutlinedButton(
                                onClick = { onLeaveGame(selectedGame) },
                                border = BorderStroke(1.dp, RosePoetry.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = RosePoetry),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("impostor_leave_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Out", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    // TOP LIVE COUNTDOWN TIMER (Time Begin / Remaining — 1 to 5 minutes)
                    if (selectedGame.status == "PLAYING" && selectedGame.roundEndsAtMs > 0L) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = (if (isTimeLow) RosePoetry else accentColor).copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, if (isTimeLow) RosePoetry else accentColor.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth().testTag("impostor_timer_banner")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Timer,
                                            contentDescription = "Round Timer",
                                            tint = if (isTimeLow) RosePoetry else accentColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = if (phase == "NOTE_CARDS") "Time Remaining • Write Note Card" else "Time Remaining • Vote Suspect",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = textColor
                                        )
                                    }
                                    Text(
                                        text = formatImpostorTimerMmSs(remainingMs),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isTimeLow) RosePoetry else accentColor
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { progressFraction },
                                    color = if (isTimeLow) RosePoetry else accentColor,
                                    trackColor = PureWhite.copy(alpha = 0.15f),
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(6.dp))
                                )
                            }
                        }
                    }

                    // PLAYING ACTION BAR: Done (works early even before timeout!) + Stop (Host)
                    if (selectedGame.status == "PLAYING" && (isParticipant || isHost)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (phase == "NOTE_CARDS") {
                                Button(
                                    onClick = { onFinishCluePhase(selectedGame) },
                                    enabled = !isBusy,
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = DeepNavy),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("impostor_done_button")
                                ) {
                                    Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Done • Judge Cards")
                                }
                            } else {
                                Button(
                                    onClick = { onJudgeWithMerlita(selectedGame) },
                                    enabled = !isBusy,
                                    colors = ButtonDefaults.buttonColors(containerColor = LiteraryGold, contentColor = DeepNavy),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("impostor_merlita_judge_button")
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Merlita Verdict")
                                }
                            }
                            if (isHost) {
                                OutlinedButton(
                                    onClick = { onStopGame(selectedGame) },
                                    enabled = !isBusy,
                                    border = BorderStroke(1.dp, RosePoetry),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RosePoetry),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("impostor_stop_button")
                                ) {
                                    Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Stop")
                                }
                            }
                        }
                    }

                    // Merlita AI Host Note
                    if (selectedGame.merlitaNote.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = accentColor.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Merlita AI: ${selectedGame.merlitaNote}",
                                style = MaterialTheme.typography.bodySmall,
                                color = textColor,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }

                    // Merlita AI Judge Verdict Box (shown once clues are analyzed or round ends)
                    if (selectedGame.aiVerdictText.isNotBlank()) {
                        val suspectName = selectedGame.playerNames[selectedGame.aiSuspectId].orEmpty()
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = LiteraryGold.copy(alpha = 0.18f),
                            border = BorderStroke(1.2.dp, LiteraryGold.copy(alpha = 0.8f)),
                            modifier = Modifier.fillMaxWidth().testTag("impostor_ai_verdict_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = LiteraryGold, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "Merlita AI Judge Analysis",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = LiteraryGold
                                    )
                                }
                                Text(
                                    text = selectedGame.aiVerdictText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PureWhite
                                )
                                if (suspectName.isNotBlank()) {
                                    Text(
                                        text = "AI Most Suspicious: $suspectName",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = RosePoetry
                                    )
                                }
                            }
                        }
                    }

                    // LOBBY READY ACTIONS (Accept Invite / Host Timer + Start Round)
                    if (selectedGame.status == "LOBBY") {
                        if (isParticipant && !hasAccepted) {
                            Button(
                                onClick = { onAcceptInvite(selectedGame) },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = DeepNavy),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("impostor_accept_invite_button")
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Accept & Join Pyramid Lobby")
                            }
                        } else if (isParticipant && !isHost) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = EmeraldSuccess.copy(alpha = 0.18f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "You're READY! Waiting for ${selectedGame.hostName} to start once at least 3 players join.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EmeraldSuccess,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }
                        if (isHost) {
                            Text(
                                text = "Round Timer (1–5 min):",
                                style = MaterialTheme.typography.labelSmall,
                                color = subTextColor
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                (MIN_IMPOSTOR_DURATION_MIN..MAX_IMPOSTOR_DURATION_MIN).forEach { mins ->
                                    FilterChip(
                                        selected = nextRoundDurationMin == mins,
                                        onClick = { nextRoundDurationMin = mins },
                                        label = { Text("${mins}m", fontWeight = FontWeight.Bold) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = accentColor,
                                            selectedLabelColor = DeepNavy,
                                            labelColor = textColor
                                        )
                                    )
                                }
                            }
                            Button(
                                onClick = { onStartRound(selectedGame, selectedGame.topic, nextRoundDurationMin) },
                                enabled = !isBusy && selectedGame.canStartRound(),
                                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = DeepNavy),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("impostor_start_round_button")
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = DeepNavy)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Merlita AI is dealing words...")
                                } else {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (selectedGame.canStartRound()) {
                                            "Start ${nextRoundDurationMin}m Round (${acceptedIds.size} Ready)"
                                        } else {
                                            "Need ${MIN_IMPOSTOR_PLAYERS - acceptedIds.size} more (${acceptedIds.size}/$MIN_IMPOSTOR_PLAYERS)"
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Secret Word Card + Note Card Input (PLAYING)
                    if (selectedGame.status == "PLAYING" && isParticipant && hasAccepted) {
                        if (isWatcher) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = RosePoetry.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, RosePoetry.copy(alpha = 0.7f)),
                                modifier = Modifier.fillMaxWidth().testTag("impostor_watcher_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.Visibility, contentDescription = null, tint = RosePoetry)
                                    Column {
                                        Text("WATCHER MODE", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = PureWhite)
                                        Text(
                                            text = "You were voted out — you can still watch & chat clues, just no voting this round.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = subTextColor
                                        )
                                    }
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isImpostor) RosePoetry.copy(alpha = 0.22f) else EmeraldSuccess.copy(alpha = 0.18f),
                                border = BorderStroke(1.2.dp, if (isImpostor) RosePoetry else EmeraldSuccess),
                                modifier = Modifier.fillMaxWidth().testTag("impostor_secret_word_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = if (isImpostor) "IMPOSTOR CARD — Blend in!" else "CREWMATE SECRET WORD",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isImpostor) Color(0xFFFDA4AF) else Color(0xFF86EFAC)
                                    )
                                    Text(
                                        text = myWord,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = PureWhite,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Don't type \"$myWord\" directly on your Note Card!",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = subTextColor
                                    )
                                }
                            }

                            // NOTE CARD WRITER (during NOTE_CARDS phase)
                            if (phase == "NOTE_CARDS") {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = PureWhite.copy(alpha = 0.1f),
                                    border = BorderStroke(1.dp, if (draftWouldLeak) RosePoetry else accentColor.copy(alpha = 0.55f)),
                                    modifier = Modifier.fillMaxWidth().testTag("impostor_note_card_editor")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Your Note Card Clue",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = textColor
                                            )
                                            Text(
                                                text = "${selectedGame.noteCards.keys.count { it in activeIds }}/${activeIds.size} submitted",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = accentColor
                                            )
                                        }
                                        OutlinedTextField(
                                            value = noteCardDraft,
                                            onValueChange = { if (it.length <= 120) noteCardDraft = it },
                                            placeholder = {
                                                Text(
                                                    "e.g. Aww aww (short indirect clue!)",
                                                    color = subTextColor,
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth().testTag("impostor_note_card_input"),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedTextColor = textColor,
                                                unfocusedTextColor = textColor,
                                                focusedBorderColor = if (draftWouldLeak) RosePoetry else accentColor,
                                                unfocusedBorderColor = if (draftWouldLeak) RosePoetry else borderColor
                                            )
                                        )
                                        if (draftWouldLeak) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Default.Warning, contentDescription = null, tint = RosePoetry, modifier = Modifier.size(14.dp))
                                                Text(
                                                    text = "Warning: You wrote your exact secret word! Merlita AI will catch it.",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = RosePoetry
                                                )
                                            }
                                        }
                                        Button(
                                            onClick = {
                                                val clean = noteCardDraft.trim()
                                                if (clean.isNotBlank()) onSubmitNoteCard(selectedGame, clean)
                                            },
                                            enabled = !isBusy && noteCardDraft.isNotBlank(),
                                            colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = DeepNavy),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("impostor_note_card_submit")
                                        ) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(if (mySavedCard.isBlank()) "Submit Note Card" else "Update Note Card")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Finished Outcome Reveal Card
                    if (selectedGame.status == "FINISHED") {
                        val impName = selectedGame.playerNames[selectedGame.impostorId] ?: "Impostor"
                        val outcomeColor = when (selectedGame.winner) {
                            "CREWMATES" -> EmeraldSuccess
                            "SPLIT" -> LiteraryGold
                            else -> RosePoetry
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = outcomeColor.copy(alpha = 0.2f),
                            border = BorderStroke(1.2.dp, outcomeColor),
                            modifier = Modifier.fillMaxWidth().testTag("impostor_result_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = when (selectedGame.winner) {
                                        "CREWMATES" -> "CREWMATES WIN!"
                                        "SPLIT" -> "SPLIT ROUND!"
                                        "IMPOSTOR" -> "IMPOSTOR WINS!"
                                        else -> "ROUND ENDED"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = outcomeColor
                                )
                                if (selectedGame.crewWord.isNotBlank()) {
                                    Text(
                                        text = "Crew: ${selectedGame.crewWord} • Impostor ($impName): ${selectedGame.impostorWord}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PureWhite,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                if (selectedGame.roundResultSummary.isNotBlank()) {
                                    Text(
                                        text = selectedGame.roundResultSummary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = subTextColor,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    // Event Status Line
                    if (selectedGame.lastEventText.isNotBlank() && selectedGame.status != "FINISHED") {
                        Text(
                            text = selectedGame.lastEventText,
                            style = MaterialTheme.typography.labelMedium,
                            color = accentColor,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // REVEALED NOTE CARDS BOARD (Voting & Reveal phases — masked during NOTE_CARDS!)
                    if ((phase == "VOTING" || selectedGame.status == "FINISHED") && selectedGame.noteCards.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = PureWhite.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, borderColor.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth().testTag("impostor_note_cards_board")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Submitted Note Cards",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = textColor
                                )
                                activeIds.forEach { pid ->
                                    val pName = selectedGame.playerNames[pid] ?: "Player"
                                    val cardText = selectedGame.noteCards[pid]?.trim().orEmpty()
                                    val leaked = pid in selectedGame.leakedWordPlayerIds
                                    val aiSuspect = selectedGame.aiSuspectId == pid
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = when {
                                            leaked -> RosePoetry.copy(alpha = 0.2f)
                                            aiSuspect -> LiteraryGold.copy(alpha = 0.16f)
                                            else -> PureWhite.copy(alpha = 0.08f)
                                        },
                                        border = if (leaked) BorderStroke(1.dp, RosePoetry) else if (aiSuspect) BorderStroke(1.dp, LiteraryGold) else null,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = pName.substringBefore(" "),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = accentColor
                                            )
                                            Text(
                                                text = if (cardText.isBlank()) "(No card)" else "\"$cardText\"",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontStyle = if (cardText.isBlank()) FontStyle.Italic else FontStyle.Normal,
                                                color = PureWhite,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (leaked) {
                                                Text(
                                                    text = "LEAK!",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = RosePoetry
                                                )
                                            } else if (aiSuspect) {
                                                Text(
                                                    text = "SUSPECT",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = LiteraryGold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // VISUAL PYRAMID TRIANGLE FORMATION (3 players -> [1], [2]; 4+ -> dynamic rows)
                    Text(
                        text = when {
                            selectedGame.status == "LOBBY" -> "Pyramid Lineup (${acceptedIds.size}/${selectedGame.playerIds.size} accepted)"
                            selectedGame.status == "PLAYING" && phase == "NOTE_CARDS" -> "Pyramid Status • Writing Note Cards (${selectedGame.noteCards.keys.count { it in activeIds }}/${activeIds.size})"
                            selectedGame.status == "PLAYING" -> "Tap a player in the Pyramid to vote (${selectedGame.votes.size}/${activeIds.size} voted)"
                            else -> "Pyramid Formation"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .testTag("impostor_pyramid_triangle"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pyramidRows.forEachIndexed { rowIdx, rowPlayerIds ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.Top
                            ) {
                                rowPlayerIds.forEach { pid ->
                                    val user = writersById[pid]
                                    val pName = (selectedGame.playerNames[pid] ?: user?.displayName ?: "Player")
                                        .substringBefore(" ")
                                        .take(10)
                                    val isOnline = user?.isCurrentlyOnline() == true
                                    val pScore = selectedGame.scores[pid] ?: 0L
                                    val pIsHost = pid == selectedGame.hostId
                                    val pAccepted = pid in acceptedIds
                                    val pOut = pid in selectedGame.eliminatedIds
                                    val pVoted = selectedGame.votes.containsKey(pid)
                                    val pHasNote = !selectedGame.noteCards[pid].isNullOrBlank()
                                    val pLeaked = (phase != "NOTE_CARDS" || selectedGame.status == "FINISHED") && pid in selectedGame.leakedWordPlayerIds
                                    val pAiSuspect = (phase != "NOTE_CARDS" || selectedGame.status == "FINISHED") && selectedGame.aiSuspectId == pid
                                    val pIsMe = pid == currentUserId
                                    val pIsImpRevealed = selectedGame.status == "FINISHED" && pid == selectedGame.impostorId
                                    val isMySuspect = myVote == pid
                                    val canVoteThisNode = selectedGame.status == "PLAYING" &&
                                        phase == "VOTING" &&
                                        isParticipant && hasAccepted && !isWatcher && !pOut && !pIsMe && pid in activeIds

                                    val nodeBorder = when {
                                        pIsImpRevealed || pLeaked -> RosePoetry
                                        isMySuspect || pAiSuspect -> LiteraryGold
                                        pOut -> Color.Gray
                                        selectedGame.status == "LOBBY" && pAccepted -> EmeraldSuccess
                                        selectedGame.status == "LOBBY" -> Color(0xFFF59E0B)
                                        phase == "NOTE_CARDS" && pHasNote -> EmeraldSuccess
                                        rowIdx == 0 -> accentColor
                                        else -> borderColor
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isMySuspect) LiteraryGold.copy(alpha = 0.22f)
                                        else if (pIsImpRevealed || pLeaked) RosePoetry.copy(alpha = 0.22f)
                                        else if (pOut) Color.Black.copy(alpha = 0.28f)
                                        else PureWhite.copy(alpha = 0.1f),
                                        border = BorderStroke(if (isMySuspect || pIsImpRevealed || pLeaked || rowIdx == 0) 2.dp else 1.dp, nodeBorder),
                                        modifier = Modifier
                                            .width(if (rowPlayerIds.size >= 3) 96.dp else 114.dp)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable(enabled = canVoteThisNode && !isBusy) {
                                                onCastVote(selectedGame, pid)
                                            }
                                            .testTag("impostor_pyramid_node_$pid")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.TopEnd) {
                                                WriterAvatar(
                                                    displayName = selectedGame.playerNames[pid] ?: pName,
                                                    avatarKey = user?.avatarKey ?: "quill_navy",
                                                    avatarData = user?.avatarData,
                                                    sizeDp = if (rowIdx == 0) 44 else 38,
                                                    isOnline = isOnline
                                                )
                                                Surface(
                                                    shape = CircleShape,
                                                    color = when {
                                                        pIsImpRevealed || pLeaked -> RosePoetry
                                                        (phase == "NOTE_CARDS" && pHasNote) || (pIsMe && selectedGame.status == "PLAYING") -> EmeraldSuccess
                                                        else -> accentColor
                                                    },
                                                    modifier = Modifier.size(18.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = when {
                                                                pIsImpRevealed || pLeaked -> "!"
                                                                phase == "NOTE_CARDS" && pHasNote -> "✓"
                                                                else -> "?"
                                                            },
                                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = DeepNavy
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = if (pIsMe) "$pName (You)" else pName,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = textColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = LiteraryGold.copy(alpha = 0.2f)
                                            ) {
                                                Text(
                                                    text = "★ $pScore pts",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                    fontWeight = FontWeight.Bold,
                                                    color = LiteraryGold,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                            val pillText = when {
                                                pIsImpRevealed -> "IMPOSTOR!"
                                                pOut -> "WATCHER"
                                                pLeaked -> "WORD LEAK"
                                                selectedGame.status == "LOBBY" -> if (pAccepted) "JOINED" else "WAITING"
                                                phase == "NOTE_CARDS" -> if (pHasNote) "NOTE READY" else "WRITING..."
                                                pAiSuspect -> "AI SUSPECT"
                                                isMySuspect -> "YOUR VOTE"
                                                pVoted -> "VOTED"
                                                pIsHost -> "HOST"
                                                canVoteThisNode -> "TAP TO VOTE"
                                                else -> "ACTIVE"
                                            }
                                            val pillColor = when {
                                                pIsImpRevealed || pOut || pLeaked -> RosePoetry
                                                (selectedGame.status == "LOBBY" && pAccepted) || (phase == "NOTE_CARDS" && pHasNote) || pVoted -> EmeraldSuccess
                                                isMySuspect || pAiSuspect -> LiteraryGold
                                                else -> accentColor
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                if (canVoteThisNode && !isMySuspect) {
                                                    Icon(Icons.Default.HowToVote, contentDescription = null, tint = pillColor, modifier = Modifier.size(10.dp))
                                                }
                                                Text(
                                                    text = pillText,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = pillColor,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // SCOREBOARD MACHINE (Ranked by cumulative points across rounds)
                    val rankedPlayers = remember(selectedGame.playerIds, selectedGame.scores) {
                        selectedGame.playerIds.sortedByDescending { selectedGame.scores[it] ?: 0L }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Black.copy(alpha = 0.24f),
                        border = BorderStroke(1.dp, LiteraryGold.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth().testTag("impostor_scoreboard_machine")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.EmojiEvents, contentDescription = "Scoreboard Machine", tint = LiteraryGold, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Scoreboard Machine • Round ${selectedGame.roundNumber}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = LiteraryGold
                                )
                            }
                            rankedPlayers.forEachIndexed { idx, pid ->
                                val pts = selectedGame.scores[pid] ?: 0L
                                val name = selectedGame.playerNames[pid] ?: "Player"
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "#${idx + 1} $name${if (pid == currentUserId) " (You)" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (idx == 0 && pts > 0) FontWeight.Bold else FontWeight.Normal,
                                        color = textColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "$pts pts",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (idx == 0 && pts > 0) LiteraryGold else accentColor
                                    )
                                }
                            }
                            Text(
                                text = "3P Rules: Both right +10 each • Split +5 right / +5 impostor • Both wrong +15 impostor",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = subTextColor
                            )
                        }
                    }

                    // Host Next Round Replay Control (keeps Scoreboard Machine points + 1–5m timer!)
                    if (selectedGame.status == "FINISHED" && isHost && selectedGame.canStartRound()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Next Round Timer (1–5 min):",
                                style = MaterialTheme.typography.labelSmall,
                                color = subTextColor
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                (MIN_IMPOSTOR_DURATION_MIN..MAX_IMPOSTOR_DURATION_MIN).forEach { mins ->
                                    FilterChip(
                                        selected = nextRoundDurationMin == mins,
                                        onClick = { nextRoundDurationMin = mins },
                                        label = { Text("${mins}m", fontWeight = FontWeight.Bold) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = accentColor,
                                            selectedLabelColor = DeepNavy,
                                            labelColor = textColor
                                        )
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = nextRoundTopicDraft,
                                onValueChange = { if (it.length <= 50) nextRoundTopicDraft = it },
                                placeholder = {
                                    Text(
                                        "Next round topic (optional, leave blank for surprise)",
                                        color = subTextColor,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = textColor,
                                    unfocusedTextColor = textColor,
                                    focusedBorderColor = accentColor,
                                    unfocusedBorderColor = borderColor
                                )
                            )
                            Button(
                                onClick = {
                                    onStartRound(selectedGame, nextRoundTopicDraft, nextRoundDurationMin)
                                    nextRoundTopicDraft = ""
                                },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = DeepNavy),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("impostor_next_round_button")
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = DeepNavy)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Merlita AI is preparing next round...")
                                } else {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Play Next ${nextRoundDurationMin}m Round")
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = borderColor.copy(alpha = 0.35f))

                    // Clue & Discussion Chat Thread
                    val discussionScrollState = rememberScrollState()
                    LaunchedEffect(gameMessages.size, gameMessages.lastOrNull()?.id) {
                        if (gameMessages.isNotEmpty()) {
                            discussionScrollState.animateScrollTo(discussionScrollState.maxValue)
                        }
                    }
                    Text(
                        text = "Discussion Chat (${gameMessages.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 170.dp)
                            .verticalScroll(discussionScrollState),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (gameMessages.isEmpty()) {
                            Text(
                                text = "Chat with your pyramid team here! Watch out for suspicious answers.",
                                style = MaterialTheme.typography.bodySmall,
                                color = subTextColor
                            )
                        } else {
                            gameMessages.forEach { m ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = PureWhite.copy(alpha = if (m.watcher) 0.05f else 0.1f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(7.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = if (m.watcher) "[Watcher] ${m.senderName}:" else "${m.senderName}:",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (m.watcher) RosePoetry else accentColor
                                        )
                                        Text(
                                            text = m.text,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = textColor
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = clueDraft,
                            onValueChange = { if (it.length <= 280) clueDraft = it },
                            placeholder = {
                                Text(
                                    if (isWatcher) "Chat as Watcher..." else "Discuss clues...",
                                    color = subTextColor,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("impostor_clue_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = textColor,
                                unfocusedTextColor = textColor,
                                focusedBorderColor = accentColor,
                                unfocusedBorderColor = borderColor
                            )
                        )
                        Button(
                            onClick = {
                                val clean = clueDraft.trim()
                                if (clean.isNotBlank()) {
                                    onSendClueMessage(selectedGame, clean)
                                    clueDraft = ""
                                }
                            },
                            enabled = clueDraft.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = DeepNavy),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("impostor_clue_send")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send clue", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
