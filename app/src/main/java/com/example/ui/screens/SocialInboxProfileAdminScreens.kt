package com.example.ui.screens

import android.content.Context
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
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import com.example.data.BOOK_COVER_KEYS
import com.example.data.Book
import com.example.data.Bookmark
import com.example.data.COMMUNITY_GUIDELINES
import com.example.data.COVER_THEMES
import com.example.data.Challenge
import com.example.data.Conversation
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
import com.example.data.isBirthdayToday
import com.example.data.isCurrentlyOnline
import com.example.data.lastSeenLabel
import com.example.data.relativeTimeLabel
import com.example.ui.components.BirthdayGreetingCard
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
    isAdmin: Boolean = false,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit = {},
    onDeleteNotification: (String) -> Unit = {},
    onClearAllNotifications: () -> Unit = {},
    onNotificationClick: (NotificationItem) -> Unit = {},
    onBadgeClick: (VerifiedBadgeTier, UserProfile?) -> Unit = { _, _ -> },
    onRetry: () -> Unit = {},
    disabledCategories: Set<String> = emptySet(),
    onToggleCategoryPref: (com.example.data.NotificationCategory) -> Unit = {}
) {
    var founderNotifChannel by remember { mutableStateOf("NORMAL") }
    var selectedCategory by remember { mutableStateOf(com.example.data.NotificationCategory.ALL) }
    var showPrefsDialog by remember { mutableStateOf(false) }
    var showClearAllConfirm by remember { mutableStateOf(false) }
    val allNotifs = (notificationsState as? UiState.Success)?.data.orEmpty()
    val normalNotifs = remember(allNotifs) {
        allNotifs.filter { it.type != NotificationType.HELP_SUPPORT.name }
    }
    val helpNotifs = remember(allNotifs) {
        allNotifs.filter { it.type == NotificationType.HELP_SUPPORT.name }
    }
    val hasUnread = allNotifs.any { !it.readStatus }

    if (showClearAllConfirm) {
        AlertDialog(
            onDismissRequest = { showClearAllConfirm = false },
            title = { Text("Clear all notifications?") },
            text = {
                Text("This removes all ${allNotifs.size} notification alerts from your inbox. Your original posts, comments, books, and messages will NOT be deleted.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearAllConfirm = false
                        onClearAllNotifications()
                    },
                    modifier = Modifier.testTag("confirm_clear_all_notifications")
                ) { Text("Clear All") }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showPrefsDialog) {
        AlertDialog(
            onDismissRequest = { showPrefsDialog = false },
            title = { Text("Notification Preferences") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Choose which categories appear in your inbox alerts.", style = MaterialTheme.typography.bodySmall)
                    com.example.data.NotificationCategory.entries
                        .filter { it != com.example.data.NotificationCategory.ALL }
                        .forEach { cat ->
                            val enabled = cat.name !in disabledCategories
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(cat.label, style = MaterialTheme.typography.bodyMedium)
                                Switch(
                                    checked = enabled,
                                    onCheckedChange = { onToggleCategoryPref(cat) }
                                )
                            }
                        }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrefsDialog = false }) { Text("Done") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Notifications", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = if (isAdmin) {
                        "Switch between Normal community alerts and Para sa Tutulungan (Help Inbox). Tap any alert to open — it marks as read automatically."
                    } else {
                        "Tap any notification to open it — it automatically marks as read. Deleting alerts never deletes original posts or messages."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (allNotifs.isNotEmpty() || hasUnread) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (allNotifs.isNotEmpty()) {
                            TextButton(
                                onClick = { showClearAllConfirm = true },
                                modifier = Modifier.testTag("clear_all_notifications_button")
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = RosePoetry, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Clear all", color = RosePoetry)
                            }
                        }
                        TextButton(
                            onClick = { showPrefsDialog = true },
                            modifier = Modifier.testTag("notification_prefs_button")
                        ) {
                            Text("Filters")
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.example.data.NotificationCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }
        }

        if (isAdmin) {
            item {
                val normalUnread = normalNotifs.count { !it.readStatus }
                val helpUnread = helpNotifs.count { !it.readStatus }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = founderNotifChannel == "NORMAL",
                        onClick = { founderNotifChannel = "NORMAL" },
                        leadingIcon = {
                            Icon(Icons.Default.Notifications, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = {
                            Text(if (normalUnread > 0) "Normal ($normalUnread)" else "Normal Alerts")
                        },
                        modifier = Modifier.weight(1f).testTag("notif_tab_normal")
                    )
                    FilterChip(
                        selected = founderNotifChannel == "HELP",
                        onClick = { founderNotifChannel = "HELP" },
                        leadingIcon = {
                            Icon(Icons.Default.SupportAgent, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                        },
                        label = {
                            Text(if (helpUnread > 0) "Tutulungan ($helpUnread)" else "Para sa Tutulungan")
                        },
                        modifier = Modifier.weight(1f).testTag("notif_tab_help")
                    )
                }
            }
        }

        when (notificationsState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> item {
                ErrorLiteraryCard(
                    message = notificationsState.message,
                    onRetry = onRetry
                )
            }
            is UiState.Success -> {
                val baseList = if (isAdmin) {
                    if (founderNotifChannel == "HELP") helpNotifs else normalNotifs
                } else {
                    allNotifs
                }
                val itemsList = baseList.filter { n ->
                    val cat = com.example.data.NotificationType.fromRaw(n.type).let { t ->
                        when (t) {
                            NotificationType.MESSAGE, NotificationType.ANONYMOUS_MESSAGE -> com.example.data.NotificationCategory.MESSAGES
                            NotificationType.BIRTHDAY -> com.example.data.NotificationCategory.BIRTHDAYS
                            NotificationType.GROUP_INVITE, NotificationType.GROUP_EVENT, NotificationType.POEM_PERMISSION, NotificationType.COMMUNITY -> com.example.data.NotificationCategory.COMMUNITIES
                            NotificationType.CHALLENGE, NotificationType.WEEKLY_AWARD -> com.example.data.NotificationCategory.CHALLENGES
                            NotificationType.EVENT -> com.example.data.NotificationCategory.EVENTS
                            NotificationType.VERIFICATION, NotificationType.ADMIN_NOTICE, NotificationType.HELP_SUPPORT -> com.example.data.NotificationCategory.OFFICIAL
                            else -> com.example.data.NotificationCategory.SOCIAL
                        }
                    }
                    cat.name !in disabledCategories && (selectedCategory == com.example.data.NotificationCategory.ALL || cat == selectedCategory)
                }
                if (itemsList.isEmpty()) {
                    item {
                        EmptyLiteraryState(
                            title = if (isAdmin && founderNotifChannel == "HELP") "No Pending Help Alerts" else "Quiet Inbox",
                            subtitle = if (isAdmin && founderNotifChannel == "HELP") {
                                "When AI Assistant (Angel) verifies a member or anonymous help request, alerts for Tutulungan appear here."
                            } else {
                                "When readers react to your poems, review your books, message you, or follow you, alerts appear here."
                            }
                        )
                    }
                } else {
                    items(itemsList, key = { it.id }) { notif ->
                        val type = NotificationType.fromRaw(notif.type)
                        val isAnon = type == NotificationType.ANONYMOUS_MESSAGE || notif.actorId == "anonymous"
                        val isAngelHelp = type == NotificationType.HELP_SUPPORT && notif.actorId == "angel_assistant"
                        val senderProfile = if (!isAnon && !isAngelHelp) writersById[notif.actorId] else null
                        val senderBadge = senderProfile?.badgeTier() ?: VerifiedBadgeTier.NONE
                        val displaySender = when {
                            isAnon -> "Anonymous Whisper"
                            isAngelHelp -> "AI Assistant (Angel)"
                            else -> notif.actorName.ifBlank { senderProfile?.displayName ?: type.label }
                        }
                        val senderUsername = if (isAnon || isAngelHelp) "" else notif.actorUsername.ifBlank { senderProfile?.username.orEmpty() }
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
                                } else if (isAngelHelp) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(EmeraldSuccess.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SupportAgent,
                                            contentDescription = "AI Assistant Angel support alert",
                                            tint = EmeraldSuccess,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                } else {
                                    WriterAvatar(
                                        displayName = displaySender,
                                        avatarKey = com.example.data.resolveLiveAvatarKey(senderProfile?.avatarKey, notif.actorAvatarKey),
                                        avatarData = com.example.data.resolveLiveAvatarData(
                                            hasLiveProfile = senderProfile != null,
                                            liveAvatarData = senderProfile?.avatarData,
                                            snapshotAvatarData = notif.actorAvatarData
                                        ),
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
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (!notif.readStatus) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(LavenderAccent)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                        }
                                        IconButton(
                                            onClick = { onDeleteNotification(notif.id) },
                                            modifier = Modifier.testTag("delete_notification_${notif.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Delete notification",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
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
    settingsAlertCount: Int = 0,
    appearOnline: Boolean = true,
    onToggleAppearOnline: (Boolean) -> Unit = {},
    onUpdateActivityMood: (String) -> Unit = {},
    onUpdateAvatar: (
        avatarKey: String,
        avatarData: String?,
        postVisibility: String,
        caption: String
    ) -> Unit = { _, _, _, _ -> },
    onUpdateCover: (
        coverTheme: String,
        coverData: String?,
        sharePublicPost: Boolean,
        caption: String
    ) -> Unit = { _, _, _, _ -> },
    onCopyFeedback: () -> Unit = {},
    onReact: (Post, ReactionType) -> Unit = { _, _ -> },
    onCommentClick: (Post) -> Unit = {},
    onBookmarkClick: (Post) -> Unit = {},
    onShareClick: (Post) -> Unit = {},
    onRepostClick: (Post) -> Unit = {},
    onEditPost: (Post, String, String, String, List<String>) -> Unit = { _, _, _, _, _ -> },
    onChangeVisibility: (Post, String) -> Unit = { _, _ -> },
    onDeletePost: (Post) -> Unit = {},
    onWatchReelClick: () -> Unit = {},
    onOpenBook: (Book) -> Unit = {},
    onEditBook: (
        book: Book,
        title: String,
        synopsis: String,
        category: String,
        coverKey: String,
        coverData: String?,
        language: String,
        genre: String,
        readingCategory: String,
        visibility: String
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    onDeleteBook: (Book) -> Unit = {},
    onBadgeClick: (VerifiedBadgeTier) -> Unit = {},
    onOpenSettings: () -> Unit,
    onOpenPrivateNotes: () -> Unit = {},
    highlights: List<com.example.data.StoryItem> = emptyList(),
    onHighlightClick: (com.example.data.StoryItem) -> Unit = {},
    onOpenCustomize: () -> Unit = {},
    onOpenAnalytics: () -> Unit = {},
    onOpenMemories: () -> Unit = {},
    onOpenCollections: () -> Unit = {},
    onUpdateProfileMusic: (videoId: String, title: String, artist: String, startSec: Long) -> Unit = { _, _, _, _ -> },
    onReactionsClick: (Post) -> Unit = {},
    pyramidConfig: com.example.data.ProfilePyramidConfig = com.example.data.ProfilePyramidConfig(),
    pyramidMessages: List<com.example.data.ProfilePyramidMessage> = emptyList(),
    writersById: Map<String, UserProfile> = emptyMap(),
    allPostsById: Map<String, Post> = emptyMap(),
    friendIds: Set<String> = emptySet(),
    liveFollowersCount: Long = 0L,
    liveFollowingCount: Long = 0L,
    onOpenFriendProfile: (String) -> Unit = {},
    onMessageFriend: (UserProfile) -> Unit = {},
    onUnfriendFromPyramid: (UserProfile) -> Unit = {},
    onBlockFromPyramid: (UserProfile) -> Unit = {},
    onSavePyramidConfig: (
        title: String,
        motto: String,
        ownerNote: String,
        layout: com.example.data.ProfilePyramidLayout,
        theme: com.example.data.ProfilePyramidTheme,
        pinnedIds: List<String>,
        chatEnabled: Boolean
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onSendPyramidMessage: (text: String, replyToName: String) -> Unit = { _, _ -> },
    onMarkPyramidMessagesSeen: (messages: List<com.example.data.ProfilePyramidMessage>) -> Unit = {},
    onDeletePyramidMessage: (com.example.data.ProfilePyramidMessage) -> Unit = {},
    impostorGames: List<com.example.data.ImpostorGameRoom> = emptyList(),
    selectedImpostorGameId: String? = null,
    impostorMessages: List<com.example.data.ImpostorGameMessage> = emptyList(),
    isImpostorBusy: Boolean = false,
    impostorError: String? = null,
    onSelectImpostorGame: (String?) -> Unit = {},
    onStartImpostorGame: (List<UserProfile>, String, Int) -> Unit = { _, _, _ -> },
    onAcceptImpostorInvite: (com.example.data.ImpostorGameRoom) -> Unit = {},
    onStartImpostorRound: (com.example.data.ImpostorGameRoom, String, Int) -> Unit = { _, _, _ -> },
    onSubmitImpostorNoteCard: (com.example.data.ImpostorGameRoom, String) -> Unit = { _, _ -> },
    onFinishImpostorCluePhase: (com.example.data.ImpostorGameRoom) -> Unit = {},
    onJudgeImpostorWithMerlita: (com.example.data.ImpostorGameRoom) -> Unit = {},
    onStopImpostorGame: (com.example.data.ImpostorGameRoom) -> Unit = {},
    onVoteImpostor: (com.example.data.ImpostorGameRoom, String) -> Unit = { _, _ -> },
    onLeaveImpostorGame: (com.example.data.ImpostorGameRoom) -> Unit = {},
    onSendImpostorMessage: (com.example.data.ImpostorGameRoom, String) -> Unit = { _, _ -> },
    onClearImpostorError: () -> Unit = {},
    groupConversations: List<Conversation> = emptyList(),
    quizRooms: List<com.example.data.PyramidQuizRoom> = emptyList(),
    selectedQuizRoomId: String? = null,
    quizQuestions: List<com.example.data.PyramidQuizQuestion> = emptyList(),
    quizPlayers: List<com.example.data.PyramidQuizPlayer> = emptyList(),
    quizAiDraftQuestions: List<com.example.data.PyramidQuizQuestion> = emptyList(),
    isQuizBusy: Boolean = false,
    quizError: String? = null,
    onSelectQuizRoom: (String?) -> Unit = {},
    onOpenDeepLinkedQuizRoom: (String) -> Unit = {},
    onGenerateAiQuizQuestions: (String, Int, com.example.data.QuizGenerationFormat, String, Uri?, Context?) -> Unit = { _, _, _, _, _, _ -> },
    onClearQuizDraftQuestions: () -> Unit = {},
    onLaunchQuizRoom: (String, com.example.data.QuizAnimal, String, String, com.example.data.QuizSourceType, Boolean, List<UserProfile>, Boolean, Int, List<com.example.data.PyramidQuizQuestion>) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    onJoinOrUpdateQuizRacer: (com.example.data.PyramidQuizRoom, String, com.example.data.QuizAnimal) -> Unit = { _, _, _ -> },
    onStartQuizRace: (com.example.data.PyramidQuizRoom) -> Unit = {},
    onSubmitQuizAnswer: (com.example.data.PyramidQuizRoom, com.example.data.PyramidQuizPlayer, com.example.data.PyramidQuizQuestion, Int?, String?) -> Unit = { _, _, _, _, _ -> },
    onAdvanceOrFinishQuiz: (com.example.data.PyramidQuizRoom, List<com.example.data.PyramidQuizPlayer>, Boolean) -> Unit = { _, _, _ -> },
    onShareQuizToGroupChat: (Conversation, com.example.data.PyramidQuizRoom) -> Unit = { _, _ -> },
    onShareQuizResultToFeed: (com.example.data.PyramidQuizRoom, List<com.example.data.PyramidQuizPlayer>) -> Unit = { _, _ -> },
    onDeleteQuizRoom: (com.example.data.PyramidQuizRoom) -> Unit = {},
    onQuizCopyFeedback: (String) -> Unit = {},
    onClearQuizError: () -> Unit = {},
    deepLinkQuizTriggerNonce: Int = 0,
    onOpenFriends: () -> Unit = {},
    onOpenQuizRoom: (String) -> Unit = {},
    onStartQuestionRanking: (com.example.data.PyramidQuizRoom) -> Unit = {},
    onShareQuizInviteToFeed: (com.example.data.PyramidQuizRoom) -> Unit = {},
    onShareQuizScoresToGroupChat: (Conversation, com.example.data.PyramidQuizRoom, List<com.example.data.PyramidQuizPlayer>) -> Unit = { _, _, _ -> },
    onAutoSaveQuizResultToPrivateNote: (com.example.data.PyramidQuizRoom, List<com.example.data.PyramidQuizPlayer>) -> Unit = { _, _ -> },
    onOpenQuizResultInPrivateNotes: (com.example.data.PyramidQuizRoom, List<com.example.data.PyramidQuizPlayer>) -> Unit = { _, _ -> }
) {
    var showAvatarDialog by remember { mutableStateOf(false) }
    var showCoverDialog by remember { mutableStateOf(false) }
    var showProfileMusicPicker by remember { mutableStateOf(false) }
    var autoPlayAddedProfileMusic by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf("Works") }
    var managePostFilter by remember { mutableStateOf("All") }
    var manageBookFilter by remember { mutableStateOf("All") }
    var readingPost by remember { mutableStateOf<Post?>(null) }
    var editingPost by remember { mutableStateOf<Post?>(null) }
    var deletingPost by remember { mutableStateOf<Post?>(null) }
    var editingBook by remember { mutableStateOf<Book?>(null) }
    var deletingBook by remember { mutableStateOf<Book?>(null) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val profile = currentUser ?: UserProfile(displayName = "ANGELRYN Poet", username = "poet")
    val isShownOnline = appearOnline && profile.isCurrentlyOnline()
    val coverBitmap = MediaUtils.rememberBase64Bitmap(profile.coverData)
    val coverBrush = when (profile.coverTheme) {
        "royal_navy" -> Brush.linearGradient(listOf(DeepNavy, Color(0xFF1F4280)))
        "sampaguita_dawn" -> Brush.linearGradient(listOf(Color(0xFF282056), Color(0xFF8C6BB1)))
        "botanical_ink" -> Brush.linearGradient(listOf(Color(0xFF102A3A), DeepNavy))
        else -> Brush.linearGradient(listOf(DeepNavy, Color(0xFF3E2D7D)))
    }

    val filteredWorks = remember(userPosts, managePostFilter) {
        when (managePostFilter) {
            "Public" -> userPosts.filter { it.visibility == "PUBLIC" }
            "Private" -> userPosts.filter { it.visibility == "PRIVATE" }
            "Photos" -> userPosts.filter { it.mediaType == "IMAGE" }
            "Videos" -> userPosts.filter { it.postType == PostType.VIDEO.name || it.mediaType == "VIDEO" }
            "Reposts" -> userPosts.filter { !it.repostedFromPostId.isNullOrBlank() }
            else -> userPosts
        }
    }

    val filteredBooks = remember(userBooks, manageBookFilter) {
        when (manageBookFilter) {
            "Public" -> userBooks.filter { it.visibility == "PUBLIC" }
            "Hidden" -> userBooks.filter { it.visibility != "PUBLIC" }
            else -> userBooks
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Cover, Avatar (tap to change ONLY photo), Manage Posts & Settings Card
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
                                .clickable { showCoverDialog = true }
                                .testTag("profile_cover_area")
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
                                    .minimumInteractiveComponentSize()
                                    .clickable { showCoverDialog = true }
                                    .testTag("profile_edit_cover_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.CameraAlt, contentDescription = "Change cover photo", tint = PureWhite, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Edit Cover", color = PureWhite, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .padding(start = 16.dp, top = 104.dp)
                                .size(86.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .border(4.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                    .clip(CircleShape)
                                    .clickable { showAvatarDialog = true }
                                    .testTag("profile_change_avatar_button")
                            ) {
                                WriterAvatar(
                                    displayName = profile.displayName,
                                    avatarKey = profile.avatarKey,
                                    avatarData = profile.avatarData,
                                    sizeDp = 86,
                                    isOnline = isShownOnline
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(28.dp)
                                    .clickable { showAvatarDialog = true }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.CameraAlt,
                                        contentDescription = "Change profile picture",
                                        tint = PureWhite,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = onOpenPrivateNotes,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("profile_private_notes_button")
                            ) {
                                Icon(Icons.Default.StickyNote2, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Private Notes", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                            Button(
                                onClick = onOpenSettings,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("profile_settings_button")
                            ) {
                                BadgedBox(badge = {
                                    if (settingsAlertCount > 0) {
                                        Badge { Text("$settingsAlertCount") }
                                    }
                                }) {
                                    Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text("Settings", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = {
                                activeTab = "Works"
                                managePostFilter = "All"
                                scope.launch { listState.animateScrollToItem(5) }
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("profile_manage_posts_button")
                        ) {
                            Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Manage Posts", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }

                        if (profile.favoriteQuote.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = profileThemeColor(profile.profileTheme).copy(alpha = 0.1f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "“${profile.favoriteQuote}”",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                    color = profileThemeColor(profile.profileTheme),
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        com.example.ui.components.ProfileMusicBar(
                            videoId = profile.profileMusicVideoId,
                            title = profile.profileMusicTitle,
                            artist = profile.profileMusicArtist,
                            startSec = profile.profileMusicStartSec,
                            isOwner = true,
                            autoPlayOnSelect = autoPlayAddedProfileMusic,
                            onEditClick = { showProfileMusicPicker = true },
                            onRemoveClick = {
                                autoPlayAddedProfileMusic = false
                                onUpdateProfileMusic("", "", "", 0L)
                            }
                        )

                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(onClick = onOpenCustomize) { Text("Theme & Bio") }
                            OutlinedButton(onClick = onOpenAnalytics) { Text("Analytics") }
                            OutlinedButton(onClick = onOpenMemories) { Text("Memories") }
                            OutlinedButton(onClick = onOpenCollections) { Text("Collections") }
                        }

                        if (highlights.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Text("Story Highlights", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                highlights.forEach { h ->
                                    Surface(
                                        onClick = { onHighlightClick(h) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = h.highlightTitle.ifBlank { "Highlight" },
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            StatPill("Poems", "${maxOf(profile.poemsCount, userPosts.size.toLong())}")
                            StatPill("Books", "${maxOf(profile.booksCount, userBooks.size.toLong())}")
                            StatPill("Friends", "${friendIds.size}", onClick = onOpenFriends)
                            StatPill("Followers", "${maxOf(profile.followersCount, liveFollowersCount)}")
                            StatPill("Following", "${maxOf(profile.followingCount, liveFollowingCount)}")
                            StatPill("Likes", "${profile.likesReceivedCount}")
                        }
                    }
                }
            }
        }

        // Birthday celebration banner shown ONLY on the user's actual birthday (Asia/Manila)
        if (profile.isBirthdayToday()) {
            item {
                BirthdayGreetingCard(
                    celebrant = profile,
                    isSelf = true
                )
            }
        }

        // Read-only Intro Card (details edited inside Settings)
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
                        TextButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("profile_edit_in_settings_button")
                        ) {
                            Text("Edit in Settings")
                        }
                    }
                    Text(
                        text = profile.bio.ifBlank { "Add your bio inside Settings → Edit Profile & Bio Details." },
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
                        label = if (profile.location.isNotBlank()) "Lives in ${profile.location}" else "Location not set (edit in Settings)"
                    )
                    ProfileIntroRow(
                        icon = Icons.Default.Person,
                        label = if (profile.gender.isNotBlank()) "Gender: ${profile.gender}" else "Gender not set (edit in Settings)"
                    )
                    ProfileIntroRow(
                        icon = Icons.Default.AutoAwesome,
                        label = "Favorite Genre: ${profile.favoriteCategory}"
                    )
                }
            }
        }

        // Profile Pyramid Friends Connection (Customizable + Direct Pyramid Chat + Stalk Friends)
        item {
            ProfilePyramidConnectionCard(
                ownerProfile = profile,
                currentUserId = profile.userId,
                isOwner = true,
                config = pyramidConfig,
                messages = pyramidMessages,
                writersById = writersById,
                fallbackFriendIds = friendIds,
                viewerFriendIds = friendIds,
                onOpenFriendProfile = onOpenFriendProfile,
                onMessageFriend = onMessageFriend,
                onUnfriend = onUnfriendFromPyramid,
                onBlockUser = onBlockFromPyramid,
                onSaveConfig = onSavePyramidConfig,
                onSendMessage = onSendPyramidMessage,
                onMarkMessagesSeen = onMarkPyramidMessagesSeen,
                onDeleteMessage = onDeletePyramidMessage,
                impostorGames = impostorGames,
                selectedImpostorGameId = selectedImpostorGameId,
                impostorMessages = impostorMessages,
                isImpostorBusy = isImpostorBusy,
                impostorError = impostorError,
                onSelectImpostorGame = onSelectImpostorGame,
                onStartImpostorGame = onStartImpostorGame,
                onAcceptImpostorInvite = onAcceptImpostorInvite,
                onStartImpostorRound = onStartImpostorRound,
                onSubmitImpostorNoteCard = onSubmitImpostorNoteCard,
                onFinishImpostorCluePhase = onFinishImpostorCluePhase,
                onJudgeImpostorWithMerlita = onJudgeImpostorWithMerlita,
                onStopImpostorGame = onStopImpostorGame,
                onVoteImpostor = onVoteImpostor,
                onLeaveImpostorGame = onLeaveImpostorGame,
                onSendImpostorMessage = onSendImpostorMessage,
                onClearImpostorError = onClearImpostorError,
                currentUserDisplayName = profile.displayName.ifBlank { "Host" },
                groupConversations = groupConversations,
                quizRooms = quizRooms,
                selectedQuizRoomId = selectedQuizRoomId,
                quizQuestions = quizQuestions,
                quizPlayers = quizPlayers,
                quizAiDraftQuestions = quizAiDraftQuestions,
                isQuizBusy = isQuizBusy,
                quizError = quizError,
                onSelectQuizRoom = onSelectQuizRoom,
                onOpenDeepLinkedQuizRoom = onOpenDeepLinkedQuizRoom,
                onGenerateAiQuizQuestions = onGenerateAiQuizQuestions,
                onClearQuizDraftQuestions = onClearQuizDraftQuestions,
                onLaunchQuizRoom = onLaunchQuizRoom,
                onJoinOrUpdateQuizRacer = onJoinOrUpdateQuizRacer,
                onStartQuizRace = onStartQuizRace,
                onSubmitQuizAnswer = onSubmitQuizAnswer,
                onAdvanceOrFinishQuiz = onAdvanceOrFinishQuiz,
                onShareQuizToGroupChat = onShareQuizToGroupChat,
                onShareQuizResultToFeed = onShareQuizResultToFeed,
                onDeleteQuizRoom = onDeleteQuizRoom,
                onQuizCopyFeedback = onQuizCopyFeedback,
                onClearQuizError = onClearQuizError,
                onStartQuestionRanking = onStartQuestionRanking,
                onShareQuizInviteToFeed = onShareQuizInviteToFeed,
                onShareQuizScoresToGroupChat = onShareQuizScoresToGroupChat,
                onAutoSaveQuizResultToPrivateNote = onAutoSaveQuizResultToPrivateNote,
                onOpenQuizResultInPrivateNotes = onOpenQuizResultInPrivateNotes,
                deepLinkQuizTriggerNonce = deepLinkQuizTriggerNonce
            )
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

        // Portfolio Tabs: Manage Works (Posts/Photos/Videos/Reposts), My Library (Books), Bookmarks
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = activeTab == "Works",
                    onClick = { activeTab = "Works" },
                    label = { Text("Manage Works (${userPosts.size})") },
                    modifier = Modifier.testTag("profile_tab_works")
                )
                FilterChip(
                    selected = activeTab == "Books",
                    onClick = { activeTab = "Books" },
                    label = { Text("My Library (${userBooks.size})") },
                    modifier = Modifier.testTag("profile_tab_library")
                )
                FilterChip(
                    selected = activeTab == "Bookmarks",
                    onClick = { activeTab = "Bookmarks" },
                    label = { Text("Bookmarks (${bookmarks.size})") },
                    modifier = Modifier.testTag("profile_tab_bookmarks")
                )
            }
        }

        when (activeTab) {
            "Works" -> {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Filter & Manage Posts, Photos, Videos & Reposts",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val workFilters = listOf(
                                "All" to userPosts.size,
                                "Public" to userPosts.count { it.visibility == "PUBLIC" },
                                "Private" to userPosts.count { it.visibility == "PRIVATE" },
                                "Photos" to userPosts.count { it.mediaType == "IMAGE" },
                                "Videos" to userPosts.count { it.postType == PostType.VIDEO.name || it.mediaType == "VIDEO" },
                                "Reposts" to userPosts.count { !it.repostedFromPostId.isNullOrBlank() }
                            )
                            workFilters.forEach { (key, count) ->
                                FilterChip(
                                    selected = managePostFilter == key,
                                    onClick = { managePostFilter = key },
                                    label = { Text("$key ($count)") }
                                )
                            }
                        }
                    }
                }
                if (filteredWorks.isEmpty()) {
                    item {
                        EmptyLiteraryState(
                            title = if (userPosts.isEmpty()) "No published works yet" else "No items match $managePostFilter",
                            subtitle = "Your public and private poems, quote cards, photos, videos, and reposts can all be managed here."
                        )
                    }
                } else {
                    items(filteredWorks, key = { "my_${it.id}" }) { p ->
                        val isPriv = p.visibility == "PRIVATE"
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            val origAuthor = p.repostedFromAuthorId
                                .takeIf { it.isNotBlank() }
                                ?.let { writersById[it] }
                            val origTs = p.repostedFromPostId
                                ?.takeIf { it.isNotBlank() }
                                ?.let { allPostsById[it]?.createdAt }
                            PostCard(
                                post = p,
                                currentUserId = profile.userId,
                                userReaction = likedPosts[p.id],
                                isBookmarked = bookmarks.any { it.postId == p.id },
                                isFollowingAuthor = false,
                                isAuthorOnline = isShownOnline,
                                authorAvatarKey = profile.avatarKey,
                                authorAvatarData = profile.avatarData,
                                authorBadgeTier = profile.badgeTier(),
                                originalAuthor = origAuthor,
                                originalPostTimestamp = origTs,
                                onBadgeClick = { tier -> onBadgeClick(tier) },
                                onAuthorClick = { targetUid ->
                                    if (targetUid.isNotBlank() && targetUid != profile.userId) {
                                        onOpenFriendProfile(targetUid)
                                    }
                                },
                                onCopyText = onCopyFeedback,
                                onReact = { r -> onReact(p, r) },
                                onReactionsClick = { onReactionsClick(p) },
                                onCommentClick = { onCommentClick(p) },
                                onBookmarkClick = { onBookmarkClick(p) },
                                onShareClick = { onShareClick(p) },
                                onRepostClick = { onRepostClick(p) },
                                onReportClick = {},
                                onEditClick = { editingPost = p },
                                onDeleteClick = { onDeletePost(p) },
                                onChangeVisibility = { vis -> onChangeVisibility(p, vis) },
                                onReadFullClick = { readingPost = p },
                                onWatchReelClick = if (p.postType == PostType.VIDEO.name || p.mediaType == "VIDEO") ({ onWatchReelClick() }) else null,
                                onOpenQuizRoom = onOpenQuizRoom
                            )
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AssistChip(
                                        onClick = { onChangeVisibility(p, if (isPriv) "PUBLIC" else "PRIVATE") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (isPriv) Icons.Default.Public else Icons.Default.Lock,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        },
                                        label = { Text(if (isPriv) "Make Public" else "Make Private") },
                                        modifier = Modifier.testTag("manage_vis_${p.id}")
                                    )
                                    AssistChip(
                                        onClick = { editingPost = p },
                                        leadingIcon = {
                                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                        },
                                        label = { Text("Edit") },
                                        modifier = Modifier.testTag("manage_edit_${p.id}")
                                    )
                                    AssistChip(
                                        onClick = { onRepostClick(p) },
                                        leadingIcon = {
                                            Icon(Icons.Default.Repeat, contentDescription = null, modifier = Modifier.size(15.dp))
                                        },
                                        label = { Text("Repost") },
                                        modifier = Modifier.testTag("manage_repost_${p.id}")
                                    )
                                    AssistChip(
                                        onClick = { deletingPost = p },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.DeleteOutline,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        },
                                        label = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                                        modifier = Modifier.testTag("manage_delete_${p.id}")
                                    )
                                }
                            }
                        }
                    }
                }
            }
            "Books" -> {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Manage & Edit Your Personal Library",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "All" to userBooks.size,
                                "Public" to userBooks.count { it.visibility == "PUBLIC" },
                                "Hidden" to userBooks.count { it.visibility != "PUBLIC" }
                            ).forEach { (key, count) ->
                                FilterChip(
                                    selected = manageBookFilter == key,
                                    onClick = { manageBookFilter = key },
                                    label = { Text("$key ($count)") }
                                )
                            }
                        }
                    }
                }
                if (filteredBooks.isEmpty()) {
                    item {
                        EmptyLiteraryState(
                            title = if (userBooks.isEmpty()) "No books in your library yet" else "No $manageBookFilter books",
                            subtitle = "Books you publish appear here with full Edit, Cover, Visibility & Delete controls."
                        )
                    }
                } else {
                    items(filteredBooks, key = { "myb_${it.id}" }) { b ->
                        val bookCoverBmp = MediaUtils.rememberBase64Bitmap(b.coverData)
                        val isHidden = b.visibility != "PUBLIC"
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenBook(b) },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 56.dp, height = 76.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(DeepNavy),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (bookCoverBmp != null) {
                                            Image(
                                                bitmap = bookCoverBmp.asImageBitmap(),
                                                contentDescription = b.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(Icons.Default.MenuBook, contentDescription = null, tint = LavenderAccent)
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = b.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (isHidden) MaterialTheme.colorScheme.surfaceVariant else EmeraldSuccess.copy(alpha = 0.16f)
                                            ) {
                                                Text(
                                                    text = if (isHidden) "Hidden" else "Public",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isHidden) MaterialTheme.colorScheme.onSurfaceVariant else EmeraldSuccess,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${b.category} • ${b.language} • ${b.chapterCount} Chapters • ★ ${"%.1f".format(b.averageRating)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = LavenderAccent
                                        )
                                        Text(
                                            text = b.synopsis,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AssistChip(
                                        onClick = { onOpenBook(b) },
                                        leadingIcon = { Icon(Icons.Default.MenuBook, null, Modifier.size(15.dp)) },
                                        label = { Text("Open & Add Chapter") }
                                    )
                                    AssistChip(
                                        onClick = { editingBook = b },
                                        leadingIcon = { Icon(Icons.Default.Edit, null, Modifier.size(15.dp)) },
                                        label = { Text("Edit Library") },
                                        modifier = Modifier.testTag("edit_book_button_${b.id}")
                                    )
                                    AssistChip(
                                        onClick = { deletingBook = b },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.DeleteOutline,
                                                null,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        },
                                        label = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                                        modifier = Modifier.testTag("delete_book_button_${b.id}")
                                    )
                                }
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

    deletingPost?.let { post ->
        AlertDialog(
            onDismissRequest = { deletingPost = null },
            title = { Text("Delete Post?") },
            text = { Text("Delete \"${post.title.ifBlank { "this post" }}\" permanently?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePost(post)
                        deletingPost = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletingPost = null }) { Text("Cancel") }
            }
        )
    }

    editingBook?.let { book ->
        EditBookDialog(
            book = book,
            categories = categories,
            onDismiss = { editingBook = null },
            onSave = { title, synopsis, category, coverKey, coverData, language, genre, readingCategory, visibility ->
                onEditBook(book, title, synopsis, category, coverKey, coverData, language, genre, readingCategory, visibility)
                editingBook = null
            }
        )
    }

    deletingBook?.let { book ->
        AlertDialog(
            onDismissRequest = { deletingBook = null },
            title = { Text("Delete Book from Library?") },
            text = { Text("Permanently remove \"${book.title}\" from your Digital Bookshelf?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteBook(book)
                        deletingBook = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletingBook = null }) { Text("Cancel") }
            }
        )
    }

    if (showAvatarDialog) {
        ChangeProfilePictureDialog(
            profile = profile,
            onDismiss = { showAvatarDialog = false },
            onSave = { avatarKey, avatarData, postVisibility, caption ->
                onUpdateAvatar(avatarKey, avatarData, postVisibility, caption)
                showAvatarDialog = false
            }
        )
    }

    if (showCoverDialog) {
        ChangeCoverPhotoDialog(
            profile = profile,
            onDismiss = { showCoverDialog = false },
            onSave = { coverTheme, coverData, sharePublicPost, caption ->
                onUpdateCover(coverTheme, coverData, sharePublicPost, caption)
                showCoverDialog = false
            }
        )
    }

    if (showProfileMusicPicker) {
        com.example.ui.components.YouTubeMusicPickerDialog(
            title = "Profile Music (YouTube)",
            showStartTimeTrim = true,
            initialSelectedVideoId = profile.profileMusicVideoId,
            onDismiss = { showProfileMusicPicker = false },
            onSelectTrack = { track, startSec ->
                autoPlayAddedProfileMusic = true
                onUpdateProfileMusic(track.videoId, track.title, track.artist, startSec)
                showProfileMusicPicker = false
            }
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
private fun StatPill(label: String, value: String, onClick: (() -> Unit)? = null) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = if (onClick != null) {
            Modifier
                .clip(RoundedCornerShape(10.dp))
                .minimumInteractiveComponentSize()
                .clickable(onClick = onClick)
                .padding(horizontal = 6.dp, vertical = 4.dp)
                .testTag("profile_stat_${label.lowercase()}")
        } else {
            Modifier
        }
    ) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ChangeProfilePictureDialog(
    profile: UserProfile,
    onDismiss: () -> Unit,
    onSave: (
        avatarKey: String,
        avatarData: String?,
        postVisibility: String,
        caption: String
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedColorKey by remember(profile.userId) {
        mutableStateOf(com.example.data.parseAvatarColorKey(profile.avatarKey, profile.displayName))
    }
    var selectedAnimalKey by remember(profile.userId) {
        mutableStateOf(com.example.data.parseAvatarAnimalKey(profile.avatarKey))
    }
    var avatarKey by remember(selectedColorKey, selectedAnimalKey) {
        mutableStateOf(com.example.data.encodeAvatarKey(selectedColorKey, selectedAnimalKey))
    }
    var avatarData by remember(profile.userId) { mutableStateOf(profile.avatarData) }
    var postVisibility by remember { mutableStateOf("PUBLIC") }
    var caption by remember { mutableStateOf("") }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                avatarData = MediaUtils.uriToCompressedBase64(context, uri, maxDim = 360, quality = 72)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Change Profile Avatar") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                WriterAvatar(
                    displayName = profile.displayName,
                    avatarKey = avatarKey,
                    avatarData = avatarData,
                    sizeDp = 92,
                    isOnline = profile.isCurrentlyOnline()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            avatarPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pick_avatar_photo_button")
                    ) {
                        Text(if (!avatarData.isNullOrBlank()) "Choose New Photo" else "Choose Photo")
                    }
                    if (!avatarData.isNullOrBlank()) {
                        OutlinedButton(onClick = { avatarData = "" }) {
                            Text("Use Avatar")
                        }
                    }
                }

                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Avatar Color", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        com.example.data.AVATAR_COLOR_OPTIONS.forEach { option ->
                            val isSelected = selectedColorKey == option.key
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clickable {
                                        selectedColorKey = option.key
                                        avatarData = ""
                                    }
                                    .padding(vertical = 2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(
                                            androidx.compose.ui.graphics.Brush.linearGradient(
                                                listOf(option.startColor, option.endColor)
                                            )
                                        )
                                        .border(
                                            width = if (isSelected) 3.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.5f),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "${option.label} selected",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Animal Avatar (Optional)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedAnimalKey == null,
                            onClick = {
                                selectedAnimalKey = null
                                avatarData = ""
                            },
                            label = { Text("Initials") }
                        )
                        com.example.data.AVATAR_ANIMAL_OPTIONS.forEach { animal ->
                            FilterChip(
                                selected = selectedAnimalKey == animal.key,
                                onClick = {
                                    selectedAnimalKey = animal.key
                                    avatarData = ""
                                },
                                label = { Text("${animal.emoji} ${animal.label}") }
                            )
                        }
                    }
                }

                if (!avatarData.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "Who can see this new profile picture post?",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "PUBLIC" to "Public",
                                    "FOLLOWERS" to "Friends Only",
                                    "PRIVATE" to "Private",
                                    "NONE" to "Don't Post"
                                ).forEach { (key, label) ->
                                    FilterChip(
                                        selected = postVisibility == key,
                                        onClick = { postVisibility = key },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag("avatar_vis_${key.lowercase()}")
                                    )
                                }
                            }
                            Text(
                                text = when (postVisibility) {
                                    "PUBLIC" -> "Shown on the Home Feed and your Profile for everyone."
                                    "FOLLOWERS" -> "Only you and your friends can see this photo post."
                                    "PRIVATE" -> "Saved only on your Profile (visible only to you)."
                                    else -> "Updates your profile picture everywhere without creating a post."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (postVisibility != "NONE") {
                                OutlinedTextField(
                                    value = caption,
                                    onValueChange = { if (it.length <= 240) caption = it },
                                    label = { Text("Caption (optional)") },
                                    placeholder = { Text("Say something about your new profile photo...") },
                                    maxLines = 3,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(avatarKey, avatarData, postVisibility, caption) },
                modifier = Modifier.testTag("save_avatar_only_button")
            ) {
                Text("Save Picture")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ChangeCoverPhotoDialog(
    profile: UserProfile,
    onDismiss: () -> Unit,
    onSave: (
        coverTheme: String,
        coverData: String?,
        sharePublicPost: Boolean,
        caption: String
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var coverTheme by remember(profile.userId) { mutableStateOf(profile.coverTheme) }
    var coverData by remember(profile.userId) { mutableStateOf(profile.coverData) }
    var sharePublicPost by remember { mutableStateOf(true) }
    var caption by remember { mutableStateOf("") }

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                coverData = MediaUtils.uriToCompressedBase64(context, uri, maxDim = 760, quality = 72)
            }
        }
    }

    val previewBrush = when (coverTheme) {
        "royal_navy" -> Brush.linearGradient(listOf(DeepNavy, Color(0xFF1F4280)))
        "sampaguita_dawn" -> Brush.linearGradient(listOf(Color(0xFF282056), Color(0xFF8C6BB1)))
        "botanical_ink" -> Brush.linearGradient(listOf(Color(0xFF102A3A), DeepNavy))
        else -> Brush.linearGradient(listOf(DeepNavy, Color(0xFF3E2D7D)))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Change Cover Photo") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val coverBmp = MediaUtils.rememberBase64Bitmap(coverData)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(previewBrush),
                    contentAlignment = Alignment.Center
                ) {
                    if (coverBmp != null) {
                        Image(
                            bitmap = coverBmp.asImageBitmap(),
                            contentDescription = "Cover preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = COVER_THEMES.firstOrNull { it.first == coverTheme }?.second ?: "Cover Theme",
                            color = PureWhite,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            coverPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pick_cover_photo_button")
                    ) {
                        Text(if (!coverData.isNullOrBlank()) "Choose New Cover" else "Choose Cover Photo")
                    }
                    if (!coverData.isNullOrBlank()) {
                        OutlinedButton(onClick = { coverData = "" }) { Text("Remove") }
                    }
                }

                Text("Cover Theme Backdrop", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    COVER_THEMES.forEach { (k, label) ->
                        FilterChip(selected = coverTheme == k, onClick = { coverTheme = k }, label = { Text(label) })
                    }
                }

                if (!coverData.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Share as Public Post", style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        "Post this new cover photo to the Home Feed & Profile",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = sharePublicPost,
                                    onCheckedChange = { sharePublicPost = it },
                                    modifier = Modifier.testTag("share_cover_post_switch")
                                )
                            }
                            if (sharePublicPost) {
                                OutlinedTextField(
                                    value = caption,
                                    onValueChange = { if (it.length <= 240) caption = it },
                                    label = { Text("Caption (optional)") },
                                    placeholder = { Text("Say something about your new cover photo...") },
                                    maxLines = 3,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(coverTheme, coverData, sharePublicPost, caption) },
                modifier = Modifier.testTag("save_cover_only_button")
            ) {
                Text("Save Cover")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun EditBookDialog(
    book: Book,
    categories: List<String>,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        synopsis: String,
        category: String,
        coverKey: String,
        coverData: String?,
        language: String,
        genre: String,
        readingCategory: String,
        visibility: String
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember(book.id) { mutableStateOf(book.title) }
    var synopsis by remember(book.id) { mutableStateOf(book.synopsis) }
    var category by remember(book.id) { mutableStateOf(book.category) }
    var coverKey by remember(book.id) { mutableStateOf(book.coverKey) }
    var coverData by remember(book.id) { mutableStateOf(book.coverData) }
    var language by remember(book.id) { mutableStateOf(book.language) }
    var genre by remember(book.id) { mutableStateOf(book.genre) }
    var readingCategory by remember(book.id) { mutableStateOf(book.readingCategory) }
    var visibility by remember(book.id) { mutableStateOf(book.visibility) }

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                coverData = MediaUtils.uriToCompressedBase64(context, uri, maxDim = 680, quality = 70)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Library Book") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val bmp = MediaUtils.rememberBase64Bitmap(coverData)
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Book cover preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            coverPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (!coverData.isNullOrBlank()) "Change Cover" else "Upload Book Cover")
                    }
                    if (!coverData.isNullOrBlank()) {
                        TextButton(onClick = { coverData = "" }) { Text("Clear") }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 160) title = it },
                    label = { Text("Book Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_book_title_input")
                )
                OutlinedTextField(
                    value = synopsis,
                    onValueChange = { if (it.length <= 2000) synopsis = it },
                    label = { Text("Synopsis / Description") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("edit_book_synopsis_input")
                )
                OutlinedTextField(
                    value = language,
                    onValueChange = { if (it.length <= 60) language = it },
                    label = { Text("Language") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = genre,
                    onValueChange = { if (it.length <= 60) genre = it },
                    label = { Text("Genre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Category", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = {
                            category = cat
                            readingCategory = cat
                        }, label = { Text(cat) })
                    }
                }
                Text("Cover Theme Style", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BOOK_COVER_KEYS.forEach { (k, label) ->
                        FilterChip(selected = coverKey == k, onClick = { coverKey = k }, label = { Text(label) })
                    }
                }
                Text("Visibility", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = visibility == "PUBLIC",
                        onClick = { visibility = "PUBLIC" },
                        leadingIcon = { Icon(Icons.Default.Public, null, Modifier.size(15.dp)) },
                        label = { Text("Public Bookshelf") }
                    )
                    FilterChip(
                        selected = visibility != "PUBLIC",
                        onClick = { visibility = "HIDDEN" },
                        leadingIcon = { Icon(Icons.Default.Lock, null, Modifier.size(15.dp)) },
                        label = { Text("Hidden (Only Me)") }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(title, synopsis, category, coverKey, coverData, language, genre, readingCategory, visibility)
                },
                enabled = title.trim().isNotEmpty() && synopsis.trim().isNotEmpty(),
                modifier = Modifier.testTag("save_edited_book_button")
            ) {
                Text("Save Library Changes")
            }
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
    onRepostPost: (Post) -> Unit = {},
    onReportPost: (Post) -> Unit = {},
    onCopyFeedback: () -> Unit = {},
    onWatchReel: () -> Unit = {},
    onBadgeClick: (VerifiedBadgeTier, UserProfile) -> Unit = { _, _ -> },
    onSendAnonymousWhisper: (UserProfile) -> Unit = {},
    onReactionsClick: (Post) -> Unit = {},
    pyramidConfig: com.example.data.ProfilePyramidConfig = com.example.data.ProfilePyramidConfig(),
    pyramidMessages: List<com.example.data.ProfilePyramidMessage> = emptyList(),
    writersById: Map<String, UserProfile> = emptyMap(),
    allPostsById: Map<String, Post> = emptyMap(),
    friendIds: Set<String> = emptySet(),
    onOpenFriendProfile: (String) -> Unit = {},
    onMessageFriend: (UserProfile) -> Unit = {},
    onSendFriendRequest: (UserProfile) -> Unit = {},
    onBlockFromPyramid: (UserProfile) -> Unit = {},
    onSendPyramidMessage: (text: String, replyToName: String) -> Unit = { _, _ -> },
    onMarkPyramidMessagesSeen: (messages: List<com.example.data.ProfilePyramidMessage>) -> Unit = {},
    onDeletePyramidMessage: (com.example.data.ProfilePyramidMessage) -> Unit = {},
    impostorGames: List<com.example.data.ImpostorGameRoom> = emptyList(),
    selectedImpostorGameId: String? = null,
    impostorMessages: List<com.example.data.ImpostorGameMessage> = emptyList(),
    isImpostorBusy: Boolean = false,
    impostorError: String? = null,
    onSelectImpostorGame: (String?) -> Unit = {},
    onStartImpostorGame: (List<UserProfile>, String, Int) -> Unit = { _, _, _ -> },
    onAcceptImpostorInvite: (com.example.data.ImpostorGameRoom) -> Unit = {},
    onStartImpostorRound: (com.example.data.ImpostorGameRoom, String, Int) -> Unit = { _, _, _ -> },
    onSubmitImpostorNoteCard: (com.example.data.ImpostorGameRoom, String) -> Unit = { _, _ -> },
    onFinishImpostorCluePhase: (com.example.data.ImpostorGameRoom) -> Unit = {},
    onJudgeImpostorWithMerlita: (com.example.data.ImpostorGameRoom) -> Unit = {},
    onStopImpostorGame: (com.example.data.ImpostorGameRoom) -> Unit = {},
    onVoteImpostor: (com.example.data.ImpostorGameRoom, String) -> Unit = { _, _ -> },
    onLeaveImpostorGame: (com.example.data.ImpostorGameRoom) -> Unit = {},
    onSendImpostorMessage: (com.example.data.ImpostorGameRoom, String) -> Unit = { _, _ -> },
    onClearImpostorError: () -> Unit = {},
    currentUserDisplayName: String = "Racer",
    groupConversations: List<Conversation> = emptyList(),
    quizRooms: List<com.example.data.PyramidQuizRoom> = emptyList(),
    selectedQuizRoomId: String? = null,
    quizQuestions: List<com.example.data.PyramidQuizQuestion> = emptyList(),
    quizPlayers: List<com.example.data.PyramidQuizPlayer> = emptyList(),
    quizAiDraftQuestions: List<com.example.data.PyramidQuizQuestion> = emptyList(),
    isQuizBusy: Boolean = false,
    quizError: String? = null,
    onSelectQuizRoom: (String?) -> Unit = {},
    onOpenDeepLinkedQuizRoom: (String) -> Unit = {},
    onGenerateAiQuizQuestions: (String, Int, com.example.data.QuizGenerationFormat, String, Uri?, Context?) -> Unit = { _, _, _, _, _, _ -> },
    onClearQuizDraftQuestions: () -> Unit = {},
    onLaunchQuizRoom: (String, com.example.data.QuizAnimal, String, String, com.example.data.QuizSourceType, Boolean, List<UserProfile>, Boolean, Int, List<com.example.data.PyramidQuizQuestion>) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    onJoinOrUpdateQuizRacer: (com.example.data.PyramidQuizRoom, String, com.example.data.QuizAnimal) -> Unit = { _, _, _ -> },
    onStartQuizRace: (com.example.data.PyramidQuizRoom) -> Unit = {},
    onSubmitQuizAnswer: (com.example.data.PyramidQuizRoom, com.example.data.PyramidQuizPlayer, com.example.data.PyramidQuizQuestion, Int?, String?) -> Unit = { _, _, _, _, _ -> },
    onAdvanceOrFinishQuiz: (com.example.data.PyramidQuizRoom, List<com.example.data.PyramidQuizPlayer>, Boolean) -> Unit = { _, _, _ -> },
    onShareQuizToGroupChat: (Conversation, com.example.data.PyramidQuizRoom) -> Unit = { _, _ -> },
    onShareQuizResultToFeed: (com.example.data.PyramidQuizRoom, List<com.example.data.PyramidQuizPlayer>) -> Unit = { _, _ -> },
    onDeleteQuizRoom: (com.example.data.PyramidQuizRoom) -> Unit = {},
    onQuizCopyFeedback: (String) -> Unit = {},
    onClearQuizError: () -> Unit = {},
    deepLinkQuizTriggerNonce: Int = 0,
    onOpenQuizRoom: (String) -> Unit = {},
    onStartQuestionRanking: (com.example.data.PyramidQuizRoom) -> Unit = {},
    onShareQuizInviteToFeed: (com.example.data.PyramidQuizRoom) -> Unit = {},
    onShareQuizScoresToGroupChat: (Conversation, com.example.data.PyramidQuizRoom, List<com.example.data.PyramidQuizPlayer>) -> Unit = { _, _, _ -> },
    onAutoSaveQuizResultToPrivateNote: (com.example.data.PyramidQuizRoom, List<com.example.data.PyramidQuizPlayer>) -> Unit = { _, _ -> },
    onOpenQuizResultInPrivateNotes: (com.example.data.PyramidQuizRoom, List<com.example.data.PyramidQuizPlayer>) -> Unit = { _, _ -> }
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

                                    if (writer.profileMusicVideoId.isNotBlank()) {
                                        com.example.ui.components.ProfileMusicBar(
                                            videoId = writer.profileMusicVideoId,
                                            title = writer.profileMusicTitle,
                                            artist = writer.profileMusicArtist,
                                            startSec = writer.profileMusicStartSec,
                                            isOwner = false
                                        )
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

                    // Visited User's Pyramid Friends Connection (Stalk ALL Friends including non-mutual + Public Pyramid Chat)
                    item {
                        val ownerFriendSet = remember(writer.userId, pyramidConfig, friendIds, currentUserId) {
                            (pyramidConfig.connectedFriendIds +
                                pyramidConfig.pinnedFriendIds +
                                if (writer.userId in friendIds && currentUserId.isNotBlank()) listOf(currentUserId) else emptyList())
                                .map { it.trim() }
                                .filter { it.isNotBlank() && it != writer.userId }
                                .toSet()
                        }
                        ProfilePyramidConnectionCard(
                            ownerProfile = writer,
                            currentUserId = currentUserId,
                            isOwner = currentUserId == writer.userId,
                            config = pyramidConfig,
                            messages = pyramidMessages,
                            writersById = writersById,
                            fallbackFriendIds = ownerFriendSet,
                            viewerFriendIds = friendIds,
                            onOpenFriendProfile = onOpenFriendProfile,
                            onMessageFriend = onMessageFriend,
                            onSendFriendRequest = onSendFriendRequest,
                            onBlockUser = onBlockFromPyramid,
                            onSendMessage = onSendPyramidMessage,
                            onMarkMessagesSeen = onMarkPyramidMessagesSeen,
                            onDeleteMessage = onDeletePyramidMessage,
                            impostorGames = impostorGames,
                            selectedImpostorGameId = selectedImpostorGameId,
                            impostorMessages = impostorMessages,
                            isImpostorBusy = isImpostorBusy,
                            impostorError = impostorError,
                            onSelectImpostorGame = onSelectImpostorGame,
                            onStartImpostorGame = onStartImpostorGame,
                            onAcceptImpostorInvite = onAcceptImpostorInvite,
                            onStartImpostorRound = onStartImpostorRound,
                            onSubmitImpostorNoteCard = onSubmitImpostorNoteCard,
                            onFinishImpostorCluePhase = onFinishImpostorCluePhase,
                            onJudgeImpostorWithMerlita = onJudgeImpostorWithMerlita,
                            onStopImpostorGame = onStopImpostorGame,
                            onVoteImpostor = onVoteImpostor,
                            onLeaveImpostorGame = onLeaveImpostorGame,
                            onSendImpostorMessage = onSendImpostorMessage,
                            onClearImpostorError = onClearImpostorError,
                            currentUserDisplayName = currentUserDisplayName,
                            groupConversations = groupConversations,
                            quizRooms = quizRooms,
                            selectedQuizRoomId = selectedQuizRoomId,
                            quizQuestions = quizQuestions,
                            quizPlayers = quizPlayers,
                            quizAiDraftQuestions = quizAiDraftQuestions,
                            isQuizBusy = isQuizBusy,
                            quizError = quizError,
                            onSelectQuizRoom = onSelectQuizRoom,
                            onOpenDeepLinkedQuizRoom = onOpenDeepLinkedQuizRoom,
                            onGenerateAiQuizQuestions = onGenerateAiQuizQuestions,
                            onClearQuizDraftQuestions = onClearQuizDraftQuestions,
                            onLaunchQuizRoom = onLaunchQuizRoom,
                            onJoinOrUpdateQuizRacer = onJoinOrUpdateQuizRacer,
                            onStartQuizRace = onStartQuizRace,
                            onSubmitQuizAnswer = onSubmitQuizAnswer,
                            onAdvanceOrFinishQuiz = onAdvanceOrFinishQuiz,
                            onShareQuizToGroupChat = onShareQuizToGroupChat,
                            onShareQuizResultToFeed = onShareQuizResultToFeed,
                            onDeleteQuizRoom = onDeleteQuizRoom,
                            onQuizCopyFeedback = onQuizCopyFeedback,
                            onClearQuizError = onClearQuizError,
                            onStartQuestionRanking = onStartQuestionRanking,
                            onShareQuizInviteToFeed = onShareQuizInviteToFeed,
                            onShareQuizScoresToGroupChat = onShareQuizScoresToGroupChat,
                            onAutoSaveQuizResultToPrivateNote = onAutoSaveQuizResultToPrivateNote,
                            onOpenQuizResultInPrivateNotes = onOpenQuizResultInPrivateNotes,
                            deepLinkQuizTriggerNonce = deepLinkQuizTriggerNonce
                        )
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
                                    val origAuthor = p.repostedFromAuthorId
                                        .takeIf { it.isNotBlank() }
                                        ?.let { writersById[it] }
                                    val origTs = p.repostedFromPostId
                                        ?.takeIf { it.isNotBlank() }
                                        ?.let { allPostsById[it]?.createdAt }
                                    PostCard(
                                        post = p,
                                        currentUserId = currentUserId,
                                        userReaction = likedPosts[p.id],
                                        isBookmarked = bookmarks.any { it.postId == p.id },
                                        isFollowingAuthor = isFollowing,
                                        isAuthorOnline = writerIsOnline,
                                        authorAvatarKey = writer.avatarKey,
                                        authorAvatarData = writer.avatarData,
                                        authorBadgeTier = writer.badgeTier(),
                                        originalAuthor = origAuthor,
                                        originalPostTimestamp = origTs,
                                        onBadgeClick = { tier -> onBadgeClick(tier, writer) },
                                        onAuthorClick = { targetUid ->
                                            if (targetUid.isNotBlank() && targetUid != writer.userId) {
                                                onOpenFriendProfile(targetUid)
                                            }
                                        },
                                        onFollowAuthor = onToggleFollow,
                                        onCopyText = onCopyFeedback,
                                        onReact = { r -> onReact(p, r) },
                                        onReactionsClick = { onReactionsClick(p) },
                                        onCommentClick = { onCommentClick(p) },
                                        onBookmarkClick = { onBookmarkClick(p) },
                                        onShareClick = { onSharePost(p) },
                                        onRepostClick = { onRepostPost(p) },
                                        onReportClick = { onReportPost(p) },
                                        onReadFullClick = { expandedPost = p },
                                        onWatchReelClick = if (p.postType == PostType.VIDEO.name || p.mediaType == "VIDEO") ({ onWatchReel() }) else null,
                                        onOpenQuizRoom = onOpenQuizRoom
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
    onUseInComposer: (title: String, body: String) -> Unit = { _, _ -> },
    onBack: () -> Unit
) {
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    var selectedTask by remember { mutableStateOf(AiTaskKind.GENERATE_POEM) }
    var draftInput by remember { mutableStateOf("") }
    var targetLanguage by remember { mutableStateOf("Tagalog") }
    var copiedNotice by remember { mutableStateOf(false) }
    val isBusy = aiState is AiUiState.Loading || aiState is AiUiState.Streaming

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
                Text("AI Assistant (Angel)", style = MaterialTheme.typography.headlineSmall)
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
                com.example.ui.components.POETRY_TRANSLATION_LANGUAGES.forEach { lang ->
                    FilterChip(selected = targetLanguage == lang, onClick = { targetLanguage = lang }, label = { Text(lang) })
                }
            }
        }

        OutlinedTextField(
            value = draftInput,
            onValueChange = { if (it.length <= 6000) draftInput = it },
            label = {
                Text(
                    if (selectedTask == AiTaskKind.GENERATE_POEM || selectedTask == AiTaskKind.WRITING_PROMPT) {
                        "Theme, mood, or opening idea (optional)..."
                    } else {
                        "Enter poem draft, word, or mood..."
                    }
                )
            },
            supportingText = { Text("${draftInput.length}/6000") },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 130.dp)
                .testTag("ai_studio_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    copiedNotice = false
                    onRunAi(selectedTask, draftInput, targetLanguage)
                },
                enabled = !isBusy,
                modifier = Modifier.weight(1f).testTag("ai_studio_run_button")
            ) {
                Icon(Icons.Default.AutoAwesome, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Ask Angel: ${selectedTask.label}")
            }
            if (isBusy) {
                OutlinedButton(onClick = onResetAi, modifier = Modifier.testTag("ai_studio_stop_button")) {
                    Text("Stop")
                }
            }
        }

        when (aiState) {
            is AiUiState.Loading -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Angel is composing your suggestion...")
                }
            }
            is AiUiState.Streaming -> {
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Streaming from Angel...", style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
                        Spacer(Modifier.height(6.dp))
                        Text(aiState.text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            is AiUiState.Success -> {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, LavenderAccent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("AI-Generated Suggestion", style = MaterialTheme.typography.labelMedium, color = LavenderAccent, fontWeight = FontWeight.Bold)
                        Text(aiState.text, style = MaterialTheme.typography.bodyMedium)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (aiState.taskKind == AiTaskKind.SUGGEST_TITLES) {
                                        val firstTitle = com.example.ui.components.parseSuggestedTitles(aiState.text).firstOrNull().orEmpty()
                                        onUseInComposer(firstTitle, draftInput)
                                    } else {
                                        onUseInComposer("", aiState.text)
                                    }
                                },
                                modifier = Modifier.testTag("ai_studio_use_in_composer_button")
                            ) {
                                Text("Post as Poem")
                            }
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(androidx.compose.ui.text.AnnotatedString(aiState.text))
                                    copiedNotice = true
                                }
                            ) {
                                Text(if (copiedNotice) "Copied ✓" else "Copy")
                            }
                            TextButton(onClick = onResetAi) { Text("Clear") }
                        }
                    }
                }
            }
            is AiUiState.Error -> {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(aiState.message)
                        TextButton(onClick = { onRunAi(selectedTask, draftInput, targetLanguage) }) {
                            Text("Try Again")
                        }
                    }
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
