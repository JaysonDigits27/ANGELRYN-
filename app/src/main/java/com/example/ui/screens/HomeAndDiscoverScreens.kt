package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ACTIVITY_MOOD_PRESETS
import com.example.data.APP_SHARE_URL
import com.example.data.APP_TAGLINE
import com.example.data.AnnouncementItem
import com.example.data.Book
import com.example.data.Bookmark
import com.example.data.Challenge
import com.example.data.DEFAULT_POETRY_CATEGORIES
import com.example.data.Post
import com.example.data.PostType
import com.example.data.ReactionType
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.EditPostDialog
import com.example.ui.components.PostCard
import com.example.ui.components.QuoteCardVisual
import com.example.ui.components.WriterAvatar
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.LoraSerifFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RosePoetry

@Composable
fun HomeFeedScreen(
    currentUser: UserProfile?,
    postsState: UiState<List<Post>>,
    announcements: List<AnnouncementItem>,
    categories: List<String> = DEFAULT_POETRY_CATEGORIES,
    onlineWriters: List<UserProfile> = emptyList(),
    onlineWriterIds: Set<String> = emptySet(),
    writersById: Map<String, UserProfile> = emptyMap(),
    likedPosts: Map<String, String>,
    bookmarks: List<Bookmark>,
    followingIds: Set<String>,
    blockedUserIds: List<String>,
    activeLiveCount: Int = 0,
    onOpenComposer: (PostType) -> Unit,
    onOpenQuoteStudio: () -> Unit,
    onOpenVideos: () -> Unit,
    onOpenLiveBattle: () -> Unit = {},
    onOpenChallenges: () -> Unit,
    onOpenAiStudio: () -> Unit,
    onOpenFriends: () -> Unit = {},
    onOpenMessages: () -> Unit = {},
    onUpdateActivityMood: (String) -> Unit = {},
    onFollowWriter: (UserProfile) -> Unit = {},
    onCopyFeedback: () -> Unit = {},
    onAuthorClick: (String) -> Unit,
    onReact: (Post, ReactionType) -> Unit,
    onCommentClick: (Post) -> Unit,
    onBookmarkClick: (Post) -> Unit,
    onShareClick: (Post) -> Unit,
    onReportClick: (Post) -> Unit,
    onEditPost: (Post, String, String, String, List<String>) -> Unit = { _, _, _, _, _ -> },
    onDeletePost: (Post) -> Unit
) {
    val context = LocalContext.current
    var selectedFilter by remember { mutableStateOf("All") }
    var readingPost by remember { mutableStateOf<Post?>(null) }
    var editingPost by remember { mutableStateOf<Post?>(null) }
    var showMoodPicker by remember { mutableStateOf(false) }
    val filters = listOf("All", "Reels", "Photos", "Following", "Featured", "Poems", "Quotes", "Stories", "Book Recs")
    val currentUid = currentUser?.userId.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Live Online Writers Strip
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldSuccess)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Active Writers Online (${onlineWriters.size})",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        AssistChip(
                            onClick = { showMoodPicker = true },
                            leadingIcon = { Icon(Icons.Default.Mood, null, Modifier.size(16.dp)) },
                            label = {
                                Text(
                                    text = currentUser?.activityStatus?.takeIf { it.isNotBlank() } ?: "Set Mood",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }

                    if (onlineWriters.isEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "You are the first poet online right now — share a verse to welcome others!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(onlineWriters, key = { "online_${it.userId}" }) { writer ->
                                val isMe = writer.userId == currentUid
                                Column(
                                    modifier = Modifier
                                        .width(74.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            if (isMe) showMoodPicker = true else onAuthorClick(writer.userId)
                                        }
                                        .padding(vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    WriterAvatar(
                                        displayName = writer.displayName,
                                        avatarKey = writer.avatarKey,
                                        avatarData = writer.avatarData,
                                        sizeDp = 48,
                                        isOnline = true
                                    )
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Text(
                                        text = if (isMe) "You" else writer.displayName.substringBefore(" "),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                    if (writer.activityStatus.isNotBlank()) {
                                        Text(
                                            text = writer.activityStatus,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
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

        // Publisher Announcement Banner
        if (announcements.isNotEmpty()) {
            val topAnnouncement = announcements.first()
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.Campaign,
                            contentDescription = "Announcement",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = topAnnouncement.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = topAnnouncement.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "— ${topAnnouncement.authorName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }

        // Composer Quick Prompt Card (Facebook-style Literary Composer)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenComposer(PostType.POEM) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WriterAvatar(
                            displayName = currentUser?.displayName ?: "Poet",
                            avatarKey = currentUser?.avatarKey ?: "quill_navy",
                            avatarData = currentUser?.avatarData,
                            sizeDp = 42
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "What verse is resting on your heart today?",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AssistChip(
                            onClick = { onOpenComposer(PostType.POEM) },
                            leadingIcon = { Icon(Icons.Default.Create, null, Modifier.size(16.dp)) },
                            label = { Text("Write / Photo") },
                            modifier = Modifier.testTag("quick_write_poem")
                        )
                        AssistChip(
                            onClick = onOpenVideos,
                            leadingIcon = { Icon(Icons.Default.VideoLibrary, null, Modifier.size(16.dp)) },
                            label = { Text("Reels") },
                            modifier = Modifier.testTag("quick_reels_button")
                        )
                        AssistChip(
                            onClick = onOpenLiveBattle,
                            leadingIcon = { Icon(Icons.Default.LiveTv, null, Modifier.size(16.dp), tint = RosePoetry) },
                            label = { Text(if (activeLiveCount > 0) "Live PK ($activeLiveCount)" else "Live PK") },
                            modifier = Modifier.testTag("quick_live_pk_button")
                        )
                        AssistChip(
                            onClick = onOpenFriends,
                            leadingIcon = { Icon(Icons.Default.GroupAdd, null, Modifier.size(16.dp)) },
                            label = { Text("Friends") }
                        )
                        AssistChip(
                            onClick = onOpenMessages,
                            leadingIcon = { Icon(Icons.Default.MailOutline, null, Modifier.size(16.dp)) },
                            label = { Text("Messenger") }
                        )
                        AssistChip(
                            onClick = onOpenQuoteStudio,
                            leadingIcon = { Icon(Icons.Default.FormatQuote, null, Modifier.size(16.dp)) },
                            label = { Text("Quote Studio") }
                        )
                        AssistChip(
                            onClick = onOpenAiStudio,
                            leadingIcon = { Icon(Icons.Default.AutoAwesome, null, Modifier.size(16.dp)) },
                            label = { Text("AI Muse") }
                        )
                        AssistChip(
                            onClick = onOpenChallenges,
                            leadingIcon = { Icon(Icons.Default.EmojiEvents, null, Modifier.size(16.dp)) },
                            label = { Text("Challenges") }
                        )
                        AssistChip(
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Join me on ANGELRYN — \"$APP_TAGLINE\" Share poems, quote cards, books & chat: $APP_SHARE_URL"
                                    )
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share ANGELRYN"))
                            },
                            leadingIcon = { Icon(Icons.Default.Share, null, Modifier.size(16.dp)) },
                            label = { Text("Share App") }
                        )
                    }
                }
            }
        }

        // Feed Filter Pills
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filters.forEach { f ->
                    FilterChip(
                        selected = selectedFilter == f,
                        onClick = { selectedFilter = f },
                        label = { Text(f) }
                    )
                }
            }
        }

        when (postsState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                        Text(
                            text = postsState.message,
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
            is UiState.Success -> {
                val filtered = postsState.data.filter { post ->
                    if (post.authorId in blockedUserIds) return@filter false
                    when (selectedFilter) {
                        "Reels" -> post.postType == PostType.VIDEO.name || post.mediaType == "VIDEO"
                        "Photos" -> post.mediaType == "IMAGE"
                        "Following" -> post.authorId in followingIds || post.authorId == currentUid
                        "Featured" -> post.featured
                        "Poems" -> post.postType == PostType.POEM.name || post.postType == PostType.CHALLENGE_ENTRY.name
                        "Quotes" -> post.postType == PostType.QUOTE.name || post.postType == PostType.QUOTE_CARD.name
                        "Stories" -> post.postType == PostType.SHORT_STORY.name
                        "Book Recs" -> post.postType == PostType.BOOK_REC.name
                        else -> true
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        EmptyLiteraryState(
                            title = "Your Literary Feed Awaits",
                            subtitle = "Be the first to share an original poem, quote card, photo, or reel in this filter.",
                            actionLabel = "Publish First Piece",
                            onAction = { onOpenComposer(PostType.POEM) }
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { post ->
                        val authorProfile = writersById[post.authorId]
                        PostCard(
                            post = post,
                            currentUserId = currentUid,
                            userReaction = likedPosts[post.id],
                            isBookmarked = bookmarks.any { it.postId == post.id },
                            isFollowingAuthor = post.authorId in followingIds,
                            isAuthorOnline = post.authorId in onlineWriterIds,
                            authorAvatarData = authorProfile?.avatarData,
                            onAuthorClick = onAuthorClick,
                            onFollowAuthor = authorProfile?.let { target -> { onFollowWriter(target) } },
                            onCopyText = onCopyFeedback,
                            onReact = { r -> onReact(post, r) },
                            onCommentClick = { onCommentClick(post) },
                            onBookmarkClick = { onBookmarkClick(post) },
                            onShareClick = { onShareClick(post) },
                            onReportClick = { onReportClick(post) },
                            onEditClick = if (post.authorId == currentUid) ({ editingPost = post }) else null,
                            onDeleteClick = if (post.authorId == currentUid) ({ onDeletePost(post) }) else null,
                            onReadFullClick = { readingPost = post },
                            onWatchReelClick = if (post.postType == PostType.VIDEO.name || post.mediaType == "VIDEO") ({ onOpenVideos() }) else null
                        )
                    }
                }
            }
        }
    }

    readingPost?.let { post ->
        PoemReaderDialog(post = post, onDismiss = { readingPost = null })
    }

    editingPost?.let { post ->
        EditPostDialog(
            post = post,
            categories = categories,
            onDismiss = { editingPost = null },
            onSave = { title, body, cat, tags ->
                onEditPost(post, title, body, cat, tags)
                editingPost = null
            }
        )
    }

    if (showMoodPicker) {
        MoodStatusDialog(
            currentMood = currentUser?.activityStatus.orEmpty(),
            onDismiss = { showMoodPicker = false },
            onSelectMood = { mood ->
                onUpdateActivityMood(mood)
                showMoodPicker = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoodStatusDialog(
    currentMood: String,
    onDismiss: () -> Unit,
    onSelectMood: (String) -> Unit
) {
    var customMood by remember { mutableStateOf(currentMood) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set Your Live Writing Mood") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Let online poets know what you're writing or reading right now.",
                    style = MaterialTheme.typography.bodySmall
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ACTIVITY_MOOD_PRESETS.forEach { (value, label) ->
                        FilterChip(
                            selected = customMood == value,
                            onClick = { onSelectMood(value) },
                            label = { Text(label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = customMood,
                    onValueChange = { if (it.length <= 60) customMood = it },
                    label = { Text("Custom status (max 60 chars)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSelectMood(customMood.trim()) }) {
                Text("Save Mood")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiscoverScreen(
    currentUser: UserProfile?,
    postsState: UiState<List<Post>>,
    writersState: UiState<List<UserProfile>>,
    booksState: UiState<List<Book>>,
    challengesState: UiState<List<Challenge>>,
    trendingHashtags: List<Pair<String, Int>>,
    followingIds: Set<String>,
    blockedUserIds: List<String> = emptyList(),
    friendIds: Set<String> = emptySet(),
    pendingOutgoingIds: Set<String> = emptySet(),
    incomingRequestIds: Set<String> = emptySet(),
    onlineWriters: List<UserProfile> = emptyList(),
    onlineWriterIds: Set<String> = emptySet(),
    onFollowClick: (UserProfile) -> Unit,
    onAddFriend: (UserProfile) -> Unit = {},
    onOpenFriends: () -> Unit = {},
    onMessageWriter: (UserProfile) -> Unit = {},
    onAuthorClick: (String) -> Unit,
    onBookClick: (Book) -> Unit,
    onOpenChallenges: () -> Unit,
    onOpenQuoteStudio: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedTag by remember { mutableStateOf<String?>(null) }
    var onlineWritersOnly by remember { mutableStateOf(false) }
    var readingPost by remember { mutableStateOf<Post?>(null) }

    val posts = remember(postsState, blockedUserIds) {
        ((postsState as? UiState.Success)?.data ?: emptyList())
            .filter { it.authorId !in blockedUserIds }
    }
    val writers = remember(writersState, blockedUserIds) {
        ((writersState as? UiState.Success)?.data ?: emptyList())
            .filter { it.userId !in blockedUserIds }
    }
    val books = remember(booksState, blockedUserIds) {
        ((booksState as? UiState.Success)?.data ?: emptyList())
            .filter { it.authorId !in blockedUserIds }
    }
    val challenges = (challengesState as? UiState.Success)?.data ?: emptyList()

    val favoriteCat = currentUser?.favoriteCategory ?: "Filipino Poetry"

    val matchingPosts = remember(posts, searchQuery, selectedTag) {
        posts.filter { p ->
            val q = searchQuery.trim().lowercase()
            val matchesQ = q.isEmpty() ||
                p.title.lowercase().contains(q) ||
                p.body.lowercase().contains(q) ||
                p.authorName.lowercase().contains(q) ||
                p.category.lowercase().contains(q)
            val matchesTag = selectedTag == null || selectedTag in p.hashtags
            matchesQ && matchesTag
        }
    }

    val trendingPosts = remember(matchingPosts) {
        matchingPosts.sortedByDescending { it.likesCount + it.commentsCount * 2 }.take(6)
    }
    val recommendedPosts = remember(matchingPosts, favoriteCat) {
        matchingPosts.filter { it.category.equals(favoriteCat, ignoreCase = true) }.ifEmpty { matchingPosts }.take(5)
    }
    val quotes = remember(matchingPosts) {
        matchingPosts.filter { it.postType == PostType.QUOTE.name || it.postType == PostType.QUOTE_CARD.name }.take(6)
    }
    val popularWriters = remember(writers, onlineWritersOnly, onlineWriterIds, searchQuery) {
        val q = searchQuery.trim().lowercase()
        writers
            .filter { w ->
                (!onlineWritersOnly || w.userId in onlineWriterIds) &&
                    (q.isEmpty() || w.displayName.lowercase().contains(q) || w.username.lowercase().contains(q) || w.favoriteCategory.lowercase().contains(q))
            }
            .sortedWith(
                compareByDescending<UserProfile> { it.userId in onlineWriterIds }
                    .thenByDescending { it.followersCount + it.likesReceivedCount }
            )
            .take(12)
    }
    val newAuthors = remember(writers) { writers.sortedByDescending { it.createdAt?.seconds ?: 0L }.take(6) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                placeholder = { Text("Search poems, writers, hashtags, or genres...") },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("discover_search_input")
            )
        }

        // Personalized Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(DeepNavy, Color(0xFF2B225A))))
                    .padding(18.dp)
            ) {
                Column {
                    Text(
                        text = "Curated for your muse • $favoriteCat",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFD5C8FF)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Discover Voices Across the Archipelago",
                        style = MaterialTheme.typography.headlineSmall,
                        color = PureWhite
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = onOpenQuoteStudio) {
                            Text("Create Quote Card")
                        }
                        OutlinedButton(onClick = onOpenChallenges) {
                            Text("Join Challenges", color = PureWhite)
                        }
                    }
                }
            }
        }

        // Trending Hashtags
        if (trendingHashtags.isNotEmpty()) {
            item {
                Text("Trending Hashtags", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    trendingHashtags.forEach { (tag, count) ->
                        FilterChip(
                            selected = selectedTag == tag,
                            onClick = { selectedTag = if (selectedTag == tag) null else tag },
                            label = { Text("$tag ($count)") }
                        )
                    }
                }
            }
        }

        // Popular & Online Writers
        if (writers.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Community Writers", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "${onlineWriters.size} online now • ${writers.size} public poets",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldSuccess
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        FilterChip(
                            selected = onlineWritersOnly,
                            onClick = { onlineWritersOnly = !onlineWritersOnly },
                            label = { Text("Online") }
                        )
                        TextButton(onClick = onOpenFriends) {
                            Text("Friends Hub")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (popularWriters.isEmpty()) {
                    Text(
                        text = "No online writers match right now.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(popularWriters, key = { it.userId }) { writer ->
                            val isMe = writer.userId == currentUser?.userId
                            val isFollowing = writer.userId in followingIds
                            val isFriend = writer.userId in friendIds
                            val isPending = writer.userId in pendingOutgoingIds
                            val hasIncoming = writer.userId in incomingRequestIds
                            val isOnline = writer.userId in onlineWriterIds
                            Card(
                                modifier = Modifier
                                    .width(200.dp)
                                    .clickable { onAuthorClick(writer.userId) },
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(
                                    1.dp,
                                    if (isOnline) EmeraldSuccess.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    WriterAvatar(
                                        displayName = writer.displayName,
                                        avatarKey = writer.avatarKey,
                                        avatarData = writer.avatarData,
                                        sizeDp = 52,
                                        isOnline = isOnline
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = writer.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isOnline && writer.activityStatus.isNotBlank()) writer.activityStatus else writer.favoriteCategory,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isOnline) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${writer.followersCount} followers",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    if (!isMe) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            OutlinedButton(
                                                onClick = { onFollowClick(writer) },
                                                modifier = Modifier.weight(1f),
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                                            ) {
                                                Text(if (isFollowing) "Following" else "Follow", maxLines = 1)
                                            }
                                            IconButton(onClick = { onMessageWriter(writer) }) {
                                                Icon(
                                                    imageVector = Icons.Default.ChatBubbleOutline,
                                                    contentDescription = "Message ${writer.displayName}"
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Button(
                                            onClick = {
                                                if (hasIncoming) onOpenFriends()
                                                else if (!isFriend && !isPending) onAddFriend(writer)
                                                else onOpenFriends()
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isFriend) Icons.Default.Check else Icons.Default.PersonAdd,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                when {
                                                    isFriend -> "Friends"
                                                    hasIncoming -> "Accept"
                                                    isPending -> "Pending"
                                                    else -> "Add Friend"
                                                },
                                                maxLines = 1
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

        // New Authors
        if (newAuthors.isNotEmpty()) {
            item {
                Text("New Authors to Welcome", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    newAuthors.forEach { writer ->
                        AssistChip(
                            onClick = { onAuthorClick(writer.userId) },
                            label = { Text("${writer.displayName} (@${writer.username})") }
                        )
                    }
                }
            }
        }

        // Pinterest-Style Quotes & Trending Poems Grid
        if (quotes.isNotEmpty()) {
            item {
                Text("Most-Loved Quotes", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(quotes, key = { it.id }) { q ->
                        Box(
                            modifier = Modifier
                                .width(260.dp)
                                .clickable { readingPost = q }
                        ) {
                            QuoteCardVisual(
                                quoteText = q.body.take(160),
                                authorName = q.authorName,
                                backgroundKey = q.quoteBackground,
                                fontStyleKey = q.quoteFontStyle
                            )
                        }
                    }
                }
            }
        }

        // Featured & Recommended Books
        if (books.isNotEmpty()) {
            item {
                Text("Featured Books", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(books.sortedByDescending { it.featured }.take(8), key = { it.id }) { book ->
                        BookMiniCard(book = book, onClick = { onBookClick(book) })
                    }
                }
            }
        }

        // Trending Poems
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.TrendingUp, contentDescription = null, tint = LavenderAccent)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Trending & Recommended Poetry", style = MaterialTheme.typography.titleLarge)
            }
        }

        if (trendingPosts.isEmpty() && recommendedPosts.isEmpty()) {
            item {
                EmptyLiteraryState(
                    title = "No matching verses yet",
                    subtitle = "Try another keyword or publish a poem to inspire the Discover board."
                )
            }
        } else {
            items((trendingPosts + recommendedPosts).distinctBy { it.id }, key = { "disc_${it.id}" }) { post ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { readingPost = post },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(post.category, style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
                            Text("❤️ ${post.likesCount}", style = MaterialTheme.typography.labelMedium)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(post.title.ifBlank { post.postType }, style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = post.body,
                            fontFamily = LoraSerifFamily,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("by ${post.authorName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Popular Challenges
        if (challenges.isNotEmpty()) {
            item {
                Text("Popular Challenges", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(8.dp))
                challenges.take(3).forEach { ch ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable { onOpenChallenges() },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ch.title, style = MaterialTheme.typography.titleSmall)
                                Text(ch.promptText, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            Text("${ch.entriesCount} entries", style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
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

@Composable
fun BookMiniCard(book: Book, onClick: () -> Unit) {
    val coverRes = when (book.coverKey) {
        "tahanan" -> R.drawable.img_book_cover_tahanan
        "botanical" -> R.drawable.img_quote_canvas_botanical
        "hero" -> R.drawable.img_hero_literary_banner
        else -> R.drawable.img_book_cover_moonlight
    }
    Card(
        modifier = Modifier
            .width(154.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    ) {
        Column {
            AsyncImage(
                model = coverRes,
                contentDescription = book.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
            )
            Column(modifier = Modifier.padding(10.dp)) {
                Text(book.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(book.authorName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                Text("★ ${"%.1f".format(book.averageRating)} • ${book.chapterCount} ch", style = MaterialTheme.typography.labelMedium, color = LiteraryGold)
            }
        }
    }
}

@Composable
fun PoemReaderDialog(post: Post, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(post.category, style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
                Text(post.title.ifBlank { "Untitled Verse" }, style = MaterialTheme.typography.headlineSmall)
                Text("by ${post.authorName} (@${post.authorUsername})", style = MaterialTheme.typography.bodySmall)
            }
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = post.body,
                    fontFamily = LoraSerifFamily,
                    fontSize = 16.sp,
                    lineHeight = 26.sp
                )
                if (post.aiAssisted) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Note: Crafted with optional AI Writing Assistant suggestions.",
                        style = MaterialTheme.typography.labelMedium,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close Reader") }
        }
    )
}

@Composable
fun EmptyLiteraryState(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.MenuBook,
                contentDescription = null,
                tint = LavenderAccent,
                modifier = Modifier.size(40.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}
