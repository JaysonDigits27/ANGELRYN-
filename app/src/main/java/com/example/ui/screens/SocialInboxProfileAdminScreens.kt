package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ACTIVITY_MOOD_PRESETS
import com.example.data.APP_SHARE_URL
import com.example.data.APP_TAGLINE
import com.example.data.AVATAR_PRESETS
import com.example.data.AiTaskKind
import com.example.data.Book
import com.example.data.Bookmark
import com.example.data.COMMUNITY_GUIDELINES
import com.example.data.COVER_THEMES
import com.example.data.Challenge
import com.example.data.FOUNDER_DISPLAY_CREDIT
import com.example.data.FriendStatus
import com.example.data.NotificationItem
import com.example.data.NotificationType
import com.example.data.Post
import com.example.data.ReportItem
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.isCurrentlyOnline
import com.example.data.lastSeenLabel
import com.example.data.relativeTimeLabel
import com.example.ui.components.WriterAvatar
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.PureWhite
import com.example.util.MediaUtils
import com.example.viewmodel.AiUiState
import kotlinx.coroutines.launch

@Composable
fun NotificationsScreen(
    notificationsState: UiState<List<NotificationItem>>,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit = {}
) {
    val hasUnread = (notificationsState as? UiState.Success)?.data?.any { !it.readStatus } == true

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Notifications", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "Followers, reactions, comments, book reviews & challenge updates",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (hasUnread) {
                    TextButton(
                        onClick = onMarkAllRead,
                        modifier = Modifier.testTag("mark_all_notifications_read")
                    ) {
                        Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Mark all read")
                    }
                }
            }
        }

        when (notificationsState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> item { Text(notificationsState.message, color = MaterialTheme.colorScheme.error) }
            is UiState.Success -> {
                val itemsList = notificationsState.data
                if (itemsList.isEmpty()) {
                    item {
                        EmptyLiteraryState(
                            title = "Quiet Inbox",
                            subtitle = "When readers react to your poems, review your books, or follow you, alerts appear here."
                        )
                    }
                } else {
                    items(itemsList, key = { it.id }) { notif ->
                        val type = NotificationType.fromRaw(notif.type)
                        val timeText = notif.createdAt.relativeTimeLabel()
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { if (!notif.readStatus) onMarkRead(notif.id) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (notif.readStatus) {
                                    MaterialTheme.colorScheme.surface
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                }
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (notif.readStatus) Icons.Default.Notifications else Icons.Default.MarkEmailUnread,
                                    contentDescription = null,
                                    tint = if (notif.readStatus) MaterialTheme.colorScheme.onSurfaceVariant else LavenderAccent
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(type.label, style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
                                        if (timeText.isNotBlank()) {
                                            Text(
                                                text = timeText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text(notif.message, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    currentUser: UserProfile?,
    userPosts: List<Post>,
    userBooks: List<Book>,
    bookmarks: List<Bookmark>,
    leaderboard: List<UserProfile>,
    categories: List<String>,
    friendsCount: Int = 0,
    pendingFriendRequests: Int = 0,
    isAdmin: Boolean,
    appearOnline: Boolean = true,
    onToggleAppearOnline: (Boolean) -> Unit = {},
    onUpdateActivityMood: (String) -> Unit = {},
    onUpdateProfile: (
        username: String,
        displayName: String,
        bio: String,
        favCategory: String,
        avatarKey: String,
        avatarData: String?,
        coverTheme: String,
        publicAccount: Boolean
    ) -> Unit,
    onOpenFriends: () -> Unit = {},
    onOpenAiStudio: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onOpenDeveloperProfile: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var showEditSheet by remember { mutableStateOf(false) }
    var showGuidelines by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf("Works") }

    val profile = currentUser ?: UserProfile(displayName = "ANGELRYN Poet", username = "poet")
    val isShownOnline = appearOnline && profile.isCurrentlyOnline()
    val coverBrush = when (profile.coverTheme) {
        "royal_navy" -> Brush.linearGradient(listOf(DeepNavy, Color(0xFF1F4280)))
        "sampaguita_dawn" -> Brush.linearGradient(listOf(Color(0xFF282056), Color(0xFF8C6BB1)))
        "botanical_ink" -> Brush.linearGradient(listOf(Color(0xFF102A3A), DeepNavy))
        else -> Brush.linearGradient(listOf(DeepNavy, Color(0xFF3E2D7D)))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Cover & Profile Portfolio Header
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .background(coverBrush)
                            .padding(16.dp),
                        contentAlignment = Alignment.BottomEnd
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0x44FFFFFF)
                        ) {
                            Text(
                                text = if (profile.publicAccount) "Public Portfolio" else "Private Account",
                                color = PureWhite,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                WriterAvatar(
                                    displayName = profile.displayName,
                                    avatarKey = profile.avatarKey,
                                    avatarData = profile.avatarData,
                                    sizeDp = 62,
                                    isOnline = isShownOnline
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(profile.displayName, style = MaterialTheme.typography.headlineSmall)
                                    Text(
                                        text = "@${profile.username} • ${profile.favoriteCategory}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    val statusText = buildString {
                                        append(if (isShownOnline) "Online now" else "Quiet / Away mode")
                                        if (profile.activityStatus.isNotBlank()) {
                                            append(" • ${profile.activityStatus}")
                                        }
                                    }
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isShownOnline) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showEditSheet = true },
                                modifier = Modifier.testTag("edit_profile_button")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit profile")
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Text(profile.bio, style = MaterialTheme.typography.bodyMedium)

                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            StatPill("Poems", "${profile.poemsCount}")
                            StatPill("Books", "${profile.booksCount}")
                            StatPill("Followers", "${profile.followersCount}")
                            StatPill("Following", "${profile.followingCount}")
                            StatPill("Likes", "${profile.likesReceivedCount}")
                        }
                    }
                }
            }
        }

        // Live Writing Mood & Presence Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Live Presence & Writing Mood", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (appearOnline) "Visible in Active Writers strip" else "Hidden from Active Writers",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = appearOnline,
                            onCheckedChange = onToggleAppearOnline,
                            modifier = Modifier.testTag("appear_online_switch")
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ACTIVITY_MOOD_PRESETS.forEach { (value, label) ->
                            FilterChip(
                                selected = profile.activityStatus == value,
                                onClick = { onUpdateActivityMood(value) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }

        // Action Bar: Friends, AI Studio, Share App, Admin Dashboard, Guidelines, Sign Out
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onOpenFriends,
                    modifier = Modifier.testTag("profile_friends_button")
                ) {
                    Icon(Icons.Default.Group, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (pendingFriendRequests > 0) "Friends ($friendsCount • $pendingFriendRequests new)"
                        else "Friends ($friendsCount)"
                    )
                }
                Button(onClick = onOpenAiStudio) {
                    Icon(Icons.Default.AutoAwesome, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("AI Writing Studio")
                }
                OutlinedButton(
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Read my poetry & join me on ANGELRYN — \"$APP_TAGLINE\" $APP_SHARE_URL"
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share ANGELRYN"))
                    },
                    modifier = Modifier.testTag("share_angelryn_profile_button")
                ) {
                    Icon(Icons.Default.Share, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share App")
                }
                if (isAdmin) {
                    Button(
                        onClick = onOpenAdminDashboard,
                        colors = ButtonDefaults.buttonColors(containerColor = LiteraryGold, contentColor = DeepNavy),
                        modifier = Modifier.testTag("open_admin_dashboard_button")
                    ) {
                        Icon(Icons.Default.AdminPanelSettings, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Admin Dashboard")
                    }
                }
                OutlinedButton(onClick = { showGuidelines = true }) {
                    Icon(Icons.Default.Shield, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Guidelines")
                }
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sign Out")
                }
            }
        }

        // Achievement Badges
        item {
            Card(shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.EmojiEvents, null, tint = LiteraryGold)
                        Spacer(Modifier.width(6.dp))
                        Text("Writer Achievements (${profile.points} pts)", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        profile.badges.ifEmpty { listOf("Poetry Contributor") }.forEach { badge ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = "✦ $badge",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Community Recognition Leaderboard
        if (leaderboard.isNotEmpty()) {
            item {
                Card(shape = RoundedCornerShape(18.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Community Recognition Board", style = MaterialTheme.typography.titleMedium)
                        leaderboard.take(5).forEachIndexed { idx, w ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("#${idx + 1} ${w.displayName}", style = MaterialTheme.typography.bodyMedium)
                                Text("${w.points} pts", style = MaterialTheme.typography.labelLarge, color = LavenderAccent)
                            }
                        }
                    }
                }
            }
        }

        // Portfolio Tabs
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Works (${userPosts.size})", "Books (${userBooks.size})", "Bookmarks (${bookmarks.size})").forEach { label ->
                    val key = label.substringBefore(" ")
                    FilterChip(
                        selected = activeTab == key,
                        onClick = { activeTab = key },
                        label = { Text(label) }
                    )
                }
            }
        }

        when (activeTab) {
            "Works" -> {
                if (userPosts.isEmpty()) {
                    item { Text("No published works yet.", style = MaterialTheme.typography.bodySmall) }
                } else {
                    items(userPosts, key = { "my_${it.id}" }) { p ->
                        Card(shape = RoundedCornerShape(14.dp)) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("${p.postType} • ${p.category}", style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
                                Text(p.title.ifBlank { "Untitled" }, style = MaterialTheme.typography.titleMedium)
                                Text(p.body, maxLines = 3, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
            "Books" -> {
                if (userBooks.isEmpty()) {
                    item { Text("No published books yet.", style = MaterialTheme.typography.bodySmall) }
                } else {
                    items(userBooks, key = { "myb_${it.id}" }) { b ->
                        Card(shape = RoundedCornerShape(14.dp)) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(b.title, style = MaterialTheme.typography.titleMedium)
                                Text("${b.chapterCount} Chapters • ★ ${"%.1f".format(b.averageRating)}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
            else -> {
                if (bookmarks.isEmpty()) {
                    item { Text("No bookmarked poems yet.", style = MaterialTheme.typography.bodySmall) }
                } else {
                    items(bookmarks, key = { it.postId }) { bm ->
                        Card(shape = RoundedCornerShape(14.dp)) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(bm.postTitle, style = MaterialTheme.typography.titleSmall)
                                Text("by ${bm.authorName} • ${bm.category}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditSheet) {
        EditProfileDialog(
            profile = profile,
            categories = categories,
            onDismiss = { showEditSheet = false },
            onSave = { username, display, bio, cat, avatarKey, avatarData, cover, isPublic ->
                onUpdateProfile(username, display, bio, cat, avatarKey, avatarData, cover, isPublic)
                showEditSheet = false
            }
        )
    }

    if (showGuidelines) {
        CommunityGuidelinesDialog(
            onDismiss = { showGuidelines = false },
            onCheckDeveloperProfile = onOpenDeveloperProfile
        )
    }
}

@Composable
private fun StatPill(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun EditProfileDialog(
    profile: UserProfile,
    categories: List<String>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String?, String, Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var username by remember { mutableStateOf(profile.username) }
    var displayName by remember { mutableStateOf(profile.displayName) }
    var bio by remember { mutableStateOf(profile.bio) }
    var favCat by remember { mutableStateOf(profile.favoriteCategory) }
    var avatarKey by remember { mutableStateOf(profile.avatarKey) }
    var avatarData by remember { mutableStateOf(profile.avatarData) }
    var coverTheme by remember { mutableStateOf(profile.coverTheme) }
    var publicAccount by remember { mutableStateOf(profile.publicAccount) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                avatarData = MediaUtils.uriToCompressedBase64(context, uri, maxDim = 320, quality = 70)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Writer Profile") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        avatarPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (avatarData != null) "Photo Selected (Tap to Change)" else "Upload Profile Picture")
                }
                OutlinedTextField(value = displayName, onValueChange = { displayName = it }, label = { Text("Display Name") }, singleLine = true)
                OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username") }, singleLine = true)
                OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Biography") }, maxLines = 4)

                Text("Favorite Poetry Category", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { cat ->
                        FilterChip(selected = favCat == cat, onClick = { favCat = cat }, label = { Text(cat) })
                    }
                }

                Text("Avatar Style", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AVATAR_PRESETS.forEach { (k, label) ->
                        FilterChip(selected = avatarKey == k, onClick = { avatarKey = k }, label = { Text(label) })
                    }
                }

                Text("Cover Theme", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    COVER_THEMES.forEach { (k, label) ->
                        FilterChip(selected = coverTheme == k, onClick = { coverTheme = k }, label = { Text(label) })
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Public Discoverable Profile", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = publicAccount, onCheckedChange = { publicAccount = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(username, displayName, bio, favCat, avatarKey, avatarData, coverTheme, publicAccount) },
                enabled = displayName.isNotBlank() && username.trim().length >= 2
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WriterPortfolioDialog(
    writer: UserProfile,
    writerPosts: List<Post>,
    writerBooks: List<Book> = emptyList(),
    isFollowing: Boolean,
    isBlocked: Boolean,
    isOnline: Boolean = false,
    friendStatus: FriendStatus = FriendStatus.NONE,
    onDismiss: () -> Unit,
    onToggleFollow: () -> Unit,
    onFriendAction: () -> Unit = {},
    onMessageClick: () -> Unit,
    onOpenBook: (Book) -> Unit = {},
    onToggleBlock: () -> Unit,
    onReportUser: () -> Unit
) {
    val context = LocalContext.current
    val writerIsOnline = isOnline || writer.isCurrentlyOnline()
    var activeSection by remember { mutableStateOf("Works") }
    var expandedPost by remember { mutableStateOf<Post?>(null) }

    val coverBrush = when (writer.coverTheme) {
        "royal_navy" -> Brush.linearGradient(listOf(DeepNavy, Color(0xFF1F4280)))
        "sampaguita_dawn" -> Brush.linearGradient(listOf(Color(0xFF282056), Color(0xFF8C6BB1)))
        "botanical_ink" -> Brush.linearGradient(listOf(Color(0xFF102A3A), DeepNavy))
        else -> Brush.linearGradient(listOf(DeepNavy, Color(0xFF3E2D7D)))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(coverBrush)
                        .padding(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0x44FFFFFF),
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Text(
                            text = if (writer.publicAccount) writer.favoriteCategory else "Private Profile",
                            color = PureWhite,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.align(Alignment.BottomStart),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WriterAvatar(
                            displayName = writer.displayName,
                            avatarKey = writer.avatarKey,
                            avatarData = writer.avatarData,
                            sizeDp = 48,
                            isOnline = writerIsOnline
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = writer.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "@${writer.username} • ${writer.lastSeenLabel()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (writerIsOnline) Color(0xFF9BF0B8) else Color(0xFFE0E5FF),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (writer.activityStatus.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = "✨ ${writer.activityStatus}",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Text(
                    text = writer.bio.ifBlank { "Sharing words and poetry on ANGELRYN." },
                    style = MaterialTheme.typography.bodyMedium
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        StatPill("Poems", "${maxOf(writer.poemsCount, writerPosts.size.toLong())}")
                        StatPill("Books", "${maxOf(writer.booksCount, writerBooks.size.toLong())}")
                        StatPill("Followers", "${writer.followersCount}")
                        StatPill("Points", "${writer.points}")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onToggleFollow,
                        modifier = Modifier.weight(1f).testTag("stalk_follow_button")
                    ) {
                        Text(if (isFollowing) "Following" else "Follow", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onMessageClick,
                        modifier = Modifier.weight(1f).testTag("stalk_message_button")
                    ) {
                        Text("Message", maxLines = 1)
                    }
                }

                Button(
                    onClick = onFriendAction,
                    modifier = Modifier.fillMaxWidth().testTag("stalk_friend_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = when (friendStatus) {
                            FriendStatus.FRIENDS -> EmeraldSuccess
                            FriendStatus.OUTGOING_PENDING -> MaterialTheme.colorScheme.surfaceVariant
                            else -> LavenderAccent
                        },
                        contentColor = if (friendStatus == FriendStatus.OUTGOING_PENDING) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else PureWhite
                    )
                ) {
                    Icon(
                        imageVector = if (friendStatus == FriendStatus.FRIENDS) Icons.Default.Check else Icons.Default.PersonAdd,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        when (friendStatus) {
                            FriendStatus.FRIENDS -> "Friends ✓ (Tap to Unfriend)"
                            FriendStatus.OUTGOING_PENDING -> "Friend Request Pending (Cancel)"
                            FriendStatus.INCOMING_PENDING -> "Accept Friend Request"
                            FriendStatus.NONE -> "Add Friend"
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Read ${writer.displayName} (@${writer.username}) on ANGELRYN — \"$APP_TAGLINE\" $APP_SHARE_URL"
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share Writer Portfolio"))
                    }) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Share")
                    }
                    TextButton(onClick = onToggleBlock) {
                        Text(if (isBlocked) "Unblock" else "Block")
                    }
                    TextButton(onClick = onReportUser) {
                        Text("Report", color = MaterialTheme.colorScheme.error)
                    }
                }

                HorizontalDivider()

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = activeSection == "Works",
                        onClick = { activeSection = "Works" },
                        label = { Text("Works (${writerPosts.size})") }
                    )
                    FilterChip(
                        selected = activeSection == "Books",
                        onClick = { activeSection = "Books" },
                        label = { Text("Books (${writerBooks.size})") }
                    )
                    FilterChip(
                        selected = activeSection == "About",
                        onClick = { activeSection = "About" },
                        label = { Text("About") }
                    )
                }

                when (activeSection) {
                    "Works" -> {
                        if (writerPosts.isEmpty()) {
                            Text("No public poems or posts yet.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            writerPosts.take(8).forEach { p ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { expandedPost = p }
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = p.title.ifBlank { p.postType },
                                                style = MaterialTheme.typography.titleSmall,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "♥ ${p.likesCount} • 💬 ${p.commentsCount}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = LavenderAccent
                                            )
                                        }
                                        Text(
                                            text = p.body,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Text(
                                            text = "${p.category} • ${p.createdAt.relativeTimeLabel()} • Tap to read",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    "Books" -> {
                        if (writerBooks.isEmpty()) {
                            Text("No published books on the Digital Bookshelf yet.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            writerBooks.forEach { book ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenBook(book) }
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(book.title, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "${book.category} • ${book.chapterCount} ch • ★ ${String.format("%.1f", book.averageRating)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LavenderAccent
                                        )
                                        Text(
                                            text = book.synopsis,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Favorite Category: ${writer.favoriteCategory}", style = MaterialTheme.typography.bodyMedium)
                            Text("Following: ${writer.followingCount} • Likes Received: ${writer.likesReceivedCount}", style = MaterialTheme.typography.bodySmall)
                            if (writer.badges.isNotEmpty()) {
                                Text("Literary Badges", style = MaterialTheme.typography.labelLarge)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    writer.badges.forEach { badge ->
                                        AssistChip(
                                            onClick = {},
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Default.EmojiEvents,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp),
                                                    tint = LiteraryGold
                                                )
                                            },
                                            label = { Text(badge, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )

    expandedPost?.let { piece ->
        AlertDialog(
            onDismissRequest = { expandedPost = null },
            title = { Text(piece.title.ifBlank { piece.postType }) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${piece.authorName} • ${piece.category} • ${piece.createdAt.relativeTimeLabel()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = LavenderAccent
                    )
                    Text(piece.body, style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                TextButton(onClick = { expandedPost = null }) { Text("Done") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiPoetryStudioScreen(
    aiState: AiUiState,
    onRunAi: (AiTaskKind, String, String) -> Unit,
    onResetAi: () -> Unit,
    onBack: () -> Unit
) {
    var selectedTask by remember { mutableStateOf(AiTaskKind.WRITING_PROMPT) }
    var draftInput by remember { mutableStateOf("") }
    var targetLanguage by remember { mutableStateOf("Tagalog") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column {
                Text("AI Poetry Studio", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "Optional literary companion • Human authorship comes first",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AiTaskKind.entries.forEach { task ->
                FilterChip(
                    selected = selectedTask == task,
                    onClick = { selectedTask = task },
                    label = { Text(task.label) }
                )
            }
        }

        Text(selectedTask.description, style = MaterialTheme.typography.bodySmall, color = LavenderAccent)

        if (selectedTask == AiTaskKind.TRANSLATE_POETRY) {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Tagalog", "Ilocano", "English", "Cebuano", "Spanish").forEach { lang ->
                    FilterChip(selected = targetLanguage == lang, onClick = { targetLanguage = lang }, label = { Text(lang) })
                }
            }
        }

        OutlinedTextField(
            value = draftInput,
            onValueChange = { draftInput = it },
            label = { Text("Enter poem draft, word, or mood...") },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 130.dp)
        )

        Button(
            onClick = { onRunAi(selectedTask, draftInput, targetLanguage) },
            enabled = aiState !is AiUiState.Loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.AutoAwesome, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Generate ${selectedTask.label}")
        }

        when (aiState) {
            is AiUiState.Loading -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Consulting the AI Muse...")
                }
            }
            is AiUiState.Streaming -> {
                Card(shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("AI-Generated Suggestion", style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
                        Spacer(Modifier.height(6.dp))
                        Text(aiState.text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            is AiUiState.Success -> {
                Card(shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("AI-Generated Suggestion", style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
                        Spacer(Modifier.height(6.dp))
                        Text(aiState.text, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = onResetAi) { Text("Clear Output") }
                    }
                }
            }
            is AiUiState.Error -> {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Text(aiState.message, modifier = Modifier.padding(14.dp))
                }
            }
            AiUiState.Idle -> Unit
        }
    }
}

@Composable
fun AdminDashboardScreen(
    users: List<UserProfile>,
    posts: List<Post>,
    books: List<Book>,
    reports: List<ReportItem>,
    challenges: List<Challenge>,
    onToggleFeaturePost: (Post) -> Unit,
    onToggleHidePost: (Post) -> Unit,
    onToggleFeatureBook: (Book) -> Unit,
    onToggleSuspendUser: (UserProfile) -> Unit,
    onResolveReport: (String, String) -> Unit,
    onCloseChallenge: (String) -> Unit,
    onCreateCategory: (String) -> Unit,
    onPublishAnnouncement: (String, String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var section by remember { mutableStateOf("Analytics") }
    var newCategory by remember { mutableStateOf("") }
    var annTitle by remember { mutableStateOf("") }
    var annBody by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("Publisher Admin Dashboard", style = MaterialTheme.typography.headlineSmall)
                    Text(FOUNDER_DISPLAY_CREDIT, style = MaterialTheme.typography.bodySmall, color = LiteraryGold)
                }
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Analytics", "Reports", "Posts", "Books", "Users", "Challenges", "Broadcast").forEach { tab ->
                    FilterChip(selected = section == tab, onClick = { section = tab }, label = { Text(tab) })
                }
            }
        }

        when (section) {
            "Analytics" -> {
                item {
                    Card(shape = RoundedCornerShape(18.dp)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("ANGELRYN Platform Pulse", style = MaterialTheme.typography.titleLarge)
                            Text("Registered Writers: ${users.size}")
                            Text("Published Pieces: ${posts.size}")
                            Text("Digital Books: ${books.size}")
                            Text("Open Moderation Reports: ${reports.count { it.status == "OPEN" }}")
                            Text("Active Challenges: ${challenges.count { it.status == "ACTIVE" }}")
                        }
                    }
                }
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Launch & Share Readiness", style = MaterialTheme.typography.titleMedium)
                            Text("• Google Sign-In & App Check: Active", style = MaterialTheme.typography.bodySmall)
                            Text("• Cloud Firestore & Security Rules: Verified", style = MaterialTheme.typography.bodySmall)
                            Text("• Share Link: $APP_SHARE_URL", style = MaterialTheme.typography.bodySmall, color = LavenderAccent)
                            Button(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "ANGELRYN — \"$APP_TAGLINE\" Official Launch by $FOUNDER_DISPLAY_CREDIT: $APP_SHARE_URL"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share ANGELRYN Launch Link"))
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Share, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share Official Launch Link")
                            }
                        }
                    }
                }
            }
            "Reports" -> {
                items(reports, key = { it.id }) { rep ->
                    Card(shape = RoundedCornerShape(14.dp)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${rep.targetType} • ${rep.status}", style = MaterialTheme.typography.labelLarge, color = LavenderAccent)
                            Text(rep.reason, style = MaterialTheme.typography.bodyMedium)
                            if (rep.status == "OPEN") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { onResolveReport(rep.id, "RESOLVED") }) { Text("Resolve") }
                                    OutlinedButton(onClick = { onResolveReport(rep.id, "DISMISSED") }) { Text("Dismiss") }
                                }
                            }
                        }
                    }
                }
            }
            "Posts" -> {
                items(posts, key = { "adm_p_${it.id}" }) { p ->
                    Card(shape = RoundedCornerShape(14.dp)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${p.title.ifBlank { p.postType }} by ${p.authorName}", style = MaterialTheme.typography.titleSmall)
                            Text("Visibility: ${p.visibility} • Featured: ${p.featured}", style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AssistChip(onClick = { onToggleFeaturePost(p) }, label = { Text(if (p.featured) "Unfeature" else "Feature") })
                                AssistChip(onClick = { onToggleHidePost(p) }, label = { Text(if (p.visibility == "HIDDEN") "Restore" else "Hide") })
                            }
                        }
                    }
                }
            }
            "Books" -> {
                items(books, key = { "adm_b_${it.id}" }) { b ->
                    Card(shape = RoundedCornerShape(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(b.title, style = MaterialTheme.typography.titleSmall)
                                Text("by ${b.authorName} • Featured: ${b.featured}", style = MaterialTheme.typography.bodySmall)
                            }
                            Button(onClick = { onToggleFeatureBook(b) }) {
                                Text(if (b.featured) "Unfeature" else "Feature")
                            }
                        }
                    }
                }
            }
            "Users" -> {
                items(users, key = { "adm_u_${it.userId}" }) { u ->
                    Card(shape = RoundedCornerShape(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${u.displayName} (@${u.username})", style = MaterialTheme.typography.titleSmall)
                                Text(if (u.suspended) "SUSPENDED" else "Active • ${u.poemsCount} poems", style = MaterialTheme.typography.bodySmall)
                            }
                            OutlinedButton(onClick = { onToggleSuspendUser(u) }) {
                                Text(if (u.suspended) "Reinstate" else "Suspend")
                            }
                        }
                    }
                }
            }
            "Challenges" -> {
                items(challenges, key = { "adm_c_${it.id}" }) { c ->
                    Card(shape = RoundedCornerShape(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.title, style = MaterialTheme.typography.titleSmall)
                                Text("${c.status} • ${c.entriesCount} entries", style = MaterialTheme.typography.bodySmall)
                            }
                            if (c.status == "ACTIVE") {
                                OutlinedButton(onClick = { onCloseChallenge(c.id) }) { Text("Close") }
                            }
                        }
                    }
                }
            }
            else -> {
                item {
                    Card(shape = RoundedCornerShape(16.dp)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Publish Official Announcement", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(value = annTitle, onValueChange = { annTitle = it }, label = { Text("Announcement Title") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = annBody, onValueChange = { annBody = it }, label = { Text("Message") }, modifier = Modifier.fillMaxWidth())
                            Button(
                                onClick = {
                                    onPublishAnnouncement(annTitle, annBody)
                                    annTitle = ""
                                    annBody = ""
                                },
                                enabled = annTitle.isNotBlank() && annBody.isNotBlank()
                            ) { Text("Broadcast Announcement") }
                        }
                    }
                }
                item {
                    Card(shape = RoundedCornerShape(16.dp)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Add Poetry Category", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(value = newCategory, onValueChange = { newCategory = it }, label = { Text("Category Name") }, modifier = Modifier.fillMaxWidth())
                            Button(
                                onClick = {
                                    onCreateCategory(newCategory)
                                    newCategory = ""
                                },
                                enabled = newCategory.isNotBlank()
                            ) { Text("Add Category") }
                        }
                    }
                }
            }
        }
    }
}
