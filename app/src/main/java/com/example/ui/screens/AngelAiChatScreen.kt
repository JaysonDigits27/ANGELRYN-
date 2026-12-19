package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ANGEL_AI_DISPLAY_NAME
import com.example.data.ANGEL_AI_STARTER_CHIPS
import com.example.data.AngelAiChatMeta
import com.example.data.AngelAiConfig
import com.example.data.AngelAiMessage
import com.example.data.AngelAiThread
import com.example.data.AngelAiUsage
import com.example.data.DEFAULT_ANGEL_AI_WELCOME
import com.example.data.relativeTimeLabel
import com.example.ui.components.AngelAiBadge
import com.example.ui.components.AngelAiMascotAvatar
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.PureWhite

/**
 * Native inbox row card for ANGEL AI inside Chat Sya Ohh.
 * Displays the official mascot avatar, name, AI badge, last message preview,
 * timestamp, availability indicator, and unread dot.
 */
@Composable
fun AngelAiInboxCard(
    meta: AngelAiChatMeta?,
    config: AngelAiConfig,
    isTyping: Boolean,
    onClick: () -> Unit,
    onRemoveFromInbox: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var showRemoveConfirm by remember { mutableStateOf(false) }
    val isUnread = meta?.hasUnread == true
    val previewText = when {
        isTyping -> "Typing..."
        !config.enabled -> "ANGEL AI is currently paused"
        config.availabilityStatus == "MAINTENANCE" -> config.availabilityNotice.ifBlank { "Under maintenance" }
        !meta?.lastMessagePreview.isNullOrBlank() -> meta!!.lastMessagePreview
        else -> "Your AI companion • Tap to chat in Tagalog, Taglish, English, or Ilocano"
    }
    val timeText = when {
        !config.enabled -> "Paused"
        config.availabilityStatus == "MAINTENANCE" -> "Maintenance"
        meta?.updatedAt != null -> meta.updatedAt.relativeTimeLabel()
        else -> "Online"
    }
    val timeColor = when {
        !config.enabled || config.availabilityStatus == "MAINTENANCE" -> MaterialTheme.colorScheme.onSurfaceVariant
        meta?.updatedAt == null && config.availabilityStatus == "ONLINE" -> EmeraldSuccess
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("angel_ai_inbox_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isUnread) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
            else LavenderAccent.copy(alpha = 0.08f)
        ),
        border = BorderStroke(
            width = if (isUnread) 1.4.dp else 1.dp,
            color = if (isUnread) LavenderAccent.copy(alpha = 0.7f) else LavenderAccent.copy(alpha = 0.35f)
        )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AngelAiMascotAvatar(
                sizeDp = 48,
                showStatusDot = true,
                availabilityStatus = config.availabilityStatus,
                enabled = config.enabled,
                contentDescription = "$ANGEL_AI_DISPLAY_NAME mascot"
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = ANGEL_AI_DISPLAY_NAME,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (isUnread) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        AngelAiBadge()
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = timeColor
                    )
                }
                Spacer(Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = previewText,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (isUnread) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isTyping) LavenderAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (isUnread) {
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(LavenderAccent)
                        )
                    }
                }
            }
            if (onRemoveFromInbox != null) {
                IconButton(
                    onClick = { showRemoveConfirm = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("angel_ai_remove_from_inbox_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Remove $ANGEL_AI_DISPLAY_NAME from inbox",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }

    if (showRemoveConfirm && onRemoveFromInbox != null) {
        AlertDialog(
            onDismissRequest = { showRemoveConfirm = false },
            title = { Text("Remove $ANGEL_AI_DISPLAY_NAME from chat list?") },
            text = {
                Text("Your private chat history stays saved. You can tap the floating ANGEL AI button on the side anytime to chat again.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRemoveConfirm = false
                        onRemoveFromInbox()
                    }
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

/**
 * Dedicated ANGEL AI conversation view, visually consistent with Chat Sya Ohh.
 * Completely isolated from human-to-human conversations.
 */
@Composable
fun AngelAiConversationView(
    meta: AngelAiChatMeta?,
    config: AngelAiConfig,
    threads: List<AngelAiThread>,
    messages: List<AngelAiMessage>,
    todayUsage: AngelAiUsage?,
    isGenerating: Boolean,
    streamingText: String,
    errorMessage: String?,
    onBack: () -> Unit,
    onMarkRead: () -> Unit,
    onSendMessage: (String) -> Unit,
    onRegenerateMessage: (AngelAiMessage) -> Unit,
    onRetryLastFailed: () -> Unit,
    onDeleteMessage: (AngelAiMessage) -> Unit,
    onClearConversation: () -> Unit,
    onStartNewConversation: () -> Unit,
    onSwitchThread: (AngelAiThread) -> Unit,
    onDeleteThread: (AngelAiThread) -> Unit,
    onRemoveFromInbox: (() -> Unit)? = null,
    onRefreshHistory: (() -> Unit)? = null,
    onCopyFeedback: (String) -> Unit
) {
    BackHandler { onBack() }

    val clipboard = LocalClipboardManager.current
    var draft by remember { mutableStateOf("") }
    var showMenu by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var activeMessageAction by remember { mutableStateOf<AngelAiMessage?>(null) }
    val listState = rememberLazyListState()

    val isAvailable = config.isAvailableForChat()
    val dailyLimit = config.dailyMessageLimit
    val usedToday = todayUsage?.messageCount ?: 0L
    val isLimitReached = dailyLimit > 0L && usedToday >= dailyLimit
    val canSend = isAvailable && !isLimitReached && !isGenerating && draft.trim().isNotEmpty()

    LaunchedEffect(meta?.hasUnread) {
        if (meta?.hasUnread == true) {
            onMarkRead()
        }
    }

    val totalListItems = messages.size + (if (isGenerating) 1 else 0) + (if (!errorMessage.isNullOrBlank()) 1 else 0)
    LaunchedEffect(totalListItems, streamingText.length) {
        if (totalListItems > 0) {
            val targetIdx = (totalListItems - 1).coerceAtLeast(0)
            listState.animateScrollToItem(targetIdx)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Conversation Header (consistent with Chat Sya Ohh)
        Surface(tonalElevation = 2.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("angel_ai_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Chat Sya Ohh"
                    )
                }
                AngelAiMascotAvatar(
                    sizeDp = 40,
                    showStatusDot = true,
                    availabilityStatus = config.availabilityStatus,
                    enabled = config.enabled,
                    contentDescription = "$ANGEL_AI_DISPLAY_NAME header avatar"
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = ANGEL_AI_DISPLAY_NAME,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        AngelAiBadge()
                    }
                    val subtitle = if (isGenerating) "Typing..." else config.statusLabel()
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = when {
                            isGenerating -> LavenderAccent
                            !isAvailable -> MaterialTheme.colorScheme.error
                            config.availabilityStatus == "BUSY" -> LiteraryGold
                            else -> EmeraldSuccess
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { showHistoryDialog = true },
                    modifier = Modifier.testTag("angel_ai_history_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = "Conversation history",
                        tint = LavenderAccent
                    )
                }
                IconButton(
                    onClick = onStartNewConversation,
                    modifier = Modifier.testTag("angel_ai_new_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.AddComment,
                        contentDescription = "Start new conversation",
                        tint = LavenderAccent
                    )
                }
                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.testTag("angel_ai_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "More ANGEL AI options"
                        )
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Conversation History") },
                            leadingIcon = { Icon(Icons.Default.History, null) },
                            onClick = {
                                showMenu = false
                                showHistoryDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Start New Conversation") },
                            leadingIcon = { Icon(Icons.Default.AddComment, null) },
                            onClick = {
                                showMenu = false
                                onStartNewConversation()
                            }
                        )
                        val lastAiMsg = messages.lastOrNull { it.isFromAi() && !it.isError }
                        if (lastAiMsg != null) {
                            DropdownMenuItem(
                                text = { Text("Copy Last Reply") },
                                leadingIcon = { Icon(Icons.Default.ContentCopy, null) },
                                onClick = {
                                    showMenu = false
                                    clipboard.setText(AnnotatedString(lastAiMsg.text))
                                    onCopyFeedback("Copied ANGEL AI reply.")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Regenerate Last Reply") },
                                leadingIcon = { Icon(Icons.Default.Refresh, null) },
                                enabled = !isGenerating && isAvailable && !isLimitReached,
                                onClick = {
                                    showMenu = false
                                    onRegenerateMessage(lastAiMsg)
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Clear Conversation", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Default.DeleteSweep, null, tint = MaterialTheme.colorScheme.error) },
                            onClick = {
                                showMenu = false
                                showClearConfirm = true
                            }
                        )
                        if (onRemoveFromInbox != null) {
                            DropdownMenuItem(
                                text = { Text("Remove from Chat List") },
                                leadingIcon = { Icon(Icons.Default.DeleteOutline, null) },
                                onClick = {
                                    showMenu = false
                                    onRemoveFromInbox()
                                    onBack()
                                }
                            )
                        }
                    }
                }
            }
        }

        // Transparent AI Companion Disclosure Strip
        Surface(
            color = LavenderAccent.copy(alpha = 0.09f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = LavenderAccent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "AI Companion • Not a real human. Replies are private to your account.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                if (dailyLimit > 0L) {
                    Text(
                        text = "$usedToday/$dailyLimit",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isLimitReached) MaterialTheme.colorScheme.error else LavenderAccent
                    )
                }
            }
        }

        // Availability notice banner (when paused, busy, or maintenance)
        if (!isAvailable || config.availabilityNotice.isNotBlank()) {
            Surface(
                color = if (!isAvailable) MaterialTheme.colorScheme.errorContainer
                else LiteraryGold.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = config.availabilityNotice.ifBlank {
                        if (!config.enabled) "ANGEL AI is currently paused by the Founder. Your history stays safe here."
                        else "ANGEL AI is under maintenance right now. Please check back soon!"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (!isAvailable) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }

        // Messages List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty() && !isGenerating) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AngelAiMascotAvatar(
                            sizeDp = 82,
                            showStatusDot = true,
                            availabilityStatus = config.availabilityStatus,
                            enabled = config.enabled,
                            contentDescription = "$ANGEL_AI_DISPLAY_NAME welcome mascot"
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = ANGEL_AI_DISPLAY_NAME,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            AngelAiBadge(label = "AI COMPANION")
                        }
                        Text(
                            text = config.welcomeMessage.ifBlank { DEFAULT_ANGEL_AI_WELCOME },
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isAvailable && !isLimitReached) {
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ANGEL_AI_STARTER_CHIPS.forEach { starter ->
                                    AssistChip(
                                        onClick = { onSendMessage(starter) },
                                        label = { Text(starter) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.AutoAwesome,
                                                contentDescription = null,
                                                tint = LavenderAccent,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                val isAi = msg.isFromAi()
                val isLatestAi = isAi && messages.lastOrNull { it.isFromAi() }?.id == msg.id
                AngelAiMessageBubble(
                    message = msg,
                    isLatestAi = isLatestAi,
                    canRegenerate = isAvailable && !isLimitReached && !isGenerating,
                    onCopy = {
                        clipboard.setText(AnnotatedString(msg.text))
                        onCopyFeedback("Message copied.")
                    },
                    onRegenerate = { onRegenerateMessage(msg) },
                    onDelete = { onDeleteMessage(msg) },
                    onOpenActions = { activeMessageAction = msg }
                )
            }

            if (isGenerating) {
                item(key = "angel_ai_typing_stream") {
                    AngelAiTypingBubble(streamingText = streamingText)
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                item(key = "angel_ai_error_notice") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            if (isAvailable && !isLimitReached) {
                                TextButton(onClick = onRetryLastFailed) {
                                    Text("Retry")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Daily limit notice
        if (isLimitReached) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "You reached today's ANGEL AI limit ($usedToday/$dailyLimit messages). Please try again tomorrow!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        // Compose Bar (consistent with Chat Sya Ohh)
        Surface(tonalElevation = 1.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    enabled = isAvailable && !isLimitReached,
                    placeholder = {
                        Text(
                            when {
                                !isAvailable -> "ANGEL AI is unavailable right now"
                                isLimitReached -> "Daily limit reached"
                                else -> "Chat with ANGEL AI..."
                            }
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("angel_ai_draft_input"),
                    maxLines = 4,
                    shape = RoundedCornerShape(22.dp)
                )
                Spacer(Modifier.width(6.dp))
                IconButton(
                    onClick = {
                        val textToSend = draft.trim()
                        if (textToSend.isNotEmpty()) {
                            draft = ""
                            onSendMessage(textToSend)
                        }
                    },
                    enabled = canSend,
                    modifier = Modifier.testTag("angel_ai_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send to $ANGEL_AI_DISPLAY_NAME",
                        tint = if (canSend) LavenderAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                    )
                }
            }
        }
    }

    // Message Action Dialog (Copy, Regenerate, Delete)
    activeMessageAction?.let { target ->
        AlertDialog(
            onDismissRequest = { activeMessageAction = null },
            title = { Text(if (target.isFromAi()) "$ANGEL_AI_DISPLAY_NAME Message" else "Your Message") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = target.text,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                clipboard.setText(AnnotatedString(target.text))
                                onCopyFeedback("Message copied.")
                                activeMessageAction = null
                            }
                        ) {
                            Icon(Icons.Default.ContentCopy, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy")
                        }
                        if (target.isFromAi()) {
                            OutlinedButton(
                                enabled = isAvailable && !isLimitReached && !isGenerating,
                                onClick = {
                                    onRegenerateMessage(target)
                                    activeMessageAction = null
                                }
                            ) {
                                Icon(Icons.Default.Refresh, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Regenerate")
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                onDeleteMessage(target)
                                activeMessageAction = null
                            }
                        ) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Delete", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { activeMessageAction = null }) { Text("Close") }
            }
        )
    }

    // Clear Conversation Confirm Dialog
    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear Conversation?") },
            text = {
                Text("This will delete all messages in the current ANGEL AI chat. Human chats are never affected.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClearConversation()
                    }
                ) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            }
        )
    }

    // Conversation History Dialog
    if (showHistoryDialog) {
        val activeId = meta?.activeThreadId.orEmpty()
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AngelAiMascotAvatar(sizeDp = 30, showHaloRing = false)
                    Text("ANGEL AI History")
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                showHistoryDialog = false
                                onStartNewConversation()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.AddComment, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("New Chat")
                        }
                        if (onRefreshHistory != null) {
                            OutlinedButton(onClick = onRefreshHistory) {
                                Icon(Icons.Default.Refresh, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Reload")
                            }
                        }
                    }
                    if (threads.isEmpty()) {
                        Text(
                            text = "No saved conversations yet. Send a message to start your chat history.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 320.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(threads, key = { it.id }) { thread ->
                                val isCurrent = thread.id == activeId
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isCurrent) LavenderAccent.copy(alpha = 0.14f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    border = if (isCurrent) BorderStroke(1.dp, LavenderAccent.copy(alpha = 0.55f)) else null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            showHistoryDialog = false
                                            onSwitchThread(thread)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = thread.title.ifBlank { "Chat with ANGEL AI" },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (thread.lastMessagePreview.isNotBlank()) {
                                                Text(
                                                    text = thread.lastMessagePreview,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                text = "${thread.messageCount} msgs • ${thread.updatedAt.relativeTimeLabel()}${if (isCurrent) " • Active" else ""}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = LavenderAccent
                                            )
                                        }
                                        if (threads.size > 1) {
                                            IconButton(onClick = { onDeleteThread(thread) }) {
                                                Icon(
                                                    imageVector = Icons.Default.DeleteOutline,
                                                    contentDescription = "Delete conversation",
                                                    tint = MaterialTheme.colorScheme.error,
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
            },
            confirmButton = {
                TextButton(onClick = { showHistoryDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun AngelAiMessageBubble(
    message: AngelAiMessage,
    isLatestAi: Boolean,
    canRegenerate: Boolean,
    onCopy: () -> Unit,
    onRegenerate: () -> Unit,
    onDelete: () -> Unit,
    onOpenActions: () -> Unit
) {
    val isAi = message.isFromAi()
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isAi) Alignment.Start else Alignment.End
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = if (isAi) Arrangement.Start else Arrangement.End
        ) {
            if (isAi) {
                AngelAiMascotAvatar(sizeDp = 32, showHaloRing = false)
                Spacer(Modifier.width(8.dp))
            }
            Column(horizontalAlignment = if (isAi) Alignment.Start else Alignment.End) {
                if (isAi) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = ANGEL_AI_DISPLAY_NAME,
                            style = MaterialTheme.typography.labelSmall,
                            color = LavenderAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                        AngelAiBadge()
                    }
                }
                Surface(
                    modifier = Modifier
                        .widthIn(max = 290.dp)
                        .clickable(onClick = onOpenActions),
                    shape = RoundedCornerShape(18.dp),
                    color = if (isAi) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary
                ) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isAi) MaterialTheme.colorScheme.onSurface else PureWhite,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = message.createdAt.relativeTimeLabel(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isAi) {
                        IconButton(
                            onClick = onCopy,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy message",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        if (isLatestAi && canRegenerate) {
                            IconButton(
                                onClick = onRegenerate,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Regenerate reply",
                                    tint = LavenderAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete message",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AngelAiTypingBubble(streamingText: String) {
    val transition = rememberInfiniteTransition(label = "angel_typing_dots")
    val dot1 by transition.animateFloat(
        initialValue = 0.25f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "dot1"
    )
    val dot2 by transition.animateFloat(
        initialValue = 0.25f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(600, delayMillis = 180), RepeatMode.Reverse),
        label = "dot2"
    )
    val dot3 by transition.animateFloat(
        initialValue = 0.25f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(600, delayMillis = 360), RepeatMode.Reverse),
        label = "dot3"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.Start
    ) {
        AngelAiMascotAvatar(sizeDp = 32, showHaloRing = true)
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.Start) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (streamingText.isBlank()) "ANGEL AI is typing..." else ANGEL_AI_DISPLAY_NAME,
                    style = MaterialTheme.typography.labelSmall,
                    color = LavenderAccent
                )
                AngelAiBadge()
            }
            Surface(
                modifier = Modifier.widthIn(max = 290.dp),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, LavenderAccent.copy(alpha = 0.3f))
            ) {
                if (streamingText.isBlank()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(dot1, dot2, dot3).forEach { alphaVal ->
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .alpha(alphaVal)
                                    .clip(CircleShape)
                                    .background(LavenderAccent)
                            )
                        }
                    }
                } else {
                    Text(
                        text = streamingText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}
