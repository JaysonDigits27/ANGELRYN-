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
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ChangeHistory
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ImpostorGameMessage
import com.example.data.ImpostorGameRoom
import com.example.data.ProfilePyramidConfig
import com.example.data.ProfilePyramidLayout
import com.example.data.ProfilePyramidMessage
import com.example.data.ProfilePyramidTheme
import com.example.data.UserProfile
import com.example.data.buildProfilePyramidRows
import com.example.data.countTotalPyramidFriends
import com.example.data.formatPostDateLabel
import com.example.data.isCurrentlyOnline
import com.example.data.resolveLiveAvatarData
import com.example.data.resolveLiveAvatarKey
import com.example.ui.components.WriterAvatar
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RosePoetry

private data class PyramidPalette(
    val brush: Brush,
    val accent: Color,
    val textColor: Color,
    val subTextColor: Color,
    val ringColor: Color,
    val borderColor: Color
)

private fun pyramidPalette(theme: ProfilePyramidTheme): PyramidPalette = when (theme) {
    ProfilePyramidTheme.ROYAL_NAVY -> PyramidPalette(
        brush = Brush.verticalGradient(listOf(Color(0xFF0A142D), Color(0xFF152957), Color(0xFF0D1B3B))),
        accent = LiteraryGold,
        textColor = PureWhite,
        subTextColor = Color(0xFFCBD5E1),
        ringColor = Color(0xFF60A5FA),
        borderColor = Color(0xFF3B82F6).copy(alpha = 0.45f)
    )
    ProfilePyramidTheme.LAVENDER_DREAM -> PyramidPalette(
        brush = Brush.verticalGradient(listOf(Color(0xFF281C49), Color(0xFF4C357D), Color(0xFF2B204A))),
        accent = Color(0xFFE9D5FF),
        textColor = PureWhite,
        subTextColor = Color(0xFFEDE9FE),
        ringColor = Color(0xFFC084FC),
        borderColor = Color(0xFFA855F7).copy(alpha = 0.5f)
    )
    ProfilePyramidTheme.GOLDEN_CROWN -> PyramidPalette(
        brush = Brush.verticalGradient(listOf(Color(0xFF1E170A), Color(0xFF453112), Color(0xFF1C1408))),
        accent = Color(0xFFFCD34D),
        textColor = Color(0xFFFFFBEB),
        subTextColor = Color(0xFFFDE68A),
        ringColor = Color(0xFFF59E0B),
        borderColor = Color(0xFFF59E0B).copy(alpha = 0.55f)
    )
    ProfilePyramidTheme.CYBER_NEON -> PyramidPalette(
        brush = Brush.verticalGradient(listOf(Color(0xFF030712), Color(0xFF0F172A), Color(0xFF111834))),
        accent = Color(0xFF22D3EE),
        textColor = PureWhite,
        subTextColor = Color(0xFF94A3B8),
        ringColor = Color(0xFF22D3EE),
        borderColor = Color(0xFF22D3EE).copy(alpha = 0.55f)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfilePyramidConnectionCard(
    ownerProfile: UserProfile,
    currentUserId: String,
    isOwner: Boolean,
    config: ProfilePyramidConfig,
    messages: List<ProfilePyramidMessage>,
    writersById: Map<String, UserProfile>,
    fallbackFriendIds: Set<String>,
    onOpenFriendProfile: (String) -> Unit,
    onMessageFriend: (UserProfile) -> Unit = {},
    onUnfriend: (UserProfile) -> Unit = {},
    onBlockUser: (UserProfile) -> Unit = {},
    onSaveConfig: (
        title: String,
        motto: String,
        ownerNote: String,
        layout: ProfilePyramidLayout,
        theme: ProfilePyramidTheme,
        pinnedIds: List<String>,
        chatEnabled: Boolean
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onSendMessage: (text: String, replyToName: String) -> Unit = { _, _ -> },
    onMarkMessagesSeen: (messages: List<ProfilePyramidMessage>) -> Unit = {},
    onDeleteMessage: (messageId: String) -> Unit = {},
    impostorGames: List<ImpostorGameRoom> = emptyList(),
    selectedImpostorGameId: String? = null,
    impostorMessages: List<ImpostorGameMessage> = emptyList(),
    isImpostorBusy: Boolean = false,
    impostorError: String? = null,
    onSelectImpostorGame: (String?) -> Unit = {},
    onStartImpostorGame: (invitedFriends: List<UserProfile>, topicHint: String, durationMinutes: Int) -> Unit = { _, _, _ -> },
    onAcceptImpostorInvite: (ImpostorGameRoom) -> Unit = {},
    onStartImpostorRound: (ImpostorGameRoom, String, Int) -> Unit = { _, _, _ -> },
    onSubmitImpostorNoteCard: (ImpostorGameRoom, String) -> Unit = { _, _ -> },
    onFinishImpostorCluePhase: (ImpostorGameRoom) -> Unit = {},
    onJudgeImpostorWithMerlita: (ImpostorGameRoom) -> Unit = {},
    onStopImpostorGame: (ImpostorGameRoom) -> Unit = {},
    onVoteImpostor: (ImpostorGameRoom, String) -> Unit = { _, _ -> },
    onLeaveImpostorGame: (ImpostorGameRoom) -> Unit = {},
    onSendImpostorMessage: (ImpostorGameRoom, String) -> Unit = { _, _ -> },
    onClearImpostorError: () -> Unit = {}
) {
    val palette = pyramidPalette(config.themeEnum())
    var activeTab by remember { mutableStateOf("PYRAMID") } // PYRAMID | IMPOSTOR | CHAT
    var searchQuery by remember { mutableStateOf("") }
    var visibleLimit by remember { mutableIntStateOf(21) } // 6 rows initially, expands infinitely!
    var selectedFriendForActions by remember { mutableStateOf<UserProfile?>(null) }

    val totalFriendsCount = remember(ownerProfile.userId, config, writersById, fallbackFriendIds) {
        countTotalPyramidFriends(ownerProfile.userId, config, writersById, fallbackFriendIds)
    }
    val candidateFriendList = remember(ownerProfile.userId, config, writersById, fallbackFriendIds) {
        val ids = LinkedHashSet<String>()
        config.pinnedFriendIds.filter { it.isNotBlank() && it != ownerProfile.userId }.forEach(ids::add)
        fallbackFriendIds.filter { it.isNotBlank() && it != ownerProfile.userId }.forEach(ids::add)
        ids.mapNotNull { writersById[it] }
            .sortedByDescending { it.isCurrentlyOnline() }
    }
    val onlineFriendsCount = remember(candidateFriendList) {
        candidateFriendList.count { it.isCurrentlyOnline() }
    }
    val rows = remember(ownerProfile.userId, config, writersById, fallbackFriendIds, visibleLimit, searchQuery) {
        buildProfilePyramidRows(
            ownerUserId = ownerProfile.userId,
            config = config,
            writersById = writersById,
            fallbackFriendIds = fallbackFriendIds,
            visibleLimit = visibleLimit,
            searchQuery = searchQuery
        )
    }
    val shownCount = remember(rows) { rows.sumOf { it.size } }

    var showCustomize by remember { mutableStateOf(false) }
    var chatDraft by remember { mutableStateOf("") }
    var replyTargetName by remember { mutableStateOf("") }
    var seenByDialogMsg by remember { mutableStateOf<ProfilePyramidMessage?>(null) }

    Card(
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.2.dp, palette.borderColor),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_pyramid_card_${ownerProfile.userId}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.brush)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header with Owner Note ("Chat" bubble)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(contentAlignment = Alignment.TopCenter) {
                        Surface(
                            shape = CircleShape,
                            color = palette.accent.copy(alpha = 0.18f),
                            modifier = Modifier.padding(top = 6.dp).size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.ChangeHistory,
                                    contentDescription = "Pyramid Connection",
                                    tint = palette.accent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        // Messenger-like owner "Chat" note bubble!
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.accent,
                            modifier = Modifier
                                .clickable { activeTab = "CHAT" }
                                .testTag("pyramid_owner_note_bubble")
                        ) {
                            Text(
                                text = config.ownerNote.ifBlank { "Chat" }.take(12),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                fontWeight = FontWeight.ExtraBold,
                                color = DeepNavy,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = config.title.ifBlank { "Pyramid Connection" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(if (onlineFriendsCount > 0) EmeraldSuccess else Color.Gray, CircleShape)
                            )
                            Text(
                                text = "$onlineFriendsCount online • $totalFriendsCount friend${if (totalFriendsCount == 1) "" else "s"} • Unlimited",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.subTextColor
                            )
                        }
                    }
                }
                if (isOwner) {
                    OutlinedButton(
                        onClick = { showCustomize = true },
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.65f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("profile_pyramid_customize_button")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Customize pyramid", tint = palette.accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Edit", color = palette.accent, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            if (config.motto.isNotBlank()) {
                Text(
                    text = config.motto,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.subTextColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Tab Switcher: Pyramid | Impostor AI | Chat
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple("PYRAMID", "Pyramid ($totalFriendsCount)", Icons.Default.ChangeHistory),
                    Triple("IMPOSTOR", "Impostor AI (${impostorGames.count { it.status == "PLAYING" }})", Icons.Default.AutoAwesome),
                    Triple("CHAT", "Chat (${messages.size})", Icons.Default.ChatBubbleOutline)
                ).forEach { (key, label, icon) ->
                    val selected = activeTab == key
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) palette.accent else PureWhite.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, if (selected) palette.accent else palette.borderColor.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable { activeTab = key }
                            .testTag("pyramid_tab_${key.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(icon, contentDescription = null, tint = if (selected) DeepNavy else palette.accent, modifier = Modifier.size(16.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) DeepNavy else palette.textColor
                            )
                        }
                    }
                }
            }

            when (activeTab) {
                "PYRAMID" -> {
                    // Search filter when there are multiple friends
                    if (totalFriendsCount >= 4) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search friends", tint = palette.subTextColor) },
                            placeholder = { Text("Search friends in pyramid...", color = palette.subTextColor, style = MaterialTheme.typography.bodySmall) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pyramid_search_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = palette.textColor,
                                unfocusedTextColor = palette.textColor,
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = palette.borderColor
                            )
                        )
                    }

                    if (rows.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = PureWhite.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, palette.borderColor.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.PersonAdd, contentDescription = null, tint = palette.accent, modifier = Modifier.size(28.dp))
                                Text(
                                    text = if (searchQuery.isNotBlank()) "No friends matched \"$searchQuery\"."
                                    else if (isOwner) "Your Unlimited Pyramid starts with 1 friend!"
                                    else "${ownerProfile.displayName} hasn't added friends to their Pyramid yet.",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textColor,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = if (isOwner) "Every new friend grows the triangle row by row — zero limit, even thousands or millions!" else "Say hello in the Chat tab or start a Guess the Impostor game!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.subTextColor,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rows.forEachIndexed { rowIndex, rowUsers ->
                                val nodeSize = when {
                                    rowIndex == 0 -> 58
                                    rowUsers.size >= 5 -> 38
                                    rowUsers.size == 4 -> 42
                                    else -> 48
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(
                                        if (rowUsers.size >= 5) 6.dp else 10.dp,
                                        Alignment.CenterHorizontally
                                    ),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    rowUsers.forEach { friend ->
                                        val isApex = rowIndex == 0
                                        val firstName = friend.displayName.substringBefore(" ").take(9)
                                        val isOnline = friend.isCurrentlyOnline()
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { selectedFriendForActions = friend }
                                                .padding(horizontal = 2.dp, vertical = 2.dp)
                                                .testTag("pyramid_friend_node_${friend.userId}")
                                        ) {
                                            Box(contentAlignment = Alignment.TopCenter) {
                                                Box(
                                                    modifier = Modifier
                                                        .padding(top = if (isApex || friend.activityStatus.isNotBlank()) 12.dp else 0.dp)
                                                        .border(
                                                            width = if (isApex) 2.5.dp else 1.8.dp,
                                                            color = if (isApex) LiteraryGold else if (isOnline) EmeraldSuccess else palette.ringColor,
                                                            shape = CircleShape
                                                        )
                                                        .padding(2.dp)
                                                ) {
                                                    WriterAvatar(
                                                        displayName = friend.displayName,
                                                        avatarKey = friend.avatarKey,
                                                        avatarData = friend.avatarData,
                                                        sizeDp = nodeSize,
                                                        isOnline = isOnline
                                                    )
                                                }
                                                if (isApex) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = LiteraryGold,
                                                        modifier = Modifier.size(18.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = Icons.Default.WorkspacePremium,
                                                                contentDescription = "Top connection",
                                                                tint = DeepNavy,
                                                                modifier = Modifier.size(12.dp)
                                                            )
                                                        }
                                                    }
                                                } else if (friend.activityStatus.isNotBlank() && friend.activityStatus != "Deactivated") {
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = palette.accent.copy(alpha = 0.92f)
                                                    ) {
                                                        Text(
                                                            text = friend.activityStatus.take(8),
                                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp),
                                                            fontWeight = FontWeight.Bold,
                                                            color = DeepNavy,
                                                            maxLines = 1,
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(Modifier.height(3.dp))
                                            Text(
                                                text = firstName,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                fontWeight = if (isApex) FontWeight.Bold else FontWeight.Medium,
                                                color = palette.textColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (isOnline) "Online" else "Offline",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                                color = if (isOnline) EmeraldSuccess else palette.subTextColor.copy(alpha = 0.7f)
                                            )
                                        }
                                    }
                                }
                            }

                            if (searchQuery.isBlank() && shownCount < totalFriendsCount) {
                                OutlinedButton(
                                    onClick = { visibleLimit += 15 },
                                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("pyramid_show_more_button")
                                ) {
                                    Text(
                                        text = "Show More Pyramid Rows ($shownCount/$totalFriendsCount)",
                                        color = palette.accent,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }

                            Text(
                                text = "Tap any friend to stalk profile, message, pin, unfriend, or block",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.subTextColor.copy(alpha = 0.85f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                "IMPOSTOR" -> {
                    MerlitaImpostorPyramidSection(
                        currentUserId = currentUserId,
                        ownerName = ownerProfile.displayName,
                        candidateFriends = candidateFriendList,
                        writersById = writersById,
                        activeGames = impostorGames,
                        selectedGameId = selectedImpostorGameId,
                        gameMessages = impostorMessages,
                        accentColor = palette.accent,
                        textColor = palette.textColor,
                        subTextColor = palette.subTextColor,
                        borderColor = palette.borderColor,
                        isBusy = isImpostorBusy,
                        errorMessage = impostorError,
                        onSelectGame = onSelectImpostorGame,
                        onCreateLobby = onStartImpostorGame,
                        onAcceptInvite = onAcceptImpostorInvite,
                        onStartRound = onStartImpostorRound,
                        onSubmitNoteCard = onSubmitImpostorNoteCard,
                        onFinishCluePhase = onFinishImpostorCluePhase,
                        onJudgeWithMerlita = onJudgeImpostorWithMerlita,
                        onStopGame = onStopImpostorGame,
                        onCastVote = onVoteImpostor,
                        onLeaveGame = onLeaveImpostorGame,
                        onSendClueMessage = onSendImpostorMessage,
                        onClearError = onClearImpostorError
                    )
                }

                "CHAT" -> {
                    val unseenCount = remember(messages, currentUserId) {
                        messages.count { it.senderId != currentUserId && currentUserId !in it.seenBy }
                    }
                    LaunchedEffect(ownerProfile.userId, activeTab, messages.size, unseenCount) {
                        if (activeTab == "CHAT" && unseenCount > 0) {
                            onMarkMessagesSeen(messages)
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (messages.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = PureWhite.copy(alpha = 0.08f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "No messages yet. Say hello to everyone in ${ownerProfile.displayName}'s Pyramid!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.subTextColor,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 280.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                messages.forEach { msg ->
                                    val canDelete = msg.senderId == currentUserId || isOwner
                                    val liveSender = writersById[msg.senderId]
                                        ?: ownerProfile.takeIf { it.userId == msg.senderId }
                                    val senderDisplayName = liveSender?.displayName?.ifBlank { msg.senderName } ?: msg.senderName
                                    val senderUsername = liveSender?.username?.ifBlank { msg.senderUsername } ?: msg.senderUsername
                                    val senderAvatarKey = resolveLiveAvatarKey(liveSender?.avatarKey, msg.senderAvatarKey)
                                    val senderAvatarData = resolveLiveAvatarData(
                                        hasLiveProfile = liveSender != null,
                                        liveAvatarData = liveSender?.avatarData,
                                        snapshotAvatarData = msg.senderAvatarData
                                    )
                                    val senderOnline = liveSender?.isCurrentlyOnline() == true
                                    val seenOthersUids = remember(msg.seenBy, msg.senderId) {
                                        msg.seenBy.filter { it.isNotBlank() && it != msg.senderId }.distinct()
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (msg.senderId == currentUserId) {
                                            palette.accent.copy(alpha = 0.18f)
                                        } else {
                                            PureWhite.copy(alpha = 0.09f)
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.Top,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .clickable { onOpenFriendProfile(msg.senderId) }
                                                ) {
                                                    WriterAvatar(
                                                        displayName = senderDisplayName,
                                                        avatarKey = senderAvatarKey,
                                                        avatarData = senderAvatarData,
                                                        sizeDp = 32,
                                                        isOnline = senderOnline
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Text(
                                                            text = senderDisplayName,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = palette.accent,
                                                            modifier = Modifier.clickable { onOpenFriendProfile(msg.senderId) }
                                                        )
                                                        if (msg.createdAt != null) {
                                                            Text(
                                                                text = formatPostDateLabel(msg.createdAt),
                                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                                color = palette.subTextColor
                                                            )
                                                        }
                                                    }
                                                    if (msg.replyToName.isNotBlank()) {
                                                        Text(
                                                            text = "Replying to @${msg.replyToName}",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                            color = palette.ringColor
                                                        )
                                                    }
                                                    Text(
                                                        text = msg.text,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = palette.textColor
                                                    )
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(
                                                            text = "Reply",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = palette.ringColor,
                                                            modifier = Modifier
                                                                .minimumInteractiveComponentSize()
                                                                .clickable {
                                                                    replyTargetName = senderDisplayName
                                                                    chatDraft = "@${senderUsername.ifBlank { senderDisplayName }} $chatDraft".trimStart()
                                                                }
                                                                .padding(top = 2.dp)
                                                        )
                                                        if (seenOthersUids.isNotEmpty()) {
                                                            Row(
                                                                modifier = Modifier
                                                                    .minimumInteractiveComponentSize()
                                                                    .clip(RoundedCornerShape(10.dp))
                                                                    .clickable { seenByDialogMsg = msg }
                                                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                                                                    .testTag("pyramid_chat_seen_${msg.id}"),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                            ) {
                                                                seenOthersUids.take(4).forEach { viewerUid ->
                                                                    val viewerProfile = writersById[viewerUid]
                                                                        ?: ownerProfile.takeIf { it.userId == viewerUid }
                                                                    Box(
                                                                        modifier = Modifier
                                                                            .border(1.dp, palette.borderColor, CircleShape)
                                                                            .clip(CircleShape)
                                                                    ) {
                                                                        WriterAvatar(
                                                                            displayName = viewerProfile?.displayName ?: "Member",
                                                                            avatarKey = resolveLiveAvatarKey(viewerProfile?.avatarKey, null),
                                                                            avatarData = resolveLiveAvatarData(
                                                                                hasLiveProfile = viewerProfile != null,
                                                                                liveAvatarData = viewerProfile?.avatarData,
                                                                                snapshotAvatarData = null
                                                                            ),
                                                                            sizeDp = 16,
                                                                            isOnline = false
                                                                        )
                                                                    }
                                                                }
                                                                Text(
                                                                    text = "Seen ${seenOthersUids.size}",
                                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                                    color = palette.subTextColor
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                                if (canDelete) {
                                                    IconButton(
                                                        onClick = { onDeleteMessage(msg.id) },
                                                        modifier = Modifier.testTag("pyramid_chat_delete_${msg.id}")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Delete,
                                                            contentDescription = "Delete message",
                                                            tint = palette.subTextColor,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (config.chatEnabled) {
                            val taggable = remember(candidateFriendList) { candidateFriendList.take(8) }
                            if (taggable.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    taggable.forEach { f ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = PureWhite.copy(alpha = 0.12f),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clickable {
                                                    chatDraft = "${chatDraft.trimEnd()} @${f.username.ifBlank { f.displayName }} ".trimStart()
                                                }
                                        ) {
                                            Text(
                                                text = "@${f.displayName.substringBefore(" ")}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.accent,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (replyTargetName.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Replying to $replyTargetName",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accent
                                    )
                                    IconButton(
                                        onClick = { replyTargetName = "" },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Cancel reply", tint = palette.subTextColor, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = chatDraft,
                                    onValueChange = { if (it.length <= 500) chatDraft = it },
                                    placeholder = {
                                        Text(
                                            "Chat with everyone in this Pyramid...",
                                            color = palette.subTextColor,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    },
                                    maxLines = 3,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("profile_pyramid_chat_input"),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = palette.textColor,
                                        unfocusedTextColor = palette.textColor,
                                        focusedBorderColor = palette.accent,
                                        unfocusedBorderColor = palette.borderColor
                                    )
                                )
                                Button(
                                    onClick = {
                                        val clean = chatDraft.trim()
                                        if (clean.isNotBlank()) {
                                            onSendMessage(clean, replyTargetName)
                                            chatDraft = ""
                                            replyTargetName = ""
                                        }
                                    },
                                    enabled = chatDraft.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.accent,
                                        contentColor = DeepNavy
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("profile_pyramid_chat_send")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send pyramid message", modifier = Modifier.size(18.dp))
                                }
                            }
                        } else {
                            Text(
                                text = "Chat is currently paused by ${ownerProfile.displayName}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.subTextColor
                            )
                        }
                    }
                }
            }
        }
    }

    // Seen By Dialog for Pyramid Connection Chat messages
    seenByDialogMsg?.let { targetMsg ->
        val seenUids = remember(targetMsg.seenBy, targetMsg.senderId) {
            targetMsg.seenBy.filter { it.isNotBlank() && it != targetMsg.senderId }.distinct()
        }
        AlertDialog(
            onDismissRequest = { seenByDialogMsg = null },
            title = { Text("Seen by (${seenUids.size})") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 340.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (seenUids.isEmpty()) {
                        Text(
                            text = "No one else has seen this message yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        seenUids.forEach { viewerUid ->
                            val viewerProfile = writersById[viewerUid]
                                ?: ownerProfile.takeIf { it.userId == viewerUid }
                            val viewerName = viewerProfile?.displayName?.ifBlank { "Member" } ?: "Member"
                            val viewerOnline = viewerProfile?.isCurrentlyOnline() == true
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        seenByDialogMsg = null
                                        onOpenFriendProfile(viewerUid)
                                    }
                                    .padding(vertical = 4.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                WriterAvatar(
                                    displayName = viewerName,
                                    avatarKey = resolveLiveAvatarKey(viewerProfile?.avatarKey, null),
                                    avatarData = resolveLiveAvatarData(
                                        hasLiveProfile = viewerProfile != null,
                                        liveAvatarData = viewerProfile?.avatarData,
                                        snapshotAvatarData = null
                                    ),
                                    sizeDp = 34,
                                    isOnline = viewerOnline
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = viewerName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (viewerOnline) "Online now" else "Seen",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (viewerOnline) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Seen",
                                    tint = EmeraldSuccess,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { seenByDialogMsg = null }) { Text("Close") }
            }
        )
    }

    // Friend Action Sheet Dialog (Visit, Message, Pin #1, Unfriend, Block)
    selectedFriendForActions?.let { friend ->
        val online = friend.isCurrentlyOnline()
        val isFriend = friend.userId in fallbackFriendIds
        AlertDialog(
            onDismissRequest = { selectedFriendForActions = null },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    WriterAvatar(
                        displayName = friend.displayName,
                        avatarKey = friend.avatarKey,
                        avatarData = friend.avatarData,
                        sizeDp = 42,
                        isOnline = online
                    )
                    Column {
                        Text(friend.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "@${friend.username} • ${if (online) "Online now" else "Offline"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (online) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (friend.activityStatus.isNotBlank()) {
                        Text(
                            text = "Note: ${friend.activityStatus}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Button(
                        onClick = {
                            selectedFriendForActions = null
                            onOpenFriendProfile(friend.userId)
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Visit / Stalk Profile")
                    }
                    OutlinedButton(
                        onClick = {
                            selectedFriendForActions = null
                            onMessageFriend(friend)
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Message, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Send Direct Message")
                    }
                    if (isOwner) {
                        OutlinedButton(
                            onClick = {
                                val nextPinned = (listOf(friend.userId) + config.pinnedFriendIds.filter { it != friend.userId }).take(50)
                                onSaveConfig(
                                    config.title,
                                    config.motto,
                                    config.ownerNote,
                                    config.layoutEnum(),
                                    config.themeEnum(),
                                    nextPinned,
                                    config.chatEnabled
                                )
                                selectedFriendForActions = null
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.PushPin, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Pin to Top (#1 Apex)")
                        }
                    }
                    if (isOwner && isFriend) {
                        OutlinedButton(
                            onClick = {
                                selectedFriendForActions = null
                                onUnfriend(friend)
                            },
                            border = BorderStroke(1.dp, RosePoetry.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = RosePoetry),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.PersonRemove, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Unfriend")
                        }
                    }
                    if (friend.userId != currentUserId) {
                        TextButton(
                            onClick = {
                                selectedFriendForActions = null
                                onBlockUser(friend)
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = RosePoetry),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Block User")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedFriendForActions = null }) { Text("Close") }
            }
        )
    }

    if (showCustomize) {
        ProfilePyramidCustomizeDialog(
            ownerUserId = ownerProfile.userId,
            initialConfig = config,
            writersById = writersById,
            friendIds = fallbackFriendIds,
            onDismiss = { showCustomize = false },
            onSave = { title, motto, ownerNote, layout, theme, pinnedIds, chatEnabled ->
                onSaveConfig(title, motto, ownerNote, layout, theme, pinnedIds, chatEnabled)
                showCustomize = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfilePyramidCustomizeDialog(
    ownerUserId: String,
    initialConfig: ProfilePyramidConfig,
    writersById: Map<String, UserProfile>,
    friendIds: Set<String>,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        motto: String,
        ownerNote: String,
        layout: ProfilePyramidLayout,
        theme: ProfilePyramidTheme,
        pinnedIds: List<String>,
        chatEnabled: Boolean
    ) -> Unit
) {
    var title by remember { mutableStateOf(initialConfig.title) }
    var motto by remember { mutableStateOf(initialConfig.motto) }
    var ownerNote by remember { mutableStateOf(initialConfig.ownerNote) }
    var selectedLayout by remember { mutableStateOf(initialConfig.layoutEnum()) }
    var selectedTheme by remember { mutableStateOf(initialConfig.themeEnum()) }
    var chatEnabled by remember { mutableStateOf(initialConfig.chatEnabled) }

    val selectedPinned = remember {
        mutableStateListOf<String>().apply {
            addAll(initialConfig.pinnedFriendIds.filter { it != ownerUserId && writersById.containsKey(it) })
        }
    }
    val pinCap = remember(selectedLayout) { minOf(selectedLayout.totalSlots, 50) }
    val candidateFriends = remember(writersById, friendIds, ownerUserId) {
        val fromFriends = friendIds.mapNotNull { writersById[it] }
        val others = writersById.values.filter { it.userId != ownerUserId && it.userId !in friendIds }
        (fromFriends + others).take(50)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Customize Unlimited Pyramid") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {},
                    readOnly = true,
                    enabled = false,
                    label = { Text("Pyramid Name (Fixed)") },
                    supportingText = { Text("Pyramid name cannot be changed in Customize.") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("pyramid_locked_name_field")
                )
                OutlinedTextField(
                    value = ownerNote,
                    onValueChange = { if (it.length <= 40) ownerNote = it },
                    label = { Text("Your Chat Note Bubble (e.g. Chat, Tara Laro!)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("pyramid_owner_note_input")
                )
                OutlinedTextField(
                    value = motto,
                    onValueChange = { if (it.length <= 160) motto = it },
                    label = { Text("Subtitle / Motto") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Pyramid Shape", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ProfilePyramidLayout.entries.forEach { layout ->
                        FilterChip(
                            selected = selectedLayout == layout,
                            onClick = { selectedLayout = layout },
                            label = { Text(layout.label) }
                        )
                    }
                }

                Text("Pyramid Theme", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ProfilePyramidTheme.entries.forEach { theme ->
                        FilterChip(
                            selected = selectedTheme == theme,
                            onClick = { selectedTheme = theme },
                            label = { Text(theme.label) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Allow public Pyramid Chat", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = chatEnabled, onCheckedChange = { chatEnabled = it })
                }

                Text(
                    text = "Pinned Top Order (${selectedPinned.size}/$pinCap pinned — rest auto-grow below!)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                if (selectedPinned.isNotEmpty()) {
                    selectedPinned.forEachIndexed { idx, id ->
                        val u = writersById[id] ?: return@forEachIndexed
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (idx == 0) "Top #1" else "#${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.width(46.dp)
                                )
                                Text(
                                    text = u.displayName,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (idx > 0) {
                                    IconButton(onClick = {
                                        val tmp = selectedPinned[idx - 1]
                                        selectedPinned[idx - 1] = id
                                        selectedPinned[idx] = tmp
                                    }) {
                                        Icon(Icons.Default.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(16.dp))
                                    }
                                }
                                if (idx < selectedPinned.lastIndex) {
                                    IconButton(onClick = {
                                        val tmp = selectedPinned[idx + 1]
                                        selectedPinned[idx + 1] = id
                                        selectedPinned[idx] = tmp
                                    }) {
                                        Icon(Icons.Default.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(16.dp))
                                    }
                                }
                                IconButton(onClick = { selectedPinned.removeAt(idx) }) {
                                    Icon(Icons.Default.Close, contentDescription = "Remove", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                Text("Tap friends to pin to the top rows:", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    candidateFriends.forEach { u ->
                        val isAdded = u.userId in selectedPinned
                        FilterChip(
                            selected = isAdded,
                            onClick = {
                                if (isAdded) {
                                    selectedPinned.remove(u.userId)
                                } else if (selectedPinned.size < pinCap) {
                                    selectedPinned.add(u.userId)
                                }
                            },
                            label = { Text(u.displayName.substringBefore(" ")) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initialConfig.title.ifBlank { "Pyramid Connection" },
                        motto,
                        ownerNote,
                        selectedLayout,
                        selectedTheme,
                        selectedPinned.take(pinCap),
                        chatEnabled
                    )
                },
                modifier = Modifier.testTag("profile_pyramid_save_button")
            ) {
                Text("Save Pyramid")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
