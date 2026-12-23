package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.GroupWork
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.APP_SHARE_URL
import com.example.data.APP_TAGLINE
import com.example.data.Book
import com.example.data.Conversation
import com.example.data.Post
import com.example.data.PostType
import com.example.data.UserProfile
import com.example.data.VerifiedBadgeTier
import com.example.data.badgeTier
import com.example.ui.components.VerifiedBadgeIcon
import com.example.ui.components.WriterAvatar
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.RosePoetry
import kotlin.random.Random

/**
 * Keeps newly authored posts (last 2 minutes) anchored on top while rotating/shuffling
 * remaining posts whenever [seed] increments so refreshing always presents a fresh mix.
 */
fun rotateAndShufflePosts(posts: List<Post>, seed: Int): List<Post> {
    if (seed <= 0 || posts.size <= 1) return posts
    val nowSec = System.currentTimeMillis() / 1000L
    val fresh = posts.filter { (nowSec - (it.createdAt?.seconds ?: 0L)) in 0L..120L }
    val rest = posts.filterNot { (nowSec - (it.createdAt?.seconds ?: 0L)) in 0L..120L }
    if (rest.size <= 1) return posts
    val prevTopId = if (seed == 1) rest.first().id else rest.shuffled(Random((seed - 1) * 7919 + rest.size)).first().id
    val shuffled = rest.shuffled(Random(seed * 7919 + rest.size))
    val varied = if (shuffled.first().id == prevTopId && shuffled.size > 1) {
        shuffled.drop(1) + shuffled.first()
    } else {
        shuffled
    }
    return fresh + varied
}

