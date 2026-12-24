package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.APP_SHARE_URL
import com.example.data.APP_TAGLINE
import com.example.data.DEFAULT_POETRY_CATEGORIES
import com.example.data.FOUNDER_NAME
import com.example.data.FOUNDER_ROLE
import com.example.data.FOUNDER_USERNAME
import com.example.data.HelpChatMessage
import com.example.data.HelpTicket
import com.example.data.PaymentConfig
import com.example.data.UserProfile
import com.example.data.VerifiedBadgeTier
import com.example.data.badgeTier
import com.example.data.birthdayDisplayLabel
import com.example.data.hasBirthdaySet
import com.example.data.isRecognizedForBlueBadge
import com.example.data.maxDaysInMonth
import com.example.data.monthShortName
import com.example.data.relativeTimeLabel
import com.example.ui.components.VerifiedBadgeIcon
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RosePoetry
import com.example.util.CelebrationNotifier
import com.example.viewmodel.AngelHelpUiState

@Composable
fun ProfileSettingsScreen(
    currentUser: UserProfile?,
    categories: List<String> = DEFAULT_POETRY_CATEGORIES,
    friendsCount: Int,
    pendingFriendRequests: Int,
    unreadUserHelpCount: Int,
    pendingFounderHelpCount: Int,
    isAdmin: Boolean,
    paymentConfig: PaymentConfig = PaymentConfig(),
    privateBirthYear: Long = 0L,
    seasonalAnimationsEnabled: Boolean = true,
    celebrationAlertsEnabled: Boolean = true,
    onToggleSeasonalAnimations: (Boolean) -> Unit = {},
    onToggleCelebrationAlerts: (Boolean) -> Unit = {},
    onUpdateBirthdaySettings: (
        birthMonth: Int,
        birthDay: Int,
        birthYear: Int,
        birthdayVisible: Boolean,
        birthdayNotifyFriends: Boolean,
        birthdayShowInFeed: Boolean,
        showBirthYear: Boolean
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onUpdateProfileDetails: (
        username: String,
        displayName: String,
        nickname: String,
        gender: String,
        location: String,
        bio: String,
        favCategory: String,
        publicAccount: Boolean
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onOpenFriends: () -> Unit,
    onOpenNglInbox: () -> Unit,
    onOpenVerificationCenter: () -> Unit,
    onOpenAiStudio: () -> Unit,
    onOpenQuizGame: () -> Unit,
    onOpenNeedHelp: () -> Unit,
    onOpenDeveloperProfile: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    securityMethodRaw: String = "NONE",
    currentEmail: String = "",
    onSignOutWithOption: ((saveAccount: Boolean) -> Unit)? = null,
    onSwitchAccountTo: ((targetUid: String?, saveCurrentAccount: Boolean) -> Unit)? = null,
    isPanelStaff: Boolean = false,
    myRecoveryInquiries: List<com.example.data.AccountRecoveryInquiry> = emptyList(),
    onOpenStaffDesk: () -> Unit = {},
    onDeactivateAccount: (isDeleteRequest: Boolean, reason: String, onResult: (Result<Unit>) -> Unit) -> Unit = { _, _, cb -> cb(Result.success(Unit)) },
    onReactivateAccount: (onResult: (Result<Unit>) -> Unit) -> Unit = { cb -> cb(Result.success(Unit)) },
    onSubmitRecoveryInquiry: (inquiryType: String, details: String, proofNote: String) -> Unit = { _, _, _ -> },
    onSignOut: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showGuidelines by remember { mutableStateOf(false) }
    var showEditDetailsDialog by remember { mutableStateOf(false) }
    var showBirthdayDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showSwitchDialog by remember { mutableStateOf(false) }
    var isSwitchFlow by remember { mutableStateOf(false) }
    var showSecurityDialog by remember { mutableStateOf(false) }
    var selectedSettingsCategory by remember { mutableStateOf("All") }
    val settingsScope = rememberCoroutineScope()
    var savedAccounts by remember { mutableStateOf(com.example.auth.SavedAccountsStore.peekCached().orEmpty()) }
    LaunchedEffect(Unit) {
        savedAccounts = withContext(Dispatchers.IO) {
            com.example.auth.SavedAccountsStore.loadAll(context)
        }
    }
    var activeSecurityMethod by remember(securityMethodRaw) {
        mutableStateOf(com.example.auth.SecurityMethod.fromRaw(securityMethodRaw))
    }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onToggleCelebrationAlerts(granted)
    }
    val profile = currentUser ?: UserProfile(displayName = "ANGELRYN Poet", username = "poet")

    BackHandler { onBack() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("settings_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Profile")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Settings & Account", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = "@${profile.username} • Profile details, support & account",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("All", "Account", "Privacy", "Notifications", "Appearance", "Security").forEach { label ->
                    val isSelected = selectedSettingsCategory == label
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { selectedSettingsCategory = label }
                            .testTag("settings_category_${label.lowercase()}")
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // Personal Details, Privacy, Appearance & Notification Controls
        val showProfileCard = selectedSettingsCategory in listOf("All", "Account", "Privacy", "Appearance", "Notifications")
        if (showProfileCard) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(vertical = 6.dp, horizontal = 14.dp)) {
                        if (selectedSettingsCategory in listOf("All", "Account")) {
                            SettingsMenuRow(
                                icon = Icons.Default.Edit,
                                tint = MaterialTheme.colorScheme.primary,
                                title = "Edit Profile & Bio Details",
                                subtitle = "Display name, nickname, @username, bio, location, gender & privacy",
                                testTag = "settings_edit_profile_button",
                                onClick = { showEditDetailsDialog = true }
                            )
                        }
                        if (selectedSettingsCategory in listOf("All", "Privacy")) {
                            if (selectedSettingsCategory == "All") {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                            }
                            SettingsMenuRow(
                                icon = Icons.Default.Cake,
                                tint = RosePoetry,
                                title = "Birthday & Privacy",
                                subtitle = if (profile.hasBirthdaySet()) {
                                    val yearStatus = if (profile.showBirthYear) "year visible" else "year private"
                                    "Saved: ${profile.birthdayDisplayLabel()} ($yearStatus)"
                                } else {
                                    "Add your birthday for celebration greetings (year stays private)"
                                },
                                testTag = "settings_birthday_button",
                                onClick = { showBirthdayDialog = true }
                            )
                        }
                        if (selectedSettingsCategory in listOf("All", "Appearance")) {
                            if (selectedSettingsCategory == "All") {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Celebration, contentDescription = null, tint = LiteraryGold, modifier = Modifier.size(22.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text("Seasonal & Holiday Animations", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "Christmas, New Year, Valentine's, PH holidays & birthdays",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = seasonalAnimationsEnabled,
                                    onCheckedChange = onToggleSeasonalAnimations,
                                    modifier = Modifier.testTag("toggle_seasonal_animations")
                                )
                            }
                        }
                        if (selectedSettingsCategory in listOf("All", "Notifications")) {
                            if (selectedSettingsCategory == "All") {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(22.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text("Birthday & Holiday Alerts", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "Once-a-day local greeting (battery-friendly)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = celebrationAlertsEnabled,
                                    onCheckedChange = { enable ->
                                        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            !CelebrationNotifier.hasNotificationPermission(context)
                                        ) {
                                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            onToggleCelebrationAlerts(enable)
                                        }
                                    },
                                    modifier = Modifier.testTag("toggle_celebration_alerts")
                                )
                            }
                        }
                    }
                }
            }
        }

        // Account & Security + Saved Accounts
        if (selectedSettingsCategory in listOf("All", "Account", "Security")) {
            item {
                AccountAndSecuritySettingsCard(
                    profile = profile,
                    securityMethod = activeSecurityMethod,
                    savedAccounts = savedAccounts,
                    isCurrentAccountSaved = savedAccounts.any { it.userId == profile.userId },
                    currentEmail = currentEmail,
                    myRecoveryInquiries = myRecoveryInquiries,
                    onSaveCurrentAccount = {
                        val uid = profile.userId.ifBlank { return@AccountAndSecuritySettingsCard }
                        val existingLock = savedAccounts.firstOrNull { it.userId == uid }?.requireLockOnLogin ?: false
                        val entry = com.example.auth.SavedAccountEntry(
                            userId = uid,
                            displayName = profile.displayName.ifBlank { "ANGELRYN Poet" },
                            username = profile.username.ifBlank { "poet" },
                            email = currentEmail,
                            avatarKey = profile.avatarKey,
                            avatarData = profile.avatarData,
                            securityMethod = activeSecurityMethod.name,
                            requireLockOnLogin = existingLock
                        )
                        settingsScope.launch {
                            savedAccounts = withContext(Dispatchers.IO) {
                                com.example.auth.SavedAccountsStore.save(context, entry)
                                com.example.auth.SavedAccountsStore.loadAll(context)
                            }
                        }
                    },
                    onRemoveSavedAccount = { targetUid ->
                        settingsScope.launch {
                            savedAccounts = withContext(Dispatchers.IO) {
                                com.example.auth.SavedAccountsStore.remove(context, targetUid)
                                com.example.auth.SavedAccountsStore.loadAll(context)
                            }
                        }
                    },
                    onOpenSecuritySetup = { showSecurityDialog = true },
                    onOpenSwitchAccount = {
                        showSwitchDialog = true
                        settingsScope.launch {
                            savedAccounts = withContext(Dispatchers.IO) {
                                com.example.auth.SavedAccountsStore.loadAll(context)
                            }
                        }
                    },
                    onDeactivateAccount = onDeactivateAccount,
                    onReactivateAccount = onReactivateAccount,
                    onSubmitRecoveryInquiry = onSubmitRecoveryInquiry
                )
            }
        }

        // Founder Account Info & Need Help (Support handled via Angel + Founder)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, LiteraryGold.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = LiteraryGold, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("ANGELRYN Founder & Support", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "$FOUNDER_NAME ($FOUNDER_USERNAME) • $FOUNDER_ROLE",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        VerifiedBadgeIcon(tier = VerifiedBadgeTier.GOLD, sizeDp = 18)
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    SettingsMenuRow(
                        icon = Icons.Default.SupportAgent,
                        tint = EmeraldSuccess,
                        title = "Need Help (Ask Angel & Founder)",
                        subtitle = "AI Assistant (Angel) verifies concerns before sending to Founder's separate Help Inbox",
                        badgeCount = unreadUserHelpCount,
                        testTag = "settings_need_help_button",
                        onClick = onOpenNeedHelp
                    )

                    SettingsMenuRow(
                        icon = Icons.Default.WorkspacePremium,
                        tint = LiteraryGold,
                        title = "Official Founder Profile & Story",
                        subtitle = "Read about Jayson Angeles & the mission of ANGELRYN",
                        testTag = "settings_founder_story_button",
                        onClick = onOpenDeveloperProfile
                    )
                }
            }
        }

        if (isAdmin) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = LiteraryGold.copy(alpha = 0.16f),
                    border = BorderStroke(1.2.dp, LiteraryGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenAdminDashboard() }
                        .testTag("open_admin_dashboard_button")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = LiteraryGold, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Founder Control Panel", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Help Inbox (Tutulungan), Anonymous Safety, Badges & Analytics",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (pendingFounderHelpCount > 0) {
                            Badge(containerColor = RosePoetry) {
                                Text("$pendingFounderHelpCount")
                            }
                            Spacer(Modifier.width(6.dp))
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                    }
                }
            }
        } else if (isPanelStaff) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = LavenderAccent.copy(alpha = 0.16f),
                    border = BorderStroke(1.2.dp, LavenderAccent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenStaffDesk() }
                        .testTag("open_staff_desk_button")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.SupportAgent, contentDescription = null, tint = LavenderAccent, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("ANGELRYN Staff Desk", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Limited Access: User Inquiries, Verification & Read-Only Analytics",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                    }
                }
            }
        }

        // Community, Writing & Tools
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(vertical = 6.dp, horizontal = 14.dp)) {
                    SettingsMenuRow(
                        icon = Icons.Default.Group,
                        tint = MaterialTheme.colorScheme.primary,
                        title = "Friends ($friendsCount)",
                        subtitle = "Manage friend requests & close poet circles",
                        badgeCount = pendingFriendRequests,
                        testTag = "profile_friends_button",
                        onClick = onOpenFriends
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    SettingsMenuRow(
                        icon = Icons.Default.MarkEmailUnread,
                        tint = LavenderAccent,
                        title = "Anonymous NGL Inbox & Link",
                        subtitle = "Share your NGL link, filter words & view anonymous notes",
                        testTag = "profile_ngl_button",
                        onClick = onOpenNglInbox
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    val isBlueBadgeEligible = profile.isRecognizedForBlueBadge(paymentConfig)
                    SettingsMenuRow(
                        icon = Icons.Default.Verified,
                        tint = Color(0xFF0284C7),
                        title = when (profile.badgeTier()) {
                            VerifiedBadgeTier.GOLD -> "Verification & Founder Perks"
                            VerifiedBadgeTier.BLUE -> if (profile.anonymousRevealUnlocked) "Verified & NGL Perks" else "NGL Identity Perks (₱49)"
                            VerifiedBadgeTier.NONE -> if (isBlueBadgeEligible) "Get Blue Verified Badge (₱49)" else "Verification & NGL Perks"
                        },
                        subtitle = when {
                            com.example.data.PAYMENTS_TEMPORARILY_LOCKED ->
                                "Payments temporarily unavailable — view existing badge & request status"
                            profile.badgeTier() == VerifiedBadgeTier.NONE && !isBlueBadgeEligible ->
                                "Blue Badge locked until recognized • NGL Reveal (₱49) available"
                            else ->
                                "Check verification status or view request history"
                        },
                        testTag = "profile_verification_button",
                        onClick = onOpenVerificationCenter
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    SettingsMenuRow(
                        icon = Icons.Default.AutoAwesome,
                        tint = LavenderAccent,
                        title = "AI Assistant (Angel)",
                        subtitle = "Get verse critiques, rhymes, stanza polish & translations",
                        testTag = "settings_ai_angel_button",
                        onClick = onOpenAiStudio
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    SettingsMenuRow(
                        icon = Icons.Default.Quiz,
                        tint = MaterialTheme.colorScheme.secondary,
                        title = "AI Quiz Game",
                        subtitle = "Play interactive poetry & literature quizzes made by Angel",
                        testTag = "profile_ai_quiz_button",
                        onClick = onOpenQuizGame
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    SettingsMenuRow(
                        icon = Icons.Default.Share,
                        tint = EmeraldSuccess,
                        title = "Share ANGELRYN",
                        subtitle = "Invite writers & readers to join the community",
                        testTag = "share_angelryn_profile_button",
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Read my poetry & join me on ANGELRYN — \"$APP_TAGLINE\" $APP_SHARE_URL"
                                )
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share ANGELRYN"))
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    SettingsMenuRow(
                        icon = Icons.Default.Shield,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        title = "Community Guidelines",
                        subtitle = "Safety rules, anti-abuse & anonymous privacy policy",
                        testTag = "settings_guidelines_button",
                        onClick = { showGuidelines = true }
                    )
                }
            }
        }

        // Sign Out Button
        item {
            OutlinedButton(
                onClick = {
                    isSwitchFlow = false
                    showLogoutDialog = true
                },
                border = BorderStroke(1.dp, RosePoetry.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = RosePoetry, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Log Out of ANGELRYN", color = RosePoetry, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (showLogoutDialog) {
        LogoutChoiceDialog(
            username = profile.username.ifBlank { "poet" },
            isSwitchAccount = isSwitchFlow,
            onDismiss = { showLogoutDialog = false },
            onLogoutAndSave = {
                showLogoutDialog = false
                if (onSignOutWithOption != null) onSignOutWithOption(true) else onSignOut()
            },
            onLogoutWithoutSaving = {
                showLogoutDialog = false
                if (onSignOutWithOption != null) onSignOutWithOption(false) else onSignOut()
            }
        )
    }

    if (showSwitchDialog) {
        SwitchAccountPickerDialog(
            currentUser = profile,
            savedAccounts = savedAccounts,
            onDismiss = { showSwitchDialog = false },
            onSwitchToAccount = { targetUid, keepCurrentSaved ->
                showSwitchDialog = false
                if (onSwitchAccountTo != null) {
                    onSwitchAccountTo(targetUid, keepCurrentSaved)
                } else if (onSignOutWithOption != null) {
                    onSignOutWithOption(keepCurrentSaved)
                } else {
                    onSignOut()
                }
            }
        )
    }

    if (showSecurityDialog) {
        ChangeSecurityCredentialsDialog(
            onDismiss = { showSecurityDialog = false },
            onUpdated = { newMethod ->
                activeSecurityMethod = newMethod
                showSecurityDialog = false
                settingsScope.launch {
                    savedAccounts = withContext(Dispatchers.IO) {
                        com.example.auth.SavedAccountsStore.loadAll(context)
                    }
                }
            }
        )
    }

    if (showGuidelines) {
        CommunityGuidelinesDialog(
            onDismiss = { showGuidelines = false },
            onCheckDeveloperProfile = {
                showGuidelines = false
                onOpenDeveloperProfile()
            }
        )
    }

    if (showEditDetailsDialog) {
        EditProfileDetailsDialog(
            profile = profile,
            categories = categories,
            onDismiss = { showEditDetailsDialog = false },
            onSave = { username, display, nick, gender, loc, bio, cat, isPublic ->
                onUpdateProfileDetails(username, display, nick, gender, loc, bio, cat, isPublic)
                showEditDetailsDialog = false
            }
        )
    }

    if (showBirthdayDialog) {
        BirthdayPrivacyDialog(
            profile = profile,
            initialPrivateBirthYear = privateBirthYear,
            onDismiss = { showBirthdayDialog = false },
            onSave = { month, day, year, visible, notifyFriends, showInFeed, showYear ->
                onUpdateBirthdaySettings(month, day, year, visible, notifyFriends, showInFeed, showYear)
                showBirthdayDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BirthdayPrivacyDialog(
    profile: UserProfile,
    initialPrivateBirthYear: Long,
    onDismiss: () -> Unit,
    onSave: (
        birthMonth: Int,
        birthDay: Int,
        birthYear: Int,
        birthdayVisible: Boolean,
        birthdayNotifyFriends: Boolean,
        birthdayShowInFeed: Boolean,
        showBirthYear: Boolean
    ) -> Unit
) {
    var selectedMonth by remember(profile.userId) { mutableStateOf(profile.birthMonth.toInt()) }
    var dayText by remember(profile.userId) { mutableStateOf(if (profile.birthDay > 0) profile.birthDay.toString() else "1") }
    var yearText by remember(profile.userId) {
        val y = when {
            initialPrivateBirthYear in 1900..2100 -> initialPrivateBirthYear.toString()
            profile.publicBirthYear in 1900..2100 -> profile.publicBirthYear.toString()
            else -> ""
        }
        mutableStateOf(y)
    }
    var birthdayVisible by remember(profile.userId) { mutableStateOf(profile.birthdayVisible) }
    var notifyFriends by remember(profile.userId) { mutableStateOf(profile.birthdayNotifyFriends) }
    var showInFeed by remember(profile.userId) { mutableStateOf(profile.birthdayShowInFeed) }
    var showBirthYear by remember(profile.userId) { mutableStateOf(profile.showBirthYear) }

    val parsedYear = yearText.trim().toIntOrNull()?.takeIf { it in 1900..2100 } ?: 0
    val maxDay = if (selectedMonth in 1..12) maxDaysInMonth(selectedMonth, if (parsedYear > 0) parsedYear else 2024) else 31
    val parsedDay = dayText.trim().toIntOrNull()?.coerceIn(1, maxDay) ?: 1

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Birthday & Privacy") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Birthday celebrations appear automatically ONLY on your actual birthday (Asia/Manila time). Your birth year stays private by default.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text("Select Birth Month", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = selectedMonth == 0,
                        onClick = { selectedMonth = 0 },
                        label = { Text("Not set") }
                    )
                    for (m in 1..12) {
                        FilterChip(
                            selected = selectedMonth == m,
                            onClick = { selectedMonth = m },
                            label = { Text(monthShortName(m)) }
                        )
                    }
                }

                if (selectedMonth in 1..12) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = dayText,
                            onValueChange = { if (it.length <= 2 && it.all(Char::isDigit)) dayText = it },
                            label = { Text("Day (1–$maxDay)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("birthday_day_input")
                        )
                        OutlinedTextField(
                            value = yearText,
                            onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) yearText = it },
                            label = { Text("Year (Optional)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("birthday_year_input")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    Text("Privacy Controls", style = MaterialTheme.typography.labelLarge)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Show birthday to friends & followers", style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(checked = birthdayVisible, onCheckedChange = { birthdayVisible = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Notify friends & followers on my birthday", style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(
                            checked = notifyFriends && birthdayVisible,
                            enabled = birthdayVisible,
                            onCheckedChange = { notifyFriends = it }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Show birthday celebration card in feed", style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(
                            checked = showInFeed && birthdayVisible,
                            enabled = birthdayVisible,
                            onCheckedChange = { showInFeed = it }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Show birth year publicly", style = MaterialTheme.typography.bodySmall)
                            Text(
                                "OFF by default to protect your privacy",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = showBirthYear,
                            onCheckedChange = { showBirthYear = it },
                            modifier = Modifier.testTag("toggle_show_birth_year")
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        selectedMonth,
                        if (selectedMonth > 0) parsedDay else 0,
                        if (selectedMonth > 0) parsedYear else 0,
                        birthdayVisible,
                        notifyFriends,
                        showInFeed,
                        showBirthYear
                    )
                },
                modifier = Modifier.testTag("save_birthday_button")
            ) { Text("Save Birthday") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditProfileDetailsDialog(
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
        publicAccount: Boolean
    ) -> Unit
) {
    var username by remember(profile.userId) { mutableStateOf(profile.username) }
    var displayName by remember(profile.userId) { mutableStateOf(profile.displayName) }
    var nickname by remember(profile.userId) { mutableStateOf(profile.nickname) }
    var gender by remember(profile.userId) { mutableStateOf(profile.gender) }
    var location by remember(profile.userId) { mutableStateOf(profile.location) }
    var bio by remember(profile.userId) { mutableStateOf(profile.bio) }
    var favCat by remember(profile.userId) { mutableStateOf(profile.favoriteCategory) }
    var publicAccount by remember(profile.userId) { mutableStateOf(profile.publicAccount) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Profile & Bio Details") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(selected = favCat == cat, onClick = { favCat = cat }, label = { Text(cat) })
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
                        publicAccount
                    )
                },
                enabled = displayName.isNotBlank() && username.trim().length >= 2,
                modifier = Modifier.testTag("save_profile_button")
            ) { Text("Save Details") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
internal fun SettingsMenuRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    badgeCount: Int = 0,
    testTag: String = "",
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 12.dp)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (badgeCount > 0) {
            Badge(containerColor = RosePoetry) {
                Text("$badgeCount")
            }
            Spacer(Modifier.width(6.dp))
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun NeedHelpAndSupportScreen(
    currentUser: UserProfile?,
    tickets: List<HelpTicket>,
    selectedTicketId: String?,
    messages: List<HelpChatMessage>,
    angelHelpState: AngelHelpUiState,
    onVerifyAndSubmitHelp: (String) -> Unit,
    onResetAngelState: () -> Unit,
    onSelectTicket: (String?) -> Unit,
    onSendMessage: (HelpTicket, String) -> Unit,
    onBack: () -> Unit
) {
    var concernInput by remember { mutableStateOf("") }
    var replyDraft by remember { mutableStateOf("") }
    val selectedTicket = tickets.firstOrNull { it.id == selectedTicketId }

    BackHandler {
        if (selectedTicket != null) {
            onSelectTicket(null)
        } else {
            onBack()
        }
    }

    if (selectedTicket != null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onSelectTicket(null) }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to tickets")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedTicket.subject,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Founder Support Inbox • ${selectedTicket.status.replace("_", " ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldSuccess
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = LavenderAccent.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = selectedTicket.urgency,
                        style = MaterialTheme.typography.labelSmall,
                        color = LavenderAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Verified by AI Assistant (Angel)", style = MaterialTheme.typography.labelSmall, color = LavenderAccent, fontWeight = FontWeight.Bold)
                    Text(selectedTicket.angelSummary.ifBlank { selectedTicket.angelReply }, style = MaterialTheme.typography.bodySmall)
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    val isMe = msg.senderRole == "USER"
                    val isFounder = msg.senderRole == "FOUNDER"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = when {
                                isFounder -> LiteraryGold.copy(alpha = 0.22f)
                                isMe -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.secondaryContainer
                            },
                            border = if (isFounder) BorderStroke(1.dp, LiteraryGold) else null,
                            modifier = Modifier.fillMaxWidth(0.84f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = when (msg.senderRole) {
                                            "FOUNDER" -> "$FOUNDER_NAME (Founder)"
                                            "ANGEL_AI" -> "AI Assistant (Angel)"
                                            else -> currentUser?.displayName ?: "You"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isMe) PureWhite else if (isFounder) LiteraryGold else LavenderAccent
                                    )
                                    if (isFounder) {
                                        VerifiedBadgeIcon(tier = VerifiedBadgeTier.GOLD, sizeDp = 12)
                                    }
                                }
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isMe) PureWhite else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = msg.createdAt.relativeTimeLabel(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isMe) PureWhite.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = replyDraft,
                    onValueChange = { replyDraft = it },
                    placeholder = { Text("Reply in Founder Support chat...") },
                    modifier = Modifier.weight(1f).testTag("help_chat_input"),
                    maxLines = 3
                )
                Button(
                    onClick = {
                        val clean = replyDraft.trim()
                        if (clean.isNotEmpty()) {
                            onSendMessage(selectedTicket, clean)
                            replyDraft = ""
                        }
                    },
                    enabled = replyDraft.isNotBlank(),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("help_chat_send")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send help message", modifier = Modifier.size(18.dp))
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Settings")
                }
                Column {
                    Text("Need Help & Founder Support", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Dedicated support inbox separate from Chat Sya Ohh",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Founder Account + Angel Info Hero Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = DeepNavy)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = LiteraryGold)
                        Text("AI Assistant (Angel) + Founder Desk", style = MaterialTheme.typography.titleMedium, color = PureWhite, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "Describe your issue below. Angel verifies your concern first, then sends it to Founder $FOUNDER_NAME ($FOUNDER_USERNAME)'s dedicated Help Inbox so you receive direct help.",
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite.copy(alpha = 0.88f)
                    )
                }
            }
        }

        // Submit Form
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Ask Angel for Help", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "Need help with my account",
                            "Report harassment / safety concern",
                            "Verification payment follow-up",
                            "Found a bug in the app"
                        ).forEach { quick ->
                            FilterChip(
                                selected = concernInput == quick,
                                onClick = { concernInput = quick },
                                label = { Text(quick) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = concernInput,
                        onValueChange = { if (it.length <= 1800) concernInput = it },
                        label = { Text("Explain what you need help with...") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth().testTag("need_help_input")
                    )
                    Button(
                        onClick = { onVerifyAndSubmitHelp(concernInput) },
                        enabled = concernInput.trim().length >= 6 && angelHelpState !is AngelHelpUiState.Screening,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("submit_angel_help_button")
                    ) {
                        Icon(Icons.Default.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Verify with Angel & Alert Founder")
                    }

                    when (angelHelpState) {
                        is AngelHelpUiState.Screening -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(10.dp))
                                Text("Angel is verifying your help request...", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        is AngelHelpUiState.NeedsMoreInfo -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = LiteraryGold.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, LiteraryGold)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Angel Needs a Quick Detail", style = MaterialTheme.typography.labelMedium, color = LiteraryGold, fontWeight = FontWeight.Bold)
                                    Text(angelHelpState.result.angelReply, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        is AngelHelpUiState.Verified -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = EmeraldSuccess.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, EmeraldSuccess)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
                                        Text("Verified by Angel & Sent to Founder", style = MaterialTheme.typography.labelLarge, color = EmeraldSuccess, fontWeight = FontWeight.Bold)
                                    }
                                    Text(angelHelpState.result.angelReply, style = MaterialTheme.typography.bodySmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = {
                                            concernInput = ""
                                            onSelectTicket(angelHelpState.ticketId)
                                            onResetAngelState()
                                        }) {
                                            Text("Open Support Chat")
                                        }
                                        TextButton(onClick = {
                                            concernInput = ""
                                            onResetAngelState()
                                        }) {
                                            Text("Dismiss")
                                        }
                                    }
                                }
                            }
                        }
                        is AngelHelpUiState.Error -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Text(angelHelpState.message, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        AngelHelpUiState.Idle -> Unit
                    }
                }
            }
        }

        item {
            Text(
                text = "Your Help Support Inbox (${tickets.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (tickets.isEmpty()) {
            item {
                EmptyLiteraryState(
                    title = "No support tickets yet",
                    subtitle = "Once Angel verifies a help concern, your private conversation with the Founder appears here."
                )
            }
        } else {
            items(tickets, key = { it.id }) { ticket ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (ticket.unreadByUser) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                        else MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(
                        width = if (ticket.unreadByUser) 1.5.dp else 1.dp,
                        color = if (ticket.unreadByUser) EmeraldSuccess else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectTicket(ticket.id) }
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(ticket.subject, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = when (ticket.status) {
                                    "RESOLVED" -> EmeraldSuccess.copy(alpha = 0.16f)
                                    "IN_PROGRESS" -> LiteraryGold.copy(alpha = 0.2f)
                                    else -> LavenderAccent.copy(alpha = 0.16f)
                                }
                            ) {
                                Text(
                                    text = ticket.status.replace("_", " "),
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(ticket.lastMessageText, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = if (ticket.sourceType == "ANONYMOUS_HELP") "From Anonymous Help • ${ticket.urgency}" else "${ticket.category.replace("_", " ")} • ${ticket.urgency}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (ticket.unreadByUser) "New reply • ${ticket.updatedAt.relativeTimeLabel()}" else ticket.updatedAt.relativeTimeLabel(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (ticket.unreadByUser) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
