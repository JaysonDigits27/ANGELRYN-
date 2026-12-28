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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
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
import com.example.data.PyramidRoom
import com.example.data.PyramidStatus
import com.example.data.formatPyramidDurationLabel
import com.example.data.isActivelyLiveForFeed
import com.example.data.ReactionType
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VerifiedBadgeTier
import com.example.data.badgeTier
import com.example.ui.components.EditPostDialog
import com.example.ui.components.PoetryAroundWebSection
import com.example.ui.components.PostCard
import com.example.ui.components.QuoteCardVisual
import com.example.ui.components.VerifiedBadgeIcon
import com.example.ui.components.WriterAvatar
import com.example.ui.components.WritersDirectorySection
import com.example.util.MediaUtils
import androidx.compose.ui.graphics.asImageBitmap
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.LoraSerifFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RosePoetry

enum class FeedDiscoveryTab(val label: String) {
    FOR_YOU("For You"),
    FOLLOWING("Following"),
    TRENDING("Trending"),
    LATEST("Latest")
}

fun rankFeedPosts(
    posts: List<Post>,
    tab: FeedDiscoveryTab,
    followingIds: Set<String>,
    currentUserId: String,
    blockedUserIds: List<String>,
    contentFilter: String,
    refreshSeed: Int,
    friendIds: Set<String> = emptySet()
): List<Post> {
    val deduped = posts
        .distinctBy { it.id }
        .filter { post ->
            if (post.authorId in blockedUserIds) return@filter false
            val vis = post.visibility.uppercase()
            if (vis == "PRIVATE") return@filter false
            if (vis == "FOLLOWERS" &&
                post.authorId != currentUserId &&
                currentUserId !in post.closeFriendAllowedIds &&
                post.authorId !in followingIds &&
                post.authorId !in friendIds
            ) {
                return@filter false
            }
            if (tab == FeedDiscoveryTab.FOLLOWING &&
                post.authorId !in followingIds &&
                post.authorId !in friendIds &&
                post.authorId != currentUserId
            ) {
                return@filter false
            }
            when (contentFilter) {
                "Reels" -> post.postType == PostType.VIDEO.name || post.mediaType == "VIDEO"
                "Photos" -> post.mediaType == "IMAGE"
                "Featured" -> post.featured
                "Poems" -> post.postType == PostType.POEM.name || post.postType == PostType.CHALLENGE_ENTRY.name
                "Quotes" -> post.postType == PostType.QUOTE.name || post.postType == PostType.QUOTE_CARD.name
                "Stories" -> post.postType == PostType.SHORT_STORY.name
                "Book Recs" -> post.postType == PostType.BOOK_REC.name
                else -> true
            }
        }
    return when (tab) {
        FeedDiscoveryTab.LATEST, FeedDiscoveryTab.FOLLOWING ->
            deduped.sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
        FeedDiscoveryTab.TRENDING ->
            deduped.sortedByDescending { post ->
                (post.likesCount * 3L) + (post.commentsCount * 4L) + (post.sharesCount * 3L) + post.viewsCount
            }
        FeedDiscoveryTab.FOR_YOU -> {
            val ranked = deduped.sortedByDescending { post ->
                val followBoost = if (post.authorId in followingIds || post.authorId in friendIds) 20L else 0L
                val featuredBoost = if (post.featured) 15L else 0L
                val engagement = (post.likesCount * 2L) + (post.commentsCount * 3L) + (post.sharesCount * 2L)
                val dayBucket = (post.createdAt?.seconds ?: (System.currentTimeMillis() / 1000L)) / 86_400L
                followBoost + featuredBoost + engagement + dayBucket
            }
            if (refreshSeed > 0) rotateAndShufflePosts(ranked, refreshSeed) else ranked
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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
    friendIds: Set<String> = emptySet(),
    blockedUserIds: List<String>,
    activeLiveCount: Int = 0,
    pendingFriendRequestCount: Int = 0,
    activeCelebration: com.example.data.ActiveCelebration? = null,
    dismissedCelebrationKey: String? = null,
    onDismissCelebrationBanner: (String) -> Unit = {},
    todayBirthdayWriters: List<UserProfile> = emptyList(),
    wishedBirthdayIds: Set<String> = emptySet(),
    onSendBirthdayWish: (UserProfile) -> Unit = {},
    feedRefreshSeed: Int = 0,
    isRefreshing: Boolean = false,
    onRefreshFeed: () -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onOpenHubMenu: () -> Unit = {},
    onOpenComposer: (PostType) -> Unit,
    onOpenQuoteStudio: () -> Unit,
    onOpenVideos: () -> Unit,
    onOpenLiveBattle: () -> Unit = {},
    onOpenChallenges: () -> Unit,
    onOpenAiStudio: () -> Unit,
    onOpenQuizGame: () -> Unit = {},
    onOpenFriends: () -> Unit = {},
    onOpenMessages: () -> Unit = {},
    onOpenNglInbox: () -> Unit = {},
    onOpenVerificationCenter: () -> Unit = {},
    onBadgeClick: (VerifiedBadgeTier, UserProfile?) -> Unit = { _, _ -> },
    onUpdateActivityMood: (String) -> Unit = {},
    onFollowWriter: (UserProfile) -> Unit = {},
    onCopyFeedback: () -> Unit = {},
    onAuthorClick: (String) -> Unit,
    onReact: (Post, ReactionType) -> Unit,
    onReactionsClick: (Post) -> Unit = {},
    onCommentClick: (Post) -> Unit,
    onBookmarkClick: (Post) -> Unit,
    onShareClick: (Post) -> Unit,
    onRepostClick: (Post) -> Unit = {},
    onReportClick: (Post) -> Unit,
    onEditPost: (Post, String, String, String, List<String>) -> Unit = { _, _, _, _, _ -> },
    onChangeVisibility: (Post, String) -> Unit = { _, _ -> },
    onDeletePost: (Post) -> Unit,
    stories: List<com.example.data.StoryItem> = emptyList(),
    memoriesCount: Int = 0,
    onAddStoryClick: () -> Unit = {},
    onStoryClick: (com.example.data.StoryItem) -> Unit = {},
    onOpenCloseFriends: () -> Unit = {},
    onOpenMemories: () -> Unit = {},
    onTranslatePost: (Post) -> Unit = {},
    onSaveToCollection: (Post) -> Unit = {},
    seasonalAnimationsEnabled: Boolean = true,
    livePyramidRooms: List<PyramidRoom> = emptyList(),
    onEnterPyramidRoom: (String) -> Unit = {},
    onRequestJoinPyramid: (String) -> Unit = {},
    onPlayBrickGame: (com.example.games.BrickGameType) -> Unit = {},
    onOpenQuizRoom: (String) -> Unit = {}
) {
    val refreshScope = rememberCoroutineScope()
    var selectedTab by remember { mutableStateOf(FeedDiscoveryTab.FOR_YOU) }
    var selectedFilter by remember { mutableStateOf("All") }
    var visibleCount by remember { mutableStateOf(12) }
    var readingPost by remember { mutableStateOf<Post?>(null) }
    var editingPost by remember { mutableStateOf<Post?>(null) }
    var showMoodPicker by remember { mutableStateOf(false) }
    var dismissedPyramidIds by remember { mutableStateOf(setOf<String>()) }
    val listState = rememberLazyListState()
    val filters = listOf("All", "Poems", "Photos", "Reels", "Quotes", "Stories", "Book Recs", "Featured")
    val currentUid = currentUser?.userId.orEmpty()
    val rawSuccessPosts = (postsState as? UiState.Success)?.data
    val displayedPosts = remember(
        rawSuccessPosts, blockedUserIds, selectedTab, selectedFilter, currentUid, followingIds, friendIds, feedRefreshSeed
    ) {
        rankFeedPosts(
            posts = rawSuccessPosts.orEmpty(),
            tab = selectedTab,
            followingIds = followingIds,
            currentUserId = currentUid,
            blockedUserIds = blockedUserIds,
            contentFilter = selectedFilter,
            refreshSeed = feedRefreshSeed,
            friendIds = friendIds
        )
    }
    val paginatedPosts = remember(displayedPosts, visibleCount) {
        displayedPosts.take(visibleCount)
    }
    val allPostsById = remember(rawSuccessPosts) {
        rawSuccessPosts.orEmpty().associateBy { it.id }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            visibleCount = 12
            onRefreshFeed()
            refreshScope.launch { runCatching { listState.animateScrollToItem(0) } }
        },
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (activeCelebration != null && seasonalAnimationsEnabled) {
                item(key = "seasonal_header_strip_${activeCelebration.key}") {
                    com.example.ui.components.SeasonalHeaderStrip(
                        themeKey = activeCelebration.themeKey,
                        enabled = true
                    )
                }
            }
            // Search Bar Button + Compose Pencil Near Feeds + Refresh Button (Pencil NOT floating in the feed!)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clickable { onOpenSearch() }
                            .testTag("home_search_bar_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search names or posts",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Search names, poems...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onOpenComposer(PostType.POEM) }
                            .testTag("home_write_near_feed_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Create,
                                contentDescription = "Write post or poem",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Write",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(enabled = !isRefreshing) {
                                visibleCount = 12
                                onRefreshFeed()
                                refreshScope.launch { runCatching { listState.animateScrollToItem(0) } }
                            }
                            .testTag("home_refresh_feed_button")
                    ) {
                        Box(
                            modifier = Modifier.padding(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isRefreshing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Refresh and shuffle feed",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (activeCelebration != null && activeCelebration.showBanner && dismissedCelebrationKey != activeCelebration.key) {
                item(key = "seasonal_banner_${activeCelebration.key}") {
                    com.example.ui.components.SeasonalGreetingBanner(
                        celebration = activeCelebration,
                        onDismiss = { onDismissCelebrationBanner(activeCelebration.key) }
                    )
                }
            }

            if (todayBirthdayWriters.isNotEmpty()) {
                items(todayBirthdayWriters.take(3), key = { "bday_${it.userId}" }) { celebrant ->
                    com.example.ui.components.BirthdayGreetingCard(
                        celebrant = celebrant,
                        isSelf = false,
                        alreadyWished = celebrant.userId in wishedBirthdayIds,
                        onSendWish = onSendBirthdayWish,
                        onOpenProfile = { onAuthorClick(it.userId) }
                    )
                }
            }

            // 1. Active / Online Writers Strip (ON TOP)
            item(key = "active_online_writers") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldSuccess)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Active Now (${onlineWriters.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { showMoodPicker = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Mood, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.secondary)
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = currentUser?.activityStatus?.takeIf { it.isNotBlank() } ?: "Set Mood",
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (onlineWriters.isEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "You're active — share a story or verse to welcome fellow writers.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(onlineWriters, key = { "online_${it.userId}" }) { writer ->
                                    val isMe = writer.userId == currentUid
                                    Column(
                                        modifier = Modifier
                                            .width(64.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                if (isMe) showMoodPicker = true else onAuthorClick(writer.userId)
                                            }
                                            .padding(vertical = 2.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        WriterAvatar(
                                            displayName = writer.displayName,
                                            avatarKey = writer.avatarKey,
                                            avatarData = writer.avatarData,
                                            sizeDp = 42,
                                            isOnline = true
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = if (isMe) "You" else writer.displayName.substringBefore(" "),
                                            style = MaterialTheme.typography.labelSmall,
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

            // 2. Facebook-style Stories Tray (BELOW Active Now)
            item(key = "stories_tray") {
                StoriesTray(
                    stories = stories,
                    currentUser = currentUser,
                    currentUserId = currentUid,
                    followingIds = followingIds,
                    onAddStoryClick = onAddStoryClick,
                    onStoryClick = onStoryClick,
                    onOpenCloseFriends = onOpenCloseFriends
                )
            }

            if (memoriesCount > 0) {
                item(key = "memories_card") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenMemories() }
                            .testTag("home_memories_card"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("On This Day • ANGELRYN Memories", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                Text("You have $memoriesCount past-year post(s) from today.", style = MaterialTheme.typography.bodySmall)
                            }
                            Text("View", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Publisher Announcement Banner
            if (announcements.isNotEmpty()) {
                val topAnnouncement = announcements.first()
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.Campaign,
                                contentDescription = "Announcement",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = topAnnouncement.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = topAnnouncement.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Clean 4-Button Quick Access Bar (Replaces 11 cluttered chips)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactQuickTile(
                        label = "Reels",
                        icon = Icons.Default.VideoLibrary,
                        onClick = onOpenVideos,
                        modifier = Modifier.weight(1f).testTag("quick_reels_button")
                    )
                    CompactQuickTile(
                        label = if (activeLiveCount > 0) "Live ($activeLiveCount)" else "Live PK",
                        icon = Icons.Default.LiveTv,
                        tint = RosePoetry,
                        onClick = onOpenLiveBattle,
                        modifier = Modifier.weight(1f).testTag("quick_live_pk_button")
                    )
                    CompactQuickTile(
                        label = "Friends",
                        icon = Icons.Default.GroupAdd,
                        badgeCount = pendingFriendRequestCount,
                        onClick = onOpenFriends,
                        modifier = Modifier.weight(1f).testTag("quick_friends_button")
                    )
                    CompactQuickTile(
                        label = "More",
                        icon = Icons.Default.GridView,
                        tint = LavenderAccent,
                        onClick = onOpenHubMenu,
                        modifier = Modifier.weight(1f).testTag("quick_more_hub_button")
                    )
                }
            }

            // Discovery Tabs (For You / Following / Trending / Latest) + Content Filters
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                isRefreshing -> "Refreshing Feed..."
                                feedRefreshSeed > 0 -> "Refreshed Feed"
                                else -> "News Feed"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${displayedPosts.size} piece${if (displayedPosts.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FeedDiscoveryTab.entries.forEach { tab ->
                                val active = selectedTab == tab
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clickable {
                                            selectedTab = tab
                                            visibleCount = 12
                                        }
                                        .testTag("feed_tab_${tab.name}")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        filters.forEach { f ->
                            FilterChip(
                                selected = selectedFilter == f,
                                onClick = {
                                    selectedFilter = f
                                    visibleCount = 12
                                },
                                label = { Text(f, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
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
                        ErrorLiteraryCard(
                            message = postsState.message,
                            onRetry = onRefreshFeed
                        )
                    }
                }
                is UiState.Success -> {
                    if (displayedPosts.isEmpty()) {
                        item {
                            EmptyLiteraryState(
                                title = if (selectedTab == FeedDiscoveryTab.FOLLOWING) {
                                    "No Posts from Followed Writers Yet"
                                } else {
                                    "Your Literary Feed Awaits"
                                },
                                subtitle = if (selectedTab == FeedDiscoveryTab.FOLLOWING) {
                                    "Follow poets and friends to see their newest pieces right here."
                                } else {
                                    "Be the first to share an original poem, quote card, photo, or reel in this filter."
                                },
                                actionLabel = if (selectedTab == FeedDiscoveryTab.FOLLOWING) "Find Writers" else "Write First Piece",
                                onAction = {
                                    if (selectedTab == FeedDiscoveryTab.FOLLOWING) onOpenFriends()
                                    else onOpenComposer(PostType.POEM)
                                }
                            )
                        }
                    } else {
                        val activePyramidInFeed = livePyramidRooms.firstOrNull {
                            it.isActivelyLiveForFeed() && it.id !in dismissedPyramidIds
                        }
                        val insertPyramidAfterIdx = minOf(1, paginatedPosts.lastIndex)
                        itemsIndexed(paginatedPosts, key = { _, post -> post.id }) { index, post ->
                            val authorProfile = writersById[post.authorId]
                            val authorBadge = authorProfile?.badgeTier() ?: VerifiedBadgeTier.NONE
                            val origAuthorProfile = post.repostedFromAuthorId
                                .takeIf { it.isNotBlank() }
                                ?.let { writersById[it] }
                            val origPostTs = post.repostedFromPostId
                                ?.takeIf { it.isNotBlank() }
                                ?.let { allPostsById[it]?.createdAt }
                            PostCard(
                                post = post,
                                currentUserId = currentUid,
                                userReaction = likedPosts[post.id],
                                isBookmarked = bookmarks.any { it.postId == post.id },
                                isFollowingAuthor = post.authorId in followingIds,
                                isAuthorOnline = post.authorId in onlineWriterIds,
                                authorAvatarKey = authorProfile?.avatarKey,
                                authorAvatarData = authorProfile?.avatarData,
                                authorBadgeTier = authorBadge,
                                originalAuthor = origAuthorProfile,
                                originalPostTimestamp = origPostTs,
                                onBadgeClick = { tier -> onBadgeClick(tier, authorProfile) },
                                onAuthorClick = onAuthorClick,
                                onFollowAuthor = authorProfile?.let { target -> { onFollowWriter(target) } },
                                onCopyText = onCopyFeedback,
                                onReact = { r -> onReact(post, r) },
                                onReactionsClick = { onReactionsClick(post) },
                                onCommentClick = { onCommentClick(post) },
                                onBookmarkClick = { onBookmarkClick(post) },
                                onShareClick = { onShareClick(post) },
                                onRepostClick = { onRepostClick(post) },
                                onTranslateClick = { onTranslatePost(post) },
                                onSaveToCollectionClick = { onSaveToCollection(post) },
                                onReportClick = { onReportClick(post) },
                                onEditClick = if (post.authorId == currentUid) ({ editingPost = post }) else null,
                                onChangeVisibility = if (post.authorId == currentUid) ({ vis -> onChangeVisibility(post, vis) }) else null,
                                onDeleteClick = if (post.authorId == currentUid) ({ onDeletePost(post) }) else null,
                                onReadFullClick = { readingPost = post },
                                onWatchReelClick = if (post.postType == PostType.VIDEO.name || post.mediaType == "VIDEO") ({ onOpenVideos() }) else null,
                                onPlayBrickGame = onPlayBrickGame,
                                onOpenQuizRoom = onOpenQuizRoom
                            )
                            if (activePyramidInFeed != null && index == insertPyramidAfterIdx) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = DeepNavy),
                                    border = BorderStroke(1.5.dp, LiteraryGold),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("feed_live_pyramid_card")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(DeepNavy, Color(0xFF2E2261))
                                                )
                                            )
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Surface(shape = RoundedCornerShape(8.dp), color = RosePoetry) {
                                                    Text(
                                                        text = "● LIVE ▲ TATSULOK",
                                                        color = PureWhite,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                                Text(
                                                    text = "${activePyramidInFeed.viewerCount.coerceAtLeast(1L)} • ${formatPyramidDurationLabel(activePyramidInFeed.roundDurationSec)}",
                                                    color = Color(0xFFD5C9FF),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    dismissedPyramidIds = dismissedPyramidIds + activePyramidInFeed.id
                                                },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("feed_dismiss_pyramid_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Hide live Tatsulok card",
                                                    tint = PureWhite.copy(alpha = 0.8f),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            WriterAvatar(
                                                displayName = activePyramidInFeed.hostName,
                                                avatarKey = activePyramidInFeed.hostAvatarKey,
                                                avatarData = activePyramidInFeed.hostAvatarData,
                                                sizeDp = 42,
                                                isOnline = true
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = activePyramidInFeed.title,
                                                    color = PureWhite,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "Host / King: ${activePyramidInFeed.hostName} • 12-Seat Voice Arena",
                                                    color = Color(0xFFD8D0F5),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = { onEnterPyramidRoom(activePyramidInFeed.id) },
                                                border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.65f)),
                                                modifier = Modifier.weight(1f).testTag("feed_enter_pyramid_button")
                                            ) {
                                                Text("Enter Arena", color = PureWhite, maxLines = 1)
                                            }
                                            Button(
                                                onClick = { onRequestJoinPyramid(activePyramidInFeed.id) },
                                                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                                    containerColor = LiteraryGold,
                                                    contentColor = DeepNavy
                                                ),
                                                modifier = Modifier.weight(1.1f).testTag("feed_request_join_pyramid_button")
                                            ) {
                                                Text("Request to Join", fontWeight = FontWeight.Bold, maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (displayedPosts.size > paginatedPosts.size) {
                            item(key = "load_more_posts_button") {
                                OutlinedButton(
                                    onClick = { visibleCount += 12 },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("feed_load_more_button")
                                ) {
                                    Text("Load More (${displayedPosts.size - paginatedPosts.size} more)")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    readingPost?.let { selected ->
        val livePost = rawSuccessPosts?.firstOrNull { it.id == selected.id } ?: selected
        PoemReaderDialog(
            post = livePost,
            isBookmarked = bookmarks.any { it.postId == livePost.id },
            onAuthorClick = {
                readingPost = null
                onAuthorClick(livePost.authorId)
            },
            onBookmarkClick = { onBookmarkClick(livePost) },
            onShareClick = { onShareClick(livePost) },
            onRepostClick = {
                readingPost = null
                onRepostClick(livePost)
            },
            onDismiss = { readingPost = null }
        )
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

@Composable
private fun CompactQuickTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color? = null,
    badgeCount: Int = 0,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable { onClick() }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint ?: MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (badgeCount > 0) {
                androidx.compose.material3.Badge(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                ) {
                    Text(if (badgeCount > 99) "99+" else "$badgeCount")
                }
            }
        }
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
    featuredGroups: List<com.example.data.Conversation> = emptyList(),
    onFollowClick: (UserProfile) -> Unit,
    onAddFriend: (UserProfile) -> Unit = {},
    onAcceptFriend: ((UserProfile) -> Unit)? = null,
    onOpenFriends: () -> Unit = {},
    onMessageWriter: (UserProfile) -> Unit = {},
    onJoinGroup: (com.example.data.Conversation) -> Unit = {},
    onAuthorClick: (String) -> Unit,
    onBookClick: (Book) -> Unit,
    onOpenChallenges: () -> Unit,
    onOpenQuoteStudio: () -> Unit,
    onBadgeClick: (VerifiedBadgeTier, UserProfile) -> Unit = { _, _ -> },
    weeklyAwards: List<com.example.data.WeeklyAward> = emptyList(),
    upcomingEventsCount: Int = 0,
    voicePostsCount: Int = 0,
    onOpenEvents: () -> Unit = {},
    onOpenVoice: () -> Unit = {},
    onOpenCollab: () -> Unit = {},
    wilmaUiState: com.example.data.WilmaSearchUiState = com.example.data.WilmaSearchUiState.Idle,
    onAskWilma: (query: String, catalogSummary: String) -> Unit = { _, _ -> },
    onDismissWilma: () -> Unit = {},
    onOpenAngelAi: () -> Unit = {},
    onOpenMerlitaPyramid: () -> Unit = {}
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
    val spotlightWriters = remember(writers) {
        writers.filter { it.featured || it.nominatedTitle.isNotBlank() }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                    placeholder = { Text("Search poems, writers, hashtags, or type @ for AI...") },
                    singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        imeAction = androidx.compose.ui.text.input.ImeAction.Search
                    ),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                        onSearch = {
                            if (com.example.data.hasWilmaMention(searchQuery)) {
                                val summary = buildString {
                                    append("Writers: ").append(popularWriters.take(5).joinToString { "${it.displayName} (@${it.username})" }).append("\n")
                                    append("Posts: ").append(trendingPosts.take(5).joinToString { "${it.title.ifBlank { it.body.take(30) }} by ${it.authorName}" }).append("\n")
                                    append("Books: ").append(books.take(4).joinToString { "${it.title} by ${it.authorName}" })
                                }
                                onAskWilma(searchQuery, summary)
                            }
                        }
                    ),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("discover_search_input")
                )
                if (com.example.data.detectAtMentionTrigger(searchQuery)) {
                    SearchAtAiDirectoryStrip(
                        onPickAngelAi = onOpenAngelAi,
                        onPickMerlitaAi = onOpenMerlitaPyramid,
                        onPickWilmaAi = {
                            val cleanTopic = com.example.data.stripWilmaMention(searchQuery.replace(Regex("(?:^|\\s)@[a-zA-Z]*$"), " "))
                            val summary = buildString {
                                append("Writers: ").append(popularWriters.take(5).joinToString { "${it.displayName} (@${it.username})" }).append("\n")
                                append("Posts: ").append(trendingPosts.take(5).joinToString { "${it.title.ifBlank { it.body.take(30) }} by ${it.authorName}" }).append("\n")
                                append("Books: ").append(books.take(4).joinToString { "${it.title} by ${it.authorName}" })
                            }
                            searchQuery = cleanTopic
                            onAskWilma(cleanTopic, summary)
                        }
                    )
                }
                if (wilmaUiState !is com.example.data.WilmaSearchUiState.Idle) {
                    WilmaSearchHelperCard(
                        state = wilmaUiState,
                        onRetry = { retryQ ->
                            val summary = buildString {
                                append("Writers: ").append(popularWriters.take(5).joinToString { "${it.displayName} (@${it.username})" }).append("\n")
                                append("Posts: ").append(trendingPosts.take(5).joinToString { "${it.title.ifBlank { it.body.take(30) }} by ${it.authorName}" }).append("\n")
                                append("Books: ").append(books.take(4).joinToString { "${it.title} by ${it.authorName}" })
                            }
                            onAskWilma(retryQ, summary)
                        },
                        onDismiss = onDismissWilma
                    )
                }
            }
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onOpenQuoteStudio,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.heightIn(min = 36.dp)
                        ) {
                            Text("Quote Card", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = onOpenChallenges,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.heightIn(min = 36.dp)
                        ) {
                            Text("Challenges", color = PureWhite, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Writer of the Week Showcase
        if (weeklyAwards.isNotEmpty()) {
            item(key = "weekly_awards_showcase") {
                WeeklyAwardsShowcaseRow(
                    awards = weeklyAwards,
                    onWinnerClick = onAuthorClick
                )
            }
        }

        // Quick literary hubs strip (Voice, Events, Collab)
        item(key = "discover_social_plus_strip") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onOpenVoice,
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text("Voice", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                        Text("$voicePostsCount audio", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Surface(
                    onClick = onOpenEvents,
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text("Events", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                        Text("$upcomingEventsCount listed", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Surface(
                    onClick = onOpenCollab,
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text("Collab", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                        Text("Co-write", style = MaterialTheme.typography.labelSmall)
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

        if (spotlightWriters.isNotEmpty()) {
            item {
                Text("Featured Voices & Founder Nominations", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(spotlightWriters, key = { "spot_${it.userId}" }) { writer ->
                        Card(
                            modifier = Modifier
                                .width(210.dp)
                                .clickable { onAuthorClick(writer.userId) },
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.5.dp, LiteraryGold.copy(alpha = 0.65f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    WriterAvatar(
                                        displayName = writer.displayName,
                                        avatarKey = writer.avatarKey,
                                        avatarData = writer.avatarData,
                                        sizeDp = 42,
                                        isOnline = writer.userId in onlineWriterIds
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(writer.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("@${writer.username}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    }
                                }
                                if (writer.nominatedTitle.isNotBlank()) {
                                    Surface(shape = RoundedCornerShape(10.dp), color = LiteraryGold.copy(alpha = 0.18f)) {
                                        Text(
                                            text = "★ ${writer.nominatedTitle}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LiteraryGold,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                if (writer.bio.isNotBlank()) {
                                    Text(writer.bio, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (featuredGroups.isNotEmpty()) {
            item {
                Text("Featured Literary Circles", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(featuredGroups, key = { "disc_fg_${it.id}" }) { fg ->
                        val isMember = currentUser?.userId in fg.participantIds
                        Card(
                            modifier = Modifier.width(230.dp),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, LavenderAccent.copy(alpha = 0.55f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(fg.groupName.ifBlank { "Community Circle" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${fg.participantIds.size} members • Featured Circle", style = MaterialTheme.typography.labelSmall, color = LavenderAccent)
                                if (fg.groupDescription.isNotBlank()) {
                                    Text(fg.groupDescription, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                Button(
                                    onClick = { onJoinGroup(fg) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(if (isMember) "Open Group Chat" else "Join Group Circle")
                                }
                            }
                        }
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
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = writer.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        val wBadge = writer.badgeTier()
                                        if (wBadge != VerifiedBadgeTier.NONE) {
                                            Spacer(Modifier.width(4.dp))
                                            VerifiedBadgeIcon(
                                                tier = wBadge,
                                                sizeDp = 14,
                                                onClick = { onBadgeClick(wBadge, writer) }
                                            )
                                        }
                                    }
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
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (isFollowing) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .minimumInteractiveComponentSize()
                                                    .clickable { onFollowClick(writer) }
                                            ) {
                                                Text(
                                                    text = if (isFollowing) "Following" else "Follow",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { onMessageWriter(writer) },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ChatBubbleOutline,
                                                    contentDescription = "Message ${writer.displayName}",
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isFriend) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                                .clickable {
                                                    if (hasIncoming) (onAcceptFriend ?: onAddFriend)(writer)
                                                    else if (!isFriend && !isPending) onAddFriend(writer)
                                                    else onOpenFriends()
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = if (isFriend) Icons.Default.Check else Icons.Default.PersonAdd,
                                                    contentDescription = null,
                                                    tint = if (isFriend) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = when {
                                                        isFriend -> "Friends"
                                                        hasIncoming -> "Accept"
                                                        isPending -> "Pending"
                                                        else -> "Add Friend"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isFriend) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimary,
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

        item {
            PoetryAroundWebSection()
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
    val customCover = MediaUtils.rememberBase64Bitmap(book.coverData)
    Card(
        modifier = Modifier
            .width(154.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    ) {
        Column {
            if (customCover != null) {
                Image(
                    bitmap = customCover.asImageBitmap(),
                    contentDescription = book.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                )
            } else {
                AsyncImage(
                    model = coverRes,
                    contentDescription = book.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                )
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(book.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(book.authorName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                Text("★ ${"%.1f".format(book.averageRating)} • ${book.chapterCount} ch", style = MaterialTheme.typography.labelMedium, color = LiteraryGold)
            }
        }
    }
}

@Composable
fun PoemReaderDialog(
    post: Post,
    isBookmarked: Boolean = false,
    onAuthorClick: (() -> Unit)? = null,
    onBookmarkClick: (() -> Unit)? = null,
    onShareClick: (() -> Unit)? = null,
    onRepostClick: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val imageBitmap = MediaUtils.rememberBase64Bitmap(post.mediaData)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(post.category, style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
                Text(post.title.ifBlank { "Untitled Verse" }, style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "by ${post.authorName} (@${post.authorUsername})",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (onAuthorClick != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = if (onAuthorClick != null) Modifier.clickable { onAuthorClick() } else Modifier
                )
                Text(
                    text = com.example.data.formatPostDateLabel(post.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (imageBitmap != null) {
                    Image(
                        bitmap = imageBitmap.asImageBitmap(),
                        contentDescription = post.title.ifBlank { "Post image" },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }
                Text(
                    text = post.body,
                    fontFamily = LoraSerifFamily,
                    fontSize = 16.sp,
                    lineHeight = 26.sp
                )
                if (post.hashtags.isNotEmpty()) {
                    Text(
                        text = post.hashtags.joinToString(" "),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Reactions: ${post.likesCount}  •  Comments: ${post.commentsCount}  •  Shares: ${post.sharesCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                if (onBookmarkClick != null || onShareClick != null || onRepostClick != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (onBookmarkClick != null) {
                            OutlinedButton(onClick = onBookmarkClick, modifier = Modifier.weight(1f)) {
                                Text(if (isBookmarked) "Saved" else "Save", maxLines = 1)
                            }
                        }
                        if (onRepostClick != null) {
                            OutlinedButton(onClick = onRepostClick, modifier = Modifier.weight(1f)) {
                                Text("Repost", maxLines = 1)
                            }
                        }
                        if (onShareClick != null) {
                            OutlinedButton(onClick = onShareClick, modifier = Modifier.weight(1f)) {
                                Text("Share", maxLines = 1)
                            }
                        }
                    }
                }
                if (post.aiAssisted) {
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

@Composable
fun ErrorLiteraryCard(
    message: String,
    onRetry: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = message.ifBlank { "Unable to sync right now. Please check your connection." },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            if (onRetry != null) {
                OutlinedButton(
                    onClick = onRetry,
                    modifier = Modifier.testTag("error_retry_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Retry Sync")
                }
            }
        }
    }
}
