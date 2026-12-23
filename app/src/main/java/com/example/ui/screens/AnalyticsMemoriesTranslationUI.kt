package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.Book
import com.example.data.CreatorAnalyticsSummary
import com.example.data.PROFILE_THEME_OPTIONS
import com.example.data.Post
import com.example.data.TRANSLATION_LANGUAGES
import com.example.data.UserProfile
import com.example.data.WeeklyAward
import com.example.data.memoryYearsAgo
import com.example.ui.components.WriterAvatar
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LavenderContainer
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RosePoetry
import com.example.viewmodel.AiUiState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatorAnalyticsScreen(
    analytics: CreatorAnalyticsSummary,
    followerProfiles: List<UserProfile> = emptyList(),
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onOpenPost: (Post) -> Unit,
    onAuthorClick: (String) -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var showFollowersDialog by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Creator Analytics", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("analytics_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = DeepNavy),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.BarChart, null, tint = LiteraryGold)
                            Text("Live Database Analytics", color = PureWhite, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = String.format(Locale.US, "Engagement Rate: %.1f%%", analytics.engagementRatePercent),
                            color = LiteraryGold,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Every metric below is calculated directly from real ANGELRYN activity.",
                            color = PureWhite.copy(alpha = 0.78f),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            if (isLoading) {
                item {
                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("Syncing live analytics from Firebase...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            if (!errorMessage.isNullOrBlank()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = errorMessage,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile("Profile Views", analytics.profileViews.toString(), Modifier.weight(1f))
                        MetricTile("Post Reach", analytics.totalPostReach.toString(), Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile(
                            label = if (followerProfiles.isNotEmpty()) "Followers • Tap to view" else "Followers",
                            value = analytics.followersCount.toString(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("analytics_followers_tile"),
                            onClick = { showFollowersDialog = true }
                        )
                        MetricTile("Following", analytics.followingCount.toString(), Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile("Friends", analytics.friendsCount.toString(), Modifier.weight(1f))
                        MetricTile("Total Likes", analytics.totalLikes.toString(), Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile("Comments", analytics.totalComments.toString(), Modifier.weight(1f))
                        MetricTile("Reposts", analytics.totalShares.toString(), Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile("Story Views", analytics.storyViewsCount.toString(), Modifier.weight(1f))
                        MetricTile("Reel Views", analytics.reelViewsCount.toString(), Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile("Saved Bookmarks", analytics.bookmarksCount.toString(), Modifier.weight(1f))
                        MetricTile("Published Posts", analytics.postsCount.toString(), Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile("Books", analytics.booksCount.toString(), Modifier.weight(1f))
                    }
                }
            }
            item {
                Text("Most Popular Posts", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            if (analytics.topPosts.isEmpty()) {
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Text("Publish poems and posts to start tracking real engagement.", modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodySmall)
                    }
                }
            } else {
                items(analytics.topPosts, key = { it.id }) { p ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { onOpenPost(p) },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(p.title.ifBlank { p.postType }, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = "${p.viewsCount} views • ${p.likesCount} likes • ${p.commentsCount} comments • ${p.sharesCount} reposts",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFollowersDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showFollowersDialog = false },
            title = { Text("Followers (${analytics.followersCount})") },
            text = {
                if (followerProfiles.isEmpty()) {
                    Text(
                        text = if (analytics.followersCount > 0L) {
                            "Follower profiles are syncing. Pull or revisit in a moment."
                        } else {
                            "No followers yet. Share poems and connect in Friends to grow your audience!"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        followerProfiles.forEach { f ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showFollowersDialog = false
                                        onAuthorClick(f.userId)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    WriterAvatar(
                                        displayName = f.displayName,
                                        avatarKey = f.avatarKey,
                                        avatarData = f.avatarData,
                                        sizeDp = 38,
                                        isOnline = f.online
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(f.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("@${f.username}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { showFollowersDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Card(
        modifier = modifier.then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = LavenderAccent)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemoriesScreen(
    memories: List<Post>,
    onShareMemoryAgain: (Post) -> Unit,
    onOpenPost: (Post) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("ANGELRYN Memories", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("memories_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = LavenderContainer),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Default.History, null, tint = DeepNavy, modifier = Modifier.size(32.dp))
                        Column {
                            Text("On This Day", fontWeight = FontWeight.Bold, color = DeepNavy)
                            Text("Revisit poems and thoughts you wrote on this date in past years.", style = MaterialTheme.typography.bodySmall, color = DeepNavy.copy(alpha = 0.8f))
                        }
                    }
                }
            }
            if (memories.isEmpty()) {
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("No past-year memories today", fontWeight = FontWeight.SemiBold)
                            Text("Keep writing—your posts will appear here next year on this very day!", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            items(memories, key = { it.id }) { p ->
                val years = p.memoryYearsAgo()
                Card(Modifier.fillMaxWidth().clickable { onOpenPost(p) }, shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (years == 1) "1 year ago today" else "$years years ago today",
                            style = MaterialTheme.typography.labelMedium,
                            color = LavenderAccent,
                            fontWeight = FontWeight.Bold
                        )
                        if (p.title.isNotBlank()) Text(p.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(p.body, fontFamily = FontFamily.Serif, maxLines = 5, overflow = TextOverflow.Ellipsis)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            OutlinedButton(onClick = { onShareMemoryAgain(p) }) {
                                Icon(Icons.Default.Share, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share Memory")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PoemTranslationDialog(
    post: Post,
    translationState: AiUiState,
    onTranslate: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var targetLang by remember { mutableStateOf("Tagalog") }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Translate, null, tint = LavenderAccent)
                        Text("Translate Poem", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, "Close") }
                }
                Text(
                    text = "Original by ${post.authorName} — always preserved and credited.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = post.body,
                        fontFamily = FontFamily.Serif,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TRANSLATION_LANGUAGES.forEach { lang ->
                        FilterChip(selected = targetLang == lang, onClick = { targetLang = lang }, label = { Text(lang) })
                    }
                }
                Button(
                    onClick = { onTranslate(post.body, targetLang) },
                    enabled = translationState !is AiUiState.Loading,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepNavy, contentColor = PureWhite)
                ) {
                    Text("Translate to $targetLang")
                }
                when (translationState) {
                    AiUiState.Idle -> Unit
                    AiUiState.Loading -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text("Translating gently...", style = MaterialTheme.typography.bodySmall)
                    }
                    is AiUiState.Streaming -> {
                        Surface(shape = RoundedCornerShape(12.dp), color = LavenderContainer.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("AI-assisted $targetLang translation (not original author text)", style = MaterialTheme.typography.labelSmall, color = LavenderAccent, fontWeight = FontWeight.Bold)
                                Text(translationState.text, fontFamily = FontFamily.Serif, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    is AiUiState.Success -> {
                        Surface(shape = RoundedCornerShape(12.dp), color = LavenderContainer.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("AI-assisted $targetLang translation • Original by ${post.authorName}", style = MaterialTheme.typography.labelSmall, color = DeepNavy, fontWeight = FontWeight.Bold)
                                Text(translationState.text, fontFamily = FontFamily.Serif, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    is AiUiState.Error -> Text(translationState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

fun profileThemeColor(themeKey: String): Color = when (themeKey) {
    "lavender_mist" -> LavenderAccent
    "gold_manuscript" -> LiteraryGold
    "midnight_rose" -> RosePoetry
    "emerald_quill" -> EmeraldSuccess
    else -> DeepNavy
}

@Composable
fun ProfileCustomizationDialog(
    profile: UserProfile,
    myPosts: List<Post>,
    myBooks: List<Book>,
    onSave: (theme: String, favoriteQuote: String, featuredPostIds: List<String>, featuredBookIds: List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var theme by remember { mutableStateOf(profile.profileTheme.ifBlank { "classic_navy" }) }
    var quote by remember { mutableStateOf(profile.favoriteQuote) }
    val featPosts = remember { mutableStateListOf<String>().apply { addAll(profile.featuredPostIds) } }
    val featBooks = remember { mutableStateListOf<String>().apply { addAll(profile.featuredBookIds) } }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Customize Profile", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, "Close") }
                }
                Text("Profile Theme", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PROFILE_THEME_OPTIONS.forEach { (key, label) ->
                        val color = profileThemeColor(key)
                        Surface(
                            onClick = { theme = key },
                            shape = RoundedCornerShape(14.dp),
                            color = color.copy(alpha = if (theme == key) 0.22f else 0.08f),
                            modifier = Modifier.border(
                                width = if (theme == key) 2.dp else 0.dp,
                                color = if (theme == key) color else Color.Transparent,
                                shape = RoundedCornerShape(14.dp)
                            )
                        ) {
                            Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(Modifier.size(12.dp).clip(CircleShape).background(color))
                                Text(label, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = quote,
                    onValueChange = { quote = it.take(280) },
                    label = { Text("Favorite quote displayed on profile") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                if (myPosts.isNotEmpty()) {
                    Text("Featured Poems / Posts (up to 6)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Column(Modifier.heightIn(max = 140.dp).verticalScroll(rememberScrollState())) {
                        myPosts.take(15).forEach { p ->
                            val checked = p.id in featPosts
                            Row(
                                Modifier.fillMaxWidth().clickable {
                                    if (checked) featPosts.remove(p.id) else if (featPosts.size < 6) featPosts.add(p.id)
                                },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = checked, onCheckedChange = {
                                    if (it && featPosts.size < 6 && p.id !in featPosts) featPosts.add(p.id) else featPosts.remove(p.id)
                                })
                                Text(p.title.ifBlank { p.body.take(36) }, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                if (myBooks.isNotEmpty()) {
                    Text("Featured Books (up to 6)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Column(Modifier.heightIn(max = 120.dp).verticalScroll(rememberScrollState())) {
                        myBooks.take(15).forEach { b ->
                            val checked = b.id in featBooks
                            Row(
                                Modifier.fillMaxWidth().clickable {
                                    if (checked) featBooks.remove(b.id) else if (featBooks.size < 6) featBooks.add(b.id)
                                },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = checked, onCheckedChange = {
                                    if (it && featBooks.size < 6 && b.id !in featBooks) featBooks.add(b.id) else featBooks.remove(b.id)
                                })
                                Text(b.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                Button(
                    onClick = {
                        onSave(theme, quote, featPosts.toList(), featBooks.toList())
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepNavy, contentColor = PureWhite)
                ) {
                    Text("Save Customization")
                }
            }
        }
    }
}

@Composable
fun WeeklyAwardsShowcaseRow(
    awards: List<WeeklyAward>,
    onWinnerClick: (String) -> Unit
) {
    if (awards.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Default.EmojiEvents, null, tint = LiteraryGold, modifier = Modifier.size(20.dp))
            Text("Writer of the Week", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(awards, key = { it.id }) { aw ->
                Card(
                    modifier = Modifier.width(230.dp).clickable { onWinnerClick(aw.winnerUserId) },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = DeepNavy)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(aw.category, color = LiteraryGold, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            WriterAvatar(aw.winnerName, aw.winnerAvatarKey, aw.winnerAvatarData, sizeDp = 42)
                            Column {
                                Text(aw.winnerName, color = PureWhite, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(aw.weekLabel, color = PureWhite.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        if (aw.workTitle.isNotBlank()) {
                            Text("“${aw.workTitle}”", color = PureWhite.copy(alpha = 0.9f), fontStyle = FontStyle.Italic, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (aw.note.isNotBlank()) {
                            Text(aw.note, color = PureWhite.copy(alpha = 0.75f), style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}
