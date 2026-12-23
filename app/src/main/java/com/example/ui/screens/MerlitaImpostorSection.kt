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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.HowToVote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ImpostorGameMessage
import com.example.data.ImpostorGameRoom
import com.example.data.MIN_IMPOSTOR_PLAYERS
import com.example.data.UserProfile
import com.example.data.buildImpostorPyramidRows
import com.example.data.isCurrentlyOnline
import com.example.ui.components.WriterAvatar
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RosePoetry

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
    onCreateLobby: (invitedFriends: List<UserProfile>, topicHint: String) -> Unit,
    onAcceptInvite: (ImpostorGameRoom) -> Unit,
    onStartRound: (ImpostorGameRoom, String) -> Unit,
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
    var nextRoundTopicDraft by remember { mutableStateOf("") }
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
                        Icon(Icons.Default.AutoAwesome, contentDescription = "Merlita AI", tint = accentColor, modifier = Modifier.size(20.dp))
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
                        text = "3+ players pyramid • Easy everyday Filipino/English words • Scoreboard Machine",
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

        // Create Lobby Form (STRICT 3+ players total: host + 2+ friends)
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
                            "Select at least 2 friends ($needMoreCount more needed) — 3+ players required so two players aren't both the impostor!"
                        } else {
                            "${invitedIds.size + 1} players selected (You + ${invitedIds.size} friends). Ready to send invites!"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (needMoreCount > 0) LiteraryGold else EmeraldSuccess
                    )
                    OutlinedTextField(
                        value = topicDraft,
                        onValueChange = { if (it.length <= 50) topicDraft = it },
                        placeholder = {
                            Text(
                                "Topic hint (optional: Food, Pets, School, Travel...)",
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
                            onCreateLobby(chosen, topicDraft)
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
                            Text("Create Pyramid Lobby (${invitedIds.size + 1} Players)")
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
            val myWord = if (selectedGame.status == "LOBBY") "" else if (isImpostor) selectedGame.impostorWord else selectedGame.crewWord
            val activeIds = selectedGame.activePlayerIds()
            val pyramidPlayerIds = if (selectedGame.status == "LOBBY") selectedGame.playerIds else acceptedIds
            val pyramidRows = remember(pyramidPlayerIds) { buildImpostorPyramidRows(pyramidPlayerIds) }
            val myVote = selectedGame.votes[currentUserId]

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
                    // Status Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when (selectedGame.status) {
                                    "LOBBY" -> "Lobby • ${acceptedIds.size}/${selectedGame.playerIds.size} Ready"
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
                                Text("Leave", style = MaterialTheme.typography.labelSmall)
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

                    // LOBBY READY ACTIONS (Accept Invite / Host Start Round)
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
                            Button(
                                onClick = { onStartRound(selectedGame, selectedGame.topic) },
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
                                            "Start Round with Merlita AI (${acceptedIds.size} Ready)"
                                        } else {
                                            "Need ${MIN_IMPOSTOR_PLAYERS - acceptedIds.size} more to Join (${acceptedIds.size}/$MIN_IMPOSTOR_PLAYERS)"
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Secret Word Card (only during PLAYING for accepted non-watcher participants)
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
                                        text = if (isImpostor) "🤫 YOU ARE THE IMPOSTOR (Blend in!)" else "✅ YOUR SECRET WORD (Crewmate)",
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

                    // VISUAL PYRAMID TRIANGLE FORMATION (3 players -> [1], [2]; 4+ -> dynamic rows)
                    Text(
                        text = when (selectedGame.status) {
                            "LOBBY" -> "Pyramid Lineup (${acceptedIds.size}/${selectedGame.playerIds.size} accepted)"
                            "PLAYING" -> "Tap a player in the Pyramid to vote (${selectedGame.votes.size}/${activeIds.size} voted)"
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
                                    val pIsMe = pid == currentUserId
                                    val pIsImpRevealed = selectedGame.status == "FINISHED" && pid == selectedGame.impostorId
                                    val isMySuspect = myVote == pid
                                    val canVoteThisNode = selectedGame.status == "PLAYING" &&
                                        isParticipant && hasAccepted && !isWatcher && !pOut && !pIsMe && pid in activeIds

                                    val nodeBorder = when {
                                        pIsImpRevealed -> RosePoetry
                                        isMySuspect -> LiteraryGold
                                        pOut -> Color.Gray
                                        selectedGame.status == "LOBBY" && pAccepted -> EmeraldSuccess
                                        selectedGame.status == "LOBBY" -> Color(0xFFF59E0B)
                                        rowIdx == 0 -> accentColor
                                        else -> borderColor
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isMySuspect) LiteraryGold.copy(alpha = 0.22f)
                                        else if (pIsImpRevealed) RosePoetry.copy(alpha = 0.22f)
                                        else if (pOut) Color.Black.copy(alpha = 0.28f)
                                        else PureWhite.copy(alpha = 0.1f),
                                        border = BorderStroke(if (isMySuspect || pIsImpRevealed || rowIdx == 0) 2.dp else 1.dp, nodeBorder),
                                        modifier = Modifier
                                            .width(if (rowPlayerIds.size >= 3) 94.dp else 112.dp)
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
                                                // Secret word marker badge
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (pIsImpRevealed) RosePoetry else if (pIsMe && selectedGame.status == "PLAYING") EmeraldSuccess else accentColor,
                                                    modifier = Modifier.size(18.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = if (pIsImpRevealed) "!" else if (pIsMe && selectedGame.status == "PLAYING") "✓" else "?",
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
                                            // Score badge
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
                                            // Role / Status pill
                                            val pillText = when {
                                                pIsImpRevealed -> "IMPOSTOR"
                                                pOut -> "WATCHER"
                                                selectedGame.status == "LOBBY" -> if (pAccepted) "JOINED" else "WAITING"
                                                isMySuspect -> "YOUR VOTE"
                                                pVoted -> "VOTED"
                                                pIsHost -> "HOST"
                                                canVoteThisNode -> "TAP TO VOTE"
                                                else -> "ACTIVE"
                                            }
                                            val pillColor = when {
                                                pIsImpRevealed || pOut -> RosePoetry
                                                selectedGame.status == "LOBBY" && pAccepted -> EmeraldSuccess
                                                isMySuspect -> LiteraryGold
                                                pVoted -> EmeraldSuccess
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

                    // Host Next Round Replay Control (keeps Scoreboard Machine points!)
                    if (selectedGame.status == "FINISHED" && isHost && selectedGame.canStartRound()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                    onStartRound(selectedGame, nextRoundTopicDraft)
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
                                    Text("Play Next Round (Merlita AI)")
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = borderColor.copy(alpha = 0.35f))

                    // Clue Chat Thread
                    Text(
                        text = "Clue & Discussion Chat (${gameMessages.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 170.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (gameMessages.isEmpty()) {
                            Text(
                                text = "Drop your 1-line clue here! Describe your word without naming it directly.",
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
                                    if (isWatcher) "Chat as Watcher..." else "Write your clue...",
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
