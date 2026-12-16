package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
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
import com.example.data.PaymentConfig
import com.example.data.Post
import com.example.data.PostType
import com.example.data.ReactionType
import com.example.data.ReportItem
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VERIFICATION_FEE_PHP
import com.example.data.VerificationFeatureType
import com.example.data.VerificationRequest
import com.example.data.VerificationStatus
import com.example.data.VerifiedBadgeTier
import com.example.data.badgeTier
import com.example.data.dateTimeLabel
import com.example.data.isCurrentlyOnline
import com.example.data.lastSeenLabel
import com.example.data.relativeTimeLabel
import com.example.ui.components.EditPostDialog
import com.example.ui.components.PostCard
import com.example.ui.components.VerifiedBadgeIcon
import com.example.ui.components.WriterAvatar
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RosePoetry
import com.example.util.MediaUtils
import com.example.viewmodel.AiUiState
import kotlinx.coroutines.launch

@Composable
fun NotificationsScreen(
    notificationsState: UiState<List<NotificationItem>>,
    writersById: Map<String, UserProfile> = emptyMap(),
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit = {},
    onNotificationClick: (NotificationItem) -> Unit = {},
    onBadgeClick: (VerifiedBadgeTier, UserProfile?) -> Unit = { _, _ -> }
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
                        text = "Tap any alert to open the post, comment, profile, chat, or NGL whisper",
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
                            subtitle = "When readers react to your poems, review your books, message you, or follow you, alerts appear here."
                        )
                    }
                } else {
                    items(itemsList, key = { it.id }) { notif ->
                        val type = NotificationType.fromRaw(notif.type)
                        val isAnon = type == NotificationType.ANONYMOUS_MESSAGE || notif.actorId == "anonymous"
                        val senderProfile = if (!isAnon) writersById[notif.actorId] else null
                        val senderBadge = senderProfile?.badgeTier() ?: VerifiedBadgeTier.NONE
                        val displaySender = if (isAnon) {
                            "Anonymous Whisper"
                        } else {
                            notif.actorName.ifBlank { senderProfile?.displayName ?: type.label }
                        }
                        val senderUsername = if (isAnon) "" else notif.actorUsername.ifBlank { senderProfile?.username.orEmpty() }
                        val dateTimeText = notif.createdAt.dateTimeLabel()
                        val relTimeText = notif.createdAt.relativeTimeLabel()

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("notification_item_${notif.id}")
                                .clickable {
                                    if (!notif.readStatus) onMarkRead(notif.id)
                                    onNotificationClick(notif)
                                },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (notif.readStatus) {
                                    MaterialTheme.colorScheme.surface
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                }
                            ),
                            border = BorderStroke(
                                width = if (notif.readStatus) 1.dp else 1.5.dp,
                                color = if (notif.readStatus) MaterialTheme.colorScheme.outline.copy(alpha = 0.35f) else LavenderAccent
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isAnon) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(DeepNavy),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MarkEmailUnread,
                                            contentDescription = "Anonymous notification",
                                            tint = LavenderAccent,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                } else {
                                    WriterAvatar(
                                        displayName = displaySender,
                                        avatarKey = notif.actorAvatarKey.ifBlank { senderProfile?.avatarKey ?: "quill_navy" },
                                        avatarData = notif.actorAvatarData ?: senderProfile?.avatarData,
                                        sizeDp = 46,
                                        isOnline = senderProfile?.isCurrentlyOnline() == true
                                    )
                                }

                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = displaySender,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = if (notif.readStatus) FontWeight.SemiBold else FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (senderBadge != VerifiedBadgeTier.NONE) {
                                                Spacer(Modifier.width(4.dp))
                                                VerifiedBadgeIcon(
                                                    tier = senderBadge,
                                                    sizeDp = 14,
                                                    onClick = { onBadgeClick(senderBadge, senderProfile) }
                                                )
                                            }
                                            if (senderUsername.isNotBlank()) {
                                                Spacer(Modifier.width(5.dp))
                                                Text(
                                                    text = "@$senderUsername",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = LavenderAccent.copy(alpha = 0.15f)
                                        ) {
                                            Text(
                                                text = type.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = LavenderAccent,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = notif.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "$dateTimeText ($relTimeText)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (!notif.readStatus) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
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
    likedPosts: Map<String, String> = emptyMap(),
    friendsCount: Int = 0,
    pendingFriendRequests: Int = 0,
    isAdmin: Boolean,
    appearOnline: Boolean = true,
    onToggleAppearOnline: (Boolean) -> Unit = {},
    onUpdateActivityMood: (String) -> Unit = {},
    onUpdateProfile: (
        username: String,
        displayName: String,
        nickname: String,
        gender: String,
        location: String,
        bio: String,
        favCategory: String,
        avatarKey: String,
        avatarData: String?,
        coverTheme: String,
        coverData: String?,
        publicAccount: Boolean
    ) -> Unit,
    onCopyFeedback: () -> Unit = {},
    onReact: (Post, ReactionType) -> Unit = { _, _ -> },
    onCommentClick: (Post) -> Unit = {},
    onBookmarkClick: (Post) -> Unit = {},
    onShareClick: (Post) -> Unit = {},
    onEditPost: (Post, String, String, String, List<String>) -> Unit = { _, _, _, _, _ -> },
    onChangeVisibility: (Post, String) -> Unit = { _, _ -> },
    onDeletePost: (Post) -> Unit = {},
    onWatchReelClick: () -> Unit = {},
    onOpenBook: (Book) -> Unit = {},
    onOpenFriends: () -> Unit = {},
    onOpenNglInbox: () -> Unit = {},
    onOpenVerificationCenter: () -> Unit = {},
    onBadgeClick: (VerifiedBadgeTier) -> Unit = {},
    onOpenQuizGame: () -> Unit = {},
    onOpenAiStudio: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onOpenDeveloperProfile: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var showEditSheet by remember { mutableStateOf(false) }
    var showGuidelines by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf("Works") }
    var readingPost by remember { mutableStateOf<Post?>(null) }
    var editingPost by remember { mutableStateOf<Post?>(null) }

    val profile = currentUser ?: UserProfile(displayName = "ANGELRYN Poet", username = "poet")
    val isShownOnline = appearOnline && profile.isCurrentlyOnline()
    val coverBitmap = MediaUtils.rememberBase64Bitmap(profile.coverData)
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
        // Facebook-style Cover, Avatar, Intro & Stats Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Column {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .background(coverBrush)
                                .clickable { showEditSheet = true }
                        ) {
                            if (coverBitmap != null) {
                                Image(
                                    bitmap = coverBitmap.asImageBitmap(),
                                    contentDescription = "Profile cover photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color(0x330A1124))
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0x660F1E3D),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = if (profile.publicAccount) "Public Profile" else "Private Account",
                                    color = PureWhite,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0x880F1E3D),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(12.dp)
                                    .clickable { showEditSheet = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.CameraAlt, contentDescription = null, tint = PureWhite, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Edit Cover", color = PureWhite, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .padding(start = 16.dp, top = 104.dp)
                                .border(4.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                .clip(CircleShape)
                                .clickable { showEditSheet = true }
                        ) {
                            WriterAvatar(
                                displayName = profile.displayName,
                                avatarKey = profile.avatarKey,
                                avatarData = profile.avatarData,
                                sizeDp = 86,
                                isOnline = isShownOnline
                            )
                        }
                    }

                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = buildString {
                                    append(profile.displayName)
                                    if (profile.nickname.isNotBlank()) {
                                        append(" (${profile.nickname})")
                                    }
                                },
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            val myBadge = profile.badgeTier()
                            if (myBadge != VerifiedBadgeTier.NONE) {
                                VerifiedBadgeIcon(
                                    tier = myBadge,
                                    sizeDp = 16,
                                    showLabel = true,
                                    onClick = { onBadgeClick(myBadge) }
                                )
                            }
                        }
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

                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { showEditSheet = true },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 38.dp)
                                .testTag("edit_profile_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Edit Profile & Intro", style = MaterialTheme.typography.labelMedium)
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            StatPill("Poems", "${maxOf(profile.poemsCount, userPosts.size.toLong())}")
                            StatPill("Books", "${maxOf(profile.booksCount, userBooks.size.toLong())}")
                            StatPill("Followers", "${profile.followersCount}")
                            StatPill("Following", "${profile.followingCount}")
                            StatPill("Likes", "${profile.likesReceivedCount}")
                        }
                    }
                }
            }
        }

        // Facebook-style Intro Card (Bio, Nickname, Location, Gender)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Intro", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        TextButton(onClick = { showEditSheet = true }) {
                            Text("Edit Details")
                        }
                    }
                    Text(
                        text = profile.bio.ifBlank { "Add a short bio to introduce yourself to fellow poets." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (profile.bio.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                    )
                    if (profile.nickname.isNotBlank()) {
                        ProfileIntroRow(
                            icon = Icons.Default.Favorite,
                            label = "Nickname: ${profile.nickname}"
                        )
                    }
                    ProfileIntroRow(
                        icon = Icons.Default.LocationOn,
                        label = if (profile.location.isNotBlank()) "Lives in ${profile.location}" else "Location not set (tap Edit Details)"
                    )
                    ProfileIntroRow(
                        icon = Icons.Default.Person,
                        label = if (profile.gender.isNotBlank()) "Gender: ${profile.gender}" else "Gender not set (tap Edit Details)"
                    )
                    ProfileIntroRow(
                        icon = Icons.Default.AutoAwesome,
                        label = "Favorite Genre: ${profile.favoriteCategory}"
                    )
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

        // Clean 2-Column Compact Shortcuts Grid (No oversized messy button clutter)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProfileCompactTile(
                        label = if (pendingFriendRequests > 0) "Friends ($friendsCount • $pendingFriendRequests)" else "Friends ($friendsCount)",
                        icon = Icons.Default.Group,
                        onClick = onOpenFriends,
                        modifier = Modifier.weight(1f).testTag("profile_friends_button")
                    )
                    ProfileCompactTile(
                        label = "Anonymous NGL",
                        icon = Icons.Default.MarkEmailUnread,
                        tint = LavenderAccent,
                        onClick = onOpenNglInbox,
                        modifier = Modifier.weight(1f).testTag("profile_ngl_button")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProfileCompactTile(
                        label = when (profile.badgeTier()) {
                            VerifiedBadgeTier.GOLD -> "Founder Perks"
                            VerifiedBadgeTier.BLUE -> if (profile.anonymousRevealUnlocked) "Verified & Perks" else "Reveal Perks (₱49)"
                            VerifiedBadgeTier.NONE -> "Get Verified (₱49)"
                        },
                        icon = Icons.Default.Verified,
                        tint = Color(0xFF0284C7),
                        onClick = onOpenVerificationCenter,
                        modifier = Modifier.weight(1f).testTag("profile_verification_button")
                    )
                    ProfileCompactTile(
                        label = "AI Quiz Game",
                        icon = Icons.Default.Quiz,
                        onClick = onOpenQuizGame,
                        modifier = Modifier.weight(1f).testTag("profile_ai_quiz_button")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProfileCompactTile(
                        label = "AI Writing Studio",
                        icon = Icons.Default.AutoAwesome,
                        tint = LavenderAccent,
                        onClick = onOpenAiStudio,
                        modifier = Modifier.weight(1f)
                    )
                    ProfileCompactTile(
                        label = "Share App",
                        icon = Icons.Default.Share,
                        tint = EmeraldSuccess,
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
                        modifier = Modifier.weight(1f).testTag("share_angelryn_profile_button")
                    )
                }
                if (isAdmin) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = LiteraryGold.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, LiteraryGold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenAdminDashboard() }
                            .testTag("open_admin_dashboard_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Default.AdminPanelSettings, null, tint = LiteraryGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Founder Control Panel", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showGuidelines = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 38.dp)
                    ) {
                        Icon(Icons.Default.Shield, null, Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Guidelines", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 38.dp).testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, null, Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Sign Out", style = MaterialTheme.typography.labelMedium)
                    }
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
                    item {
                        EmptyLiteraryState(
                            title = "No published works yet",
                            subtitle = "Your public and private poems, quote cards, photos, and reels will appear here with Edit, Privacy & Delete controls."
                        )
                    }
                } else {
                    items(userPosts, key = { "my_${it.id}" }) { p ->
                        PostCard(
                            post = p,
                            currentUserId = profile.userId,
                            userReaction = likedPosts[p.id],
                            isBookmarked = bookmarks.any { it.postId == p.id },
                            isFollowingAuthor = false,
                            isAuthorOnline = isShownOnline,
                            authorAvatarData = profile.avatarData,
                            authorBadgeTier = profile.badgeTier(),
                            onBadgeClick = { tier -> onBadgeClick(tier) },
                            onAuthorClick = {},
                            onCopyText = onCopyFeedback,
                            onReact = { r -> onReact(p, r) },
                            onCommentClick = { onCommentClick(p) },
                            onBookmarkClick = { onBookmarkClick(p) },
                            onShareClick = { onShareClick(p) },
                            onReportClick = {},
                            onEditClick = { editingPost = p },
                            onDeleteClick = { onDeletePost(p) },
                            onChangeVisibility = { vis -> onChangeVisibility(p, vis) },
                            onReadFullClick = { readingPost = p },
                            onWatchReelClick = if (p.postType == PostType.VIDEO.name || p.mediaType == "VIDEO") ({ onWatchReelClick() }) else null
                        )
                    }
                }
            }
            "Books" -> {
                if (userBooks.isEmpty()) {
                    item { Text("No published books yet.", style = MaterialTheme.typography.bodySmall) }
                } else {
                    items(userBooks, key = { "myb_${it.id}" }) { b ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenBook(b) }
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(b.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${b.category} • ${b.chapterCount} Chapters • ★ ${"%.1f".format(b.averageRating)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LavenderAccent
                                )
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
                        Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(bm.postTitle, style = MaterialTheme.typography.titleSmall)
                                Text("by ${bm.authorName} • ${bm.category}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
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

    if (showEditSheet) {
        EditProfileDialog(
            profile = profile,
            categories = categories,
            onDismiss = { showEditSheet = false },
            onSave = { username, display, nick, gender, loc, bio, cat, avatarKey, avatarData, coverTheme, coverData, isPublic ->
                onUpdateProfile(username, display, nick, gender, loc, bio, cat, avatarKey, avatarData, coverTheme, coverData, isPublic)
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
private fun ProfileIntroRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun StatPill(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditProfileDialog(
    profile: UserProfile,
    categories: List<String>,
    onDismiss: () -> Unit,
    onSave: (
        username: String,
        displayName: String,
        nickname: String,
        gender: String,
        location: String,
        bio: String,
        favCategory: String,
        avatarKey: String,
        avatarData: String?,
        coverTheme: String,
        coverData: String?,
        publicAccount: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var username by remember { mutableStateOf(profile.username) }
    var displayName by remember { mutableStateOf(profile.displayName) }
    var nickname by remember { mutableStateOf(profile.nickname) }
    var gender by remember { mutableStateOf(profile.gender) }
    var location by remember { mutableStateOf(profile.location) }
    var bio by remember { mutableStateOf(profile.bio) }
    var favCat by remember { mutableStateOf(profile.favoriteCategory) }
    var avatarKey by remember { mutableStateOf(profile.avatarKey) }
    var avatarData by remember { mutableStateOf(profile.avatarData) }
    var coverTheme by remember { mutableStateOf(profile.coverTheme) }
    var coverData by remember { mutableStateOf(profile.coverData) }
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

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                coverData = MediaUtils.uriToCompressedBase64(context, uri, maxDim = 720, quality = 72)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Profile & Intro Details") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val coverBmp = MediaUtils.rememberBase64Bitmap(coverData)
                if (coverBmp != null) {
                    Image(
                        bitmap = coverBmp.asImageBitmap(),
                        contentDescription = "Cover preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(82.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            coverPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (coverData != null) "Change Cover" else "Upload Cover Photo")
                    }
                    if (coverData != null) {
                        TextButton(onClick = { coverData = null }) { Text("Clear") }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            avatarPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (avatarData != null) "Change Photo" else "Upload Profile Pic")
                    }
                    if (avatarData != null) {
                        TextButton(onClick = { avatarData = null }) { Text("Clear") }
                    }
                }

                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nickname,
                    onValueChange = { if (it.length <= 50) nickname = it },
                    label = { Text("Nickname (e.g. Jay / Makata)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_nickname_input")
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Username") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { if (it.length <= 80) location = it },
                    label = { Text("Location (City, Country)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_location_input")
                )
                Text("Gender", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Male", "Female", "Non-binary", "Prefer not to say").forEach { g ->
                        FilterChip(
                            selected = gender == g,
                            onClick = { gender = g },
                            label = { Text(g) }
                        )
                    }
                }
                OutlinedTextField(
                    value = gender,
                    onValueChange = { if (it.length <= 40) gender = it },
                    label = { Text("Custom Gender (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_gender_input")
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Biography") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("edit_bio_input")
                )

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
                onClick = {
                    onSave(
                        username,
                        displayName,
                        nickname.trim(),
                        gender.trim(),
                        location.trim(),
                        bio,
                        favCat,
                        avatarKey,
                        avatarData,
                        coverTheme,
                        coverData,
                        publicAccount
                    )
                },
                enabled = displayName.isNotBlank() && username.trim().length >= 2,
                modifier = Modifier.testTag("save_profile_button")
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun WriterPortfolioDialog(
    writer: UserProfile,
    currentUserId: String = "",
    writerPosts: List<Post>,
    writerBooks: List<Book> = emptyList(),
    likedPosts: Map<String, String> = emptyMap(),
    bookmarks: List<Bookmark> = emptyList(),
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
    onReportUser: () -> Unit,
    onReact: (Post, ReactionType) -> Unit = { _, _ -> },
    onCommentClick: (Post) -> Unit = {},
    onBookmarkClick: (Post) -> Unit = {},
    onSharePost: (Post) -> Unit = {},
    onReportPost: (Post) -> Unit = {},
    onCopyFeedback: () -> Unit = {},
    onWatchReel: () -> Unit = {},
    onBadgeClick: (VerifiedBadgeTier, UserProfile) -> Unit = { _, _ -> },
    onSendAnonymousWhisper: (UserProfile) -> Unit = {}
) {
    val context = LocalContext.current
    val writerIsOnline = isOnline || writer.isCurrentlyOnline()
    var activeSection by remember { mutableStateOf("Works") }
    var expandedPost by remember { mutableStateOf<Post?>(null) }
    var showMenu by remember { mutableStateOf(false) }

    val coverBitmap = MediaUtils.rememberBase64Bitmap(writer.coverData)
    val coverBrush = when (writer.coverTheme) {
        "royal_navy" -> Brush.linearGradient(listOf(DeepNavy, Color(0xFF1F4280)))
        "sampaguita_dawn" -> Brush.linearGradient(listOf(Color(0xFF282056), Color(0xFF8C6BB1)))
        "botanical_ink" -> Brush.linearGradient(listOf(Color(0xFF102A3A), DeepNavy))
        else -> Brush.linearGradient(listOf(DeepNavy, Color(0xFF3E2D7D)))
    }

    BackHandler { onDismiss() }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("stalk_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    title = {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = writer.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                val badge = writer.badgeTier()
                                if (badge != VerifiedBadgeTier.NONE) {
                                    Spacer(Modifier.width(5.dp))
                                    VerifiedBadgeIcon(
                                        tier = badge,
                                        sizeDp = 16,
                                        onClick = { onBadgeClick(badge, writer) }
                                    )
                                }
                            }
                            Text(
                                text = "@${writer.username} • ${writer.lastSeenLabel()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (writerIsOnline) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Read ${writer.displayName} (@${writer.username}) on ANGELRYN — \"$APP_TAGLINE\" $APP_SHARE_URL"
                                )
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Writer Portfolio"))
                        }) {
                            Icon(Icons.Default.Share, contentDescription = "Share profile")
                        }
                        Box {
                            IconButton(onClick = { showMenu = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = "Profile options")
                            }
                            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text(if (isBlocked) "Unblock Writer" else "Block Writer") },
                                    onClick = {
                                        showMenu = false
                                        onToggleBlock()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Report Writer", color = MaterialTheme.colorScheme.error) },
                                    onClick = {
                                        showMenu = false
                                        onReportUser()
                                    }
                                )
                            }
                        }
                    }
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Facebook-style Cover + Avatar Header
                    item {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        ) {
                            Column {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(150.dp)
                                            .background(coverBrush)
                                    ) {
                                        if (coverBitmap != null) {
                                            Image(
                                                bitmap = coverBitmap.asImageBitmap(),
                                                contentDescription = "Writer cover photo",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(Color(0x330A1124))
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color(0x660F1E3D),
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(10.dp)
                                        ) {
                                            Text(
                                                text = if (writer.publicAccount) writer.favoriteCategory else "Private Profile",
                                                color = PureWhite,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .padding(start = 16.dp, top = 104.dp)
                                            .border(4.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                    ) {
                                        WriterAvatar(
                                            displayName = writer.displayName,
                                            avatarKey = writer.avatarKey,
                                            avatarData = writer.avatarData,
                                            sizeDp = 84,
                                            isOnline = writerIsOnline
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = buildString {
                                                append(writer.displayName)
                                                if (writer.nickname.isNotBlank()) {
                                                    append(" (${writer.nickname})")
                                                }
                                            },
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        val wBadge = writer.badgeTier()
                                        if (wBadge != VerifiedBadgeTier.NONE) {
                                            VerifiedBadgeIcon(
                                                tier = wBadge,
                                                sizeDp = 16,
                                                showLabel = true,
                                                onClick = { onBadgeClick(wBadge, writer) }
                                            )
                                        }
                                    }
                                    Text(
                                        text = "@${writer.username} • ${writer.lastSeenLabel()}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (writerIsOnline) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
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

                                    OutlinedButton(
                                        onClick = { onSendAnonymousWhisper(writer) },
                                        modifier = Modifier.fillMaxWidth().testTag("stalk_ngl_button")
                                    ) {
                                        Icon(Icons.Default.MarkEmailUnread, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Send Anonymous NGL Whisper")
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceEvenly
                                        ) {
                                            StatPill("Poems", "${maxOf(writer.poemsCount, writerPosts.size.toLong())}")
                                            StatPill("Books", "${maxOf(writer.booksCount, writerBooks.size.toLong())}")
                                            StatPill("Followers", "${writer.followersCount}")
                                            StatPill("Points", "${writer.points}")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Facebook-style Intro Section
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Intro", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = writer.bio.ifBlank { "Sharing words and poetry on ANGELRYN." },
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                if (writer.nickname.isNotBlank()) {
                                    ProfileIntroRow(Icons.Default.Favorite, "Nickname: ${writer.nickname}")
                                }
                                if (writer.location.isNotBlank()) {
                                    ProfileIntroRow(Icons.Default.LocationOn, "Lives in ${writer.location}")
                                }
                                if (writer.gender.isNotBlank()) {
                                    ProfileIntroRow(Icons.Default.Person, "Gender: ${writer.gender}")
                                }
                                ProfileIntroRow(Icons.Default.AutoAwesome, "Favorite Genre: ${writer.favoriteCategory}")
                            }
                        }
                    }

                    // Section Tabs
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = activeSection == "Works",
                                onClick = { activeSection = "Works" },
                                label = { Text("Posts (${writerPosts.size})") }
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
                    }

                    when (activeSection) {
                        "Works" -> {
                            if (writerPosts.isEmpty()) {
                                item {
                                    EmptyLiteraryState(
                                        title = "No public works yet",
                                        subtitle = "When ${writer.displayName} publishes public poems, photos, or reels, you can read and interact with them all here."
                                    )
                                }
                            } else {
                                items(writerPosts, key = { "stalk_${it.id}" }) { p ->
                                    PostCard(
                                        post = p,
                                        currentUserId = currentUserId,
                                        userReaction = likedPosts[p.id],
                                        isBookmarked = bookmarks.any { it.postId == p.id },
                                        isFollowingAuthor = isFollowing,
                                        isAuthorOnline = writerIsOnline,
                                        authorAvatarData = writer.avatarData,
                                        authorBadgeTier = writer.badgeTier(),
                                        onBadgeClick = { tier -> onBadgeClick(tier, writer) },
                                        onAuthorClick = {},
                                        onFollowAuthor = onToggleFollow,
                                        onCopyText = onCopyFeedback,
                                        onReact = { r -> onReact(p, r) },
                                        onCommentClick = { onCommentClick(p) },
                                        onBookmarkClick = { onBookmarkClick(p) },
                                        onShareClick = { onSharePost(p) },
                                        onReportClick = { onReportPost(p) },
                                        onReadFullClick = { expandedPost = p },
                                        onWatchReelClick = if (p.postType == PostType.VIDEO.name || p.mediaType == "VIDEO") ({ onWatchReel() }) else null
                                    )
                                }
                            }
                        }
                        "Books" -> {
                            if (writerBooks.isEmpty()) {
                                item {
                                    Text(
                                        text = "No published books on the Digital Bookshelf yet.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            } else {
                                items(writerBooks, key = { "stalk_book_${it.id}" }) { book ->
                                    Card(
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onOpenBook(book) }
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(book.title, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                text = "${book.category} • ${book.chapterCount} ch • ★ ${String.format("%.1f", book.averageRating)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = LavenderAccent
                                            )
                                            Text(
                                                text = book.synopsis,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        else -> {
                            item {
                                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("About ${writer.displayName}", style = MaterialTheme.typography.titleMedium)
                                        if (writer.nickname.isNotBlank()) {
                                            Text("Nickname: ${writer.nickname}", style = MaterialTheme.typography.bodyMedium)
                                        }
                                        if (writer.location.isNotBlank()) {
                                            Text("Location: ${writer.location}", style = MaterialTheme.typography.bodyMedium)
                                        }
                                        if (writer.gender.isNotBlank()) {
                                            Text("Gender: ${writer.gender}", style = MaterialTheme.typography.bodyMedium)
                                        }
                                        Text("Favorite Category: ${writer.favoriteCategory}", style = MaterialTheme.typography.bodyMedium)
                                        Text(
                                            text = "Following: ${writer.followingCount} • Likes Received: ${writer.likesReceivedCount}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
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
                    }
                }
            }
        }

    expandedPost?.let { piece ->
        PoemReaderDialog(post = piece, onDismiss = { expandedPost = null })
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
    paymentConfig: PaymentConfig = PaymentConfig(),
    verificationRequests: List<VerificationRequest> = emptyList(),
    onSavePaymentConfig: (gcashQrData: String, gcashAccountName: String, stapayQrData: String, stapayAccountName: String, instructions: String) -> Unit = { _, _, _, _, _ -> },
    onReviewVerificationRequest: (VerificationRequest, Boolean, String) -> Unit = { _, _, _ -> },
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
    val scope = rememberCoroutineScope()
    var section by remember { mutableStateOf("Analytics") }
    var newCategory by remember { mutableStateOf("") }
    var annTitle by remember { mutableStateOf("") }
    var annBody by remember { mutableStateOf("") }

    var gcashQrDraft by remember(paymentConfig.gcashQrData) { mutableStateOf(paymentConfig.gcashQrData) }
    var gcashAccountDraft by remember(paymentConfig.gcashAccountName) { mutableStateOf(paymentConfig.gcashAccountName) }
    var stapayQrDraft by remember(paymentConfig.stapayQrData) { mutableStateOf(paymentConfig.stapayQrData) }
    var stapayAccountDraft by remember(paymentConfig.stapayAccountName) { mutableStateOf(paymentConfig.stapayAccountName) }
    var instructionsDraft by remember(paymentConfig.instructions) { mutableStateOf(paymentConfig.instructions) }

    val gcashQrPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                MediaUtils.uriToCompressedBase64(context, uri, maxDim = 900, quality = 80)?.let {
                    gcashQrDraft = it
                }
            }
        }
    }

    val stapayQrPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                MediaUtils.uriToCompressedBase64(context, uri, maxDim = 900, quality = 80)?.let {
                    stapayQrDraft = it
                }
            }
        }
    }

    val pendingVerificationCount = remember(verificationRequests) {
        verificationRequests.count { it.status == VerificationStatus.PENDING.name }
    }
    val approvedVerificationCount = remember(verificationRequests) {
        verificationRequests.count { it.status == VerificationStatus.APPROVED.name }
    }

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
                val tabs = listOf(
                    "Analytics" to "Analytics",
                    "Payments" to if (pendingVerificationCount > 0) "Payments ($pendingVerificationCount)" else "Payments & Badges",
                    "Reports" to "Reports",
                    "Posts" to "Posts",
                    "Books" to "Books",
                    "Users" to "Users",
                    "Challenges" to "Challenges",
                    "Broadcast" to "Broadcast"
                )
                tabs.forEach { (key, label) ->
                    FilterChip(
                        selected = section == key,
                        onClick = { section = key },
                        label = { Text(label) },
                        modifier = Modifier.testTag("admin_tab_$key")
                    )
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
                            Text("Pending Badge/Disclosure Payments: $pendingVerificationCount")
                            Text("Approved ₱49 Records: $approvedVerificationCount (₱${approvedVerificationCount * VERIFICATION_FEE_PHP})")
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
            "Payments" -> {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, LiteraryGold.copy(alpha = 0.55f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.QrCode2, null, tint = LiteraryGold)
                                Spacer(Modifier.width(8.dp))
                                Text("Official Payment QR Management", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = "Upload and maintain official GCash and StaPay QR codes. Never use sample QRs.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Text("Official GCash QR Code", style = MaterialTheme.typography.labelLarge)
                            val gcashBmp = MediaUtils.rememberBase64Bitmap(gcashQrDraft)
                            if (gcashBmp != null) {
                                Image(
                                    bitmap = gcashBmp.asImageBitmap(),
                                    contentDescription = "Uploaded GCash QR",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(12.dp))
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.img_official_gcash_qr),
                                    contentDescription = "Default Founder GCash QR",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(12.dp))
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        gcashQrPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    modifier = Modifier.weight(1f).testTag("admin_upload_gcash_qr")
                                ) {
                                    Icon(Icons.Default.UploadFile, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Upload/Replace GCash QR")
                                }
                                if (gcashQrDraft.isNotBlank()) {
                                    TextButton(onClick = { gcashQrDraft = "" }) { Text("Reset Default") }
                                }
                            }
                            OutlinedTextField(
                                value = gcashAccountDraft,
                                onValueChange = { gcashAccountDraft = it },
                                label = { Text("GCash Account Label") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            HorizontalDivider()
                            Text("Official StaPay QR Code", style = MaterialTheme.typography.labelLarge)
                            val stapayBmp = MediaUtils.rememberBase64Bitmap(stapayQrDraft)
                            if (stapayBmp != null) {
                                Image(
                                    bitmap = stapayBmp.asImageBitmap(),
                                    contentDescription = "Uploaded StaPay QR",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(12.dp))
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = "No StaPay QR uploaded yet. Upload your real StaPay QR image below to enable StaPay checkout.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.fillMaxWidth().padding(12.dp)
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        stapayQrPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    modifier = Modifier.weight(1f).testTag("admin_upload_stapay_qr")
                                ) {
                                    Icon(Icons.Default.UploadFile, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (stapayQrDraft.isNotBlank()) "Replace StaPay QR" else "Upload StaPay QR")
                                }
                                if (stapayQrDraft.isNotBlank()) {
                                    TextButton(onClick = { stapayQrDraft = "" }) { Text("Remove") }
                                }
                            }
                            OutlinedTextField(
                                value = stapayAccountDraft,
                                onValueChange = { stapayAccountDraft = it },
                                label = { Text("StaPay Account Label") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = instructionsDraft,
                                onValueChange = { instructionsDraft = it },
                                label = { Text("Official Payment Instructions") },
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Button(
                                onClick = {
                                    onSavePaymentConfig(
                                        gcashQrDraft,
                                        gcashAccountDraft.trim(),
                                        stapayQrDraft,
                                        stapayAccountDraft.trim(),
                                        instructionsDraft.trim()
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().testTag("admin_save_payment_config"),
                                colors = ButtonDefaults.buttonColors(containerColor = LiteraryGold, contentColor = DeepNavy)
                            ) {
                                Text("Save Payment QRs & Instructions")
                            }
                        }
                    }
                }

                item {
                    Card(shape = RoundedCornerShape(16.dp)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Payment & Verification Records", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Total Submissions: ${verificationRequests.size} • Pending: $pendingVerificationCount • Approved: $approvedVerificationCount (₱${approvedVerificationCount * VERIFICATION_FEE_PHP})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                if (verificationRequests.isEmpty()) {
                    item {
                        EmptyLiteraryState(
                            title = "No verification submissions yet",
                            subtitle = "When writers submit ₱49 payment proofs for Blue Verified Badges or Identity Disclosure, review them here."
                        )
                    }
                } else {
                    items(verificationRequests, key = { "vreq_${it.id}" }) { req ->
                        var adminNoteDraft by remember(req.id, req.adminNote) { mutableStateOf(req.adminNote) }
                        val proofBmp = MediaUtils.rememberBase64Bitmap(req.proofImageData)
                        val feature = VerificationFeatureType.fromRaw(req.featureType)
                        val status = VerificationStatus.fromRaw(req.status)
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                1.dp,
                                when (status) {
                                    VerificationStatus.PENDING -> LavenderAccent
                                    VerificationStatus.APPROVED -> EmeraldSuccess
                                    VerificationStatus.REJECTED -> MaterialTheme.colorScheme.error
                                }
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${req.displayName} (@${req.username})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "${feature.label} • ₱${req.amountPhp} via ${req.paymentMethod}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = LavenderAccent
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = when (status) {
                                            VerificationStatus.PENDING -> LavenderAccent.copy(alpha = 0.18f)
                                            VerificationStatus.APPROVED -> EmeraldSuccess.copy(alpha = 0.18f)
                                            VerificationStatus.REJECTED -> MaterialTheme.colorScheme.errorContainer
                                        }
                                    ) {
                                        Text(
                                            text = status.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Ref: ${req.transactionReference} • ${req.createdAt.dateTimeLabel()}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (proofBmp != null) {
                                    Image(
                                        bitmap = proofBmp.asImageBitmap(),
                                        contentDescription = "Payment proof from ${req.displayName}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(170.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                }
                                OutlinedTextField(
                                    value = adminNoteDraft,
                                    onValueChange = { adminNoteDraft = it },
                                    label = { Text("Admin Review Note (optional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (status == VerificationStatus.PENDING) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onReviewVerificationRequest(req, true, adminNoteDraft) },
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = PureWhite),
                                            modifier = Modifier.weight(1f).testTag("admin_approve_${req.id}")
                                        ) {
                                            Text("Approve & Activate")
                                        }
                                        OutlinedButton(
                                            onClick = { onReviewVerificationRequest(req, false, adminNoteDraft) },
                                            modifier = Modifier.weight(1f).testTag("admin_reject_${req.id}")
                                        ) {
                                            Text("Reject", color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                } else if (status == VerificationStatus.APPROVED) {
                                    Text(
                                        text = "Reviewed by ${req.reviewedBy.ifBlank { FOUNDER_DISPLAY_CREDIT }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldSuccess
                                    )
                                }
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
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("${u.displayName} (@${u.username})", style = MaterialTheme.typography.titleSmall)
                                    val badge = u.badgeTier()
                                    if (badge != VerifiedBadgeTier.NONE) {
                                        Spacer(Modifier.width(5.dp))
                                        VerifiedBadgeIcon(tier = badge, sizeDp = 15)
                                    }
                                }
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

@Composable
private fun ProfileCompactTile(
    label: String,
    icon: ImageVector,
    tint: Color? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint ?: MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
