package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Conversation
import com.example.data.DirectMessage
import com.example.data.Post
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.isCurrentlyOnline
import com.example.data.lastSeenLabel
import com.example.data.relativeTimeLabel
import com.example.ui.components.WriterAvatar
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LavenderAccent
import kotlinx.coroutines.delay

@Composable
fun MessagesScreen(
    currentUserId: String,
    conversationsState: UiState<List<Conversation>>,
    writers: List<UserProfile>,
    friendIds: Set<String> = emptySet(),
    onlineWriters: List<UserProfile> = emptyList(),
    onlineWriterIds: Set<String> = emptySet(),
    writersById: Map<String, UserProfile> = emptyMap(),
    shareablePosts: List<Post> = emptyList(),
    selectedConversation: Conversation?,
    messages: List<DirectMessage>,
    pendingOutgoingIds: Set<String> = emptySet(),
    incomingRequestIds: Set<String> = emptySet(),
    onSelectConversation: (Conversation?) -> Unit,
    onStartChatWith: (UserProfile) -> Unit,
    onOpenFriendsHub: () -> Unit = {},
    onAddFriend: (UserProfile) -> Unit = {},
    onAuthorClick: (String) -> Unit = {},
    onSendMessage: (Conversation, String, Post?) -> Unit,
    onMarkConversationRead: (Conversation) -> Unit = {},
    onSetTypingStatus: (Conversation, Boolean) -> Unit = { _, _ -> },
    onDeleteMessage: (String, String) -> Unit = { _, _ -> },
    onToggleBlock: (Conversation) -> Unit,
    onReportUser: (String) -> Unit
) {
    var showNewChatPicker by remember { mutableStateOf(false) }
    var showSharePoemPicker by remember { mutableStateOf(false) }
    var inboxSearch by remember { mutableStateOf("") }
    var previewSharedMsg by remember { mutableStateOf<DirectMessage?>(null) }

    val conversationsList = (conversationsState as? UiState.Success)?.data ?: emptyList()

    if (selectedConversation != null) {
        val liveConv = conversationsList.firstOrNull { it.id == selectedConversation.id } ?: selectedConversation
        val otherUid = liveConv.participantIds.firstOrNull { it != currentUserId }.orEmpty()
        val otherWriter = writersById[otherUid] ?: writers.firstOrNull { it.userId == otherUid }
        val otherName = otherWriter?.displayName
            ?: liveConv.participantNames[otherUid]
            ?: "Writer"
        val isOtherOnline = otherUid in onlineWriterIds || (otherWriter?.isCurrentlyOnline() == true)
        val isOtherTyping = otherUid in liveConv.typingBy
        val isBlocked = liveConv.blockedBy.isNotEmpty()
        val blockedByMe = currentUserId in liveConv.blockedBy
        var draft by remember { mutableStateOf("") }
        var attachedPost by remember { mutableStateOf<Post?>(null) }
        val listState = rememberLazyListState()

        LaunchedEffect(liveConv.id, liveConv.unreadBy) {
            if (currentUserId in liveConv.unreadBy) {
                onMarkConversationRead(liveConv)
            }
        }

        LaunchedEffect(messages.size) {
            if (messages.isNotEmpty()) {
                listState.animateScrollToItem(messages.lastIndex)
            }
        }

        LaunchedEffect(draft, liveConv.id, isBlocked) {
            if (isBlocked) return@LaunchedEffect
            if (draft.isNotBlank()) {
                onSetTypingStatus(liveConv, true)
                delay(2500L)
                onSetTypingStatus(liveConv, false)
            } else {
                onSetTypingStatus(liveConv, false)
            }
        }

        DisposableEffect(liveConv.id) {
            onDispose {
                onSetTypingStatus(liveConv, false)
            }
        }

        Column(modifier = Modifier.fillMaxSize()) {
            Surface(tonalElevation = 2.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onSelectConversation(null) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Messenger")
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = otherUid.isNotBlank()) { onAuthorClick(otherUid) }
                            .padding(vertical = 2.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WriterAvatar(
                            displayName = otherName,
                            avatarKey = otherWriter?.avatarKey ?: "quill_navy",
                            avatarData = otherWriter?.avatarData,
                            sizeDp = 40,
                            isOnline = isOtherOnline
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = otherName,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val presenceSubtitle = when {
                                isBlocked -> "Blocked conversation"
                                isOtherTyping -> "Typing..."
                                otherWriter != null -> {
                                    val base = otherWriter.lastSeenLabel()
                                    if (otherWriter.activityStatus.isNotBlank()) "$base • ${otherWriter.activityStatus}" else base
                                }
                                else -> "Tap to view writer profile"
                            }
                            Text(
                                text = presenceSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = when {
                                    isBlocked -> MaterialTheme.colorScheme.error
                                    isOtherTyping -> LavenderAccent
                                    isOtherOnline -> EmeraldSuccess
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (otherWriter != null && otherUid !in friendIds && otherUid !in pendingOutgoingIds && otherUid !in incomingRequestIds) {
                        IconButton(onClick = { onAddFriend(otherWriter) }) {
                            Icon(
                                imageVector = Icons.Default.PersonAdd,
                                contentDescription = "Add Friend",
                                tint = LavenderAccent
                            )
                        }
                    }
                    IconButton(onClick = { onToggleBlock(liveConv) }) {
                        Icon(
                            imageVector = Icons.Default.Block,
                            contentDescription = if (blockedByMe) "Unblock user" else "Block user",
                            tint = if (blockedByMe) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onReportUser(otherUid) }) {
                        Icon(Icons.Default.Flag, contentDescription = "Report user")
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Start your literary conversation with $otherName", style = MaterialTheme.typography.titleSmall)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    "Kumusta! Loved your latest poem ✨",
                                    "Open for a poetry collab?",
                                    "Greetings from ANGELRYN!"
                                ).forEach { icebreaker ->
                                    AssistChip(
                                        onClick = { onSendMessage(liveConv, icebreaker, null) },
                                        label = { Text(icebreaker) }
                                    )
                                }
                            }
                        }
                    }
                }

                items(messages, key = { it.id }) { msg ->
                    val isMine = msg.senderId == currentUserId
                    val isLastItem = messages.lastOrNull()?.id == msg.id
                    val isSeen = isMine && isLastItem && liveConv.lastSenderId == currentUserId && otherUid !in liveConv.unreadBy
                    val msgTime = msg.createdAt.relativeTimeLabel()

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                        ) {
                            if (isMine) {
                                IconButton(
                                    onClick = { onDeleteMessage(liveConv.id, msg.id) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Unsend message",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier.widthIn(max = 290.dp),
                                shape = RoundedCornerShape(18.dp),
                                color = if (isMine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                    if (!msg.sharedPostTitle.isNullOrBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isMine) Color(0x28FFFFFF) else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(bottom = 6.dp)
                                                .clickable { previewSharedMsg = msg }
                                        ) {
                                            Column(modifier = Modifier.padding(8.dp)) {
                                                Text(
                                                    text = "📜 ${msg.sharedPostTitle}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (isMine) MaterialTheme.colorScheme.onPrimary else LavenderAccent
                                                )
                                                if (!msg.sharedPostExcerpt.isNullOrBlank()) {
                                                    Text(
                                                        text = msg.sharedPostExcerpt,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontStyle = FontStyle.Italic,
                                                        maxLines = 3,
                                                        overflow = TextOverflow.Ellipsis,
                                                        color = if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        text = msg.text,
                                        color = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    if (msgTime.isNotBlank()) {
                                        Text(
                                            text = if (isSeen) "$msgTime • Seen" else msgTime,
                                            color = if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f)
                                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isBlocked) {
                Surface(color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (blockedByMe) "You blocked this writer. Tap the block icon above to unblock."
                        else "Messaging is currently disabled in this thread.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                attachedPost?.let { post ->
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Attaching: ${post.title.ifBlank { post.postType }}",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            TextButton(onClick = { attachedPost = null }) { Text("Remove") }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { showSharePoemPicker = true }) {
                        Icon(
                            imageVector = Icons.Default.AutoStories,
                            contentDescription = "Share poem in Messenger",
                            tint = LavenderAccent
                        )
                    }
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text("Message $otherName...") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("messenger_draft_input"),
                        maxLines = 3
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (draft.trim().isNotEmpty() || attachedPost != null) {
                                onSendMessage(liveConv, draft, attachedPost)
                                draft = ""
                                attachedPost = null
                            }
                        },
                        modifier = Modifier.testTag("messenger_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                    }
                }
            }
        }

        if (showSharePoemPicker) {
            AlertDialog(
                onDismissRequest = { showSharePoemPicker = false },
                title = { Text("Share a Literary Piece") },
                text = {
                    if (shareablePosts.isEmpty()) {
                        Text("No poems or posts available to share yet.")
                    } else {
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 320.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(shareablePosts.take(15), key = { it.id }) { post ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            attachedPost = post
                                            showSharePoemPicker = false
                                        },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(post.title.ifBlank { post.postType }, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = post.body,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showSharePoemPicker = false }) { Text("Close") }
                }
            )
        }

        previewSharedMsg?.let { shared ->
            val fullPost = shareablePosts.firstOrNull { it.id == shared.sharedPostId }
            AlertDialog(
                onDismissRequest = { previewSharedMsg = null },
                title = { Text(fullPost?.title?.ifBlank { fullPost.postType } ?: (shared.sharedPostTitle ?: "Shared Verse")) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        fullPost?.let {
                            Text(
                                text = "By ${it.authorName} • ${it.category}",
                                style = MaterialTheme.typography.labelSmall,
                                color = LavenderAccent
                            )
                        }
                        Text(
                            text = fullPost?.body ?: shared.sharedPostExcerpt.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { previewSharedMsg = null }) { Text("Close") }
                }
            )
        }
        return
    }

    val activePeople = remember(onlineWriters, writers, friendIds, currentUserId) {
        val base = (onlineWriters + writers.filter { it.userId in friendIds })
            .distinctBy { it.userId }
            .filter { it.userId != currentUserId }
        base.sortedWith(
            compareByDescending<UserProfile> { it.userId in friendIds }
                .thenByDescending { it.isCurrentlyOnline() }
        )
    }

    val q = inboxSearch.trim().lowercase()
    val filteredConvs = remember(conversationsList, q, writersById, currentUserId) {
        if (q.isEmpty()) conversationsList
        else conversationsList.filter { conv ->
            val otherUid = conv.participantIds.firstOrNull { it != currentUserId }.orEmpty()
            val otherName = writersById[otherUid]?.displayName ?: conv.participantNames[otherUid] ?: ""
            otherName.lowercase().contains(q) || conv.lastMessageText.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Messenger", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "Chat live, share verses & see who's active",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = onOpenFriendsHub) {
                        Text("Friends")
                    }
                    Button(
                        onClick = { showNewChatPicker = true },
                        modifier = Modifier.testTag("messenger_new_chat_button")
                    ) {
                        Icon(Icons.Default.PersonAdd, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Chat")
                    }
                }
            }
        }

        if (activePeople.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Active Friends & Writers", style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(activePeople.take(14), key = { "msg_act_${it.userId}" }) { person ->
                            val isOnline = person.userId in onlineWriterIds || person.isCurrentlyOnline()
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(72.dp)
                                    .clickable { onStartChatWith(person) }
                            ) {
                                Box(
                                    modifier = if (isOnline) {
                                        Modifier
                                            .border(2.dp, EmeraldSuccess, CircleShape)
                                            .padding(3.dp)
                                    } else Modifier
                                ) {
                                    WriterAvatar(
                                        displayName = person.displayName,
                                        avatarKey = person.avatarKey,
                                        avatarData = person.avatarData,
                                        sizeDp = 48,
                                        isOnline = isOnline
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = person.displayName.substringBefore(" "),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = inboxSearch,
                onValueChange = { inboxSearch = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search conversations") },
                placeholder = { Text("Search Messenger conversations...") },
                singleLine = true,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        when (conversationsState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> item { Text(conversationsState.message, color = MaterialTheme.colorScheme.error) }
            is UiState.Success -> {
                if (filteredConvs.isEmpty()) {
                    item {
                        EmptyLiteraryState(
                            title = if (inboxSearch.isBlank()) "Messenger is Ready" else "No Matching Chats",
                            subtitle = "Tap any active friend above or tap Chat to message a fellow poet.",
                            actionLabel = "Message a Friend or Writer",
                            onAction = { showNewChatPicker = true }
                        )
                    }
                } else {
                    items(filteredConvs, key = { it.id }) { conv ->
                        val otherUid = conv.participantIds.firstOrNull { it != currentUserId }.orEmpty()
                        val otherWriter = writersById[otherUid] ?: writers.firstOrNull { it.userId == otherUid }
                        val otherName = otherWriter?.displayName ?: conv.participantNames[otherUid] ?: "Writer"
                        val isOtherOnline = otherUid in onlineWriterIds || (otherWriter?.isCurrentlyOnline() == true)
                        val isUnread = currentUserId in conv.unreadBy
                        val isOtherTyping = otherUid in conv.typingBy
                        val timeText = conv.updatedAt.relativeTimeLabel()

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectConversation(conv) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isUnread) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (isUnread) LavenderAccent.copy(alpha = 0.5f)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                WriterAvatar(
                                    displayName = otherName,
                                    avatarKey = otherWriter?.avatarKey ?: "quill_navy",
                                    avatarData = otherWriter?.avatarData,
                                    sizeDp = 46,
                                    isOnline = isOtherOnline
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = otherName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = if (isUnread) FontWeight.Bold else FontWeight.Medium,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isOtherOnline) "Active now" else timeText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isOtherOnline) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = when {
                                                isOtherTyping -> "Typing..."
                                                conv.lastMessageText.isNotBlank() -> conv.lastMessageText
                                                else -> "Tap to start chatting..."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (isUnread) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (isOtherTyping) LavenderAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (isUnread) {
                                            Spacer(Modifier.width(6.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(9.dp)
                                                    .clip(CircleShape)
                                                    .background(LavenderAccent)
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
    }

    if (showNewChatPicker) {
        val candidates = remember(writers, friendIds, onlineWriterIds, currentUserId) {
            writers
                .filter { it.userId != currentUserId }
                .sortedWith(
                    compareByDescending<UserProfile> { it.userId in friendIds }
                        .thenByDescending { it.userId in onlineWriterIds || it.isCurrentlyOnline() }
                        .thenByDescending { it.points }
                )
        }
        AlertDialog(
            onDismissRequest = { showNewChatPicker = false },
            title = { Text("Start a Messenger Chat") },
            text = {
                if (candidates.isEmpty()) {
                    Text("No other public writers available yet.")
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(candidates, key = { it.userId }) { writer ->
                            val isWriterOnline = writer.userId in onlineWriterIds || writer.isCurrentlyOnline()
                            val isFriend = writer.userId in friendIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        showNewChatPicker = false
                                        onStartChatWith(writer)
                                    }
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                WriterAvatar(
                                    displayName = writer.displayName,
                                    avatarKey = writer.avatarKey,
                                    avatarData = writer.avatarData,
                                    sizeDp = 38,
                                    isOnline = isWriterOnline
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isFriend) "${writer.displayName} • Friend" else writer.displayName,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    val sub = buildString {
                                        append("@${writer.username} • ${writer.lastSeenLabel()}")
                                        if (writer.activityStatus.isNotBlank()) {
                                            append(" • ${writer.activityStatus}")
                                        }
                                    }
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isWriterOnline) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showNewChatPicker = false }) { Text("Close") } }
        )
    }
}
