package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Verified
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.APP_SHARE_URL
import com.example.data.APP_TAGLINE
import com.example.data.AngelAiConfig
import com.example.data.AngelAiDailyStats
import com.example.data.AngelAiErrorLog
import com.example.data.AnnouncementItem
import com.example.data.AnonSafetyAudit
import com.example.data.AnonymousMessage
import com.example.data.Book
import com.example.data.Challenge
import com.example.data.Conversation
import com.example.data.FOUNDER_DISPLAY_CREDIT
import com.example.data.FOUNDER_NAME
import com.example.data.HelpChatMessage
import com.example.data.HelpTicket
import com.example.data.Post
import com.example.data.PostType
import com.example.data.ReportItem
import com.example.data.UserProfile
import com.example.data.VERIFICATION_FEE_PHP
import com.example.data.VerificationFeatureType
import com.example.data.VerificationRequest
import com.example.data.VerificationStatus
import com.example.data.VerifiedBadgeTier
import com.example.data.badgeTier
import com.example.data.blueBadgeRecognitionSummary
import com.example.data.dateTimeLabel
import com.example.data.isCurrentlyOnline
import com.example.data.isRecognizedForBlueBadge
import com.example.data.lastSeenLabel
import com.example.data.relativeTimeLabel
import com.example.ui.components.VerifiedBadgeIcon
import com.example.ui.components.WriterAvatar
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RosePoetry
import com.example.util.MediaUtils
import com.example.viewmodel.FounderBriefingUiState
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FounderControlPanelScreen(
    users: List<UserProfile>,
    posts: List<Post>,
    books: List<Book>,
    groups: List<Conversation>,
    reports: List<ReportItem>,
    challenges: List<Challenge>,
    announcements: List<AnnouncementItem>,
    anonymousMessages: List<AnonymousMessage>,
    safetyAuditMap: Map<String, AnonSafetyAudit> = emptyMap(),
    helpTickets: List<HelpTicket> = emptyList(),
    selectedHelpTicketId: String? = null,
    helpMessages: List<HelpChatMessage> = emptyList(),
    initialSection: String = "Analytics",
    paymentConfig: PaymentConfigCompat = PaymentConfigCompat(),
    rawPaymentConfig: com.example.data.PaymentConfig = com.example.data.PaymentConfig(),
    verificationRequests: List<VerificationRequest> = emptyList(),
    founderBriefingState: FounderBriefingUiState = FounderBriefingUiState.Idle,
    onGenerateBriefing: () -> Unit = {},
    onResetBriefing: () -> Unit = {},
    onSavePaymentConfig: (
        gcashQrData: String,
        gcashAccountName: String,
        stapayQrData: String,
        stapayAccountName: String,
        instructions: String,
        blueBadgeRequireFounderUnlock: Boolean,
        autoUnlockRecognizedWriters: Boolean,
        minFollowersForBlueBadge: Long,
        minPoemsForBlueBadge: Long,
        blueBadgeLockReason: String
    ) -> Unit,
    onReviewVerificationRequest: (VerificationRequest, Boolean, String) -> Unit,
    onGrantFreeBlueBadge: (UserProfile) -> Unit,
    onRevokeBadge: (UserProfile) -> Unit,
    onToggleBlueBadgeAccess: (UserProfile) -> Unit = {},
    onNominateUser: (UserProfile, String) -> Unit,
    onAwardWriter: (UserProfile, pointsToAdd: Long, customBadge: String, reasonNote: String) -> Unit = { _, _, _, _ -> },
    onToggleFeatureUser: (UserProfile) -> Unit,
    onToggleRestrictUser: (UserProfile) -> Unit,
    onToggleSuspendUser: (UserProfile) -> Unit,
    onToggleFeaturePost: (Post) -> Unit,
    onToggleHidePost: (Post) -> Unit,
    onDeletePost: (Post) -> Unit = {},
    onToggleFeatureBook: (Book) -> Unit,
    onToggleHideBook: (Book) -> Unit = {},
    onDeleteBook: (Book) -> Unit = {},
    onToggleFeatureGroup: (Conversation) -> Unit,
    onModerateAnonymousMessage: (AnonymousMessage, status: String, blocked: Boolean, note: String) -> Unit,
    onHelpAnonymousUser: (AnonymousMessage, AnonSafetyAudit) -> Unit = { _, _ -> },
    onSelectHelpTicket: (String?) -> Unit = {},
    onSendHelpReply: (HelpTicket, String) -> Unit = { _, _ -> },
    onUpdateHelpTicketStatus: (HelpTicket, String) -> Unit = { _, _ -> },
    onResolveReport: (reportId: String, status: String, note: String) -> Unit,
    onDeleteReport: (String) -> Unit = {},
    onCreateChallenge: (title: String, prompt: String, type: String, wordsCsv: String) -> Unit,
    onSetChallengeStatus: (String, String) -> Unit,
    onDeleteChallenge: (String) -> Unit,
    onCreateCategory: (String) -> Unit,
    onPublishAnnouncement: (String, String) -> Unit,
    onToggleAnnouncementActive: (AnnouncementItem) -> Unit,
    onDeleteAnnouncement: (String) -> Unit = {},
    seasonalEvents: List<com.example.data.SeasonalEvent> = emptyList(),
    onSaveSeasonalEvent: (com.example.data.SeasonalEvent) -> Unit = {},
    onDeleteSeasonalEvent: (String) -> Unit = {},
    weeklyAwards: List<com.example.data.WeeklyAward> = emptyList(),
    onSaveWeeklyAward: (com.example.data.WeeklyAward) -> Unit = {},
    onDeleteWeeklyAward: (String) -> Unit = {},
    angelAiConfig: AngelAiConfig = AngelAiConfig(),
    angelAiDailyStats: List<AngelAiDailyStats> = emptyList(),
    angelAiErrors: List<AngelAiErrorLog> = emptyList(),
    onSaveAngelAiConfig: (AngelAiConfig) -> Unit = {},
    onClearAngelAiErrors: () -> Unit = {},
    cyberSecurityEvents: List<com.example.data.CyberSecurityEvent> = emptyList(),
    cyberBlackBoxEntries: List<com.example.data.CyberBlackBoxEntry> = emptyList(),
    cyberCommandHistory: List<com.example.data.CyberCommandLogEntry> = emptyList(),
    cyberDiagnosticReport: com.example.data.CyberDiagnosticReport? = null,
    cyberDiagnosticRunning: Boolean = false,
    onRunShadowDiagnostics: () -> Unit = {},
    onReviewShadowEvent: (eventId: String, newStatus: String, note: String) -> Unit = { _, _, _ -> },
    onLogShadowEvent: (title: String, eventType: String, service: String, risk: com.example.data.CyberRiskLevel, reason: String, targetUserRef: String, simulated: Boolean) -> Unit = { _, _, _, _, _, _, _ -> },
    onRecordShadowCommand: (action: String, target: String, result: String, simulated: Boolean) -> Unit = { _, _, _, _ -> },
    panelStaffMembers: List<com.example.data.PanelStaffMember> = emptyList(),
    recoveryInquiries: List<com.example.data.AccountRecoveryInquiry> = emptyList(),
    currentStaffName: String = FOUNDER_NAME,
    onInviteStaff: (UserProfile) -> Unit = {},
    onRemoveStaff: (String) -> Unit = {},
    onStaffReplyInquiry: (inquiryId: String, staffName: String, reply: String, escalate: Boolean) -> Unit = { _, _, _, _ -> },
    onFounderRestoreAccount: (com.example.data.AccountRecoveryInquiry, String) -> Unit = { _, _ -> },
    onFounderCloseInquiry: (String, String) -> Unit = { _, _ -> },
    onBack: () -> Unit
) {
    BackHandler {
        if (selectedHelpTicketId != null) {
            onSelectHelpTicket(null)
        } else {
            onBack()
        }
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var section by remember { mutableStateOf(initialSection) }
    LaunchedEffect(initialSection) {
        if (initialSection.isNotBlank()) {
            section = initialSection
        }
    }
    var featuredSubTab by remember { mutableStateOf("Posts") }
    var contentSearch by remember { mutableStateOf("") }
    var contentFilter by remember { mutableStateOf("All") }
    var userSearch by remember { mutableStateOf("") }
    var userFilter by remember { mutableStateOf("All") }
    var helpStatusFilter by remember { mutableStateOf("All") }
    var reportStatusFilter by remember { mutableStateOf("All") }
    var nominateTarget by remember { mutableStateOf<UserProfile?>(null) }
    var awardTarget by remember { mutableStateOf<UserProfile?>(null) }
    var confirmDeletePost by remember { mutableStateOf<Post?>(null) }
    var confirmDeleteBook by remember { mutableStateOf<Book?>(null) }
    var showCalendarEventDialog by remember { mutableStateOf(false) }
    var editingCalendarEvent by remember { mutableStateOf<com.example.data.SeasonalEvent?>(null) }
    var showWeeklyAwardDialog by remember { mutableStateOf(false) }

    var newCategory by remember { mutableStateOf("") }
    var annTitle by remember { mutableStateOf("") }
    var annBody by remember { mutableStateOf("") }
    var chTitle by remember { mutableStateOf("") }
    var chPrompt by remember { mutableStateOf("") }
    var chType by remember { mutableStateOf("WEEKLY") }
    var chWordsCsv by remember { mutableStateOf("") }

    val effectiveConfig = rawPaymentConfig
    var gcashQrDraft by remember(effectiveConfig.gcashQrData) { mutableStateOf(effectiveConfig.gcashQrData) }
    var gcashAccountDraft by remember(effectiveConfig.gcashAccountName) { mutableStateOf(effectiveConfig.gcashAccountName) }
    var stapayQrDraft by remember(effectiveConfig.stapayQrData) { mutableStateOf(effectiveConfig.stapayQrData) }
    var stapayAccountDraft by remember(effectiveConfig.stapayAccountName) { mutableStateOf(effectiveConfig.stapayAccountName) }
    var instructionsDraft by remember(effectiveConfig.instructions) { mutableStateOf(effectiveConfig.instructions) }
    var blueBadgeGateDraft by remember(effectiveConfig.blueBadgeRequireFounderUnlock) {
        mutableStateOf(effectiveConfig.blueBadgeRequireFounderUnlock)
    }
    var autoUnlockDraft by remember(effectiveConfig.autoUnlockRecognizedWriters) {
        mutableStateOf(effectiveConfig.autoUnlockRecognizedWriters)
    }
    var minFollowersDraft by remember(effectiveConfig.minFollowersForBlueBadge) {
        mutableStateOf(effectiveConfig.minFollowersForBlueBadge.toString())
    }
    var minPoemsDraft by remember(effectiveConfig.minPoemsForBlueBadge) {
        mutableStateOf(effectiveConfig.minPoemsForBlueBadge.toString())
    }
    var blueBadgeReasonDraft by remember(effectiveConfig.blueBadgeLockReason) {
        mutableStateOf(effectiveConfig.blueBadgeLockReason)
    }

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
    val openReportCount = remember(reports) { reports.count { it.status == "OPEN" } }
    val anonReportIds = remember(reports) {
        reports.filter { it.targetType == "ANON_MESSAGE" && it.status == "OPEN" }
            .associateBy { it.targetId }
    }
    val onlineCount = remember(users) { users.count { it.isCurrentlyOnline() } }
    val reelsCount = remember(posts) { posts.count { it.postType == PostType.VIDEO.name || it.mediaType == "VIDEO" } }

    val openHelpCount = remember(helpTickets) {
        helpTickets.count { it.unreadByFounder || it.status != "RESOLVED" }
    }
    val anonHelpNeedsAttention = remember(anonymousMessages) {
        anonymousMessages.count { it.needsHelp && it.helpTicketId.isBlank() }
    }
    val postsById = remember(posts) { posts.associateBy { it.id } }
    val usersById = remember(users) { users.associateBy { it.userId } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("founder_panel_back")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Spacer(Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = "Founder Control Panel",
                            tint = LiteraryGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Founder Control Panel", style = MaterialTheme.typography.headlineSmall)
                    }
                    Text(
                        text = "$FOUNDER_DISPLAY_CREDIT • Exclusive Super Admin",
                        style = MaterialTheme.typography.bodySmall,
                        color = LiteraryGold
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val pendingRecoveryCount = remember(recoveryInquiries) {
                    recoveryInquiries.count { it.status == "OPEN" || it.status == "VERIFIED_FOR_FOUNDER" }
                }
                val tabs = listOf(
                    "ShadowCyber" to "Shadow Cyber",
                    "StaffRecovery" to if (pendingRecoveryCount > 0) "Staff & Recovery ($pendingRecoveryCount)" else "Staff & Recovery",
                    "HelpInbox" to if (openHelpCount > 0) "Tutulungan ($openHelpCount)" else "Help Inbox",
                    "Analytics" to "Analytics",
                    "AngelAI" to if (angelAiErrors.isNotEmpty()) "ANGEL AI (${angelAiErrors.size})" else "ANGEL AI",
                    "Users" to "Users & Badges",
                    "Featured" to "Featured Content",
                    "AnonSafety" to if (anonReportIds.isNotEmpty() || anonHelpNeedsAttention > 0) {
                        "Anon Safety (${anonReportIds.size + anonHelpNeedsAttention})"
                    } else "Anon Safety",
                    "Challenges" to "Challenges & Broadcast",
                    "Calendar" to "Calendar & Holidays",
                    "WeeklyAwards" to "Weekly Awards",
                    "Payments" to if (pendingVerificationCount > 0) "Payments ($pendingVerificationCount)" else "Payments & QR",
                    "Reports" to if (openReportCount > 0) "Reports ($openReportCount)" else "Reports"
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

        val hasUrgentQueues = openHelpCount > 0 || openReportCount > 0 || pendingVerificationCount > 0 || (anonReportIds.isNotEmpty() || anonHelpNeedsAttention > 0)
        if (hasUrgentQueues && selectedHelpTicketId == null) {
            item {
                AnimatedVisibility(visible = true) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = LiteraryGold.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, LiteraryGold.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Founder Priority Queue",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = LiteraryGold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (openHelpCount > 0) {
                                    AssistChip(
                                        onClick = { section = "HelpInbox" },
                                        label = { Text("$openHelpCount Tutulungan Waiting") },
                                        modifier = Modifier.testTag("queue_pill_help")
                                    )
                                }
                                if (pendingVerificationCount > 0) {
                                    AssistChip(
                                        onClick = { section = "Payments" },
                                        label = { Text("$pendingVerificationCount Pending ₱49") },
                                        modifier = Modifier.testTag("queue_pill_payments")
                                    )
                                }
                                if (openReportCount > 0) {
                                    AssistChip(
                                        onClick = { section = "Reports" },
                                        label = { Text("$openReportCount Open Reports") },
                                        modifier = Modifier.testTag("queue_pill_reports")
                                    )
                                }
                                val anonUrgent = anonReportIds.size + anonHelpNeedsAttention
                                if (anonUrgent > 0) {
                                    AssistChip(
                                        onClick = { section = "AnonSafety" },
                                        label = { Text("$anonUrgent Anon Flags") },
                                        modifier = Modifier.testTag("queue_pill_anon")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        when (section) {
            "ShadowCyber" -> {
                item {
                    ShadowCyberCommandSection(
                        users = users,
                        posts = posts,
                        books = books,
                        reports = reports,
                        angelAiErrors = angelAiErrors,
                        securityEvents = cyberSecurityEvents,
                        blackBoxEntries = cyberBlackBoxEntries,
                        commandHistory = cyberCommandHistory,
                        diagnosticReport = cyberDiagnosticReport,
                        diagnosticRunning = cyberDiagnosticRunning,
                        onRunDiagnostics = onRunShadowDiagnostics,
                        onReviewEvent = onReviewShadowEvent,
                        onLogFlaggedEvent = onLogShadowEvent,
                        onRecordCommand = onRecordShadowCommand
                    )
                }
            }
            "StaffRecovery" -> {
                item {
                    FounderStaffAndRecoverySection(
                        isFounder = true,
                        currentStaffName = currentStaffName,
                        allUsers = users,
                        staffMembers = panelStaffMembers,
                        inquiries = recoveryInquiries,
                        onInviteStaff = onInviteStaff,
                        onRemoveStaff = onRemoveStaff,
                        onStaffReply = onStaffReplyInquiry,
                        onFounderRestore = onFounderRestoreAccount,
                        onFounderClose = onFounderCloseInquiry
                    )
                }
            }
            "HelpInbox" -> {
                val activeTicket = helpTickets.firstOrNull { it.id == selectedHelpTicketId }
                if (activeTicket != null) {
                    item {
                        var founderReply by remember(activeTicket.id) { mutableStateOf("") }
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.65f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    TextButton(onClick = { onSelectHelpTicket(null) }) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("All Tutulungan")
                                    }
                                    Surface(shape = RoundedCornerShape(8.dp), color = EmeraldSuccess.copy(alpha = 0.16f)) {
                                        Text(
                                            text = "${activeTicket.urgency} • ${activeTicket.status.replace("_", " ")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldSuccess,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    WriterAvatar(
                                        displayName = activeTicket.requesterName.ifBlank { "Member" },
                                        avatarKey = activeTicket.requesterAvatarKey,
                                        sizeDp = 40
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${activeTicket.requesterName} (@${activeTicket.requesterUsername})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (activeTicket.sourceType == "ANONYMOUS_HELP") "Anonymous Urgent Help • Protected Audit" else "Settings Need Help",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LavenderAccent
                                        )
                                    }
                                }

                                Surface(shape = RoundedCornerShape(12.dp), color = LavenderAccent.copy(alpha = 0.12f)) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text("Verified by AI Assistant (Angel)", style = MaterialTheme.typography.labelSmall, color = LavenderAccent, fontWeight = FontWeight.Bold)
                                        Text(activeTicket.angelSummary, style = MaterialTheme.typography.bodySmall)
                                    }
                                }

                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(onClick = { onUpdateHelpTicketStatus(activeTicket, "IN_PROGRESS") }) {
                                        Text("Mark In Progress")
                                    }
                                    Button(
                                        onClick = { onUpdateHelpTicketStatus(activeTicket, "RESOLVED") },
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = PureWhite)
                                    ) {
                                        Text("Mark Resolved")
                                    }
                                }

                                HorizontalDivider()

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    helpMessages.forEach { msg ->
                                        val isFounder = msg.senderRole == "FOUNDER"
                                        val isAngel = msg.senderRole == "ANGEL_AI"
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = when {
                                                isFounder -> LiteraryGold.copy(alpha = 0.2f)
                                                isAngel -> LavenderAccent.copy(alpha = 0.14f)
                                                else -> MaterialTheme.colorScheme.surfaceVariant
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = when {
                                                        isFounder -> "$FOUNDER_NAME (Founder)"
                                                        isAngel -> "AI Assistant (Angel)"
                                                        else -> activeTicket.requesterName
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isFounder) LiteraryGold else if (isAngel) LavenderAccent else MaterialTheme.colorScheme.primary
                                                )
                                                Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                                                Text(msg.createdAt.relativeTimeLabel(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }

                                val quickReplies = listOf(
                                    "Kumusta! Nakita ko na ang concern mo. Inaasikaso ko na ito ngayon — salamat sa pag-abot.",
                                    "Naayos at na-check ko na ito para sa'yo. Paki-refresh lang ang app at sabihin mo kung may kailangan pa.",
                                    "Nandito lang ako bilang Founder para tumulong. Puwede mo pang ikuwento ang detalye dito."
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    quickReplies.forEachIndexed { idx, preset ->
                                        AssistChip(
                                            onClick = { founderReply = preset },
                                            label = {
                                                Text(
                                                    text = when (idx) {
                                                        0 -> "Quick Acknowledge"
                                                        1 -> "Issue Fixed"
                                                        else -> "Warm Check-In"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = founderReply,
                                        onValueChange = { founderReply = it },
                                        placeholder = { Text("Reply as Founder (pag naasikaso)...") },
                                        modifier = Modifier.weight(1f).testTag("founder_help_reply_input"),
                                        maxLines = 3
                                    )
                                    Button(
                                        onClick = {
                                            val clean = founderReply.trim()
                                            if (clean.isNotEmpty()) {
                                                onSendHelpReply(activeTicket, clean)
                                                founderReply = ""
                                            }
                                        },
                                        enabled = founderReply.isNotBlank(),
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("founder_help_reply_send")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send Founder reply", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = DeepNavy
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.SupportAgent, null, tint = EmeraldSuccess, modifier = Modifier.size(20.dp))
                                    Text("Dedicated Help Inbox (Para sa Tutulungan)", style = MaterialTheme.typography.titleMedium, color = PureWhite, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    text = "Separate from normal Chat Sya Ohh. Every concern here was screened & verified by AI Assistant (Angel) or escalated from Anonymous Safety.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFD9D5EA)
                                )
                            }
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "All" to "All (${helpTickets.size})",
                                "NeedsReply" to "Needs Reply (${helpTickets.count { it.unreadByFounder || it.status == "VERIFIED_FOR_FOUNDER" }})",
                                "IN_PROGRESS" to "In Progress (${helpTickets.count { it.status == "IN_PROGRESS" }})",
                                "RESOLVED" to "Resolved (${helpTickets.count { it.status == "RESOLVED" }})"
                            ).forEach { (key, label) ->
                                FilterChip(
                                    selected = helpStatusFilter == key,
                                    onClick = { helpStatusFilter = key },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                    val filteredTickets = helpTickets.filter { t ->
                        when (helpStatusFilter) {
                            "NeedsReply" -> t.unreadByFounder || t.status == "VERIFIED_FOR_FOUNDER"
                            "IN_PROGRESS" -> t.status == "IN_PROGRESS"
                            "RESOLVED" -> t.status == "RESOLVED"
                            else -> true
                        }
                    }
                    if (filteredTickets.isEmpty()) {
                        item {
                            EmptyLiteraryState(
                                title = "No Matching Help Requests",
                                subtitle = "Angel-verified requests from Need Help & Anonymous Urgent Help will appear here."
                            )
                        }
                    } else {
                        items(filteredTickets, key = { "ht_${it.id}" }) { ticket ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(
                                    width = if (ticket.unreadByFounder) 1.5.dp else 1.dp,
                                    color = if (ticket.unreadByFounder) EmeraldSuccess else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("${ticket.requesterName} (@${ticket.requesterUsername})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        Surface(shape = RoundedCornerShape(8.dp), color = LavenderAccent.copy(alpha = 0.16f)) {
                                            Text(
                                                text = "${ticket.urgency} • ${ticket.status.replace("_", " ")}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = LavenderAccent,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(ticket.subject, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    Text("Angel Summary: ${ticket.angelSummary}", style = MaterialTheme.typography.bodySmall)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(ticket.updatedAt.dateTimeLabel(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Button(
                                            onClick = { onSelectHelpTicket(ticket.id) },
                                            modifier = Modifier.testTag("founder_open_ticket_${ticket.id}")
                                        ) {
                                            Text(if (ticket.unreadByFounder) "Help User Now" else "Open Chat")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "Analytics" -> {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = LiteraryGold.copy(alpha = 0.14f)),
                        border = BorderStroke(1.dp, LiteraryGold.copy(alpha = 0.65f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("ANGELRYN Platform Pulse", style = MaterialTheme.typography.titleLarge)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatPill("Writers", "${users.size}")
                                StatPill("Online Now", "$onlineCount")
                                StatPill("Pieces", "${posts.size}")
                                StatPill("Reels", "$reelsCount")
                                StatPill("Books", "${books.size}")
                                StatPill("Groups", "${groups.size}")
                                StatPill("Open Reports", "$openReportCount")
                                StatPill("Pending ₱49", "$pendingVerificationCount")
                                StatPill("Approved ₱49", "$approvedVerificationCount (₱${approvedVerificationCount * VERIFICATION_FEE_PHP})")
                                StatPill("Active Challenges", "${challenges.count { it.status == "ACTIVE" }}")
                            }
                        }
                    }
                }

                item {
                    val totalLikes = remember(posts) { posts.sumOf { it.likesCount } }
                    val totalComments = remember(posts) { posts.sumOf { it.commentsCount } }
                    val totalShares = remember(posts) { posts.sumOf { it.sharesCount } }
                    val verifiedWritersCount = remember(users) { users.count { it.badgeTier() != VerifiedBadgeTier.NONE } }
                    val moderatedUsersCount = remember(users) { users.count { it.suspended || it.restricted } }
                    val verifiedRatio = if (users.isNotEmpty()) verifiedWritersCount.toFloat() / users.size.toFloat() else 0f
                    val avgLikes = if (posts.isNotEmpty()) String.format("%.1f", totalLikes.toDouble() / posts.size) else "0.0"

                    Card(shape = RoundedCornerShape(18.dp)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Community Engagement Breakdown", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatPill("Reactions", "$totalLikes")
                                StatPill("Comments", "$totalComments")
                                StatPill("Shares", "$totalShares")
                                StatPill("Avg Likes/Piece", avgLikes)
                                StatPill("Verified Writers", "$verifiedWritersCount")
                                StatPill("Moderated", "$moderatedUsersCount")
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Verified Writer Ratio", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("${(verifiedRatio * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                                LinearProgressIndicator(
                                    progress = { verifiedRatio.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                                    color = EmeraldSuccess
                                )
                            }
                        }
                    }
                }

                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = DeepNavy),
                        border = BorderStroke(1.dp, LiteraryGold.copy(alpha = 0.65f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.AutoAwesome, null, tint = LiteraryGold, modifier = Modifier.size(20.dp))
                                    Text("Ask Angel: AI Founder Briefing", style = MaterialTheme.typography.titleMedium, color = PureWhite, fontWeight = FontWeight.Bold)
                                }
                                if (founderBriefingState is FounderBriefingUiState.Success) {
                                    TextButton(onClick = onResetBriefing) {
                                        Text("Clear", color = Color(0xFFD9D5EA))
                                    }
                                }
                            }
                            Text(
                                text = "Get an instant real-time executive summary of community health, urgent queues, and challenge ideas.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD9D5EA)
                            )
                            Button(
                                onClick = onGenerateBriefing,
                                enabled = founderBriefingState !is FounderBriefingUiState.Loading,
                                colors = ButtonDefaults.buttonColors(containerColor = LiteraryGold, contentColor = DeepNavy),
                                modifier = Modifier.fillMaxWidth().testTag("admin_generate_briefing")
                            ) {
                                Icon(Icons.Default.AutoAwesome, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    when (founderBriefingState) {
                                        is FounderBriefingUiState.Loading -> "Analyzing Live Community..."
                                        is FounderBriefingUiState.Success -> "Refresh AI Pulse Briefing"
                                        else -> "Generate AI Founder Briefing"
                                    }
                                )
                            }
                            when (founderBriefingState) {
                                is FounderBriefingUiState.Loading -> {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = LiteraryGold)
                                        Text("Angel is reviewing writers, posts, reports & help inbox...", style = MaterialTheme.typography.bodySmall, color = Color(0xFFD9D5EA))
                                    }
                                }
                                is FounderBriefingUiState.Success -> {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = PureWhite.copy(alpha = 0.08f)
                                    ) {
                                        Text(
                                            text = founderBriefingState.summary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = PureWhite,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                                is FounderBriefingUiState.Error -> {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.errorContainer
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = founderBriefingState.message,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.weight(1f)
                                            )
                                            TextButton(onClick = onGenerateBriefing) {
                                                Text("Retry")
                                            }
                                        }
                                    }
                                }
                                FounderBriefingUiState.Idle -> Unit
                            }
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
                            Text("• Founder Security Guard: Exclusive Verified Admin Access", style = MaterialTheme.typography.bodySmall)
                            Text("• Anonymous NGL Safety Policy: Private Identity Protection Active", style = MaterialTheme.typography.bodySmall)
                            Text("• Official Share URL: $APP_SHARE_URL", style = MaterialTheme.typography.bodySmall, color = LavenderAccent)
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

                item {
                    Text("Live User Activity", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                val recentActiveUsers = users.sortedByDescending { it.lastActiveAt?.seconds ?: 0L }.take(12)
                items(recentActiveUsers, key = { "act_${it.userId}" }) { u ->
                    val isOnline = u.isCurrentlyOnline()
                    Card(shape = RoundedCornerShape(14.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            WriterAvatar(
                                displayName = u.displayName,
                                avatarKey = u.avatarKey,
                                avatarData = u.avatarData,
                                sizeDp = 42,
                                isOnline = isOnline
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(u.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val badge = u.badgeTier()
                                    if (badge != VerifiedBadgeTier.NONE) {
                                        Spacer(Modifier.width(4.dp))
                                        VerifiedBadgeIcon(tier = badge, sizeDp = 14)
                                    }
                                }
                                Text(
                                    text = "${u.lastSeenLabel()} ${if (u.activityStatus.isNotBlank()) "• ${u.activityStatus}" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isOnline) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${u.poemsCount} works",
                                style = MaterialTheme.typography.labelMedium,
                                color = LavenderAccent
                            )
                        }
                    }
                }
            }

            "Users" -> {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = userSearch,
                            onValueChange = { userSearch = it },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search writers") },
                            placeholder = { Text("Search name, @username, or nomination...") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().testTag("admin_user_search")
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("All", "Online", "Verified", "Badge Unlocked", "Badge Locked", "Featured", "Moderated").forEach { f ->
                                FilterChip(
                                    selected = userFilter == f,
                                    onClick = { userFilter = f },
                                    label = { Text(f) }
                                )
                            }
                        }
                    }
                }
                val filteredUsers = users.filter { u ->
                    val q = userSearch.trim().lowercase()
                    val matchesQuery = q.isEmpty() || u.displayName.lowercase().contains(q) ||
                        u.username.lowercase().contains(q) ||
                        u.nominatedTitle.lowercase().contains(q)
                    val matchesStatus = when (userFilter) {
                        "Online" -> u.isCurrentlyOnline()
                        "Verified" -> u.badgeTier() != VerifiedBadgeTier.NONE
                        "Badge Unlocked" -> u.badgeTier() == VerifiedBadgeTier.NONE && u.isRecognizedForBlueBadge(effectiveConfig)
                        "Badge Locked" -> u.badgeTier() == VerifiedBadgeTier.NONE && !u.isRecognizedForBlueBadge(effectiveConfig)
                        "Featured" -> u.featured
                        "Moderated" -> u.suspended || u.restricted
                        else -> true
                    }
                    matchesQuery && matchesStatus
                }
                if (filteredUsers.isEmpty()) {
                    item {
                        EmptyLiteraryState(
                            title = "No Matching Writers",
                            subtitle = "Try clearing the search query or choosing another status filter."
                        )
                    }
                } else {
                    items(filteredUsers, key = { "adm_u_${it.userId}" }) { u ->
                        val badge = u.badgeTier()
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                1.dp,
                                when {
                                    u.suspended -> MaterialTheme.colorScheme.error
                                    u.featured -> LiteraryGold
                                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                }
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    WriterAvatar(
                                        displayName = u.displayName,
                                        avatarKey = u.avatarKey,
                                        avatarData = u.avatarData,
                                        sizeDp = 46,
                                        isOnline = u.isCurrentlyOnline()
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("${u.displayName} (@${u.username})", style = MaterialTheme.typography.titleSmall)
                                            if (badge != VerifiedBadgeTier.NONE) {
                                                Spacer(Modifier.width(5.dp))
                                                VerifiedBadgeIcon(tier = badge, sizeDp = 15)
                                            }
                                        }
                                        Text(
                                            text = buildString {
                                                append("${u.poemsCount} poems • ${u.followersCount} followers • ${u.points} pts")
                                                if (u.suspended) append(" • SUSPENDED")
                                                else if (u.restricted) append(" • RESTRICTED")
                                                if (u.featured) append(" • Featured")
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (u.suspended || u.restricted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (u.nominatedTitle.isNotBlank()) {
                                            Text(
                                                text = "★ Nominated: ${u.nominatedTitle}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = LiteraryGold,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                         if (u.badges.isNotEmpty()) {
                                            Text(
                                                text = "Badges: ${u.badges.take(3).joinToString(" • ")}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = LavenderAccent,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (badge == VerifiedBadgeTier.NONE) {
                                            val recognized = u.isRecognizedForBlueBadge(effectiveConfig)
                                            Text(
                                                text = "Blue Badge Gate: ${u.blueBadgeRecognitionSummary(effectiveConfig)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (recognized) EmeraldSuccess else MaterialTheme.colorScheme.tertiary
                                            )
                                        }
                                    }
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (badge != VerifiedBadgeTier.GOLD) {
                                        if (badge == VerifiedBadgeTier.BLUE) {
                                            OutlinedButton(onClick = { onRevokeBadge(u) }) {
                                                Text("Revoke Blue Badge")
                                            }
                                        } else {
                                            FilterChip(
                                                selected = u.blueBadgeEligible,
                                                onClick = { onToggleBlueBadgeAccess(u) },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = if (u.blueBadgeEligible) Icons.Default.LockOpen else Icons.Default.Lock,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                },
                                                label = {
                                                    Text(if (u.blueBadgeEligible) "Badge Access: UNLOCKED" else "Unlock Badge Access")
                                                },
                                                modifier = Modifier.testTag("admin_toggle_badge_access_${u.userId}")
                                            )
                                            Button(
                                                onClick = { onGrantFreeBlueBadge(u) },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1D9BF0), contentColor = PureWhite)
                                            ) {
                                                Icon(Icons.Default.Verified, null, Modifier.size(15.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Grant Free Blue Badge")
                                            }
                                        }
                                    } else {
                                        AssistChip(onClick = {}, label = { Text("Founder Gold Seal") })
                                    }

                                    OutlinedButton(onClick = { nominateTarget = u }) {
                                        Icon(Icons.Default.Star, null, Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (u.nominatedTitle.isNotBlank()) "Edit Nomination" else "Nominate")
                                    }

                                    OutlinedButton(
                                        onClick = { awardTarget = u },
                                        modifier = Modifier.testTag("admin_award_${u.userId}")
                                    ) {
                                        Icon(Icons.Default.CardGiftcard, null, Modifier.size(15.dp), tint = LiteraryGold)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Award Pts")
                                    }

                                    FilterChip(
                                        selected = u.featured,
                                        onClick = { onToggleFeatureUser(u) },
                                        label = { Text(if (u.featured) "Featured on Discover" else "Feature User") }
                                    )

                                    FilterChip(
                                        selected = u.restricted,
                                        onClick = { onToggleRestrictUser(u) },
                                        label = { Text(if (u.restricted) "Unrestrict" else "Restrict") }
                                    )

                                    if (badge != VerifiedBadgeTier.GOLD) {
                                        OutlinedButton(onClick = { onToggleSuspendUser(u) }) {
                                            Text(
                                                text = if (u.suspended) "Reinstate" else "Suspend",
                                                color = if (u.suspended) EmeraldSuccess else MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "Featured" -> {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Posts" to "Poems & Quotes (${posts.size})", "Books" to "Books (${books.size})", "Groups" to "Groups (${groups.size})")
                                .forEach { (k, l) ->
                                    FilterChip(
                                        selected = featuredSubTab == k,
                                        onClick = { featuredSubTab = k },
                                        label = { Text(l) }
                                    )
                                }
                        }
                        OutlinedTextField(
                            value = contentSearch,
                            onValueChange = { contentSearch = it },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search content") },
                            placeholder = { Text("Search title, author, or group...") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().testTag("admin_content_search")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("All", "Featured", "Hidden").forEach { cf ->
                                FilterChip(
                                    selected = contentFilter == cf,
                                    onClick = { contentFilter = cf },
                                    label = { Text(cf) }
                                )
                            }
                        }
                    }
                }
                val qContent = contentSearch.trim().lowercase()
                when (featuredSubTab) {
                    "Posts" -> {
                        val filteredPosts = posts.filter { p ->
                            val matchesQ = qContent.isEmpty() || p.title.lowercase().contains(qContent) ||
                                p.authorName.lowercase().contains(qContent) || p.body.lowercase().contains(qContent)
                            val matchesF = when (contentFilter) {
                                "Featured" -> p.featured
                                "Hidden" -> p.visibility == "HIDDEN"
                                else -> true
                            }
                            matchesQ && matchesF
                        }
                        if (filteredPosts.isEmpty()) {
                            item {
                                EmptyLiteraryState(
                                    title = "No Matching Posts",
                                    subtitle = "Adjust your search or status filter above."
                                )
                            }
                        } else {
                            items(filteredPosts, key = { "adm_p_${it.id}" }) { p ->
                                Card(shape = RoundedCornerShape(14.dp)) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "${p.title.ifBlank { PostType.fromRaw(p.postType).label }} by ${p.authorName}",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = p.body,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Text(
                                            text = "Type: ${p.postType} • Visibility: ${p.visibility} • Featured: ${p.featured}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LavenderAccent
                                        )
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            AssistChip(onClick = { onToggleFeaturePost(p) }, label = { Text(if (p.featured) "Unfeature" else "Feature") })
                                            AssistChip(onClick = { onToggleHidePost(p) }, label = { Text(if (p.visibility == "HIDDEN") "Restore" else "Hide") })
                                            OutlinedButton(onClick = { confirmDeletePost = p }) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete post", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                                Spacer(Modifier.width(4.dp))
                                                Text("Delete", color = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    "Books" -> {
                        val filteredBooks = books.filter { b ->
                            val matchesQ = qContent.isEmpty() || b.title.lowercase().contains(qContent) || b.authorName.lowercase().contains(qContent)
                            val matchesF = when (contentFilter) {
                                "Featured" -> b.featured
                                "Hidden" -> b.visibility == "HIDDEN"
                                else -> true
                            }
                            matchesQ && matchesF
                        }
                        if (filteredBooks.isEmpty()) {
                            item {
                                EmptyLiteraryState(
                                    title = "No Matching Books",
                                    subtitle = "Adjust your search or status filter above."
                                )
                            }
                        } else {
                            items(filteredBooks, key = { "adm_b_${it.id}" }) { b ->
                                Card(shape = RoundedCornerShape(14.dp)) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Column {
                                            Text(b.title, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                text = "by ${b.authorName} • Visibility: ${b.visibility} • Featured: ${b.featured}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = LavenderAccent
                                            )
                                        }
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Button(onClick = { onToggleFeatureBook(b) }) {
                                                Text(if (b.featured) "Unfeature" else "Feature")
                                            }
                                            OutlinedButton(onClick = { onToggleHideBook(b) }) {
                                                Text(if (b.visibility == "HIDDEN") "Restore" else "Hide")
                                            }
                                            IconButton(onClick = { confirmDeleteBook = b }) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete book", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        val filteredGroups = groups.filter { g ->
                            val matchesQ = qContent.isEmpty() || g.groupName.lowercase().contains(qContent) || g.groupDescription.lowercase().contains(qContent)
                            val matchesF = when (contentFilter) {
                                "Featured" -> g.featuredGroup
                                else -> true
                            }
                            matchesQ && matchesF
                        }
                        if (filteredGroups.isEmpty()) {
                            item {
                                EmptyLiteraryState(
                                    title = "No Matching Group Chats",
                                    subtitle = "Writers can create community groups in Chat Sya Ohh; feature standout circles here."
                                )
                            }
                        } else {
                            items(filteredGroups, key = { "adm_g_${it.id}" }) { g ->
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    border = if (g.featuredGroup) BorderStroke(1.5.dp, LiteraryGold) else null
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Group, contentDescription = null, tint = LavenderAccent)
                                            Spacer(Modifier.width(10.dp))
                                            Column {
                                                Text(g.groupName.ifBlank { "Community Group" }, style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    text = "${g.participantIds.size} members • Code: ${g.inviteCode.ifBlank { "—" }}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                if (g.groupDescription.isNotBlank()) {
                                                    Text(g.groupDescription, style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Button(onClick = { onToggleFeatureGroup(g) }) {
                                            Text(if (g.featuredGroup) "Unfeature" else "Feature Group")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "AnonSafety" -> {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = DeepNavy),
                        border = BorderStroke(1.dp, LavenderAccent.copy(alpha = 0.65f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.PrivacyTip, null, tint = LiteraryGold)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Anonymous Message Safety & Privacy Policy",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = PureWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Recipients NEVER see unconsented identities. Only the Founder can view protected sender safety audit entries here to investigate abuse or step in when a user requests Angel-verified help.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD9D5EA)
                            )
                        }
                    }
                }

                val prioritizedAnon = anonymousMessages.sortedByDescending {
                    val isReported = it.id in anonReportIds
                    when {
                        it.needsHelp && it.helpTicketId.isBlank() -> 4
                        isReported -> 3
                        it.needsHelp -> 2
                        it.moderationStatus == "UNDER_REVIEW" -> 1
                        else -> 0
                    }
                }

                if (prioritizedAnon.isEmpty()) {
                    item {
                        EmptyLiteraryState(
                            title = "No Anonymous Notes to Review",
                            subtitle = "Submitted anonymous whispers and reported notes will appear here for safety review."
                        )
                    }
                } else {
                    items(prioritizedAnon, key = { "adm_anon_${it.id}" }) { msg ->
                        val report = anonReportIds[msg.id]
                        val audit = safetyAuditMap[msg.id]
                        var noteDraft by remember(msg.id, msg.adminSafetyNote) { mutableStateOf(msg.adminSafetyNote) }
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                1.dp,
                                when {
                                    msg.needsHelp -> EmeraldSuccess
                                    report != null -> MaterialTheme.colorScheme.error
                                    msg.moderationStatus == "REMOVED" -> MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                                    msg.moderationStatus == "UNDER_REVIEW" -> LiteraryGold
                                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                }
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "To @${msg.recipientUsername.ifBlank { "writer" }}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = LavenderAccent
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (msg.needsHelp) EmeraldSuccess.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = when {
                                                msg.needsHelp -> "ANGEL HELP • ${msg.moderationStatus}"
                                                report != null -> "REPORTED • ${msg.moderationStatus}"
                                                else -> msg.moderationStatus
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (msg.needsHelp) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                if (audit != null) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = LiteraryGold.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, LiteraryGold.copy(alpha = 0.5f))
                                    ) {
                                        Column(modifier = Modifier.fillMaxWidth().padding(9.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "Founder-Only Sender Audit: ${audit.senderName} (@${audit.senderUsername})",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = LiteraryGold
                                            )
                                            Text(
                                                text = "Sender ID: ${audit.senderId} • Hidden from recipient",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                if (msg.needsHelp) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = EmeraldSuccess.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.45f))
                                    ) {
                                        Column(modifier = Modifier.fillMaxWidth().padding(9.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = if (msg.angelVerified) "Verified by AI Assistant (Angel) — Needs Help" else "Urgent Help Flagged",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = EmeraldSuccess,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (msg.angelHelpSummary.isNotBlank()) {
                                                Text(msg.angelHelpSummary, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                }

                                if (report != null) {
                                    Text(
                                        text = "Report Reason: ${report.reason}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                Text(
                                    text = "“${msg.messageText}”",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "Safety Digest: ${msg.safetyDigest.ifBlank { "protected" }} • ${msg.createdAt.dateTimeLabel()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = noteDraft,
                                    onValueChange = { noteDraft = it },
                                    label = { Text("Founder Safety Investigation Note") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (audit != null) {
                                        Button(
                                            onClick = {
                                                onHelpAnonymousUser(msg, audit)
                                                section = "HelpInbox"
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = PureWhite),
                                            modifier = Modifier.testTag("anon_help_user_${msg.id}")
                                        ) {
                                            Icon(Icons.Default.SupportAgent, null, Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (msg.helpTicketId.isNotBlank()) "Open Help Chat" else "Help User (Tutulungan)")
                                        }
                                    }
                                    OutlinedButton(onClick = { onModerateAnonymousMessage(msg, "ACTIVE", false, noteDraft) }) {
                                        Text("Mark Safe")
                                    }
                                    OutlinedButton(onClick = { onModerateAnonymousMessage(msg, "UNDER_REVIEW", msg.blocked, noteDraft) }) {
                                        Text("Flag Under Review")
                                    }
                                    Button(
                                        onClick = { onModerateAnonymousMessage(msg, "REMOVED", true, noteDraft) },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                                    ) {
                                        Text("Remove & Block")
                                    }
                                    if (report != null) {
                                        Button(onClick = { onResolveReport(report.id, "RESOLVED", noteDraft) }) {
                                            Text("Resolve Report")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "Challenges" -> {
                item {
                    Card(shape = RoundedCornerShape(16.dp)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Create Community Challenge", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            OutlinedTextField(value = chTitle, onValueChange = { chTitle = it }, label = { Text("Challenge Title") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = chPrompt, onValueChange = { chPrompt = it }, label = { Text("Prompt Instructions") }, modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("DAILY", "WEEKLY").forEach { kind ->
                                    FilterChip(selected = chType == kind, onClick = { chType = kind }, label = { Text(kind) })
                                }
                            }
                            OutlinedTextField(
                                value = chWordsCsv,
                                onValueChange = { chWordsCsv = it },
                                label = { Text("Required Words (comma-separated, optional)") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    onCreateChallenge(chTitle.trim(), chPrompt.trim(), chType, chWordsCsv)
                                    chTitle = ""
                                    chPrompt = ""
                                    chWordsCsv = ""
                                },
                                enabled = chTitle.isNotBlank() && chPrompt.isNotBlank()
                            ) {
                                Icon(Icons.Default.AutoAwesome, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Launch Challenge")
                            }
                        }
                    }
                }

                items(challenges, key = { "adm_c_${it.id}" }) { c ->
                    Card(shape = RoundedCornerShape(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.title, style = MaterialTheme.typography.titleSmall)
                                Text("${c.challengeType} • ${c.status} • ${c.entriesCount} entries", style = MaterialTheme.typography.bodySmall)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (c.status == "ACTIVE") {
                                    OutlinedButton(onClick = { onSetChallengeStatus(c.id, "CLOSED") }) { Text("Close") }
                                } else {
                                    OutlinedButton(onClick = { onSetChallengeStatus(c.id, "ACTIVE") }) { Text("Reopen") }
                                }
                                IconButton(onClick = { onDeleteChallenge(c.id) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete challenge", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }

                item {
                    Card(shape = RoundedCornerShape(16.dp)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Publish Official Announcement", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "Weekend Poetry Slam" to "Join our live Tagalog & English Poetry Slam this weekend! Submit entries via Challenges or Live PK Stage.",
                                    "Community Kindness" to "Reminder from the Founder: keep verses respectful, credit original poets, and use Need Help if you ever feel unsafe.",
                                    "Verification Center" to "Want a Blue Verified Badge? Visit the ₱49 Verification Center in Settings or keep sharing soulful poetry!"
                                ).forEach { (presetTitle, presetBody) ->
                                    AssistChip(
                                        onClick = {
                                            annTitle = presetTitle
                                            annBody = presetBody
                                        },
                                        label = { Text(presetTitle, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                            OutlinedTextField(value = annTitle, onValueChange = { annTitle = it }, label = { Text("Announcement Title") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = annBody, onValueChange = { annBody = it }, label = { Text("Message") }, modifier = Modifier.fillMaxWidth())
                            Button(
                                onClick = {
                                    onPublishAnnouncement(annTitle.trim(), annBody.trim())
                                    annTitle = ""
                                    annBody = ""
                                },
                                enabled = annTitle.isNotBlank() && annBody.isNotBlank()
                            ) { Text("Broadcast Announcement") }
                        }
                    }
                }

                if (announcements.isNotEmpty()) {
                    items(announcements, key = { "adm_ann_${it.id}" }) { ann ->
                        Card(shape = RoundedCornerShape(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ann.title, style = MaterialTheme.typography.titleSmall)
                                    Text(ann.body, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedButton(onClick = { onToggleAnnouncementActive(ann) }) {
                                        Text(if (ann.active) "Archive" else "Activate")
                                    }
                                    IconButton(onClick = { onDeleteAnnouncement(ann.id) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete announcement", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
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
                                    onCreateCategory(newCategory.trim())
                                    newCategory = ""
                                },
                                enabled = newCategory.isNotBlank()
                            ) { Text("Add Category") }
                        }
                    }
                }
            }

            "Payments" -> {
                if (com.example.data.PAYMENTS_TEMPORARILY_LOCKED) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = LiteraryGold.copy(alpha = 0.16f)),
                            border = BorderStroke(1.2.dp, LiteraryGold),
                            modifier = Modifier.testTag("founder_payment_status_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = DeepNavy)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Payment Integration Status: Temporarily Locked",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = DeepNavy
                                    )
                                }
                                Text(
                                    text = com.example.data.PAYMENTS_LOCKED_MESSAGE,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DeepNavy
                                )
                                Text(
                                    text = "Checkout, GCash submissions, QR proof uploads, and paid badge requests are safely disabled in both the UI and Firestore security rules until the official payment gateway is enabled.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF78350F)
                                )
                            }
                        }
                    }
                }
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.2.dp, Color(0xFF1D9BF0).copy(alpha = 0.65f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Verified, contentDescription = null, tint = Color(0xFF1D9BF0))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Blue Check Badge Access Control",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Control who is allowed to access and purchase the ₱49 Blue Verified Badge. Unknown/unrecognized users stay locked until you unlock them or they become recognized.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Require Recognition / Founder Unlock",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (blueBadgeGateDraft) "Locked for unrecognized accounts" else "Open for all signed-in users",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (blueBadgeGateDraft) LiteraryGold else EmeraldSuccess
                                    )
                                }
                                Switch(
                                    checked = blueBadgeGateDraft,
                                    onCheckedChange = { blueBadgeGateDraft = it },
                                    modifier = Modifier.testTag("admin_blue_badge_gate_switch")
                                )
                            }

                            AnimatedVisibility(visible = blueBadgeGateDraft) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Auto-Unlock Recognized Writers",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "Auto-unlock Featured, Nominated, or milestone writers (otherwise manual Founder unlock only)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Switch(
                                            checked = autoUnlockDraft,
                                            onCheckedChange = { autoUnlockDraft = it },
                                            modifier = Modifier.testTag("admin_blue_badge_auto_unlock_switch")
                                        )
                                    }

                                    if (autoUnlockDraft) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(
                                                value = minFollowersDraft,
                                                onValueChange = { s -> minFollowersDraft = s.filter { it.isDigit() }.take(6) },
                                                label = { Text("Min Followers") },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                modifier = Modifier.weight(1f).testTag("admin_min_followers_input")
                                            )
                                            OutlinedTextField(
                                                value = minPoemsDraft,
                                                onValueChange = { s -> minPoemsDraft = s.filter { it.isDigit() }.take(5) },
                                                label = { Text("Min Poems") },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                modifier = Modifier.weight(1f).testTag("admin_min_poems_input")
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = blueBadgeReasonDraft,
                                        onValueChange = { if (it.length <= 400) blueBadgeReasonDraft = it },
                                        label = { Text("Locked Message Shown to Users") },
                                        maxLines = 4,
                                        modifier = Modifier.fillMaxWidth().testTag("admin_blue_badge_reason_input")
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    onSavePaymentConfig(
                                        gcashQrDraft,
                                        gcashAccountDraft.trim(),
                                        stapayQrDraft,
                                        stapayAccountDraft.trim(),
                                        instructionsDraft.trim(),
                                        blueBadgeGateDraft,
                                        autoUnlockDraft,
                                        minFollowersDraft.toLongOrNull() ?: 50L,
                                        minPoemsDraft.toLongOrNull() ?: 10L,
                                        blueBadgeReasonDraft.trim()
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().testTag("admin_save_badge_gate"),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1D9BF0), contentColor = PureWhite)
                            ) {
                                Text("Save Blue Badge Access Rules")
                            }
                        }
                    }
                }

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
                                text = "Upload and maintain official GCash and StaPay QR codes. Verification requests always require manual Founder approval.",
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
                                    onClick = { gcashQrPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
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
                                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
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
                                    onClick = { stapayQrPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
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
                                        instructionsDraft.trim(),
                                        blueBadgeGateDraft,
                                        autoUnlockDraft,
                                        minFollowersDraft.toLongOrNull() ?: 50L,
                                        minPoemsDraft.toLongOrNull() ?: 10L,
                                        blueBadgeReasonDraft.trim()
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

                if (verificationRequests.isEmpty()) {
                    item {
                        EmptyLiteraryState(
                            title = "No Verification Submissions Yet",
                            subtitle = "Users requesting ₱49 Blue Verified Badges or Identity Disclosure appear here for approval."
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
                                        Text("${feature.label} • ₱${req.amountPhp} via ${req.paymentMethod}", style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
                                    }
                                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                        Text(status.label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                    }
                                }
                                Text("Ref: ${req.transactionReference} • ${req.createdAt.dateTimeLabel()}", style = MaterialTheme.typography.bodySmall)
                                if (proofBmp != null) {
                                    Image(
                                        bitmap = proofBmp.asImageBitmap(),
                                        contentDescription = "Payment proof from ${req.displayName}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(12.dp))
                                    )
                                }
                                OutlinedTextField(
                                    value = adminNoteDraft,
                                    onValueChange = { adminNoteDraft = it },
                                    label = { Text("Founder Review Note (optional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (status == VerificationStatus.PENDING) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onReviewVerificationRequest(req, true, adminNoteDraft) },
                                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = PureWhite),
                                            modifier = Modifier.weight(1f).testTag("admin_approve_${req.id}")
                                        ) { Text("Approve & Activate") }
                                        OutlinedButton(
                                            onClick = { onReviewVerificationRequest(req, false, adminNoteDraft) },
                                            modifier = Modifier.weight(1f).testTag("admin_reject_${req.id}")
                                        ) { Text("Reject", color = MaterialTheme.colorScheme.error) }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "Calendar" -> {
                founderCalendarSection(
                    seasonalEvents = seasonalEvents,
                    onAddClick = {
                        editingCalendarEvent = null
                        showCalendarEventDialog = true
                    },
                    onEditEvent = { ev ->
                        editingCalendarEvent = ev
                        showCalendarEventDialog = true
                    },
                    onToggleEventActive = { ev ->
                        onSaveSeasonalEvent(ev.copy(active = !ev.active))
                    },
                    onDeleteEvent = { ev ->
                        onDeleteSeasonalEvent(ev.id)
                    },
                    onOverrideHoliday = { holiday ->
                        editingCalendarEvent = com.example.data.SeasonalEvent(
                            title = holiday.title,
                            eventType = "OVERRIDE",
                            animationKey = holiday.themeKey.name,
                            dateMonth = holiday.month.toLong(),
                            dateDay = holiday.day.toLong(),
                            endDay = if (holiday.endDay > holiday.day) holiday.endDay.toLong() else 0L,
                            dateYear = holiday.year.toLong(),
                            greetingMessage = holiday.greetingMessage,
                            active = true,
                            showBanner = true
                        )
                        showCalendarEventDialog = true
                    }
                )
            }

            "WeeklyAwards" -> {
                founderWeeklyAwardsSection(
                    awards = weeklyAwards,
                    onAddClick = { showWeeklyAwardDialog = true },
                    onDeleteAward = { onDeleteWeeklyAward(it.id) }
                )
            }

            "AngelAI" -> {
                item {
                    FounderAngelAiSection(
                        config = angelAiConfig,
                        dailyStats = angelAiDailyStats,
                        recentErrors = angelAiErrors,
                        onSaveConfig = onSaveAngelAiConfig,
                        onClearErrorLogs = onClearAngelAiErrors
                    )
                }
            }

            else -> {
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("All", "OPEN", "RESOLVED", "DISMISSED").forEach { st ->
                            val count = if (st == "All") reports.size else reports.count { it.status == st }
                            FilterChip(
                                selected = reportStatusFilter == st,
                                onClick = { reportStatusFilter = st },
                                label = { Text("$st ($count)") }
                            )
                        }
                    }
                }
                val filteredReports = reports.filter { rep ->
                    reportStatusFilter == "All" || rep.status == reportStatusFilter
                }

                if (filteredReports.isEmpty()) {
                    item {
                        EmptyLiteraryState(
                            title = "Moderation Queue Clear",
                            subtitle = "All matching community reports on posts, messages, groups, and users have been addressed."
                        )
                    }
                } else {
                    items(filteredReports, key = { it.id }) { rep ->
                        var repNote by remember(rep.id, rep.adminNote) { mutableStateOf(rep.adminNote) }
                        val targetPost = if (rep.targetType == "POST") postsById[rep.targetId] else null
                        val targetOwner = usersById[rep.targetOwnerId.ifBlank { targetPost?.authorId.orEmpty() }]
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (rep.status == "OPEN") MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Shield, null, tint = LavenderAccent, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("${rep.targetType} • ${rep.status}", style = MaterialTheme.typography.labelLarge, color = LavenderAccent)
                                    }
                                    if (rep.status != "OPEN") {
                                        IconButton(onClick = { onDeleteReport(rep.id) }) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete closed report", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                                Text(rep.reason, style = MaterialTheme.typography.bodyMedium)
                                if (targetPost != null) {
                                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)) {
                                        Column(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text("Reported Post: ${targetPost.title.ifBlank { targetPost.postType }} (${targetPost.visibility})", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                            Text(targetPost.body, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                                if (targetOwner != null) {
                                    Text(
                                        text = "Author: ${targetOwner.displayName} (@${targetOwner.username}) • Restricted: ${targetOwner.restricted}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                Text("Target ID: ${rep.targetId} • ${rep.createdAt.dateTimeLabel()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (rep.status == "OPEN") {
                                    OutlinedTextField(
                                        value = repNote,
                                        onValueChange = { repNote = it },
                                        label = { Text("Founder Resolution Note (optional)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Button(onClick = { onResolveReport(rep.id, "RESOLVED", repNote) }) { Text("Resolve") }
                                        if (targetPost != null && targetPost.visibility != "HIDDEN") {
                                            Button(
                                                onClick = {
                                                    onToggleHidePost(targetPost)
                                                    onResolveReport(rep.id, "RESOLVED", repNote.ifBlank { "Hidden by moderation" })
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                                            ) { Text("Resolve & Hide Post") }
                                        }
                                        if (targetOwner != null && !targetOwner.restricted && targetOwner.badgeTier() != VerifiedBadgeTier.GOLD) {
                                            OutlinedButton(onClick = {
                                                onToggleRestrictUser(targetOwner)
                                                onResolveReport(rep.id, "RESOLVED", repNote.ifBlank { "Author restricted" })
                                            }) {
                                                Text("Restrict Author", color = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                        OutlinedButton(onClick = { onResolveReport(rep.id, "DISMISSED", repNote) }) { Text("Dismiss") }
                                    }
                                } else if (rep.adminNote.isNotBlank()) {
                                    Text("Founder Note: ${rep.adminNote}", style = MaterialTheme.typography.bodySmall, color = EmeraldSuccess)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCalendarEventDialog) {
        FounderSeasonalEventDialog(
            initialEvent = editingCalendarEvent,
            onDismiss = {
                showCalendarEventDialog = false
                editingCalendarEvent = null
            },
            onSave = { event ->
                onSaveSeasonalEvent(event)
                showCalendarEventDialog = false
                editingCalendarEvent = null
            }
        )
    }

    if (showWeeklyAwardDialog) {
        FounderWeeklyAwardDialog(
            writers = users,
            onDismiss = { showWeeklyAwardDialog = false },
            onSave = { award ->
                onSaveWeeklyAward(award)
                showWeeklyAwardDialog = false
            }
        )
    }

    nominateTarget?.let { targetUser ->
        NominateWriterDialog(
            user = targetUser,
            onDismiss = { nominateTarget = null },
            onSave = { title ->
                onNominateUser(targetUser, title)
                nominateTarget = null
            }
        )
    }

    awardTarget?.let { targetUser ->
        AwardWriterDialog(
            user = targetUser,
            onDismiss = { awardTarget = null },
            onAward = { pts, badge, note ->
                onAwardWriter(targetUser, pts, badge, note)
                awardTarget = null
            }
        )
    }

    confirmDeletePost?.let { targetPost ->
        AlertDialog(
            onDismissRequest = { confirmDeletePost = null },
            title = { Text("Delete Post Permanently?") },
            text = {
                Text("Remove \"${targetPost.title.ifBlank { targetPost.postType }}\" by ${targetPost.authorName}? This cannot be undone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePost(targetPost)
                        confirmDeletePost = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete Post") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeletePost = null }) { Text("Cancel") }
            }
        )
    }

    confirmDeleteBook?.let { targetBook ->
        AlertDialog(
            onDismissRequest = { confirmDeleteBook = null },
            title = { Text("Delete Book Permanently?") },
            text = {
                Text("Remove \"${targetBook.title}\" by ${targetBook.authorName} from the Digital Bookshelf? This cannot be undone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteBook(targetBook)
                        confirmDeleteBook = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete Book") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteBook = null }) { Text("Cancel") }
            }
        )
    }
}

data class PaymentConfigCompat(val unused: Boolean = false)

@Composable
private fun StatPill(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, LiteraryGold.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NominateWriterDialog(
    user: UserProfile,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val presets = listOf(
        "Outstanding Poet",
        "Makata Laureate",
        "Community Muse",
        "Spoken Word Champion",
        "Featured Novelist",
        ""
    )
    var draftTitle by remember(user.userId) { mutableStateOf(user.nominatedTitle) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nominate ${user.displayName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Award an official Founder nomination badge displayed on Discover and writer profiles.", style = MaterialTheme.typography.bodySmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = draftTitle == preset,
                            onClick = { draftTitle = preset },
                            label = { Text(if (preset.isBlank()) "Clear Nomination" else preset) }
                        )
                    }
                }
                OutlinedTextField(
                    value = draftTitle,
                    onValueChange = { draftTitle = it },
                    label = { Text("Custom Nomination Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(draftTitle.trim()) }) {
                Text("Save Nomination")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AwardWriterDialog(
    user: UserProfile,
    onDismiss: () -> Unit,
    onAward: (points: Long, customBadge: String, reasonNote: String) -> Unit
) {
    var selectedPoints by remember(user.userId) { mutableStateOf(50L) }
    var customBadge by remember(user.userId) { mutableStateOf("") }
    var reasonNote by remember(user.userId) { mutableStateOf("") }
    val badgePresets = listOf("Featured Poet", "Rising Star", "Heart of ANGELRYN", "Golden Pen", "Mentor Poet")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Award ${user.displayName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Gift literary points and an optional Honor Badge. ${user.displayName} currently has ${user.points} pts.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text("Points to Gift", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(25L, 50L, 100L, 250L, 0L).forEach { pts ->
                        FilterChip(
                            selected = selectedPoints == pts,
                            onClick = { selectedPoints = pts },
                            label = { Text(if (pts == 0L) "Badge Only" else "+$pts pts") }
                        )
                    }
                }
                Text("Honor Badge (optional)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    badgePresets.forEach { preset ->
                        FilterChip(
                            selected = customBadge == preset,
                            onClick = { customBadge = if (customBadge == preset) "" else preset },
                            label = { Text(preset) }
                        )
                    }
                }
                OutlinedTextField(
                    value = customBadge,
                    onValueChange = { customBadge = it },
                    label = { Text("Custom Badge Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = reasonNote,
                    onValueChange = { reasonNote = it },
                    label = { Text("Personal Founder Note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAward(selectedPoints, customBadge.trim(), reasonNote.trim()) },
                enabled = selectedPoints > 0L || customBadge.isNotBlank()
            ) {
                Text("Send Reward")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
