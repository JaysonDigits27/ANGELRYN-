package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Conversation
import com.example.data.PYRAMID_QUIZ_RANK_SECONDS
import com.example.data.PyramidQuizPlayer
import com.example.data.PyramidQuizQuestion
import com.example.data.PyramidQuizRoom
import com.example.data.QuizAnimal
import com.example.data.QuizGenerationFormat
import com.example.data.QuizQuestionType
import com.example.data.QuizSourceType
import com.example.data.UserProfile
import com.example.data.buildPyramidQuizInviteLink
import com.example.data.computeQuizCountdownSeconds
import com.example.data.displayTitle
import com.example.data.extractQuizRoomIdFromInput
import com.example.games.BrickSoundEffect
import com.example.games.BrickSoundEngine
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RosePoetry
import kotlinx.coroutines.delay

private val KAHOOT_TILE_COLORS = listOf(
    Color(0xFFDC2626), // A - Red
    Color(0xFF2563EB), // B - Blue
    Color(0xFFD97706), // C - Gold/Amber
    Color(0xFF059669)  // D - Green
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PyramidQuizSection(
    currentUserId: String,
    currentUserDisplayName: String,
    candidateFriends: List<UserProfile>,
    writersById: Map<String, UserProfile>,
    groupConversations: List<Conversation>,
    quizRooms: List<PyramidQuizRoom>,
    selectedRoomId: String?,
    selectedQuestions: List<PyramidQuizQuestion>,
    selectedPlayers: List<PyramidQuizPlayer>,
    aiDraftQuestions: List<PyramidQuizQuestion>,
    isBusy: Boolean,
    errorMessage: String?,
    accentColor: Color,
    textColor: Color,
    subTextColor: Color,
    borderColor: Color,
    onSelectRoom: (String?) -> Unit,
    onOpenDeepLinkedRoom: (String) -> Unit,
    onGenerateAiQuestions: (String, Int, QuizGenerationFormat, String, Uri?, Context?) -> Unit,
    onClearDraftQuestions: () -> Unit,
    onLaunchQuizRoom: (String, QuizAnimal, String, String, QuizSourceType, Boolean, List<UserProfile>, Boolean, Int, List<PyramidQuizQuestion>) -> Unit,
    onJoinOrUpdateRacer: (PyramidQuizRoom, String, QuizAnimal) -> Unit,
    onStartQuizRace: (PyramidQuizRoom) -> Unit,
    onSubmitAnswer: (PyramidQuizRoom, PyramidQuizPlayer, PyramidQuizQuestion, Int?, String?) -> Unit,
    onAdvanceOrFinishQuiz: (PyramidQuizRoom, List<PyramidQuizPlayer>, Boolean) -> Unit,
    onShareToGroupChat: (Conversation, PyramidQuizRoom) -> Unit,
    onShareResultToPublicFeed: (PyramidQuizRoom, List<PyramidQuizPlayer>) -> Unit,
    onDeleteQuizRoom: (PyramidQuizRoom) -> Unit,
    onCopyFeedback: (String) -> Unit,
    onClearError: () -> Unit,
    onStartQuestionRanking: (PyramidQuizRoom) -> Unit = {},
    onShareInviteToPublicFeed: (PyramidQuizRoom) -> Unit = {},
    onShareScoresToGroupChat: (Conversation, PyramidQuizRoom, List<PyramidQuizPlayer>) -> Unit = { _, _, _ -> },
    onAutoSaveResultToPrivateNote: (PyramidQuizRoom, List<PyramidQuizPlayer>) -> Unit = { _, _ -> },
    onOpenQuizResultInPrivateNotes: (PyramidQuizRoom, List<PyramidQuizPlayer>) -> Unit = { _, _ -> }
) {
    val clipboard = LocalClipboardManager.current
    var showCreateStudio by remember { mutableStateOf(false) }
    var joinLinkInput by remember { mutableStateOf("") }
    var showGroupShareDialogFor by remember { mutableStateOf<PyramidQuizRoom?>(null) }
    var showGroupScoresDialogFor by remember { mutableStateOf<Pair<PyramidQuizRoom, List<PyramidQuizPlayer>>?>(null) }
    var confirmDeleteRoom by remember { mutableStateOf<PyramidQuizRoom?>(null) }

    val selectedRoom = remember(quizRooms, selectedRoomId) {
        quizRooms.firstOrNull { it.id == selectedRoomId }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (showCreateStudio) {
            PyramidQuizBuilderCard(
                currentUserDisplayName = currentUserDisplayName,
                candidateFriends = candidateFriends,
                accentColor = accentColor,
                textColor = textColor,
                subTextColor = subTextColor,
                borderColor = borderColor,
                isBusy = isBusy,
                errorMessage = errorMessage,
                aiGeneratedQuestions = aiDraftQuestions,
                onGenerateAiQuestions = onGenerateAiQuestions,
                onClearGeneratedQuestions = onClearDraftQuestions,
                onLaunchQuizRoom = { nick, animal, title, topic, src, allF, picked, elim, sec, qs ->
                    onLaunchQuizRoom(nick, animal, title, topic, src, allF, picked, elim, sec, qs)
                    showCreateStudio = false
                },
                onCancelCreate = { showCreateStudio = false },
                onClearError = onClearError
            )
            return@Column
        }

        if (selectedRoom == null) {
            // Quiz Lobby Hub: Create button + Join by Link + Room List
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "2D Kahoot Quiz Race",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                    Text(
                        text = "Pick a 2D animal, invite friends, race on questions!",
                        style = MaterialTheme.typography.labelSmall,
                        color = subTextColor
                    )
                }
                Button(
                    onClick = {
                        onClearError()
                        showCreateStudio = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = DeepNavy),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("pyramid_quiz_create_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New Quiz", fontWeight = FontWeight.Bold)
                }
            }

            // Paste Invite Link / Room ID Box
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = joinLinkInput,
                    onValueChange = { joinLinkInput = it },
                    placeholder = { Text("Paste Quiz link or Room ID...", style = MaterialTheme.typography.bodySmall, color = subTextColor) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = textColor,
                        unfocusedTextColor = textColor,
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = borderColor
                    ),
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = {
                        val parsed = extractQuizRoomIdFromInput(joinLinkInput)
                        if (!parsed.isNullOrBlank()) {
                            onClearError()
                            onOpenDeepLinkedRoom(parsed)
                            joinLinkInput = ""
                        } else {
                            onCopyFeedback("Paste a valid Quiz link or Room ID (e.g., pquiz_...).")
                        }
                    },
                    enabled = joinLinkInput.isNotBlank(),
                    border = BorderStroke(1.dp, accentColor),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("quiz_join_by_id_button")
                ) {
                    Text("Join", color = accentColor)
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = RosePoetry.copy(alpha = 0.18f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (quizRooms.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PureWhite.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, borderColor.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.SportsScore, contentDescription = null, tint = accentColor, modifier = Modifier.size(30.dp))
                        Text(
                            text = "No active 2D Quiz Races yet",
                            style = MaterialTheme.typography.titleSmall,
                            color = textColor,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Create an AI Quiz (up to 50Q), upload a file/link for AI, or author 100+ custom Admin questions!",
                            style = MaterialTheme.typography.bodySmall,
                            color = subTextColor,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                quizRooms.forEach { room ->
                    val statusColor = when (room.status) {
                        "PLAYING" -> EmeraldSuccess
                        "LOBBY" -> accentColor
                        else -> subTextColor
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = PureWhite.copy(alpha = 0.09f),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectRoom(room.id) }
                            .testTag("pyramid_quiz_room_card_${room.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(shape = RoundedCornerShape(8.dp), color = statusColor.copy(alpha = 0.22f)) {
                                        Text(
                                            text = room.status,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            fontWeight = FontWeight.ExtraBold,
                                            color = statusColor,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = "${room.questionCount}Q • ${room.topic}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = subTextColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = room.title.ifBlank { "Pyramid Quiz Race" },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = textColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Admin: ${room.hostName} • ID: ${room.id} • ${if (room.eliminateOnWrong) "Elimination ON" else "Points Mode"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = subTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = { onSelectRoom(room.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = DeepNavy),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(if (room.status == "LOBBY") "Enter" else "Watch", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        } else {
            // Active Quiz Room Experience
            val isHost = selectedRoom.hostId == currentUserId
            val myPlayer = remember(selectedPlayers, currentUserId) {
                selectedPlayers.firstOrNull { it.userId == currentUserId }
            }
            var racerNickname by remember(selectedRoom.id, myPlayer?.nickname) {
                mutableStateOf(myPlayer?.nickname?.ifBlank { currentUserDisplayName } ?: currentUserDisplayName.ifBlank { "Racer" }.take(24))
            }
            var racerAnimal by remember(selectedRoom.id, myPlayer?.animalKey) {
                mutableStateOf(myPlayer?.animalEnum() ?: QuizAnimal.FOX)
            }
            var typedIdentificationAnswer by remember(selectedRoom.id, selectedRoom.currentQuestionIndex) {
                mutableStateOf("")
            }

            // Live Question & 10-Second Ranking Clock + Host Auto-Transition
            var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
            LaunchedEffect(
                selectedRoom.id,
                selectedRoom.status,
                selectedRoom.phase,
                selectedRoom.currentQuestionIndex,
                selectedRoom.questionEndsAtMs,
                selectedRoom.rankingEndsAtMs
            ) {
                while (selectedRoom.status == "PLAYING") {
                    nowMs = System.currentTimeMillis()
                    delay(200L)
                }
            }

            var lastTriggeredRankKey by remember(selectedRoom.id) { mutableStateOf<String?>(null) }
            var lastTriggeredAdvanceKey by remember(selectedRoom.id) { mutableStateOf<String?>(null) }
            val allActiveAnswered = remember(
                selectedPlayers,
                selectedRoom.currentQuestionIndex,
                selectedRoom.phase,
                selectedRoom.status
            ) {
                val qIdxLong = selectedRoom.currentQuestionIndex
                val active = selectedPlayers.filter { !it.eliminated }
                selectedRoom.status == "PLAYING" &&
                    !selectedRoom.isRankingPhase() &&
                    active.isNotEmpty() &&
                    active.all { qIdxLong in it.answeredQuestionIndices }
            }
            LaunchedEffect(
                isHost,
                selectedRoom.id,
                selectedRoom.status,
                selectedRoom.phase,
                selectedRoom.currentQuestionIndex,
                selectedRoom.questionEndsAtMs,
                selectedRoom.rankingEndsAtMs,
                allActiveAnswered,
                nowMs
            ) {
                if (!isHost || selectedRoom.status != "PLAYING") return@LaunchedEffect
                val qIdx = selectedRoom.activeQuestionIdx()
                if (!selectedRoom.isRankingPhase()) {
                    val key = "${selectedRoom.id}:$qIdx:RANK"
                    val expired = selectedRoom.questionEndsAtMs > 0L && nowMs >= selectedRoom.questionEndsAtMs
                    if ((expired || allActiveAnswered) && lastTriggeredRankKey != key) {
                        lastTriggeredRankKey = key
                        onStartQuestionRanking(selectedRoom)
                    }
                } else {
                    val key = "${selectedRoom.id}:$qIdx:NEXT"
                    val rankExpired = selectedRoom.rankingEndsAtMs > 0L && nowMs >= selectedRoom.rankingEndsAtMs
                    if (rankExpired && lastTriggeredAdvanceKey != key) {
                        lastTriggeredAdvanceKey = key
                        onAdvanceOrFinishQuiz(selectedRoom, selectedPlayers, false)
                    }
                }
            }

            // Top Navigation
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { onSelectRoom(null) },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = accentColor, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("All Quizzes", color = accentColor, fontWeight = FontWeight.Bold)
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accentColor.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = when (selectedRoom.status) {
                            "LOBBY" -> "Waiting (${selectedPlayers.size} Joined)"
                            "PLAYING" -> if (selectedRoom.isRankingPhase()) "10s Rank" else "Live Race"
                            else -> "Finished"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Room Summary Header
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = selectedRoom.title.ifBlank { "Pyramid Quiz Race" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = textColor
                )
                Text(
                    text = "Admin: ${selectedRoom.hostName} • ${selectedRoom.topic} • ${selectedRoom.questionCount}Q • ${if (selectedRoom.eliminateOnWrong) "Elimination Mode" else "Points Mode"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = subTextColor
                )
            }

            // Prominent Room ID & Invite Link Card (shown clearly BEFORE players join & always accessible)
            val inviteLink = remember(selectedRoom.id) { buildPyramidQuizInviteLink(selectedRoom.id) }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = accentColor.copy(alpha = 0.11f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth().testTag("quiz_room_invite_card")
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ROOM ID (Share to Join)",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.ExtraBold,
                                color = accentColor
                            )
                            Text(
                                text = selectedRoom.id,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = textColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("quiz_room_id_text")
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(selectedRoom.id))
                                onCopyFeedback("Room ID copied: ${selectedRoom.id}")
                            },
                            border = BorderStroke(1.dp, accentColor),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("quiz_copy_room_id_button")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy Room ID", tint = accentColor, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy ID", color = accentColor, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = inviteLink,
                            style = MaterialTheme.typography.labelSmall,
                            color = subTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(inviteLink))
                                onCopyFeedback("Invite link copied! Share it anywhere.")
                            },
                            border = BorderStroke(1.dp, borderColor),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("quiz_copy_link_button")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy invite link", tint = textColor, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy Link", color = textColor, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showGroupShareDialogFor = selectedRoom },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = DeepNavy),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("quiz_share_group_button")
                        ) {
                            Icon(Icons.Default.Group, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Group Chat", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onShareInviteToPublicFeed(selectedRoom) },
                            border = BorderStroke(1.dp, accentColor),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("quiz_share_invite_feed_button")
                        ) {
                            Icon(Icons.Default.Public, contentDescription = null, tint = accentColor, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Post to Feed", color = accentColor, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = RosePoetry.copy(alpha = 0.18f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Live 2D Animal Race Track Canvas
            PyramidQuiz2DRaceTrackCanvas(
                rankedPlayers = selectedPlayers,
                currentUserId = currentUserId,
                questionCount = selectedRoom.questionCount.toInt().coerceAtLeast(selectedQuestions.size.coerceAtLeast(1)),
                accentColor = accentColor,
                textColor = textColor,
                subTextColor = subTextColor
            )

            // Character & Nickname Customization Card (in Lobby or before joining)
            if (selectedRoom.status == "LOBBY" || (myPlayer == null && selectedRoom.status == "PLAYING")) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PureWhite.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, borderColor.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (myPlayer == null) "Join with Your 2D Animal & Nickname" else "Customize Your 2D Racer",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                        OutlinedTextField(
                            value = racerNickname,
                            onValueChange = { if (it.length <= 24) racerNickname = it },
                            label = { Text("Nickname") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = textColor,
                                unfocusedTextColor = textColor,
                                focusedBorderColor = accentColor,
                                unfocusedBorderColor = borderColor
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("quiz_racer_nickname_input")
                        )
                        AnimalCharacterPickerRow(
                            selectedAnimal = racerAnimal,
                            onSelectAnimal = { racerAnimal = it },
                            accentColor = accentColor,
                            textColor = textColor
                        )
                        Button(
                            onClick = { onJoinOrUpdateRacer(selectedRoom, racerNickname, racerAnimal) },
                            colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = DeepNavy),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("quiz_join_save_racer_button")
                        ) {
                            Text(
                                text = if (myPlayer == null) "Join 2D Quiz Race" else "Save Racer Look",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // PLAYING STATE: 10-Second Ranking Intermission OR Active Question
            if (selectedRoom.status == "PLAYING") {
                val qIdx = selectedRoom.activeQuestionIdx()
                val activeQuestion = selectedQuestions.getOrNull(qIdx)
                val totalQuestionCount = maxOf(selectedQuestions.size, selectedRoom.questionCount.toInt())
                val isRankingNow = selectedRoom.isRankingPhase()

                LaunchedEffect(selectedRoom.id, qIdx, isRankingNow) {
                    BrickSoundEngine.play(if (isRankingNow) BrickSoundEffect.UI_CHIME else BrickSoundEffect.START)
                }

                if (isRankingNow) {
                    val rankTotalMs = (PYRAMID_QUIZ_RANK_SECONDS * 1000L).coerceAtLeast(1000L)
                    val rankRemainingMs = (selectedRoom.rankingEndsAtMs - nowMs).coerceIn(0L, rankTotalMs)
                    val rankRemainingSec = computeQuizCountdownSeconds(
                        endsAtMs = selectedRoom.rankingEndsAtMs,
                        nowMs = nowMs,
                        maxSeconds = PYRAMID_QUIZ_RANK_SECONDS
                    )
                    val rankProgress = (rankRemainingMs.toFloat() / rankTotalMs.toFloat()).coerceIn(0f, 1f)

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = LiteraryGold.copy(alpha = 0.13f),
                        border = BorderStroke(1.4.dp, LiteraryGold),
                        modifier = Modifier.fillMaxWidth().testTag("quiz_round_ranking_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Round ${qIdx + 1}/$totalQuestionCount Rankings",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = LiteraryGold
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = LiteraryGold.copy(alpha = 0.24f)
                                ) {
                                    Text(
                                        text = if (qIdx + 1 >= totalQuestionCount) "Final in ${rankRemainingSec}s" else "Next in ${rankRemainingSec}s",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = LiteraryGold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            LinearProgressIndicator(
                                progress = { rankProgress },
                                color = LiteraryGold,
                                trackColor = PureWhite.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp))
                            )

                            if (activeQuestion != null) {
                                val answerText = if (activeQuestion.typeEnum() == QuizQuestionType.MULTIPLE_CHOICE) {
                                    val opt = activeQuestion.options.getOrNull(activeQuestion.correctIndex).orEmpty()
                                    "${'A' + activeQuestion.correctIndex}. $opt"
                                } else {
                                    activeQuestion.acceptedAnswer
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = EmeraldSuccess.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.55f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = "Correct Answer: $answerText",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = EmeraldSuccess
                                        )
                                        if (activeQuestion.explanation.isNotBlank()) {
                                            Text(
                                                text = activeQuestion.explanation,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = textColor
                                            )
                                        }
                                    }
                                }
                            }

                            if (selectedPlayers.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    selectedPlayers.take(8).forEachIndexed { idx, p ->
                                        val isMe = p.userId == currentUserId
                                        val answeredThis = qIdx.toLong() in p.answeredQuestionIndices
                                        val roundTag = when {
                                            p.eliminated -> "OUT"
                                            answeredThis && p.lastAnswerCorrect == true -> "+${p.lastPointsEarned}✓"
                                            answeredThis -> "0✗"
                                            else -> "No ans"
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isMe) accentColor.copy(alpha = 0.18f) else PureWhite.copy(alpha = 0.06f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "#${idx + 1} ${p.animalEnum().badgeEmoji} ${p.effectiveNickname()}${if (isMe) " (You)" else ""}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (p.eliminated) RosePoetry else textColor,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = "$roundTag • ${p.score} pts",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (p.lastAnswerCorrect == true && answeredThis) EmeraldSuccess else accentColor
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val totalMs = (selectedRoom.clampedSeconds() * 1000L).coerceAtLeast(1000L)
                    val remainingMs = (selectedRoom.questionEndsAtMs - nowMs).coerceIn(0L, totalMs)
                    val remainingSec = ((remainingMs + 999L) / 1000L).toInt()
                    val timeProgress = (remainingMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = PureWhite.copy(alpha = 0.09f),
                        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Question ${qIdx + 1} / $totalQuestionCount",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = accentColor
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (remainingSec <= 5) RosePoetry.copy(alpha = 0.25f) else accentColor.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = "${remainingSec}s left",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (remainingSec <= 5) RosePoetry else accentColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            LinearProgressIndicator(
                                progress = { timeProgress },
                                color = if (remainingSec <= 5) RosePoetry else accentColor,
                                trackColor = PureWhite.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp))
                            )

                            if (activeQuestion != null) {
                                Text(
                                    text = activeQuestion.prompt,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = textColor
                                )
                            }

                            // Eliminated player ("mawawala nasya sa laro pero makikita nya yung score")
                            if (myPlayer?.eliminated == true) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = RosePoetry.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, RosePoetry),
                                    modifier = Modifier.fillMaxWidth().testTag("quiz_eliminated_banner")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Eliminated — Out of the Race!",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = RosePoetry
                                        )
                                        Text(
                                            text = "Your earned score: ${myPlayer.score} pts (${myPlayer.correctCount} right). You can keep watching the live ranking dashboard below!",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = textColor
                                        )
                                    }
                                }
                            } else if (myPlayer != null && activeQuestion != null) {
                                val alreadyAnsweredThis = qIdx.toLong() in myPlayer.answeredQuestionIndices
                                if (alreadyAnsweredThis) {
                                    val right = myPlayer.lastAnswerCorrect == true
                                    LaunchedEffect(selectedRoom.id, qIdx, right) {
                                        BrickSoundEngine.play(if (right) BrickSoundEffect.SCORE else BrickSoundEffect.HIT)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (right) EmeraldSuccess.copy(alpha = 0.2f) else RosePoetry.copy(alpha = 0.2f),
                                        border = BorderStroke(1.dp, if (right) EmeraldSuccess else RosePoetry),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = if (right) "Correct! +${myPlayer.lastPointsEarned} pts" else "Wrong Answer!",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (right) EmeraldSuccess else RosePoetry
                                            )
                                            if (activeQuestion.explanation.isNotBlank()) {
                                                Text(
                                                    text = activeQuestion.explanation,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = textColor
                                                )
                                            }
                                            Text(
                                                text = "Total Score: ${myPlayer.score} pts • Waiting for 10s rank...",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = subTextColor
                                            )
                                        }
                                    }
                                } else if (activeQuestion.typeEnum() == QuizQuestionType.MULTIPLE_CHOICE) {
                                    val opts = activeQuestion.options
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        for (row in 0..1) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                for (col in 0..1) {
                                                    val idx = row * 2 + col
                                                    val optText = opts.getOrNull(idx)
                                                    if (optText != null) {
                                                        Button(
                                                            onClick = {
                                                                onSubmitAnswer(selectedRoom, myPlayer, activeQuestion, idx, null)
                                                            },
                                                            colors = ButtonDefaults.buttonColors(
                                                                containerColor = KAHOOT_TILE_COLORS[idx % 4],
                                                                contentColor = PureWhite
                                                            ),
                                                            shape = RoundedCornerShape(12.dp),
                                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .heightIn(min = 54.dp)
                                                                .testTag("quiz_option_${'A' + idx}")
                                                        ) {
                                                            Text(
                                                                text = "${'A' + idx}. $optText",
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontWeight = FontWeight.Bold,
                                                                maxLines = 2,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    // IDENTIFICATION — player types answer directly!
                                    OutlinedTextField(
                                        value = typedIdentificationAnswer,
                                        onValueChange = { if (it.length <= 120) typedIdentificationAnswer = it },
                                        label = { Text("Type your Identification answer...") },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = textColor,
                                            unfocusedTextColor = textColor,
                                            focusedBorderColor = accentColor,
                                            unfocusedBorderColor = borderColor
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("quiz_identification_input")
                                    )
                                    Button(
                                        onClick = {
                                            onSubmitAnswer(selectedRoom, myPlayer, activeQuestion, null, typedIdentificationAnswer)
                                        },
                                        enabled = typedIdentificationAnswer.isNotBlank(),
                                        colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = DeepNavy),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("quiz_identification_submit")
                                    ) {
                                        Text("Submit Answer", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // FINISHED STATE: Auto-save to Private Notes, Group Scoreboard Share, & Public Feed Share
            if (selectedRoom.status == "FINISHED") {
                LaunchedEffect(selectedRoom.id, selectedRoom.status, selectedPlayers) {
                    BrickSoundEngine.play(BrickSoundEffect.WIN)
                    onAutoSaveResultToPrivateNote(selectedRoom, selectedPlayers)
                }
                val topWinner = selectedPlayers.firstOrNull()
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = LiteraryGold.copy(alpha = 0.16f),
                    border = BorderStroke(1.5.dp, LiteraryGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = "Winner", tint = LiteraryGold, modifier = Modifier.size(34.dp))
                        Text(
                            text = if (topWinner != null) {
                                "Winner: ${topWinner.animalEnum().badgeEmoji} ${topWinner.effectiveNickname()} (${topWinner.score} pts)"
                            } else {
                                "Quiz Race Completed!"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = LiteraryGold,
                            textAlign = TextAlign.Center
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = EmeraldSuccess.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Results automatically saved to Private Notes ✓",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldSuccess,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        Button(
                            onClick = { onOpenQuizResultInPrivateNotes(selectedRoom, selectedPlayers) },
                            colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = DeepNavy),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("quiz_open_private_notes_button")
                        ) {
                            Icon(Icons.Default.StickyNote2, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open Results in Private Notes", fontWeight = FontWeight.ExtraBold)
                        }
                        OutlinedButton(
                            onClick = { showGroupScoresDialogFor = selectedRoom to selectedPlayers },
                            border = BorderStroke(1.dp, EmeraldSuccess),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("quiz_share_scores_group_button")
                        ) {
                            Icon(Icons.Default.Group, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share Scores to Group Messenger", color = EmeraldSuccess, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { onShareResultToPublicFeed(selectedRoom, selectedPlayers) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = DeepNavy),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("quiz_share_feed_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (selectedRoom.feedShared) "Share Again to Public Feed" else "Share Result to Public Feed",
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            // Host / Admin Live Controls
            if (isHost) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (selectedRoom.status) {
                        "LOBBY" -> {
                            Button(
                                onClick = { onStartQuizRace(selectedRoom) },
                                enabled = selectedPlayers.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = DeepNavy),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("quiz_admin_start_button")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Start Race (${selectedPlayers.size})", fontWeight = FontWeight.Bold)
                            }
                        }
                        "PLAYING" -> {
                            val isLast = selectedRoom.activeQuestionIdx() + 1 >= selectedRoom.questionCount.toInt()
                            if (selectedRoom.isRankingPhase()) {
                                Button(
                                    onClick = { onAdvanceOrFinishQuiz(selectedRoom, selectedPlayers, false) },
                                    colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = DeepNavy),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("quiz_admin_next_button")
                                ) {
                                    Icon(Icons.Default.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isLast) "Finish & Crown Now" else "Next Question Now", fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Button(
                                    onClick = { onStartQuestionRanking(selectedRoom) },
                                    colors = ButtonDefaults.buttonColors(containerColor = LiteraryGold, contentColor = DeepNavy),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("quiz_admin_show_rank_button")
                                ) {
                                    Icon(Icons.Default.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Show 10s Rank", fontWeight = FontWeight.Bold)
                                }
                            }
                            OutlinedButton(
                                onClick = { onAdvanceOrFinishQuiz(selectedRoom, selectedPlayers, true) },
                                border = BorderStroke(1.dp, RosePoetry),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("End", color = RosePoetry)
                            }
                        }
                    }
                    IconButton(
                        onClick = { confirmDeleteRoom = selectedRoom },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Quiz Room", tint = RosePoetry)
                    }
                }
            }

            // Live Ranking & Scoreboard Dashboard (visible to Admin, active players, and eliminated players!)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PureWhite.copy(alpha = 0.07f),
                border = BorderStroke(1.dp, borderColor.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth().testTag("quiz_live_dashboard")
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isHost) "Admin Live Scoreboard (${selectedPlayers.size})" else "Live Ranking Dashboard (${selectedPlayers.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                    if (selectedPlayers.isEmpty()) {
                        Text("No racers joined yet.", style = MaterialTheme.typography.bodySmall, color = subTextColor)
                    } else {
                        selectedPlayers.forEachIndexed { idx, p ->
                            val isMe = p.userId == currentUserId
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isMe) accentColor.copy(alpha = 0.16f) else PureWhite.copy(alpha = 0.05f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (idx == 0) LiteraryGold else PureWhite.copy(alpha = 0.15f),
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = "#${idx + 1}",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (idx == 0) DeepNavy else textColor
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${p.animalEnum().badgeEmoji} ${p.effectiveNickname()}${if (isMe) " (You)" else ""}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (p.eliminated) RosePoetry else textColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "${p.score} pts",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = accentColor
                                        )
                                        Text(
                                            text = if (p.eliminated) "Eliminated • ${p.correctCount}✓" else "${p.correctCount}✓ / ${p.wrongCount}✗",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = if (p.eliminated) RosePoetry else subTextColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Group Chat Share Dialog
    showGroupShareDialogFor?.let { targetRoom ->
        AlertDialog(
            onDismissRequest = { showGroupShareDialogFor = null },
            title = { Text("Share Quiz Link to Group Chat") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (groupConversations.isEmpty()) {
                        Text(
                            text = "No Group Chats found yet. Copy the invite link and paste it in any chat!",
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        Text(
                            text = "Members who tap the link jump directly into Pyramid Connection -> this 2D Quiz!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        groupConversations.forEach { conv ->
                            val title = conv.displayTitle(currentUserId, writersById)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onShareToGroupChat(conv, targetRoom)
                                        showGroupShareDialogFor = null
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${conv.participantIds.size} members", style = MaterialTheme.typography.labelSmall)
                                    }
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send quiz link")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showGroupShareDialogFor = null }) { Text("Close") }
            }
        )
    }

    // Group Chat Scoreboard Share Dialog
    showGroupScoresDialogFor?.let { (targetRoom, rankedPlayers) ->
        AlertDialog(
            onDismissRequest = { showGroupScoresDialogFor = null },
            title = { Text("Share Quiz Scores to Group Chat") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (groupConversations.isEmpty()) {
                        Text(
                            text = "No Group Chats found yet. You can view and share from Private Notes anytime!",
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        Text(
                            text = "Send the full player scoreboard to your groupmates:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        groupConversations.forEach { conv ->
                            val title = conv.displayTitle(currentUserId, writersById)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onShareScoresToGroupChat(conv, targetRoom, rankedPlayers)
                                        showGroupScoresDialogFor = null
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${conv.participantIds.size} members", style = MaterialTheme.typography.labelSmall)
                                    }
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send scoreboard")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showGroupScoresDialogFor = null }) { Text("Close") }
            }
        )
    }

    // Delete Confirm Dialog
    confirmDeleteRoom?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmDeleteRoom = null },
            title = { Text("Delete Quiz Room?") },
            text = { Text("Delete \"${target.title}\"? All player scores in this room will be removed.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteQuizRoom(target)
                        confirmDeleteRoom = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RosePoetry, contentColor = PureWhite)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteRoom = null }) { Text("Cancel") }
            }
        )
    }
}
