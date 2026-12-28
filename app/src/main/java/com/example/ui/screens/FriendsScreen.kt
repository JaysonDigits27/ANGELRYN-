package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.APP_SHARE_URL
import com.example.data.APP_TAGLINE
import com.example.data.FriendRequest
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.isCurrentlyOnline
import com.example.data.lastSeenLabel
import com.example.data.relativeTimeLabel
import com.example.ui.components.WriterAvatar
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LavenderAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FriendsScreen(
    currentUserId: String,
    writersState: UiState<List<UserProfile>>,
    friendIds: Set<String>,
    incomingRequests: List<FriendRequest>,
    sentRequests: List<FriendRequest>,
    onlineWriterIds: Set<String>,
    blockedUserIds: List<String>,
    onSendFriendRequest: (UserProfile) -> Unit,
    onAcceptFriendRequest: (FriendRequest) -> Unit,
    onDeclineFriendRequest: (FriendRequest) -> Unit,
    onCancelFriendRequest: (String) -> Unit,
    onUnfriend: (UserProfile) -> Unit,
    onMessageWriter: (UserProfile) -> Unit,
    onAuthorClick: (String) -> Unit,
    unseenIncomingCount: Int = incomingRequests.size,
    onMarkRequestsSeen: () -> Unit = {},
    writersByIdOverride: Map<String, UserProfile> = emptyMap(),
    isRefreshing: Boolean = false,
    syncError: String? = null,
    onRefresh: () -> Unit = {}
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var onlineOnly by remember { mutableStateOf(false) }
    var activeTab by remember {
        mutableStateOf(if (unseenIncomingCount > 0) "Requests" else "Friends")
    }
    var unfriendTarget by remember { mutableStateOf<UserProfile?>(null) }

    androidx.compose.runtime.LaunchedEffect(activeTab, incomingRequests.size) {
        if (activeTab == "Requests" && incomingRequests.isNotEmpty()) {
            onMarkRequestsSeen()
        }
    }

    val uniqueIncoming = remember(incomingRequests) { incomingRequests.distinctBy { it.id } }
    val uniqueSent = remember(sentRequests) { sentRequests.distinctBy { it.id } }

    val writers = remember(writersState, blockedUserIds, currentUserId) {
        ((writersState as? UiState.Success)?.data ?: emptyList())
            .filter { it.userId != currentUserId && it.userId !in blockedUserIds }
            .distinctBy { it.userId }
    }
    val writersById = remember(writers, writersByIdOverride) {
        buildMap {
            writersByIdOverride.forEach { (id, profile) -> put(id, profile) }
            writers.forEach { put(it.userId, it) }
        }
    }

    val connectedFriends = remember(friendIds, writersById, blockedUserIds, currentUserId) {
        friendIds
            .asSequence()
            .filter { it.isNotBlank() && it != currentUserId && it !in blockedUserIds }
            .map { uid ->
                writersById[uid] ?: UserProfile(
                    id = uid,
                    userId = uid,
                    username = "friend",
                    displayName = "ANGELRYN Friend",
                    avatarKey = "quill_navy",
                    publicAccount = false
                )
            }
            .toList()
    }

    val q = search.trim().lowercase()
    val filteredFriends = remember(connectedFriends, onlineWriterIds, q, onlineOnly) {
        connectedFriends
            .filter { !onlineOnly || (it.userId in onlineWriterIds || it.isCurrentlyOnline()) }
            .filter {
                q.isEmpty() || it.displayName.lowercase().contains(q) ||
                    it.username.lowercase().contains(q) ||
                    it.favoriteCategory.lowercase().contains(q)
            }
            .sortedWith(
                compareByDescending<UserProfile> { it.userId in onlineWriterIds || it.isCurrentlyOnline() }
                    .thenByDescending { it.points }
                    .thenBy { it.displayName.lowercase() }
            )
    }
    val onlineFriends = remember(connectedFriends, onlineWriterIds) {
        connectedFriends.filter { it.userId in onlineWriterIds || it.isCurrentlyOnline() }
    }

    val discoverCandidates = remember(writers, onlineWriterIds, q) {
        writers
            .filter {
                q.isEmpty() || it.displayName.lowercase().contains(q) ||
                    it.username.lowercase().contains(q) ||
                    it.favoriteCategory.lowercase().contains(q)
            }
            .sortedWith(
                compareByDescending<UserProfile> { it.userId in onlineWriterIds || it.isCurrentlyOnline() }
                    .thenByDescending { it.points }
            )
    }

    val filteredIncoming = remember(uniqueIncoming, q) {
        if (q.isEmpty()) uniqueIncoming
        else uniqueIncoming.filter {
            it.fromName.lowercase().contains(q) || it.fromUsername.lowercase().contains(q)
        }
    }
    val filteredSent = remember(uniqueSent, q) {
        if (q.isEmpty()) uniqueSent
        else uniqueSent.filter {
            it.toName.lowercase().contains(q) || it.toUsername.lowercase().contains(q)
        }
    }

    val outgoingMap = remember(uniqueSent) { uniqueSent.associateBy { it.toUserId } }
    val incomingMap = remember(uniqueIncoming) { uniqueIncoming.associateBy { it.fromUserId } }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize()
    ) {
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
                        Text("Friends & Circles", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "${filteredFriends.size} friends • ${uniqueIncoming.size} pending requests",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onRefresh,
                            enabled = !isRefreshing,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("friends_refresh_button")
                        ) {
                            if (isRefreshing) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Refresh, contentDescription = "Refresh friends")
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Join me on ANGELRYN — \"$APP_TAGLINE\" Share poems, quote cards, books, and chat with writers: $APP_SHARE_URL"
                                    )
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Invite Friends to ANGELRYN"))
                            },
                            modifier = Modifier.testTag("invite_friends_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Invite")
                        }
                    }
                }
            }

            if (!syncError.isNullOrBlank()) {
                item {
                    ErrorLiteraryCard(
                        message = syncError,
                        onRetry = onRefresh
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search friends") },
                    placeholder = { Text("Search friends, @username, or genre...") },
                    singleLine = true,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("friends_search_input")
                )
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = activeTab == "Friends",
                        onClick = { activeTab = "Friends" },
                        label = { Text("My Friends (${friendIds.size})") },
                        modifier = Modifier.testTag("friends_tab_my")
                    )
                    FilterChip(
                        selected = activeTab == "Requests",
                        onClick = {
                            activeTab = "Requests"
                            onMarkRequestsSeen()
                        },
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    if (uniqueIncoming.isNotEmpty()) "Requests (${uniqueIncoming.size})"
                                    else "Requests"
                                )
                                if (unseenIncomingCount > 0) {
                                    Spacer(Modifier.width(6.dp))
                                    Badge { Text("$unseenIncomingCount") }
                                }
                            }
                        },
                        modifier = Modifier.testTag("friends_tab_requests")
                    )
                    val addableCount = writers.count { it.userId !in friendIds }
                    FilterChip(
                        selected = activeTab == "Find",
                        onClick = { activeTab = "Find" },
                        label = { Text(if (addableCount > 0) "Add Friends ($addableCount)" else "Add Friends") },
                        modifier = Modifier.testTag("friends_tab_find")
                    )
                }
            }

            when (activeTab) {
                "Requests" -> {
                    if (filteredIncoming.isEmpty() && filteredSent.isEmpty()) {
                        item {
                            EmptyLiteraryState(
                                title = if (q.isNotEmpty()) "No Matching Requests" else "No Pending Friend Requests",
                                subtitle = if (q.isNotEmpty()) {
                                    "Try another name or clear your search filter."
                                } else {
                                    "Browse writers in \"Add Friends\" to connect and start chatting in Chat Sya Ohh."
                                },
                                actionLabel = if (q.isNotEmpty()) "Clear Search" else "Find Friends",
                                onAction = {
                                    if (q.isNotEmpty()) search = "" else activeTab = "Find"
                                }
                            )
                        }
                    } else {
                        if (filteredIncoming.isNotEmpty()) {
                            item {
                                Text("Incoming Requests", style = MaterialTheme.typography.titleMedium)
                            }
                            items(filteredIncoming, key = { "in_${it.id}" }) { req ->
                            val senderProfile = writersById[req.fromUserId]
                            val isOnline = req.fromUserId in onlineWriterIds || (senderProfile?.isCurrentlyOnline() == true)
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, LavenderAccent.copy(alpha = 0.45f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.clickable { onAuthorClick(req.fromUserId) }
                                    ) {
                                        WriterAvatar(
                                            displayName = req.fromName,
                                            avatarKey = req.fromAvatarKey,
                                            avatarData = senderProfile?.avatarData,
                                            sizeDp = 46,
                                            isOnline = isOnline
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(req.fromName, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                text = "@${req.fromUsername} • ${req.createdAt.relativeTimeLabel()}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onAcceptFriendRequest(req) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.Check, null, Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Accept")
                                        }
                                        OutlinedButton(
                                            onClick = { onDeclineFriendRequest(req) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.Close, null, Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Decline")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (filteredSent.isNotEmpty()) {
                        item {
                            Text("Sent Requests", style = MaterialTheme.typography.titleMedium)
                        }
                        items(filteredSent, key = { "out_${it.id}" }) { req ->
                            val targetProfile = writersById[req.toUserId]
                            Card(shape = RoundedCornerShape(16.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    WriterAvatar(
                                        displayName = req.toName,
                                        avatarKey = req.toAvatarKey,
                                        avatarData = targetProfile?.avatarData,
                                        sizeDp = 42,
                                        isOnline = req.toUserId in onlineWriterIds
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(req.toName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "Pending • sent ${req.createdAt.relativeTimeLabel()}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    TextButton(onClick = { onCancelFriendRequest(req.id) }) {
                                        Text("Cancel")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "Friends" -> {
                if (onlineFriends.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Online Friends (${onlineFriends.size})", style = MaterialTheme.typography.titleSmall)
                                FilterChip(
                                    selected = onlineOnly,
                                    onClick = { onlineOnly = !onlineOnly },
                                    label = { Text(if (onlineOnly) "Online Only ✓" else "Show Online") }
                                )
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(onlineFriends, key = { "on_fr_${it.userId}" }) { friend ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .width(68.dp)
                                            .clickable { onMessageWriter(friend) }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .border(2.dp, EmeraldSuccess, CircleShape)
                                                .padding(3.dp)
                                        ) {
                                            WriterAvatar(
                                                displayName = friend.displayName,
                                                avatarKey = friend.avatarKey,
                                                avatarData = friend.avatarData,
                                                sizeDp = 46,
                                                isOnline = true
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = friend.displayName.substringBefore(" "),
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
                if (filteredFriends.isEmpty()) {
                    item {
                        EmptyLiteraryState(
                            title = if (search.isBlank() && !onlineOnly) "No Friends Connected Yet" else "No Matching Friends",
                            subtitle = "Add fellow poets and readers as friends to see when they're online and message directly.",
                            actionLabel = if (onlineOnly) "Show All Friends" else "Add Friends",
                            onAction = {
                                if (onlineOnly) onlineOnly = false else activeTab = "Find"
                            }
                        )
                    }
                } else {
                    items(filteredFriends, key = { "fr_${it.userId}" }) { friend ->
                        val isOnline = friend.userId in onlineWriterIds || friend.isCurrentlyOnline()
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onAuthorClick(friend.userId) },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isOnline) EmeraldSuccess.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                WriterAvatar(
                                    displayName = friend.displayName,
                                    avatarKey = friend.avatarKey,
                                    avatarData = friend.avatarData,
                                    sizeDp = 48,
                                    isOnline = isOnline
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(friend.displayName, style = MaterialTheme.typography.titleMedium)
                                    val sub = buildString {
                                        append(friend.lastSeenLabel())
                                        if (friend.activityStatus.isNotBlank()) append(" • ${friend.activityStatus}")
                                    }
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isOnline) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onMessageWriter(friend) }) {
                                    Icon(Icons.Default.ChatBubbleOutline, contentDescription = "Message ${friend.displayName}")
                                }
                                IconButton(onClick = { unfriendTarget = friend }) {
                                    Icon(Icons.Default.PersonRemove, contentDescription = "Unfriend ${friend.displayName}")
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                when (writersState) {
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
                                message = writersState.message,
                                onRetry = onRefresh
                            )
                        }
                    }
                    is UiState.Success -> {
                        if (discoverCandidates.isEmpty()) {
                            item {
                                EmptyLiteraryState(
                                    title = "No Writers Found",
                                    subtitle = "Try another name, handle, or poetry category, or pull down to refresh.",
                                    actionLabel = if (q.isNotEmpty()) "Clear Search" else "Refresh",
                                    onAction = {
                                        if (q.isNotEmpty()) search = "" else onRefresh()
                                    }
                                )
                            }
                        } else {
                            items(discoverCandidates, key = { "find_${it.userId}" }) { writer ->
                        val isOnline = writer.userId in onlineWriterIds || writer.isCurrentlyOnline()
                        val isFriend = writer.userId in friendIds
                        val outgoingReq = outgoingMap[writer.userId]
                        val incomingReq = incomingMap[writer.userId]

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onAuthorClick(writer.userId) },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                WriterAvatar(
                                    displayName = writer.displayName,
                                    avatarKey = writer.avatarKey,
                                    avatarData = writer.avatarData,
                                    sizeDp = 46,
                                    isOnline = isOnline
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(writer.displayName, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "@${writer.username} • ${writer.favoriteCategory}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isOnline || writer.activityStatus.isNotBlank()) {
                                        Text(
                                            text = if (writer.activityStatus.isNotBlank()) writer.activityStatus else "Active now",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isOnline) EmeraldSuccess else LavenderAccent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                when {
                                    isFriend -> {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = EmeraldSuccess.copy(alpha = 0.14f)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Default.Check, null, tint = EmeraldSuccess, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Friends", style = MaterialTheme.typography.labelMedium, color = EmeraldSuccess)
                                            }
                                        }
                                    }
                                    incomingReq != null -> {
                                        Button(onClick = { onAcceptFriendRequest(incomingReq) }) {
                                            Text("Accept")
                                        }
                                    }
                                    outgoingReq != null -> {
                                        OutlinedButton(onClick = { onCancelFriendRequest(outgoingReq.id) }) {
                                            Text("Pending")
                                        }
                                    }
                                    else -> {
                                        Button(onClick = { onSendFriendRequest(writer) }) {
                                            Icon(Icons.Default.PersonAdd, null, Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Add")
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
        }
    }
    }

    unfriendTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { unfriendTarget = null },
            title = { Text("Remove Friend") },
            text = { Text("Remove ${target.displayName} from your friends list?") },
            confirmButton = {
                Button(onClick = {
                    onUnfriend(target)
                    unfriendTarget = null
                }) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { unfriendTarget = null }) { Text("Cancel") }
            }
        )
    }
}