@Composable
fun GlobalSearchDialog(
    currentUserId: String,
    writers: List<UserProfile>,
    posts: List<Post>,
    books: List<Book>,
    groups: List<Conversation>,
    followingIds: Set<String>,
    friendIds: Set<String>,
    pendingOutgoingIds: Set<String>,
    blockedUserIds: List<String>,
    onlineWriterIds: Set<String>,
    onDismiss: () -> Unit,
    onAuthorClick: (String) -> Unit,
    onFollowClick: (UserProfile) -> Unit,
    onAddFriend: (UserProfile) -> Unit,
    onMessageWriter: (UserProfile) -> Unit,
    onOpenBook: (Book) -> Unit,
    onOpenGroup: (Conversation) -> Unit,
    onOpenReel: () -> Unit,
    onBadgeClick: (VerifiedBadgeTier, UserProfile) -> Unit,
    voicePosts: List<com.example.data.VoicePost> = emptyList(),
    events: List<com.example.data.LiteraryEvent> = emptyList(),
    onOpenVoice: () -> Unit = {},
    onOpenEvents: () -> Unit = {},
    wilmaUiState: com.example.data.WilmaSearchUiState = com.example.data.WilmaSearchUiState.Idle,
    onAskWilma: (query: String, catalogSummary: String) -> Unit = { _, _ -> },
    onDismissWilma: () -> Unit = {},
    onOpenAngelAi: () -> Unit = {},
    onOpenMerlitaPyramid: () -> Unit = {}
) {
    var query by remember { mutableStateOf("") }
    var activeScope by remember { mutableStateOf("All") }
    var readingPost by remember { mutableStateOf<Post?>(null) }

    val q = query.trim().lowercase()

    val matchingWriters = remember(writers, blockedUserIds, q) {
        writers
            .filter { it.userId !in blockedUserIds }
            .filter { w ->
                q.isEmpty() ||
                    w.displayName.lowercase().contains(q) ||
                    w.username.lowercase().contains(q) ||
                    w.nickname.lowercase().contains(q) ||
                    w.location.lowercase().contains(q) ||
                    w.favoriteCategory.lowercase().contains(q) ||
                    w.bio.lowercase().contains(q)
            }
            .sortedWith(
                compareByDescending<UserProfile> { it.userId in onlineWriterIds }
                    .thenByDescending { it.followersCount + it.points.toInt() }
            )
            .take(if (q.isEmpty()) 8 else 25)
    }

    val matchingPosts = remember(posts, blockedUserIds, q) {
        posts
            .filter { it.authorId !in blockedUserIds }
            .filter { p ->
                q.isEmpty() ||
                    p.title.lowercase().contains(q) ||
                    p.body.lowercase().contains(q) ||
                    p.authorName.lowercase().contains(q) ||
                    p.authorUsername.lowercase().contains(q) ||
                    p.category.lowercase().contains(q) ||
                    p.hashtags.any { it.lowercase().contains(q) }
            }
            .take(if (q.isEmpty()) 6 else 25)
    }

    val matchingBooks = remember(books, blockedUserIds, q) {
        books
            .filter { it.authorId !in blockedUserIds }
            .filter { b ->
                q.isEmpty() ||
                    b.title.lowercase().contains(q) ||
                    b.authorName.lowercase().contains(q) ||
                    b.synopsis.lowercase().contains(q) ||
                    b.category.lowercase().contains(q)
            }
            .take(if (q.isEmpty()) 4 else 15)
    }

    val matchingGroups = remember(groups, q) {
        groups
            .filter { it.conversationType == "GROUP" }
            .filter { g ->
                q.isEmpty() ||
                    g.groupName.lowercase().contains(q) ||
                    g.groupDescription.lowercase().contains(q) ||
                    g.inviteCode.lowercase().contains(q)
            }
            .take(if (q.isEmpty()) 4 else 15)
    }

    val matchingVideos = remember(matchingPosts) {
        matchingPosts.filter { it.postType == PostType.VIDEO.name || it.mediaType == "VIDEO" }
    }

    val trendingTags = remember(posts) {
        posts.flatMap { it.hashtags }
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(10)
            .map { it.key to it.value }
    }

    val matchingVoice = remember(voicePosts, q) {
        voicePosts.filter { v ->
            q.isEmpty() ||
                v.title.lowercase().contains(q) ||
                v.authorName.lowercase().contains(q) ||
                v.category.lowercase().contains(q)
        }.take(if (q.isEmpty()) 4 else 15)
    }

    val matchingEvents = remember(events, q) {
        events.filter { e ->
            q.isEmpty() ||
                e.title.lowercase().contains(q) ||
                e.eventType.lowercase().contains(q) ||
                e.organizerName.lowercase().contains(q)
        }.take(if (q.isEmpty()) 4 else 15)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Search Header Bar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close search")
                            }
                            OutlinedTextField(
                                value = query,
                                onValueChange = { query = it },
                                placeholder = { Text("Search name, poem, book, or type @ for AI...") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (query.isNotEmpty()) {
                                        IconButton(onClick = { query = "" }) {
                                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                                        }
                                    }
                                },
                                singleLine = true,
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                    imeAction = androidx.compose.ui.text.input.ImeAction.Search
                                ),
                                keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                                    onSearch = {
                                        if (com.example.data.hasWilmaMention(query)) {
                                            val summary = buildString {
                                                append("Writers: ").append(matchingWriters.take(5).joinToString { "${it.displayName} (@${it.username})" }).append("\n")
                                                append("Posts: ").append(matchingPosts.take(5).joinToString { "${it.title.ifBlank { it.body.take(30) }} by ${it.authorName}" }).append("\n")
                                                append("Books: ").append(matchingBooks.take(4).joinToString { "${it.title} by ${it.authorName}" }).append("\n")
                                                append("Groups: ").append(matchingGroups.take(4).joinToString { it.groupName }).append("\n")
                                                append("Voice: ").append(matchingVoice.take(3).joinToString { it.title }).append("\n")
                                                append("Events: ").append(matchingEvents.take(3).joinToString { it.title })
                                            }
                                            onAskWilma(query, summary)
                                        }
                                    }
                                ),
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("global_search_input")
                            )
                        }
                        if (com.example.data.detectAtMentionTrigger(query)) {
                            Spacer(Modifier.height(8.dp))
                            SearchAtAiDirectoryStrip(
                                onPickAngelAi = {
                                    onDismiss()
                                    onOpenAngelAi()
                                },
                                onPickMerlitaAi = {
                                    onDismiss()
                                    onOpenMerlitaPyramid()
                                },
                                onPickWilmaAi = {
                                    val cleanTopic = com.example.data.stripWilmaMention(query.replace(Regex("(?:^|\\s)@[a-zA-Z]*$"), " "))
                                    val summary = buildString {
                                        append("Writers: ").append(matchingWriters.take(5).joinToString { "${it.displayName} (@${it.username})" }).append("\n")
                                        append("Posts: ").append(matchingPosts.take(5).joinToString { "${it.title.ifBlank { it.body.take(30) }} by ${it.authorName}" }).append("\n")
                                        append("Books: ").append(matchingBooks.take(4).joinToString { "${it.title} by ${it.authorName}" }).append("\n")
                                        append("Groups: ").append(matchingGroups.take(4).joinToString { it.groupName }).append("\n")
                                        append("Voice: ").append(matchingVoice.take(3).joinToString { it.title }).append("\n")
                                        append("Events: ").append(matchingEvents.take(3).joinToString { it.title })
                                    }
                                    query = cleanTopic
                                    onAskWilma(cleanTopic, summary)
                                }
                            )
                        }
                        if (wilmaUiState !is com.example.data.WilmaSearchUiState.Idle) {
                            Spacer(Modifier.height(8.dp))
                            WilmaSearchHelperCard(
                                state = wilmaUiState,
                                onRetry = { retryQ ->
                                    val summary = buildString {
                                        append("Writers: ").append(matchingWriters.take(5).joinToString { "${it.displayName} (@${it.username})" }).append("\n")
                                        append("Posts: ").append(matchingPosts.take(5).joinToString { "${it.title.ifBlank { it.body.take(30) }} by ${it.authorName}" }).append("\n")
                                        append("Books: ").append(matchingBooks.take(4).joinToString { "${it.title} by ${it.authorName}" })
                                    }
                                    onAskWilma(retryQ, summary)
                                },
                                onDismiss = onDismissWilma
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("All", "People", "Posts", "Books", "Circles", "Videos", "Hashtags", "Voice", "Events").forEach { scope ->
                                FilterChip(
                                    selected = activeScope == scope,
                                    onClick = { activeScope = scope },
                                    label = { Text(scope, style = MaterialTheme.typography.labelMedium) }
                                )
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if ((activeScope == "All" || activeScope == "Hashtags") && trendingTags.isNotEmpty()) {
                        item(key = "gs_trending_tags") {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Trending Hashtags & Suggestions",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    trendingTags.forEach { (tag, count) ->
                                        FilterChip(
                                            selected = q == tag.lowercase(),
                                            onClick = { query = tag; activeScope = "Posts" },
                                            label = { Text("$tag ($count)") }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (activeScope == "Videos") {
                        item {
                            Text("Videos & Reels (${matchingVideos.size})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
                        }
                        if (matchingVideos.isEmpty()) {
                            item { Text("No video posts matched.", style = MaterialTheme.typography.bodySmall) }
                        } else {
                            items(matchingVideos, key = { "gs_vid_${it.id}" }) { vid ->
                                Card(
                                    modifier = Modifier.fillMaxWidth().clickable { onDismiss(); onOpenReel() },
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text(vid.title.ifBlank { "Literary Reel" }, style = MaterialTheme.typography.titleSmall)
                                        Text("by ${vid.authorName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                    if (activeScope == "Voice") {
                        item {
                            Text("ANGELRYN Voice (${matchingVoice.size})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
                        }
                        items(matchingVoice, key = { "gs_voice_${it.id}" }) { v ->
                            Card(
                                modifier = Modifier.fillMaxWidth().clickable { onDismiss(); onOpenVoice() },
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(v.title, style = MaterialTheme.typography.titleSmall)
                                    Text("${v.category} • by ${v.authorName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    if (activeScope == "Events") {
                        item {
                            Text("Literary Events (${matchingEvents.size})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
                        }
                        items(matchingEvents, key = { "gs_ev_${it.id}" }) { ev ->
                            Card(
                                modifier = Modifier.fillMaxWidth().clickable { onDismiss(); onOpenEvents() },
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(ev.title, style = MaterialTheme.typography.titleSmall)
                                    Text("${ev.eventType} • ${ev.dateLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    if (activeScope == "All" || activeScope == "People") {
                        item {
                            Text(
                                text = if (q.isEmpty()) "Writers & Friends (${matchingWriters.size})" else "People matching \"$query\" (${matchingWriters.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        if (matchingWriters.isEmpty()) {
                            item {
                                Text(
                                    text = "No writers matched your search.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(matchingWriters, key = { "gs_w_${it.userId}" }) { writer ->
                                val isMe = writer.userId == currentUserId
                                val isFollowing = writer.userId in followingIds
                                val isFriend = writer.userId in friendIds
                                val isPending = writer.userId in pendingOutgoingIds
                                val badge = writer.badgeTier()
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onDismiss()
                                            onAuthorClick(writer.userId)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        WriterAvatar(
                                            displayName = writer.displayName,
                                            avatarKey = writer.avatarKey,
                                            avatarData = writer.avatarData,
                                            sizeDp = 44,
                                            isOnline = writer.userId in onlineWriterIds
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = writer.displayName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                if (badge != VerifiedBadgeTier.NONE) {
                                                    Spacer(Modifier.width(4.dp))
                                                    VerifiedBadgeIcon(
                                                        tier = badge,
                                                        sizeDp = 14,
                                                        onClick = { onBadgeClick(badge, writer) }
                                                    )
                                                }
                                            }
                                            val subtitle = buildString {
                                                append("@${writer.username}")
                                                if (writer.nickname.isNotBlank()) append(" • ${writer.nickname}")
                                                if (writer.location.isNotBlank()) append(" • ${writer.location}")
                                            }
                                            Text(
                                                text = subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (!isMe) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = if (isFollowing) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .clickable { onFollowClick(writer) }
                                                ) {
                                                    Text(
                                                        text = if (isFollowing) "Following" else "Follow",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isFollowing) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimary,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                    )
                                                }
                                                if (!isFriend && !isPending) {
                                                    IconButton(
                                                        onClick = { onAddFriend(writer) },
                                                        modifier = Modifier.minimumInteractiveComponentSize()
                                                    ) {
                                                        Icon(Icons.Default.PersonAdd, contentDescription = "Add Friend", modifier = Modifier.size(18.dp))
                                                    }
                                                } else if (isFriend) {
                                                    IconButton(
                                                        onClick = {
                                                            onDismiss()
                                                            onMessageWriter(writer)
                                                        },
                                                        modifier = Modifier.minimumInteractiveComponentSize()
                                                    ) {
                                                        Icon(Icons.Default.ChatBubbleOutline, contentDescription = "Message", modifier = Modifier.size(18.dp))
                                                    }
                                                } else {
                                                    Icon(Icons.Default.Check, contentDescription = "Pending", tint = LavenderAccent, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (activeScope == "All" || activeScope == "Posts") {
                        item {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (q.isEmpty()) "Recent Posts & Verses (${matchingPosts.size})" else "Posts matching \"$query\" (${matchingPosts.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        if (matchingPosts.isEmpty()) {
                            item {
                                Text("No posts matched your search.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else {
                            items(matchingPosts, key = { "gs_p_${it.id}" }) { post ->
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (post.postType == PostType.VIDEO.name || post.mediaType == "VIDEO") {
                                                onDismiss()
                                                onOpenReel()
                                            } else {
                                                readingPost = post
                                            }
                                        }
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = "${post.category} • ${post.authorName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LavenderAccent
                                        )
                                        if (post.title.isNotBlank()) {
                                            Text(post.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Text(
                                            text = post.body,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (activeScope == "All" || activeScope == "Books") {
                        if (matchingBooks.isNotEmpty() || activeScope == "Books") {
                            item {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Books (${matchingBooks.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            if (matchingBooks.isEmpty()) {
                                item { Text("No books matched your search.", style = MaterialTheme.typography.bodySmall) }
                            } else {
                                items(matchingBooks, key = { "gs_b_${it.id}" }) { book ->
                                    Card(
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onDismiss()
                                                onOpenBook(book)
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = LiteraryGold)
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(book.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("by ${book.authorName} • ${book.chapterCount} ch", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (activeScope == "All" || activeScope == "Circles") {
                        if (matchingGroups.isNotEmpty() || activeScope == "Circles") {
                            item {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Literary Group Circles (${matchingGroups.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            if (matchingGroups.isEmpty()) {
                                item { Text("No group circles matched your search.", style = MaterialTheme.typography.bodySmall) }
                            } else {
                                items(matchingGroups, key = { "gs_g_${it.id}" }) { grp ->
                                    Card(
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onDismiss()
                                                onOpenGroup(grp)
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.Group, contentDescription = null, tint = LavenderAccent)
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(grp.groupName.ifBlank { "Community Circle" }, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("${grp.participantIds.size} members • Code ${grp.inviteCode}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

    readingPost?.let { p ->
        PoemReaderDialog(post = p, onDismiss = { readingPost = null })
    }
}

private data class HubTileItem(
    val label: String,
    val icon: ImageVector,
    val tint: Color? = null,
    val badgeCount: Int = 0,
    val testTagName: String = "",
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AngelrynHubBottomSheet(
    isAdmin: Boolean,
    pendingFriendRequestCount: Int,
    activeLiveCount: Int,
    onDismiss: () -> Unit,
    onOpenFriends: () -> Unit,
    onOpenLiveBattle: () -> Unit,
    onOpenVideos: () -> Unit,
    onOpenNgl: () -> Unit,
    onOpenQuoteStudio: () -> Unit,
    onOpenAiStudio: () -> Unit,
    onOpenQuiz: () -> Unit,
    onOpenChallenges: () -> Unit,
    onOpenVerification: () -> Unit,
    onOpenFounderStory: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onOpenVoice: () -> Unit = {},
    onOpenCollab: () -> Unit = {},
    onOpenEvents: () -> Unit = {},
    onOpenCollections: () -> Unit = {},
    onOpenAnalytics: () -> Unit = {},
    onOpenMemories: () -> Unit = {},
    onOpenCloseFriends: () -> Unit = {}
) {
    val context = LocalContext.current
    val items = remember(isAdmin, pendingFriendRequestCount, activeLiveCount) {
        buildList {
            add(HubTileItem("Voice", Icons.Default.GraphicEq, tint = LavenderAccent, testTagName = "hub_voice") { onDismiss(); onOpenVoice() })
            add(HubTileItem("Collab", Icons.Default.GroupWork, tint = DeepNavy, testTagName = "hub_collab") { onDismiss(); onOpenCollab() })
            add(HubTileItem("Events", Icons.Default.Event, tint = LiteraryGold, testTagName = "hub_events") { onDismiss(); onOpenEvents() })
            add(HubTileItem("Collections", Icons.Default.Folder, tint = LavenderAccent, testTagName = "hub_collections") { onDismiss(); onOpenCollections() })
            add(HubTileItem("Analytics", Icons.Default.BarChart, tint = EmeraldSuccess, testTagName = "hub_analytics") { onDismiss(); onOpenAnalytics() })
            add(HubTileItem("Memories", Icons.Default.History, tint = RosePoetry, testTagName = "hub_memories") { onDismiss(); onOpenMemories() })
            add(HubTileItem("Close Friends", Icons.Default.Star, tint = EmeraldSuccess, testTagName = "hub_close_friends") { onDismiss(); onOpenCloseFriends() })
            add(HubTileItem("Friends", Icons.Default.Group, badgeCount = pendingFriendRequestCount, testTagName = "hub_friends") { onDismiss(); onOpenFriends() })
            add(HubTileItem("Live PK", Icons.Default.LiveTv, tint = RosePoetry, badgeCount = activeLiveCount, testTagName = "hub_live") { onDismiss(); onOpenLiveBattle() })
            add(HubTileItem("Reels", Icons.Default.VideoLibrary, testTagName = "hub_reels") { onDismiss(); onOpenVideos() })
            add(HubTileItem("NGL Inbox", Icons.Default.MarkEmailUnread, tint = LavenderAccent, testTagName = "hub_ngl") { onDismiss(); onOpenNgl() })
            add(HubTileItem("Quote Studio", Icons.Default.FormatQuote) { onDismiss(); onOpenQuoteStudio() })
            add(HubTileItem("AI Angel", Icons.Default.AutoAwesome, tint = LavenderAccent) { onDismiss(); onOpenAiStudio() })
            add(HubTileItem("AI Quiz", Icons.Default.Quiz, testTagName = "hub_quiz") { onDismiss(); onOpenQuiz() })
            add(HubTileItem("Challenges", Icons.Default.EmojiEvents, tint = LiteraryGold) { onDismiss(); onOpenChallenges() })
            add(HubTileItem("Verify Badge", Icons.Default.Verified, tint = Color(0xFF0284C7)) { onDismiss(); onOpenVerification() })
            add(HubTileItem("Founder", Icons.Default.WorkspacePremium, tint = LiteraryGold) { onDismiss(); onOpenFounderStory() })
            if (isAdmin) {
                add(HubTileItem("Control Panel", Icons.Default.AdminPanelSettings, tint = LiteraryGold, testTagName = "hub_founder_panel") { onDismiss(); onOpenAdminPanel() })
            }
            add(
                HubTileItem("Share App", Icons.Default.Share, tint = EmeraldSuccess) {
                    onDismiss()
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "Join me on ANGELRYN — \"$APP_TAGLINE\" $APP_SHARE_URL")
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share ANGELRYN"))
                }
            )
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "ANGELRYN Spaces & Tools",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { item ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { item.onClick() }
                                    .then(if (item.testTagName.isNotEmpty()) Modifier.testTag(item.testTagName) else Modifier)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    BadgedBox(badge = {
                                        if (item.badgeCount > 0) {
                                            Badge { Text("${item.badgeCount}") }
                                        }
                                    }) {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = item.label,
                                            tint = item.tint ?: MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                        repeat(3 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}
