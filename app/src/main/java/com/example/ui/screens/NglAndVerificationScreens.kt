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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Reply
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WorkspacePremium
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.APP_SHARE_URL
import com.example.data.AnonymousMessage
import com.example.data.DEFAULT_NGL_PROMPT
import com.example.data.FOUNDER_NAME
import com.example.data.FOUNDER_PRIMARY_EMAIL
import com.example.data.FOUNDER_USERNAME
import com.example.data.PAYMENTS_LOCKED_MESSAGE
import com.example.data.PAYMENTS_TEMPORARILY_LOCKED
import com.example.data.PaymentConfig
import com.example.data.PaymentMethodType
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VERIFICATION_FEE_PHP
import com.example.data.VerificationFeatureType
import com.example.data.VerificationRequest
import com.example.data.VerificationStatus
import com.example.data.VerifiedBadgeTier
import com.example.data.badgeTier
import com.example.data.blueBadgeRecognitionSummary
import com.example.data.dateTimeLabel
import com.example.data.isRecognizedForBlueBadge
import com.example.data.relativeTimeLabel
import com.example.ui.components.BlueBadgeBg
import com.example.ui.components.BlueVerifiedColor
import com.example.ui.components.GoldBadgeBg
import com.example.ui.components.VerifiedBadgeIcon
import com.example.ui.components.WriterAvatar
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RosePoetry
import com.example.util.MediaUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NglInboxScreen(
    currentUser: UserProfile?,
    writers: List<UserProfile>,
    blockedUserIds: List<String>,
    messagesState: UiState<List<AnonymousMessage>>,
    highlightedMessageId: String? = null,
    onClearHighlight: () -> Unit = {},
    onSendAnonymousMessage: (recipient: UserProfile, text: String, senderConsentedReveal: Boolean, needsHelp: Boolean, onSent: () -> Unit) -> Unit,
    onReplyMessage: (messageId: String, replyText: String) -> Unit,
    onShareToFeed: (AnonymousMessage, replyText: String) -> Unit,
    onToggleBlockMessage: (AnonymousMessage) -> Unit,
    onReportMessage: (AnonymousMessage) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onRevealSender: (AnonymousMessage) -> Unit,
    onUpdateNglSettings: (prompt: String, allowMessages: Boolean, blockedWordsCsv: String) -> Unit,
    onOpenVerificationCenter: () -> Unit,
    onOpenAuthorProfile: (String) -> Unit,
    onCopyLinkFeedback: () -> Unit,
    onBack: () -> Unit,
    onRetry: () -> Unit = {}
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()
    val profile = currentUser ?: UserProfile(username = "poet", displayName = "ANGELRYN Poet")
    val nglLink = "$APP_SHARE_URL/ngl/@${profile.username.ifBlank { "poet" }}"

    var activeTab by remember { mutableStateOf("Inbox") }
    var showPrivacyPanel by remember { mutableStateOf(false) }
    var promptDraft by remember(profile.nglPrompt) {
        mutableStateOf(profile.nglPrompt.ifBlank { DEFAULT_NGL_PROMPT })
    }
    var allowMessagesDraft by remember(profile.allowAnonymousMessages) {
        mutableStateOf(profile.allowAnonymousMessages)
    }
    var blockedWordsDraft by remember(profile.nglBlockedWords) {
        mutableStateOf(profile.nglBlockedWords.joinToString(", "))
    }

    var replyingTarget by remember { mutableStateOf<AnonymousMessage?>(null) }
    var replyDraft by remember { mutableStateOf("") }
    var sendDialogRecipient by remember { mutableStateOf<UserProfile?>(null) }

    BackHandler {
        if (sendDialogRecipient != null) {
            sendDialogRecipient = null
        } else {
            onBack()
        }
    }

    val allMessages = (messagesState as? UiState.Success)?.data ?: emptyList()
    val inboxMessages = remember(allMessages) { allMessages.filter { !it.blocked } }
    val blockedMessages = remember(allMessages) { allMessages.filter { it.blocked } }

    LaunchedEffect(highlightedMessageId, allMessages.size) {
        if (!highlightedMessageId.isNullOrBlank()) {
            activeTab = if (blockedMessages.any { it.id == highlightedMessageId }) "Blocked" else "Inbox"
            val targetList = if (activeTab == "Blocked") blockedMessages else inboxMessages
            val idx = targetList.indexOfFirst { it.id == highlightedMessageId }
            if (idx >= 0) {
                // Header items before message items: top header + link card + tabs + highlight chip = 4
                listState.animateScrollToItem(idx + 4)
            }
        }
    }

    LazyColumn(
        state = listState,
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
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("ngl_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Column {
                        Text("Anonymous NGL Whispers", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = "Private inbox & voluntary sender-consented Q&A",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Button(
                    onClick = { activeTab = "Send" },
                    modifier = Modifier.testTag("ngl_open_sender_button")
                ) {
                    Text("Ask Writer")
                }
            }
        }

        // Personal NGL Link & Privacy Controls Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = DeepNavy),
                border = BorderStroke(1.dp, LavenderAccent.copy(alpha = 0.55f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "YOUR PERSONAL NGL LINK",
                                style = MaterialTheme.typography.labelMedium,
                                color = LiteraryGold,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = nglLink,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD5C9FF),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { showPrivacyPanel = !showPrivacyPanel },
                            modifier = Modifier.testTag("ngl_toggle_privacy_settings")
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = "NGL privacy settings", tint = PureWhite)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0x22FFFFFF)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Prompt shown to senders:",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFD5C9FF)
                            )
                            Text(
                                text = "“${profile.nglPrompt.ifBlank { DEFAULT_NGL_PROMPT }}”",
                                style = MaterialTheme.typography.bodyMedium,
                                color = PureWhite,
                                fontStyle = FontStyle.Italic
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(nglLink))
                                onCopyLinkFeedback()
                            },
                            modifier = Modifier.weight(1f).testTag("ngl_copy_link_button"),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite)
                        ) {
                            Icon(Icons.Default.ContentCopy, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy Link")
                        }
                        Button(
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Send me an anonymous poem, confession, or honest note on ANGELRYN!\n\n\"${profile.nglPrompt.ifBlank { DEFAULT_NGL_PROMPT }}\"\n$nglLink"
                                    )
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share Your ANGELRYN NGL Link"))
                            },
                            modifier = Modifier.weight(1f).testTag("ngl_share_link_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = LavenderAccent, contentColor = PureWhite)
                        ) {
                            Icon(Icons.Default.Share, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share Link")
                        }
                    }

                    if (showPrivacyPanel) {
                        HorizontalDivider(color = Color(0x33FFFFFF))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Accept Anonymous Messages", color = PureWhite, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = if (allowMessagesDraft) "Writers can send you anonymous notes" else "Paused — inbox closed to new notes",
                                    color = Color(0xFFD5C9FF),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Switch(
                                checked = allowMessagesDraft,
                                onCheckedChange = { allowMessagesDraft = it },
                                modifier = Modifier.testTag("ngl_allow_switch")
                            )
                        }
                        OutlinedTextField(
                            value = promptDraft,
                            onValueChange = { if (it.length <= 160) promptDraft = it },
                            label = { Text("Custom Prompt Question", color = Color(0xFFD5C9FF)) },
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 2
                        )
                        OutlinedTextField(
                            value = blockedWordsDraft,
                            onValueChange = { blockedWordsDraft = it },
                            label = { Text("Keyword Filter (comma-separated words to block)", color = Color(0xFFD5C9FF)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Button(
                            onClick = {
                                onUpdateNglSettings(promptDraft, allowMessagesDraft, blockedWordsDraft)
                                showPrivacyPanel = false
                            },
                            modifier = Modifier.fillMaxWidth().testTag("ngl_save_settings_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = LiteraryGold, contentColor = DeepNavy)
                        ) {
                            Text("Save Privacy & Prompt")
                        }
                    }
                }
            }
        }

        // Tabs
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = activeTab == "Inbox",
                    onClick = { activeTab = "Inbox" },
                    label = { Text("Inbox (${inboxMessages.size})") },
                    modifier = Modifier.testTag("ngl_tab_inbox")
                )
                FilterChip(
                    selected = activeTab == "Blocked",
                    onClick = { activeTab = "Blocked" },
                    label = { Text("Blocked (${blockedMessages.size})") },
                    modifier = Modifier.testTag("ngl_tab_blocked")
                )
                FilterChip(
                    selected = activeTab == "Send",
                    onClick = { activeTab = "Send" },
                    label = { Text("Send Anonymous Note") },
                    modifier = Modifier.testTag("ngl_tab_send")
                )
            }
        }

        if (!highlightedMessageId.isNullOrBlank() && activeTab != "Send") {
            item {
                AssistChip(
                    onClick = onClearHighlight,
                    label = { Text("★ Showing message from notification (tap to clear highlight)") }
                )
            }
        }

        if (activeTab == "Send") {
            item {
                SendAnonymousComposerCard(
                    currentUser = profile,
                    writers = writers.filter { it.userId != profile.userId && it.userId !in blockedUserIds },
                    initialRecipient = sendDialogRecipient,
                    onSend = { recipient, text, consented, needsHelp ->
                        onSendAnonymousMessage(recipient, text, consented, needsHelp) {
                            sendDialogRecipient = null
                        }
                    }
                )
            }
        } else {
            when (messagesState) {
                is UiState.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> item {
                    ErrorLiteraryCard(
                        message = messagesState.message,
                        onRetry = onRetry
                    )
                }
                is UiState.Success -> {
                    val displayed = if (activeTab == "Blocked") blockedMessages else inboxMessages
                    if (displayed.isEmpty()) {
                        item {
                            EmptyLiteraryState(
                                title = if (activeTab == "Blocked") "No blocked whispers" else "Your Anonymous Inbox is Quiet",
                                subtitle = if (activeTab == "Blocked") {
                                    "Messages you block or mute appear here for review or deletion."
                                } else {
                                    "Share your personal NGL link above so readers and friends can send anonymous whispers!"
                                }
                            )
                        }
                    } else {
                        items(displayed, key = { it.id }) { msg ->
                            val isHighlighted = !highlightedMessageId.isNullOrBlank() && msg.id == highlightedMessageId
                            AnonymousMessageCard(
                                msg = msg,
                                isHighlighted = isHighlighted,
                                identityRevealUnlocked = profile.anonymousRevealUnlocked,
                                onReply = {
                                    replyingTarget = msg
                                    replyDraft = msg.repliedText
                                },
                                onShareToFeed = { onShareToFeed(msg, msg.repliedText) },
                                onToggleBlock = { onToggleBlockMessage(msg) },
                                onReport = { onReportMessage(msg) },
                                onDelete = { onDeleteMessage(msg.id) },
                                onRevealSender = { onRevealSender(msg) },
                                onOpenVerificationCenter = onOpenVerificationCenter,
                                onOpenRevealedProfile = { uid ->
                                    if (uid.isNotBlank()) onOpenAuthorProfile(uid)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    replyingTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { replyingTarget = null },
            title = { Text("Respond to Anonymous Whisper") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "“${target.messageText}”",
                            style = MaterialTheme.typography.bodyMedium,
                            fontStyle = FontStyle.Italic,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    OutlinedTextField(
                        value = replyDraft,
                        onValueChange = { if (it.length <= 1000) replyDraft = it },
                        label = { Text("Your reply") },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp),
                        maxLines = 5
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            onReplyMessage(target.id, replyDraft)
                            onShareToFeed(target, replyDraft)
                            replyingTarget = null
                        },
                        enabled = replyDraft.isNotBlank()
                    ) {
                        Text("Save & Share")
                    }
                    Button(
                        onClick = {
                            onReplyMessage(target.id, replyDraft)
                            replyingTarget = null
                        },
                        enabled = replyDraft.isNotBlank()
                    ) {
                        Text("Save Reply")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { replyingTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AnonymousMessageCard(
    msg: AnonymousMessage,
    isHighlighted: Boolean,
    identityRevealUnlocked: Boolean,
    onReply: () -> Unit,
    onShareToFeed: () -> Unit,
    onToggleBlock: () -> Unit,
    onReport: () -> Unit,
    onDelete: () -> Unit,
    onRevealSender: () -> Unit,
    onOpenVerificationCenter: () -> Unit,
    onOpenRevealedProfile: (String) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ngl_message_card_${msg.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isHighlighted) LavenderAccent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (isHighlighted) 2.dp else 1.dp,
            color = if (isHighlighted) LavenderAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(DeepNavy),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MarkEmailUnread,
                            contentDescription = null,
                            tint = LavenderAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (isHighlighted) "★ Anonymous Whisper (Highlighted)" else "Anonymous Whisper",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${msg.createdAt.dateTimeLabel()} • ${msg.createdAt.relativeTimeLabel()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (msg.isSharedAsPost) {
                    Surface(shape = RoundedCornerShape(12.dp), color = EmeraldSuccess.copy(alpha = 0.15f)) {
                        Text(
                            text = "Shared",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldSuccess,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Text(
                text = "Prompt: ${msg.promptQuestion}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
            Text(
                text = "“${msg.messageText}”",
                style = MaterialTheme.typography.bodyLarge
            )

            if (msg.repliedText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                        Text("Your Reply", style = MaterialTheme.typography.labelSmall, color = LavenderAccent)
                        Text(msg.repliedText, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            // Ethical Identity Disclosure Status
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    when {
                        !msg.senderConsentedReveal -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Lock, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Strictly Anonymous — Sender did not opt into identity disclosure. Identity was never stored.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        msg.identityRevealed -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenRevealedProfile(msg.revealedSenderId) },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                WriterAvatar(
                                    displayName = msg.revealedSenderName.ifBlank { "Writer" },
                                    avatarKey = msg.revealedSenderAvatarKey,
                                    sizeDp = 32
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "${msg.revealedSenderName} (@${msg.revealedSenderUsername})",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Disclosed voluntarily with sender's explicit consent",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldSuccess
                                    )
                                }
                            }
                        }
                        identityRevealUnlocked -> {
                            Text(
                                text = "Sender voluntarily allowed identity disclosure.",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldSuccess
                            )
                            Button(
                                onClick = onRevealSender,
                                modifier = Modifier.testTag("reveal_consented_sender_${msg.id}")
                            ) {
                                Icon(Icons.Default.Visibility, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("View Consented Sender")
                            }
                        }
                        else -> {
                            Text(
                                text = "Sender optionally permitted identity disclosure. Separate ₱49 Identity Disclosure unlock is required.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = onOpenVerificationCenter,
                                modifier = Modifier.testTag("unlock_disclosure_from_msg_${msg.id}")
                            ) {
                                Text("Unlock Identity Disclosure (₱49)")
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TextButton(onClick = onReply) {
                    Icon(Icons.Default.Reply, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (msg.repliedText.isBlank()) "Reply" else "Edit Reply")
                }
                TextButton(onClick = onShareToFeed) {
                    Icon(Icons.Default.Share, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Share to Feed")
                }
                TextButton(onClick = onToggleBlock) {
                    Icon(Icons.Default.Block, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (msg.blocked) "Unblock" else "Block")
                }
                TextButton(onClick = onReport) {
                    Icon(Icons.Default.Flag, null, Modifier.size(16.dp), tint = RosePoetry)
                    Spacer(Modifier.width(4.dp))
                    Text("Report", color = RosePoetry)
                }
                TextButton(onClick = onDelete) {
                    Icon(Icons.Default.DeleteOutline, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(4.dp))
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun SendAnonymousComposerCard(
    currentUser: UserProfile,
    writers: List<UserProfile>,
    initialRecipient: UserProfile?,
    onSend: (recipient: UserProfile, text: String, senderConsentedReveal: Boolean, needsHelp: Boolean) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedRecipient by remember(initialRecipient, writers) {
        mutableStateOf(initialRecipient ?: writers.firstOrNull())
    }
    var messageDraft by remember { mutableStateOf("") }
    var consentReveal by remember { mutableStateOf(false) }
    var needsHelp by remember { mutableStateOf(false) }

    val matchingWriters = remember(writers, search) {
        val q = search.trim().lowercase()
        if (q.isBlank()) writers.take(20)
        else writers.filter {
            it.displayName.lowercase().contains(q) || it.username.lowercase().contains(q)
        }.take(20)
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Send an Anonymous NGL Whisper", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Find writer by name or @username / link") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (matchingWriters.isEmpty()) {
                Text("No matching public writers found.", style = MaterialTheme.typography.bodySmall)
            } else {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    matchingWriters.forEach { w ->
                        FilterChip(
                            selected = selectedRecipient?.userId == w.userId,
                            onClick = { selectedRecipient = w },
                            label = { Text("${w.displayName} (@${w.username})") }
                        )
                    }
                }
            }

            val recipient = selectedRecipient
            if (recipient != null) {
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                        Text(
                            text = "Sending to ${recipient.displayName} (@${recipient.username})",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = "“${recipient.nglPrompt.ifBlank { DEFAULT_NGL_PROMPT }}”",
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic
                        )
                    }
                }

                if (!recipient.allowAnonymousMessages) {
                    Text(
                        text = "${recipient.displayName} currently paused anonymous messages in their privacy controls.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                OutlinedTextField(
                    value = messageDraft,
                    onValueChange = { if (it.length <= 1000) messageDraft = it },
                    label = { Text("Your anonymous message or verse") },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp).testTag("ngl_message_input"),
                    maxLines = 6
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.PrivacyTip, null, Modifier.size(16.dp), tint = LavenderAccent)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Strict Anonymity Guarantee",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        Text(
                            text = "By default, ANGELRYN never records or exposes your identity. Only toggle voluntary consent below if you explicitly allow ${recipient.displayName} to see your name (if they unlock Identity Disclosure).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Voluntarily allow identity reveal",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = consentReveal,
                                onCheckedChange = { consentReveal = it },
                                modifier = Modifier.testTag("ngl_consent_reveal_switch")
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Need Urgent Help (Angel + Founder Support)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EmeraldSuccess,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Angel verifies your need & notifies Founder privately in Help Inbox (hidden from recipient)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = needsHelp,
                                onCheckedChange = { needsHelp = it },
                                modifier = Modifier.testTag("ngl_needs_help_switch")
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        onSend(recipient, messageDraft, consentReveal, needsHelp)
                        messageDraft = ""
                        consentReveal = false
                        needsHelp = false
                    },
                    enabled = recipient.allowAnonymousMessages && messageDraft.trim().isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().testTag("ngl_send_submit_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        when {
                            needsHelp -> "Verify with Angel & Send Whisper"
                            consentReveal -> "Send Note (With Reveal Consent)"
                            else -> "Send Strictly Anonymous Note"
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun SendAnonymousMessageDialog(
    recipient: UserProfile,
    onDismiss: () -> Unit,
    onSend: (text: String, senderConsentedReveal: Boolean, needsHelp: Boolean) -> Unit
) {
    var messageDraft by remember { mutableStateOf("") }
    var consentReveal by remember { mutableStateOf(false) }
    var needsHelp by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ask ${recipient.displayName} Anonymously") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)) {
                    Text(
                        text = "“${recipient.nglPrompt.ifBlank { DEFAULT_NGL_PROMPT }}”",
                        style = MaterialTheme.typography.bodySmall,
                        fontStyle = FontStyle.Italic,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                if (!recipient.allowAnonymousMessages) {
                    Text(
                        text = "${recipient.displayName} has paused incoming anonymous messages.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    OutlinedTextField(
                        value = messageDraft,
                        onValueChange = { if (it.length <= 1000) messageDraft = it },
                        label = { Text("Write your anonymous note...") },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp),
                        maxLines = 5
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Voluntarily allow sender reveal (optional; OFF by default)",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(checked = consentReveal, onCheckedChange = { consentReveal = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Need Urgent Help? (Angel verifies & alerts Founder privately)",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldSuccess,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = needsHelp,
                            onCheckedChange = { needsHelp = it },
                            modifier = Modifier.testTag("ngl_dialog_needs_help_switch")
                        )
                    }
                    Text(
                        text = "Privacy Notice: Recipients never see unconsented identities. Urgent Help alerts go privately to Angel & Founder Support.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSend(messageDraft, consentReveal, needsHelp) },
                enabled = recipient.allowAnonymousMessages && messageDraft.trim().isNotEmpty()
            ) {
                Text(if (needsHelp) "Verify & Send" else "Send Whisper")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun VerificationCenterScreen(
    currentUser: UserProfile?,
    paymentConfig: PaymentConfig,
    myRequests: List<VerificationRequest>,
    onSubmitRequest: (VerificationFeatureType, PaymentMethodType, String, String) -> Unit,
    onOpenFounderBadgeInfo: () -> Unit,
    onBack: () -> Unit
) {
    val profile = currentUser ?: UserProfile(displayName = "ANGELRYN Poet", username = "poet")
    val badgeRequest = remember(myRequests) {
        myRequests.firstOrNull { it.featureType == VerificationFeatureType.BLUE_BADGE.name }
    }
    val disclosureRequest = remember(myRequests) {
        myRequests.firstOrNull { it.featureType == VerificationFeatureType.ANON_IDENTITY_REVEAL.name }
    }

    var activePaymentFeature by remember { mutableStateOf<VerificationFeatureType?>(null) }

    BackHandler {
        if (activePaymentFeature != null) {
            activePaymentFeature = null
        } else {
            onBack()
        }
    }

    val isBlueBadgeRecognized = remember(profile, paymentConfig) {
        profile.isRecognizedForBlueBadge(paymentConfig)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("verification_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("Verification & Premium Center", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "Founder-verified badges & optional anonymous consent disclosure",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (PAYMENTS_TEMPORARILY_LOCKED) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payments_temporarily_locked_banner"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = GoldBadgeBg.copy(alpha = 0.55f)),
                    border = BorderStroke(1.2.dp, LiteraryGold)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Payments temporarily unavailable",
                            tint = DeepNavy,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Payments Temporarily Unavailable",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = DeepNavy
                            )
                            Text(
                                text = PAYMENTS_LOCKED_MESSAGE,
                                style = MaterialTheme.typography.bodySmall,
                                color = DeepNavy
                            )
                        }
                    }
                }
            }
        }

        // Official Gold Founder Seal Info
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenFounderBadgeInfo() },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = GoldBadgeBg.copy(alpha = 0.65f)),
                border = BorderStroke(1.dp, LiteraryGold)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VerifiedBadgeIcon(tier = VerifiedBadgeTier.GOLD, sizeDp = 28)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Gold Verified Seal — Founder Only",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = DeepNavy
                        )
                        Text(
                            text = "Permanently reserved for $FOUNDER_NAME ($FOUNDER_USERNAME). Tap to inspect the official Founder Card.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF78350F)
                        )
                    }
                }
            }
        }

        // Feature 1: Blue Verified Badge (₱49) — Founder-controlled recognition gate
        item {
            val userBadge = profile.badgeTier()
            val lockExplanation = paymentConfig.blueBadgeLockReason.ifBlank {
                PaymentConfig().blueBadgeLockReason
            }
            val recognitionStatusNote = when {
                userBadge != VerifiedBadgeTier.NONE -> ""
                isBlueBadgeRecognized -> profile.blueBadgeRecognitionSummary(paymentConfig)
                paymentConfig.autoUnlockRecognizedWriters ->
                    "Progress: ${profile.followersCount}/${paymentConfig.minFollowersForBlueBadge} followers • ${profile.poemsCount}/${paymentConfig.minPoemsForBlueBadge} poems • Featured/Founder Unlock"
                else -> "Locked by Founder • Available once your writer profile is recognized"
            }
            VerificationFeatureCard(
                title = "Blue Verified Badge",
                priceLabel = if (isBlueBadgeRecognized || userBadge != VerifiedBadgeTier.NONE) {
                    "₱${paymentConfig.feeAmountPhp.coerceAtLeast(VERIFICATION_FEE_PHP.toLong())}.00"
                } else {
                    "₱${paymentConfig.feeAmountPhp.coerceAtLeast(VERIFICATION_FEE_PHP.toLong())}.00 • Recognized Writers Only"
                },
                description = "Receive an official Blue Verified checkmark beside your name across the feed, Discover, Reels, and your profile after manual Founder review.",
                isUnlocked = userBadge == VerifiedBadgeTier.BLUE || userBadge == VerifiedBadgeTier.GOLD,
                unlockedLabel = if (userBadge == VerifiedBadgeTier.GOLD) "Gold Founder Seal Active" else "Blue Verified Badge Active",
                isAccessLocked = userBadge == VerifiedBadgeTier.NONE && !isBlueBadgeRecognized,
                lockReason = lockExplanation,
                recognitionNote = recognitionStatusNote,
                request = badgeRequest,
                badgePreview = { VerifiedBadgeIcon(tier = VerifiedBadgeTier.BLUE, showLabel = true) },
                ctaTestTag = "get_blue_verified_button",
                lockedTestTag = "blue_badge_locked_button",
                ctaLabel = if (badgeRequest?.status == VerificationStatus.REJECTED.name) {
                    "Resubmit Payment Proof (₱49)"
                } else {
                    "Get Verified (₱49)"
                },
                onOpenPayment = {
                    if (!PAYMENTS_TEMPORARILY_LOCKED) {
                        activePaymentFeature = VerificationFeatureType.BLUE_BADGE
                    }
                }
            )
        }

        // Feature 2: Anonymous Identity Disclosure (₱49 - separate)
        item {
            VerificationFeatureCard(
                title = "Anonymous Identity Disclosure",
                priceLabel = "₱${paymentConfig.feeAmountPhp.coerceAtLeast(VERIFICATION_FEE_PHP.toLong())}.00 (Separate)",
                description = "Allows you to reveal the identity of an NGL sender ONLY when the sender explicitly consented before sending. Strictly anonymous messages remain 100% private forever.",
                isUnlocked = profile.anonymousRevealUnlocked,
                unlockedLabel = "Identity Disclosure Active",
                request = disclosureRequest,
                badgePreview = {
                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.PrivacyTip, null, Modifier.size(15.dp), tint = LavenderAccent)
                            Spacer(Modifier.width(4.dp))
                            Text("Consented Reveal", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                },
                ctaTestTag = "unlock_identity_disclosure_button",
                ctaLabel = if (disclosureRequest?.status == VerificationStatus.REJECTED.name) {
                    "Resubmit Payment Proof (₱49)"
                } else {
                    "Unlock Separate Feature (₱49)"
                },
                onOpenPayment = {
                    if (!PAYMENTS_TEMPORARILY_LOCKED) {
                        activePaymentFeature = VerificationFeatureType.ANON_IDENTITY_REVEAL
                    }
                }
            )
        }
    }

    if (!PAYMENTS_TEMPORARILY_LOCKED) {
        activePaymentFeature?.let { feature ->
            PaymentSubmissionDialog(
                feature = feature,
                paymentConfig = paymentConfig,
                onDismiss = { activePaymentFeature = null },
                onSubmit = { method, ref, proofData ->
                    onSubmitRequest(feature, method, ref, proofData)
                    activePaymentFeature = null
                }
            )
        }
    }
}

@Composable
private fun VerificationFeatureCard(
    title: String,
    priceLabel: String,
    description: String,
    isUnlocked: Boolean,
    unlockedLabel: String,
    isAccessLocked: Boolean = false,
    lockReason: String = "",
    recognitionNote: String = "",
    request: VerificationRequest?,
    badgePreview: @Composable () -> Unit,
    ctaTestTag: String,
    lockedTestTag: String = "locked_feature_button",
    ctaLabel: String,
    onOpenPayment: () -> Unit
) {
    val status = request?.let { VerificationStatus.fromRaw(it.status) }
    val receiptThumb = MediaUtils.rememberBase64Bitmap(request?.proofImageData)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (isAccessLocked) LiteraryGold.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleLarge)
                    Text(priceLabel, style = MaterialTheme.typography.labelLarge, color = LavenderAccent, fontWeight = FontWeight.Bold)
                }
                badgePreview()
            }

            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            when {
                isUnlocked -> {
                    Surface(shape = RoundedCornerShape(12.dp), color = EmeraldSuccess.copy(alpha = 0.14f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.CheckCircle, null, tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(unlockedLabel, style = MaterialTheme.typography.labelLarge, color = EmeraldSuccess)
                        }
                    }
                }
                status == VerificationStatus.PENDING && request != null -> {
                    Surface(shape = RoundedCornerShape(12.dp), color = BlueBadgeBg.copy(alpha = 0.7f)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Status: Pending Founder Confirmation",
                                style = MaterialTheme.typography.labelLarge,
                                color = DeepNavy,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Method: ${request.paymentMethod} • Ref: ${request.transactionReference}",
                                style = MaterialTheme.typography.bodySmall,
                                color = DeepNavy
                            )
                            Text(
                                text = "Submitted: ${request.createdAt.dateTimeLabel()}. Duplicate submissions are disabled while under review.",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF0369A1)
                            )
                            if (receiptThumb != null) {
                                Image(
                                    bitmap = receiptThumb.asImageBitmap(),
                                    contentDescription = "Submitted receipt",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(100.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                            }
                        }
                    }
                }
                isAccessLocked -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = GoldBadgeBg.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, LiteraryGold.copy(alpha = 0.7f))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = DeepNavy, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Not Yet Eligible • Recognized Writers Only",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepNavy
                                )
                            }
                            if (lockReason.isNotBlank()) {
                                Text(
                                    text = lockReason,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DeepNavy
                                )
                            }
                            if (recognitionNote.isNotBlank()) {
                                Text(
                                    text = recognitionNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF78350F)
                                )
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier.fillMaxWidth().testTag(lockedTestTag)
                    ) {
                        Icon(Icons.Default.Lock, null, Modifier.size(17.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Locked Until Recognized")
                    }
                }
                else -> {
                    if (recognitionNote.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = EmeraldSuccess.copy(alpha = 0.12f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(15.dp))
                                Text(
                                    text = recognitionNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldSuccess,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    if (status == VerificationStatus.REJECTED && request != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                Text(
                                    text = "Previous submission rejected",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                if (request.adminNote.isNotBlank()) {
                                    Text(
                                        text = "Admin note: ${request.adminNote}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                    }
                    if (PAYMENTS_TEMPORARILY_LOCKED) {
                        OutlinedButton(
                            onClick = {},
                            enabled = false,
                            modifier = Modifier.fillMaxWidth().testTag(ctaTestTag)
                        ) {
                            Icon(Icons.Default.Lock, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Payments Temporarily Unavailable")
                        }
                    } else {
                        Button(
                            onClick = onOpenPayment,
                            modifier = Modifier.fillMaxWidth().testTag(ctaTestTag)
                        ) {
                            Icon(Icons.Default.QrCode2, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(ctaLabel)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentSubmissionDialog(
    feature: VerificationFeatureType,
    paymentConfig: PaymentConfig,
    onDismiss: () -> Unit,
    onSubmit: (PaymentMethodType, String, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedMethod by remember { mutableStateOf(PaymentMethodType.GCASH) }
    var reference by remember { mutableStateOf("") }
    var proofData by remember { mutableStateOf<String?>(null) }
    var isProcessing by remember { mutableStateOf(false) }

    val proofPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            isProcessing = true
            scope.launch {
                proofData = MediaUtils.uriToCompressedBase64(context, uri, maxDim = 900, quality = 78)
                isProcessing = false
            }
        }
    }

    val gcashBitmap = MediaUtils.rememberBase64Bitmap(paymentConfig.gcashQrData)
    val stapayBitmap = MediaUtils.rememberBase64Bitmap(paymentConfig.stapayQrData)
    val proofBitmap = MediaUtils.rememberBase64Bitmap(proofData)

    val hasValidQrForMethod = when (selectedMethod) {
        PaymentMethodType.GCASH -> true // Has official founder QR resource fallback
        PaymentMethodType.STAPAY -> stapayBitmap != null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(feature.label, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Fee: ₱${paymentConfig.feeAmountPhp.coerceAtLeast(VERIFICATION_FEE_PHP.toLong())}.00 • Manual Admin Review",
                    style = MaterialTheme.typography.labelMedium,
                    color = LavenderAccent
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = paymentConfig.instructions,
                    style = MaterialTheme.typography.bodySmall
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaymentMethodType.entries.forEach { method ->
                        FilterChip(
                            selected = selectedMethod == method,
                            onClick = { selectedMethod = method },
                            label = { Text(method.label) },
                            modifier = Modifier.testTag("payment_method_${method.name}")
                        )
                    }
                }

                // Official Payment QR Display (Never fake/sample QR)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        when (selectedMethod) {
                            PaymentMethodType.GCASH -> {
                                if (gcashBitmap != null) {
                                    Image(
                                        bitmap = gcashBitmap.asImageBitmap(),
                                        contentDescription = "Official ANGELRYN GCash QR Code",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxWidth().height(230.dp)
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_official_gcash_qr),
                                        contentDescription = "Official ANGELRYN GCash QR Code",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxWidth().height(230.dp)
                                    )
                                }
                                Text(
                                    text = paymentConfig.gcashAccountName.ifBlank { "JA***N A. (+63 994 110 ••••)" },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = DeepNavy,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            PaymentMethodType.STAPAY -> {
                                if (stapayBitmap != null) {
                                    Image(
                                        bitmap = stapayBitmap.asImageBitmap(),
                                        contentDescription = "Official ANGELRYN StaPay QR Code",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxWidth().height(230.dp)
                                    )
                                    if (paymentConfig.stapayAccountName.isNotBlank()) {
                                        Text(
                                            text = paymentConfig.stapayAccountName,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = DeepNavy,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "StaPay QR code has not been uploaded by the Founder yet. Please select GCash above or check back soon.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = reference,
                    onValueChange = { if (it.length <= 64) reference = it },
                    label = { Text("Transaction Reference Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("verification_ref_input")
                )

                OutlinedButton(
                    onClick = {
                        proofPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth().testTag("upload_payment_proof_button")
                ) {
                    Icon(Icons.Default.UploadFile, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (proofData != null) "Replace Receipt Screenshot" else "Upload Payment Receipt Screenshot")
                }

                if (isProcessing) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Processing receipt...", style = MaterialTheme.typography.bodySmall)
                    }
                }

                if (proofBitmap != null) {
                    Image(
                        bitmap = proofBitmap.asImageBitmap(),
                        contentDescription = "Payment receipt preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                }

                Text(
                    text = "Note: Badges and unlocks are activated ONLY after manual confirmation by the Founder.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeProof = proofData ?: return@Button
                    onSubmit(selectedMethod, reference.trim(), safeProof)
                },
                enabled = hasValidQrForMethod && reference.trim().length >= 4 && !proofData.isNullOrBlank() && !isProcessing,
                modifier = Modifier.testTag("submit_verification_proof_button")
            ) {
                Text("Submit Proof (₱49)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
