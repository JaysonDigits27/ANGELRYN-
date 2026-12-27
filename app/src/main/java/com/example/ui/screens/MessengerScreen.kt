package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.HowToVote
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import android.widget.VideoView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.Book
import com.example.data.CollaborativePoem
import com.example.data.Conversation
import com.example.data.DirectMessage
import com.example.data.GroupDailyQuestion
import com.example.data.GroupEvent
import com.example.data.GroupPoll
import com.example.data.GroupReadingItem
import com.example.data.MESSAGE_REACTION_EMOJIS
import com.example.data.PoemPermissionRequest
import com.example.data.Post
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.displayTitle
import com.example.data.formatMmSs
import com.example.data.isCurrentlyOnline
import com.example.data.isGroup
import com.example.data.isGroupStaff
import com.example.data.lastSeenLabel
import com.example.data.memberDisplayName
import com.example.data.relativeTimeLabel
import com.example.data.shortChatDisplayName
import com.example.data.ANGEL_AI_DISPLAY_NAME
import com.example.data.AngelAiChatMeta
import com.example.data.AngelAiConfig
import com.example.data.AngelAiMessage
import com.example.data.AngelAiThread
import com.example.data.AngelAiUsage
import com.example.data.VerifiedBadgeTier
import com.example.data.badgeTier
import com.example.ui.components.AngelAiFloatingShortcut
import com.example.ui.components.VerifiedBadgeIcon
import com.example.ui.components.WriterAvatar
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RosePoetry
import com.example.util.DocumentAttachment
import com.example.util.MediaUtils
import com.example.util.VoiceNotePlayer
import com.example.util.VoiceNoteRecorder
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MessagesScreen(
    currentUserId: String,
    conversationsState: UiState<List<Conversation>>,
    featuredGroups: List<Conversation> = emptyList(),
    writers: List<UserProfile>,
    friendIds: Set<String> = emptySet(),
    onlineWriters: List<UserProfile> = emptyList(),
    onlineWriterIds: Set<String> = emptySet(),
    writersById: Map<String, UserProfile> = emptyMap(),
    shareablePosts: List<Post> = emptyList(),
    shareableBooks: List<Book> = emptyList(),
    selectedConversation: Conversation?,
    messages: List<DirectMessage>,
    groupPolls: List<GroupPoll> = emptyList(),
    collabPoems: List<CollaborativePoem> = emptyList(),
    dailyQuestions: List<GroupDailyQuestion> = emptyList(),
    readingRoomItems: List<GroupReadingItem> = emptyList(),
    groupEvents: List<GroupEvent> = emptyList(),
    poemRequests: List<PoemPermissionRequest> = emptyList(),
    pendingOutgoingIds: Set<String> = emptySet(),
    incomingRequestIds: Set<String> = emptySet(),
    onSelectConversation: (Conversation?) -> Unit,
    onStartChatWith: (UserProfile) -> Unit,
    onCreateGroupChat: (name: String, desc: String, avatarData: String?, members: List<UserProfile>) -> Unit = { _, _, _, _ -> },
    onJoinGroupByCode: (String) -> Unit = {},
    onJoinFeaturedGroup: (Conversation) -> Unit = {},
    onOpenFriendsHub: () -> Unit = {},
    onAddFriend: (UserProfile) -> Unit = {},
    onAuthorClick: (String) -> Unit = {},
    onSendMessage: (
        conversation: Conversation,
        text: String,
        sharedPost: Post?,
        messageType: String,
        mediaData: String?,
        audioData: String?,
        audioDurationSec: Long,
        mediaUri: String?,
        documentName: String?,
        documentMimeType: String?,
        documentData: String?,
        voiceTitle: String?,
        replyTo: DirectMessage?,
        mentionUsers: List<UserProfile>
    ) -> Unit,
    onToggleReaction: (conversationId: String, msg: DirectMessage, emoji: String) -> Unit = { _, _, _ -> },
    onTogglePinMessage: (Conversation, DirectMessage) -> Unit = { _, _ -> },
    onMarkMessagesSeen: (Conversation, List<DirectMessage>) -> Unit = { _, _ -> },
    onEditMessage: (conversationId: String, messageId: String, newText: String, isLatestMessage: Boolean) -> Unit = { _, _, _, _ -> },
    onMarkConversationRead: (Conversation) -> Unit = {},
    onSetTypingStatus: (Conversation, Boolean) -> Unit = { _, _ -> },
    onDeleteMessage: (conversationId: String, messageId: String, isLatestMessage: Boolean) -> Unit = { _, _, _ -> },
    onToggleBlock: (Conversation) -> Unit,
    onTogglePinConversation: (Conversation) -> Unit = {},
    onToggleArchiveConversation: (Conversation) -> Unit = {},
    onToggleMuteConversation: (Conversation) -> Unit = {},
    onUpdateGroupDetails: (Conversation, String, String, String, String?) -> Unit = { _, _, _, _, _ -> },
    onUpdateGroupAvatar: (Conversation, String) -> Unit = { _, _ -> },
    onUpdateMemberNickname: (Conversation, String, String) -> Unit = { _, _, _ -> },
    onAddMemberToGroup: (Conversation, UserProfile) -> Unit = { _, _ -> },
    onRemoveMemberFromGroup: (Conversation, String) -> Unit = { _, _ -> },
    onSetGroupMemberRole: (Conversation, String, String) -> Unit = { _, _, _ -> },
    onLeaveGroup: (Conversation) -> Unit = {},
    onCreateGroupPoll: (String, String, List<String>, Boolean, Boolean, Long) -> Unit = { _, _, _, _, _, _ -> },
    onVotePoll: (GroupPoll, List<Int>) -> Unit = { _, _ -> },
    onClosePoll: (GroupPoll) -> Unit = {},
    onStartCollabPoem: (String, String, String, String) -> Unit = { _, _, _, _ -> },
    onAddStanza: (CollaborativePoem, String) -> Unit = { _, _ -> },
    onPostDailyQuestion: (String, String) -> Unit = { _, _ -> },
    onAnswerDailyQuestion: (GroupDailyQuestion, String) -> Unit = { _, _ -> },
    onShareToReadingRoom: (String, String, String, String, String, String) -> Unit = { _, _, _, _, _, _ -> },
    onCreateGroupEvent: (Conversation, String, String, String, String) -> Unit = { _, _, _, _, _ -> },
    onToggleEventRsvp: (GroupEvent) -> Unit = {},
    onRequestMessageToPoem: (Conversation, DirectMessage) -> Unit = { _, _ -> },
    onRespondPoemRequest: (PoemPermissionRequest, Boolean) -> Unit = { _, _ -> },
    onOpenPoemDraftFromMessage: (String) -> Unit = {},
    onOpenNoteForm: (String) -> Unit = {},
    onOpenQuizRoom: (String) -> Unit = {},
    onReportUser: (String) -> Unit,
    onReportGroup: (Conversation) -> Unit = {},
    onCopyFeedback: () -> Unit = {},
    onRetry: () -> Unit = {},
    // --- ANGEL AI Native Chat (Strictly Isolated from Human Conversations) ---
    isAngelAiOpen: Boolean = false,
    angelAiConfig: AngelAiConfig = AngelAiConfig(),
    angelAiMeta: AngelAiChatMeta? = null,
    angelAiThreads: List<AngelAiThread> = emptyList(),
    angelAiMessages: List<AngelAiMessage> = emptyList(),
    angelAiTodayUsage: AngelAiUsage? = null,
    isAngelAiGenerating: Boolean = false,
    angelAiStreamingText: String = "",
    angelAiErrorMessage: String? = null,
    onOpenAngelAi: () -> Unit = {},
    onCloseAngelAi: () -> Unit = {},
    onMarkAngelAiRead: () -> Unit = {},
    onSendAngelAiMessage: (String) -> Unit = {},
    onRegenerateAngelAiMessage: (AngelAiMessage) -> Unit = {},
    onRetryAngelAiMessage: () -> Unit = {},
    onDeleteAngelAiMessage: (AngelAiMessage) -> Unit = {},
    onClearAngelAiConversation: () -> Unit = {},
    onStartNewAngelAiConversation: () -> Unit = {},
    isAngelAiHiddenFromInbox: Boolean = false,
    onSwitchAngelAiThread: (AngelAiThread) -> Unit = {},
    onDeleteAngelAiThread: (AngelAiThread) -> Unit = {},
    onHideAngelAiFromInbox: () -> Unit = {},
    onRefreshAngelAiHistory: () -> Unit = {},
    onAngelAiCopyFeedback: (String) -> Unit = {},
    angelAiGroupTypingConvId: String? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showNewChatPicker by remember { mutableStateOf(false) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var showJoinGroupDialog by remember { mutableStateOf(false) }
    var showSharePoemPicker by remember { mutableStateOf(false) }
    var inboxFilter by remember { mutableStateOf("All") }
    var inboxSearch by remember { mutableStateOf("") }
    var previewSharedMsg by remember { mutableStateOf<DirectMessage?>(null) }

    val conversationsList = (conversationsState as? UiState.Success)?.data ?: emptyList()

    if (isAngelAiOpen) {
        AngelAiConversationView(
            meta = angelAiMeta,
            config = angelAiConfig,
            threads = angelAiThreads,
            messages = angelAiMessages,
            todayUsage = angelAiTodayUsage,
            isGenerating = isAngelAiGenerating,
            streamingText = angelAiStreamingText,
            errorMessage = angelAiErrorMessage,
            onBack = onCloseAngelAi,
            onMarkRead = onMarkAngelAiRead,
            onSendMessage = onSendAngelAiMessage,
            onRegenerateMessage = onRegenerateAngelAiMessage,
            onRetryLastFailed = onRetryAngelAiMessage,
            onDeleteMessage = onDeleteAngelAiMessage,
            onClearConversation = onClearAngelAiConversation,
            onStartNewConversation = onStartNewAngelAiConversation,
            onSwitchThread = onSwitchAngelAiThread,
            onDeleteThread = onDeleteAngelAiThread,
            onRemoveFromInbox = onHideAngelAiFromInbox,
            onRefreshHistory = onRefreshAngelAiHistory,
            onCopyFeedback = onAngelAiCopyFeedback
        )
        return
    }

    if (selectedConversation != null) {
        BackHandler { onSelectConversation(null) }

        val liveConv = conversationsList.firstOrNull { it.id == selectedConversation.id } ?: selectedConversation
        val isGroup = liveConv.isGroup()
        val otherUid = if (isGroup) "" else liveConv.participantIds.firstOrNull { it != currentUserId }.orEmpty()
        val otherWriter = if (otherUid.isNotBlank()) writersById[otherUid] ?: writers.firstOrNull { it.userId == otherUid } else null
        val threadTitle = liveConv.displayTitle(currentUserId, writersById)

        val typists = liveConv.typingBy.filter { it != currentUserId }.map { uid ->
            liveConv.memberDisplayName(uid, writersById)
        }
        val isOtherOnline = !isGroup && (otherUid in onlineWriterIds || (otherWriter?.isCurrentlyOnline() == true))
        val isBlocked = !isGroup && liveConv.blockedBy.isNotEmpty()
        val blockedByMe = !isGroup && currentUserId in liveConv.blockedBy
        val isPinnedChat = currentUserId in liveConv.pinnedBy
        val isArchivedChat = currentUserId in liveConv.archivedBy
        val isMutedChat = currentUserId in liveConv.mutedBy

        var draft by remember(liveConv.id) { mutableStateOf("") }
        var showThreadSearch by remember { mutableStateOf(false) }
        var threadSearchQuery by remember { mutableStateOf("") }
        var showHeaderMenu by remember { mutableStateOf(false) }
        var showGroupInfo by remember { mutableStateOf(false) }
        var showNicknamesDialog by remember { mutableStateOf(false) }
        var showMediaGallery by remember { mutableStateOf(false) }
        var showCreatePoll by remember { mutableStateOf(false) }
        var showCreativeHub by remember { mutableStateOf(false) }
        var showVoicePoetryRecorder by remember { mutableStateOf(false) }
        var showPollsStrip by remember(liveConv.id) { mutableStateOf(true) }

        var replyingTo by remember { mutableStateOf<DirectMessage?>(null) }
        var activeActionMessage by remember { mutableStateOf<DirectMessage?>(null) }
        var profilePreviewUser by remember { mutableStateOf<UserProfile?>(null) }
        val mentionedUsers = remember(liveConv.id) { mutableStateListOf<UserProfile>() }
        var showMentionPicker by remember { mutableStateOf(false) }

        var attachedPost by remember { mutableStateOf<Post?>(null) }
        var pendingImageBase64 by remember { mutableStateOf<String?>(null) }
        var pendingVideoThumbBase64 by remember { mutableStateOf<String?>(null) }
        var pendingVideoUri by remember { mutableStateOf<String?>(null) }
        var pendingVideoDurationSec by remember { mutableLongStateOf(0L) }
        var pendingDocument by remember { mutableStateOf<DocumentAttachment?>(null) }
        var isProcessingMedia by remember { mutableStateOf(false) }

        val voiceRecorder = remember(context) { VoiceNoteRecorder(context) }
        val voicePlayer = remember { VoiceNotePlayer() }
        var isRecordingVoice by remember { mutableStateOf(false) }
        var recordingElapsedSec by remember { mutableLongStateOf(0L) }
        var pendingVoiceBase64 by remember { mutableStateOf<String?>(null) }
        var pendingVoiceDurationSec by remember { mutableLongStateOf(0L) }
        var playingAudioId by remember { mutableStateOf<String?>(null) }
        var playingProgress by remember { mutableFloatStateOf(0f) }
        var mediaError by remember { mutableStateOf<String?>(null) }

        var editingMessagePair by remember { mutableStateOf<Pair<DirectMessage, Boolean>?>(null) }
        var fullscreenImageBase64 by remember { mutableStateOf<String?>(null) }
        var previewVideoMsg by remember { mutableStateOf<DirectMessage?>(null) }
        var previewTextDoc by remember { mutableStateOf<Pair<String, String>?>(null) }
        var seenByDialogMsg by remember { mutableStateOf<DirectMessage?>(null) }

        val listState = rememberLazyListState()

        val startRecordingAction: () -> Unit = {
            voicePlayer.stop()
            playingAudioId = null
            pendingVoiceBase64 = null
            mediaError = null
            voiceRecorder.startRecording()
                .onSuccess {
                    recordingElapsedSec = 0L
                    isRecordingVoice = true
                }
                .onFailure { err ->
                    isRecordingVoice = false
                    mediaError = err.localizedMessage ?: "Could not start microphone recording."
                }
        }

        val audioPermissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) startRecordingAction()
            else mediaError = "Microphone permission is required to record audio."
        }

        val photoPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri: Uri? ->
            if (uri != null) {
                scope.launch {
                    isProcessingMedia = true
                    mediaError = null
                    val encoded = MediaUtils.uriToCompressedBase64(context, uri, maxDim = 900, quality = 70)
                    if (encoded != null) {
                        pendingImageBase64 = encoded
                        pendingVideoUri = null
                        pendingVideoThumbBase64 = null
                        pendingDocument = null
                    } else {
                        mediaError = "Could not process selected photo."
                    }
                    isProcessingMedia = false
                }
            }
        }

        val videoPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri: Uri? ->
            if (uri != null) {
                scope.launch {
                    isProcessingMedia = true
                    mediaError = null
                    val meta = MediaUtils.processPickedVideo(context, uri)
                    if (!meta.localUri.isNullOrBlank()) {
                        pendingVideoUri = meta.localUri
                        pendingVideoThumbBase64 = meta.thumbnailBase64
                        pendingVideoDurationSec = meta.durationSec
                        pendingImageBase64 = null
                        pendingDocument = null
                    } else {
                        mediaError = "Could not process selected video."
                    }
                    isProcessingMedia = false
                }
            }
        }

        val documentPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri: Uri? ->
            if (uri != null) {
                scope.launch {
                    isProcessingMedia = true
                    mediaError = null
                    MediaUtils.readDocumentAttachment(context, uri)
                        .onSuccess { doc ->
                            pendingDocument = doc
                            pendingImageBase64 = null
                            pendingVideoUri = null
                            pendingVideoThumbBase64 = null
                        }
                        .onFailure { err ->
                            mediaError = err.localizedMessage ?: "Could not attach document."
                        }
                    isProcessingMedia = false
                }
            }
        }

        LaunchedEffect(isRecordingVoice) {
            if (isRecordingVoice) {
                while (isRecordingVoice) {
                    delay(500L)
                    recordingElapsedSec += 1L
                    if (recordingElapsedSec >= 88L) {
                        isRecordingVoice = false
                        val result = voiceRecorder.stopAndEncodeAsync()
                        if (result != null) {
                            pendingVoiceBase64 = result.first
                            pendingVoiceDurationSec = result.second
                        }
                    }
                }
            }
        }

        LaunchedEffect(playingAudioId) {
            while (playingAudioId != null) {
                playingProgress = voicePlayer.currentProgressFraction()
                if (voicePlayer.currentPlayingId == null) {
                    playingAudioId = null
                    playingProgress = 0f
                }
                delay(180L)
            }
        }

        LaunchedEffect(liveConv.id, liveConv.unreadBy) {
            if (currentUserId in liveConv.unreadBy) {
                onMarkConversationRead(liveConv)
            }
        }

        val unseenIncomingCount = messages.count { it.senderId != currentUserId && currentUserId !in it.readBy }
        val lastMessageId = messages.lastOrNull()?.id.orEmpty()
        LaunchedEffect(liveConv.id, lastMessageId, unseenIncomingCount) {
            if (messages.isNotEmpty()) {
                if (unseenIncomingCount > 0) {
                    onMarkMessagesSeen(liveConv, messages)
                }
                listState.animateScrollToItem(messages.lastIndex)
            }
        }

        LaunchedEffect(draft, liveConv.id, isBlocked) {
            if (isBlocked) return@LaunchedEffect
            if (draft.isNotBlank()) {
                onSetTypingStatus(liveConv, true)
                delay(2500L)
                onSetTypingStatus(liveConv, false)
            } else {
                onSetTypingStatus(liveConv, false)
            }
        }

        DisposableEffect(liveConv.id) {
            onDispose {
                onSetTypingStatus(liveConv, false)
                voiceRecorder.release()
                voicePlayer.stop()
            }
        }

        val displayedMessages = remember(messages, threadSearchQuery) {
            val q = threadSearchQuery.trim().lowercase()
            if (q.isEmpty()) messages
            else messages.filter {
                it.text.lowercase().contains(q) ||
                    it.senderName.lowercase().contains(q) ||
                    (it.documentName?.lowercase()?.contains(q) == true) ||
                    (it.voiceTitle?.lowercase()?.contains(q) == true)
            }
        }

        val pinnedMsg = remember(messages, liveConv.pinnedMessageId) {
            messages.firstOrNull { it.id == liveConv.pinnedMessageId } ?: messages.lastOrNull { it.pinned }
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Top Thread Header
            Surface(tonalElevation = 2.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onSelectConversation(null) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Chat Sya Ohh")
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                if (isGroup) showGroupInfo = true
                                else if (otherWriter != null) profilePreviewUser = otherWriter
                                else if (otherUid.isNotBlank()) {
                                    profilePreviewUser = UserProfile(
                                        userId = otherUid,
                                        displayName = threadTitle,
                                        username = liveConv.participantNames[otherUid]?.lowercase()?.replace(" ", "_") ?: "writer"
                                    )
                                }
                            }
                            .padding(vertical = 2.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isGroup) {
                            val gBmp = MediaUtils.rememberBase64Bitmap(liveConv.groupAvatarData)
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(LavenderAccent.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (gBmp != null) {
                                    Image(bitmap = gBmp.asImageBitmap(), contentDescription = threadTitle, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
                                } else {
                                    Icon(Icons.Default.Group, contentDescription = threadTitle, tint = LavenderAccent)
                                }
                            }
                        } else {
                            WriterAvatar(
                                displayName = threadTitle,
                                avatarKey = otherWriter?.avatarKey ?: "quill_navy",
                                avatarData = otherWriter?.avatarData,
                                sizeDp = 40,
                                isOnline = isOtherOnline
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(threadTitle, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val subtitle = when {
                                isBlocked -> "Blocked conversation"
                                typists.isNotEmpty() -> if (isGroup) "${typists.joinToString(", ")} typing..." else "Typing..."
                                isGroup -> "${liveConv.participantIds.size} members • Tap for Group Info"
                                otherWriter != null -> {
                                    val base = otherWriter.lastSeenLabel()
                                    if (otherWriter.activityStatus.isNotBlank()) "$base • ${otherWriter.activityStatus}" else base
                                }
                                else -> "Tap to view profile"
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = when {
                                    isBlocked -> MaterialTheme.colorScheme.error
                                    typists.isNotEmpty() -> LavenderAccent
                                    isOtherOnline -> EmeraldSuccess
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(onClick = { showThreadSearch = !showThreadSearch }) {
                        Icon(Icons.Default.Search, contentDescription = "Search messages", tint = if (showThreadSearch) LavenderAccent else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (isGroup) {
                        IconButton(onClick = { showCreativeHub = true }, modifier = Modifier.testTag("group_creative_hub_button")) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = "Literary Group Studio", tint = LiteraryGold)
                        }
                    }
                    IconButton(onClick = { showMediaGallery = true }) {
                        Icon(Icons.Default.Collections, contentDescription = "Media gallery", tint = LavenderAccent)
                    }
                    Box {
                        IconButton(onClick = { showHeaderMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More chat options")
                        }
                        DropdownMenu(expanded = showHeaderMenu, onDismissRequest = { showHeaderMenu = false }) {
                            if (isGroup) {
                                DropdownMenuItem(
                                    text = { Text("Group Info, Roles & Link") },
                                    leadingIcon = { Icon(Icons.Default.Group, null) },
                                    onClick = { showHeaderMenu = false; showGroupInfo = true }
                                )
                                DropdownMenuItem(
                                    text = { Text("Create Group Poll") },
                                    leadingIcon = { Icon(Icons.Default.HowToVote, null) },
                                    onClick = { showHeaderMenu = false; showCreatePoll = true }
                                )
                                DropdownMenuItem(
                                    text = { Text("Literary Studio (Poems, QOTD, Events)") },
                                    leadingIcon = { Icon(Icons.Default.AutoAwesome, null) },
                                    onClick = { showHeaderMenu = false; showCreativeHub = true }
                                )
                            } else if (otherWriter != null && otherUid !in friendIds && otherUid !in pendingOutgoingIds && otherUid !in incomingRequestIds) {
                                DropdownMenuItem(
                                    text = { Text("Add Friend") },
                                    leadingIcon = { Icon(Icons.Default.PersonAdd, null) },
                                    onClick = { showHeaderMenu = false; onAddFriend(otherWriter) }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Nicknames") },
                                leadingIcon = { Icon(Icons.Default.Edit, null) },
                                onClick = { showHeaderMenu = false; showNicknamesDialog = true }
                            )
                            DropdownMenuItem(
                                text = { Text(if (isPinnedChat) "Unpin Chat" else "Pin Chat") },
                                leadingIcon = { Icon(Icons.Default.PushPin, null) },
                                onClick = { showHeaderMenu = false; onTogglePinConversation(liveConv) }
                            )
                            DropdownMenuItem(
                                text = { Text(if (isMutedChat) "Unmute Notifications" else "Mute Notifications") },
                                leadingIcon = { Icon(Icons.Default.NotificationsOff, null) },
                                onClick = { showHeaderMenu = false; onToggleMuteConversation(liveConv) }
                            )
                            DropdownMenuItem(
                                text = { Text(if (isArchivedChat) "Unarchive Chat" else "Archive Chat") },
                                leadingIcon = { Icon(Icons.Default.Archive, null) },
                                onClick = { showHeaderMenu = false; onToggleArchiveConversation(liveConv) }
                            )
                            if (isGroup) {
                                DropdownMenuItem(
                                    text = { Text("Report Group") },
                                    leadingIcon = { Icon(Icons.Default.Flag, null) },
                                    onClick = { showHeaderMenu = false; onReportGroup(liveConv) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Leave Group", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = { Icon(Icons.Default.DeleteOutline, null, tint = MaterialTheme.colorScheme.error) },
                                    onClick = { showHeaderMenu = false; onLeaveGroup(liveConv) }
                                )
                            } else {
                                DropdownMenuItem(
                                    text = { Text(if (blockedByMe) "Unblock User" else "Block User") },
                                    leadingIcon = { Icon(Icons.Default.Block, null) },
                                    onClick = { showHeaderMenu = false; onToggleBlock(liveConv) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Report User") },
                                    leadingIcon = { Icon(Icons.Default.Flag, null) },
                                    onClick = { showHeaderMenu = false; onReportUser(otherUid) }
                                )
                            }
                        }
                    }
                }
            }

            if (showThreadSearch) {
                OutlinedTextField(
                    value = threadSearchQuery,
                    onValueChange = { threadSearchQuery = it },
                    placeholder = { Text("Search messages in this conversation...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (threadSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { threadSearchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            if (isGroup && liveConv.groupAnnouncement.isNotBlank()) {
                Surface(color = LavenderAccent.copy(alpha = 0.14f), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "📢 ${liveConv.groupAnnouncement}",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            pinnedMsg?.let { pm ->
                Surface(
                    color = LiteraryGold.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.PushPin, contentDescription = null, tint = LiteraryGold, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Pinned (${liveConv.memberDisplayName(pm.senderId, writersById, pm.senderName)}): ${pm.text}",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (isGroup && groupPolls.isNotEmpty()) {
                Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Active Group Polls (${groupPolls.size})", style = MaterialTheme.typography.labelLarge, color = LavenderAccent)
                            TextButton(onClick = { showPollsStrip = !showPollsStrip }) {
                                Text(if (showPollsStrip) "Collapse" else "Expand")
                            }
                        }
                        if (showPollsStrip) {
                            GroupPollCard(
                                poll = groupPolls.first(),
                                currentUserId = currentUserId,
                                canClose = groupPolls.first().creatorId == currentUserId || liveConv.isGroupStaff(currentUserId),
                                onVote = { indices -> onVotePoll(groupPolls.first(), indices) },
                                onClosePoll = { onClosePoll(groupPolls.first()) }
                            )
                        }
                    }
                }
            }

            val latestSeenMsgByUser = remember(messages, liveConv.unreadBy, liveConv.lastSenderId, currentUserId, isGroup, otherUid) {
                val map = mutableMapOf<String, String>()
                messages.forEach { m ->
                    m.readBy.forEach { uid ->
                        if (uid != currentUserId && uid != m.senderId) {
                            map[uid] = m.id
                        }
                    }
                }
                // DM fallback: if the other user has cleared unread on the latest message sent by me
                if (!isGroup && otherUid.isNotBlank()) {
                    val lastMsg = messages.lastOrNull()
                    if (lastMsg != null && lastMsg.senderId == currentUserId && otherUid !in liveConv.unreadBy && !map.containsKey(otherUid)) {
                        map[otherUid] = lastMsg.id
                    }
                }
                map.toMap()
            }
            val latestOwnMsgId = messages.lastOrNull { it.senderId == currentUserId }?.id

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                contentPadding = PaddingValues(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (displayedMessages.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (threadSearchQuery.isNotBlank()) "No messages match \"$threadSearchQuery\""
                                else if (isGroup) "Welcome to $threadTitle! Share verses, polls, or Voice Poetry."
                                else "Start your literary conversation with $threadTitle",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }
                }

                items(displayedMessages, key = { it.id }) { msg ->
                    val isAiMsg = msg.isAiAssistant || msg.senderUsername == "angel_ai"
                    val isMine = !isAiMsg && msg.senderId == currentUserId
                    val senderProfile = if (isAiMsg) null else writersById[msg.senderId]
                    val senderUsername = if (isAiMsg) "angel_ai" else msg.senderUsername.ifBlank { senderProfile?.username.orEmpty() }
                    val senderDisplay = if (isAiMsg) ANGEL_AI_DISPLAY_NAME else liveConv.memberDisplayName(msg.senderId, writersById, msg.senderName)
                    val seenAvatarUids = remember(latestSeenMsgByUser, msg.id) {
                        latestSeenMsgByUser.filterValues { it == msg.id }.keys.toList()
                    }
                    val isSeenSingle = !isGroup && (otherUid in msg.readBy || (isMine && msg.id == latestOwnMsgId && liveConv.lastSenderId == currentUserId && otherUid !in liveConv.unreadBy))
                    val seenOthersCount = msg.readBy.count { it != msg.senderId }
                    val msgTime = msg.createdAt.relativeTimeLabel()
                    val decodedPhoto = MediaUtils.rememberBase64Bitmap(msg.mediaData)
                    val isVoicePlaying = playingAudioId == msg.id

                    val openSenderPreview: () -> Unit = {
                        if (!isAiMsg && msg.senderId.isNotBlank()) {
                            profilePreviewUser = senderProfile ?: UserProfile(
                                userId = msg.senderId,
                                displayName = senderDisplay,
                                username = senderUsername.ifBlank { "writer" },
                                avatarKey = msg.senderAvatarKey.ifBlank { "quill_navy" },
                                avatarData = msg.senderAvatarData
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
                    ) {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                        ) {
                            if (!isMine) {
                                Box(
                                    modifier = Modifier
                                        .clickable(enabled = !isAiMsg && msg.senderId.isNotBlank()) { openSenderPreview() }
                                ) {
                                    if (isAiMsg) {
                                        com.example.ui.components.AngelAiMascotAvatar(
                                            sizeDp = 32,
                                            showHaloRing = false,
                                            contentDescription = ANGEL_AI_DISPLAY_NAME
                                        )
                                    } else {
                                        WriterAvatar(
                                            displayName = senderDisplay,
                                            avatarKey = com.example.data.resolveLiveAvatarKey(senderProfile?.avatarKey, msg.senderAvatarKey),
                                            avatarData = com.example.data.resolveLiveAvatarData(
                                                hasLiveProfile = senderProfile != null,
                                                liveAvatarData = senderProfile?.avatarData,
                                                snapshotAvatarData = msg.senderAvatarData
                                            ),
                                            sizeDp = 32,
                                            isOnline = senderProfile?.isCurrentlyOnline() == true
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                            }

                            Column(
                                horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
                            ) {
                                if (!isMine) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                            .clickable(enabled = !isAiMsg && msg.senderId.isNotBlank()) { openSenderPreview() }
                                    ) {
                                        Text(
                                            text = senderDisplay,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isAiMsg) MaterialTheme.colorScheme.primary else LavenderAccent,
                                            fontWeight = if (isAiMsg) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (isAiMsg) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = LavenderAccent.copy(alpha = 0.22f)
                                            ) {
                                                Text(
                                                    text = "AI",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = LavenderAccent,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Surface(
                                    modifier = Modifier
                                        .widthIn(max = 290.dp)
                                        .clickable { activeActionMessage = msg },
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (isMine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (!msg.replyToText.isNullOrBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (isMine) Color(0x28FFFFFF) else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                                            ) {
                                                Column(modifier = Modifier.fillMaxWidth().padding(7.dp)) {
                                                    Text(
                                                        text = "↩ Replying to ${msg.replyToSenderName ?: "Writer"}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isMine) PureWhite else LavenderAccent
                                                    )
                                                    Text(
                                                        text = msg.replyToText,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                        color = if (isMine) PureWhite.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }

                                        if (!msg.sharedPostTitle.isNullOrBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (isMine) Color(0x28FFFFFF) else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                                modifier = Modifier.fillMaxWidth().clickable { previewSharedMsg = msg }
                                            ) {
                                                Column(modifier = Modifier.padding(8.dp)) {
                                                    Text("📜 ${msg.sharedPostTitle}", style = MaterialTheme.typography.labelLarge, color = if (isMine) MaterialTheme.colorScheme.onPrimary else LavenderAccent)
                                                    if (!msg.sharedPostExcerpt.isNullOrBlank()) {
                                                        Text(
                                                            text = msg.sharedPostExcerpt,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            fontStyle = FontStyle.Italic,
                                                            maxLines = 3,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        if (msg.messageType == "VIDEO") {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 120.dp, max = 200.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(DeepNavy)
                                                    .clickable { previewVideoMsg = msg },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (decodedPhoto != null) {
                                                    Image(
                                                        bitmap = decodedPhoto.asImageBitmap(),
                                                        contentDescription = "Video preview",
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.matchParentSize()
                                                    )
                                                }
                                                Surface(shape = CircleShape, color = DeepNavy.copy(alpha = 0.72f)) {
                                                    Icon(Icons.Default.PlayArrow, contentDescription = "Play video", tint = PureWhite, modifier = Modifier.padding(10.dp))
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = DeepNavy.copy(alpha = 0.85f),
                                                    modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
                                                ) {
                                                    Text(
                                                        text = "🎬 ${msg.audioDurationSec.formatMmSs()}",
                                                        color = PureWhite,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        } else if (decodedPhoto != null) {
                                            Image(
                                                bitmap = decodedPhoto.asImageBitmap(),
                                                contentDescription = "Chat Sya Ohh picture attachment",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 120.dp, max = 220.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable { fullscreenImageBase64 = msg.mediaData }
                                            )
                                        }

                                        if (msg.messageType == "DOCUMENT" && !msg.documentData.isNullOrBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (isMine) Color(0x28FFFFFF) else MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(Icons.Default.AttachFile, null, tint = if (isMine) PureWhite else LavenderAccent, modifier = Modifier.size(18.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(
                                                            text = msg.documentName ?: "Document",
                                                            style = MaterialTheme.typography.labelLarge,
                                                            color = if (isMine) PureWhite else MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                    }
                                                    val textPreview = MediaUtils.decodeDocumentTextPreview(msg.documentData, msg.documentMimeType)
                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        TextButton(
                                                            onClick = {
                                                                scope.launch {
                                                                    MediaUtils.saveDocumentToDownloads(
                                                                        context,
                                                                        msg.documentName ?: "document",
                                                                        msg.documentMimeType ?: "application/octet-stream",
                                                                        msg.documentData
                                                                    ).onSuccess { savedName ->
                                                                        mediaError = null
                                                                    }.onFailure { err ->
                                                                        mediaError = err.localizedMessage
                                                                    }
                                                                }
                                                            }
                                                        ) { Text("Save / Open", color = if (isMine) PureWhite else LavenderAccent) }
                                                        if (textPreview != null) {
                                                            TextButton(onClick = { previewTextDoc = (msg.documentName ?: "Document") to textPreview }) {
                                                                Text("Preview", color = if (isMine) PureWhite else LavenderAccent)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        if ((msg.messageType == "VOICE" || msg.messageType == "VOICE_POETRY") && !msg.audioData.isNullOrBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (isMine) Color(0x28FFFFFF) else MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                                    if (msg.messageType == "VOICE_POETRY" && !msg.voiceTitle.isNullOrBlank()) {
                                                        Text(
                                                            text = "🎙️ Voice Poetry: ${msg.voiceTitle}",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = if (isMine) LiteraryGold else LavenderAccent,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        Spacer(Modifier.height(4.dp))
                                                    }
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        IconButton(
                                                            onClick = {
                                                                scope.launch {
                                                                    val nowPlaying = voicePlayer.playOrPauseAsync(
                                                                        context = context,
                                                                        id = msg.id,
                                                                        base64Audio = msg.audioData,
                                                                        onCompletion = { playingAudioId = null; playingProgress = 0f },
                                                                        onError = { err -> mediaError = err }
                                                                    )
                                                                    playingAudioId = if (nowPlaying) msg.id else null
                                                                }
                                                            },
                                                            modifier = Modifier.minimumInteractiveComponentSize()
                                                        ) {
                                                            Box(
                                                                modifier = Modifier.size(34.dp).clip(CircleShape)
                                                                    .background(if (isMine) PureWhite.copy(alpha = 0.25f) else LavenderAccent),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                Icon(
                                                                    imageVector = if (isVoicePlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                                    contentDescription = if (isVoicePlaying) "Pause audio" else "Play audio",
                                                                    tint = PureWhite,
                                                                    modifier = Modifier.size(18.dp)
                                                                )
                                                            }
                                                        }
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            LinearProgressIndicator(
                                                                progress = { if (isVoicePlaying) playingProgress else 0f },
                                                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(4.dp)),
                                                                color = if (isMine) PureWhite else LavenderAccent
                                                            )
                                                            Spacer(Modifier.height(3.dp))
                                                            Text(
                                                                text = "🎤 ${msg.audioDurationSec.formatMmSs()}",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = if (isMine) PureWhite else MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        val noteFormLink = remember(msg.text) {
                                            com.example.data.parseNoteFormShareMessage(msg.text)
                                        }
                                        val quizInviteLink = remember(msg.text) {
                                            com.example.data.parseQuizShareMessage(msg.text)
                                        }
                                        if (noteFormLink != null) {
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (isMine) PureWhite.copy(alpha = 0.16f) else LavenderAccent.copy(alpha = 0.14f),
                                                border = BorderStroke(1.dp, if (isMine) PureWhite.copy(alpha = 0.32f) else LavenderAccent.copy(alpha = 0.45f)),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onOpenNoteForm(noteFormLink.first) }
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = "📋 Private Notes Form",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isMine) LiteraryGold else LavenderAccent
                                                    )
                                                    Text(
                                                        text = noteFormLink.second,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isMine) PureWhite else MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Button(
                                                        onClick = { onOpenNoteForm(noteFormLink.first) },
                                                        modifier = Modifier.heightIn(min = 48.dp)
                                                    ) {
                                                        Text("Answer Form")
                                                    }
                                                }
                                            }
                                        } else if (quizInviteLink != null) {
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (isMine) PureWhite.copy(alpha = 0.16f) else EmeraldSuccess.copy(alpha = 0.14f),
                                                border = BorderStroke(1.dp, if (isMine) LiteraryGold.copy(alpha = 0.55f) else EmeraldSuccess.copy(alpha = 0.55f)),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onOpenQuizRoom(quizInviteLink.roomId) }
                                                    .testTag("messenger_quiz_invite_${quizInviteLink.roomId}")
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = "🏆 Pyramid 2D Quiz Race",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isMine) LiteraryGold else EmeraldSuccess
                                                    )
                                                    Text(
                                                        text = quizInviteLink.titleLine,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isMine) PureWhite else MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Button(
                                                        onClick = { onOpenQuizRoom(quizInviteLink.roomId) },
                                                        modifier = Modifier.heightIn(min = 48.dp)
                                                    ) {
                                                        Text("Play in Pyramid Connection")
                                                    }
                                                }
                                            }
                                        } else if (msg.text.isNotBlank() &&
                                            !(msg.messageType == "VOICE" && msg.text.startsWith("🎤 Voice note")) &&
                                            !(msg.messageType == "IMAGE" && msg.text == "📷 Sent a photo") &&
                                            !(msg.messageType == "VIDEO" && msg.text.startsWith("🎬 Sent a video")) &&
                                            !(msg.messageType == "DOCUMENT" && msg.text.startsWith("📎 "))
                                        ) {
                                            val mentionTint = if (isMine) LiteraryGold else LavenderAccent
                                            val styledMsg = remember(msg.text, mentionTint) {
                                                buildAnnotatedString {
                                                    val regex = Regex("""(?i)(@angel[\s_]*ai\b|@[A-Za-z0-9_]+)""")
                                                    var last = 0
                                                    regex.findAll(msg.text).forEach { m ->
                                                        append(msg.text.substring(last, m.range.first))
                                                        withStyle(SpanStyle(color = mentionTint, fontWeight = FontWeight.Bold)) {
                                                            append(m.value)
                                                        }
                                                        last = m.range.last + 1
                                                    }
                                                    if (last < msg.text.length) append(msg.text.substring(last))
                                                }
                                            }
                                            Text(
                                                text = styledMsg,
                                                color = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }

                                        val metaFooter = buildString {
                                            if (msgTime.isNotBlank()) append(msgTime)
                                            if (msg.edited) append(" • Edited")
                                            if (isMine && msg.id == latestOwnMsgId && seenAvatarUids.isEmpty()) {
                                                if (isSeenSingle || (isGroup && seenOthersCount > 0)) {
                                                    append(" • Seen")
                                                } else {
                                                    append(" • Sent")
                                                }
                                            }
                                        }
                                        if (metaFooter.isNotBlank()) {
                                            Text(
                                                text = metaFooter,
                                                color = if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f)
                                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    }
                                }

                                // Emoji Reactions pills + quick tap row
                                if (msg.reactions.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(top = 3.dp)
                                    ) {
                                        msg.reactions.forEach { (emoji, usersWhoReacted) ->
                                            if (usersWhoReacted.isNotEmpty()) {
                                                val mine = currentUserId in usersWhoReacted
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = if (mine) LavenderAccent.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant,
                                                    border = if (mine) BorderStroke(1.dp, LavenderAccent) else null,
                                                    modifier = Modifier.clickable { onToggleReaction(liveConv.id, msg, emoji) }
                                                ) {
                                                    Text(
                                                        text = "$emoji ${usersWhoReacted.size}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (isMine) {
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clickable(enabled = msg.senderId.isNotBlank()) { openSenderPreview() }
                                ) {
                                    WriterAvatar(
                                        displayName = senderDisplay,
                                        avatarKey = com.example.data.resolveLiveAvatarKey(senderProfile?.avatarKey, msg.senderAvatarKey),
                                        avatarData = com.example.data.resolveLiveAvatarData(
                                            hasLiveProfile = senderProfile != null,
                                            liveAvatarData = senderProfile?.avatarData,
                                            snapshotAvatarData = msg.senderAvatarData
                                        ),
                                        sizeDp = 28,
                                        isOnline = true
                                    )
                                }
                            }
                        }

                        // Seen avatars & group "Seen by X" indicator right below the latest message each member has seen
                        val groupSeenUids = if (isGroup) msg.readBy.filter { it != msg.senderId && it in liveConv.participantIds }.distinct() else emptyList()
                        val showGroupSeenBadge = isGroup && groupSeenUids.isNotEmpty() && (seenAvatarUids.isNotEmpty() || msg.id == messages.lastOrNull()?.id)
                        if (seenAvatarUids.isNotEmpty() || showGroupSeenBadge) {
                            Row(
                                modifier = Modifier
                                    .padding(
                                        top = 3.dp,
                                        start = if (isMine) 0.dp else 40.dp,
                                        end = if (isMine) 36.dp else 0.dp
                                    )
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { seenByDialogMsg = msg }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                                    .testTag("messenger_seen_row_${msg.id}"),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val displaySeenUids = if (isGroup) seenAvatarUids.ifEmpty { groupSeenUids } else seenAvatarUids
                                displaySeenUids.take(6).forEach { viewerUid ->
                                    val viewer = writersById[viewerUid]
                                    val viewerName = liveConv.memberDisplayName(viewerUid, writersById)
                                    Box(
                                        modifier = Modifier
                                            .border(1.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                            .clip(CircleShape)
                                    ) {
                                        WriterAvatar(
                                            displayName = viewerName,
                                            avatarKey = viewer?.avatarKey ?: "quill_navy",
                                            avatarData = viewer?.avatarData,
                                            sizeDp = 18,
                                            isOnline = false
                                        )
                                    }
                                }
                                if (displaySeenUids.size > 6) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "+${displaySeenUids.size - 6}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                if (isGroup && groupSeenUids.isNotEmpty()) {
                                    Text(
                                        text = "Seen by ${groupSeenUids.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (isBlocked) {
                Surface(color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (blockedByMe) "You blocked this conversation. Tap the menu above to unblock."
                        else "Messaging is currently disabled in this thread.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                mediaError?.let { err ->
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.weight(1f))
                            IconButton(onClick = { mediaError = null }) {
                                Icon(Icons.Default.Close, contentDescription = "Dismiss error", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                replyingTo?.let { rMsg ->
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Filled.Reply, null, tint = LavenderAccent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Replying to ${liveConv.memberDisplayName(rMsg.senderId, writersById, rMsg.senderName)}", style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
                                Text(rMsg.text, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            TextButton(onClick = { replyingTo = null }) { Text("Cancel") }
                        }
                    }
                }

                attachedPost?.let { post ->
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), shape = RoundedCornerShape(12.dp)) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Attaching: ${post.title.ifBlank { post.postType }}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            TextButton(onClick = { attachedPost = null }) { Text("Remove") }
                        }
                    }
                }

                pendingImageBase64?.let { photoB64 ->
                    val bmp = MediaUtils.rememberBase64Bitmap(photoB64)
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), shape = RoundedCornerShape(12.dp)) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (bmp != null) {
                                Image(bitmap = bmp.asImageBitmap(), contentDescription = "Pending picture", contentScale = ContentScale.Crop, modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)))
                            }
                            Text("Photo ready to send", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                            TextButton(onClick = { pendingImageBase64 = null }) { Text("Remove") }
                        }
                    }
                }

                pendingVideoUri?.let {
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), shape = RoundedCornerShape(12.dp)) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Videocam, null, tint = LavenderAccent)
                            Spacer(Modifier.width(8.dp))
                            Text("Video attached (${pendingVideoDurationSec.formatMmSs()})", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                            TextButton(onClick = { pendingVideoUri = null; pendingVideoThumbBase64 = null }) { Text("Remove") }
                        }
                    }
                }

                pendingDocument?.let { doc ->
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), shape = RoundedCornerShape(12.dp)) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AttachFile, null, tint = LavenderAccent)
                            Spacer(Modifier.width(8.dp))
                            Text("Document: ${doc.name} (${doc.sizeBytes / 1024} KB)", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            TextButton(onClick = { pendingDocument = null }) { Text("Remove") }
                        }
                    }
                }

                if (isProcessingMedia) {
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Preparing attachment...", style = MaterialTheme.typography.bodySmall)
                    }
                }

                if (isRecordingVoice) {
                    val recSeconds = recordingElapsedSec / 2L
                    Surface(
                        color = RosePoetry.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, RosePoetry.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.GraphicEq, contentDescription = null, tint = RosePoetry)
                                Spacer(Modifier.width(8.dp))
                                Text("Recording Voice • ${recSeconds.formatMmSs()} / 00:45", style = MaterialTheme.typography.labelLarge, color = RosePoetry)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TextButton(onClick = { voiceRecorder.release(); isRecordingVoice = false }) { Text("Cancel") }
                                Button(
                                    onClick = {
                                        isRecordingVoice = false
                                        scope.launch {
                                            val encoded = voiceRecorder.stopAndEncodeAsync()
                                            if (encoded != null) {
                                                pendingVoiceBase64 = encoded.first
                                                pendingVoiceDurationSec = encoded.second
                                            }
                                        }
                                    },
                                    modifier = Modifier.testTag("messenger_stop_voice_button")
                                ) {
                                    Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Review")
                                }
                            }
                        }
                    }
                }

                pendingVoiceBase64?.let { voiceB64 ->
                    val isPreviewPlaying = playingAudioId == "draft_preview"
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            val started = voicePlayer.playOrPauseAsync(context, "draft_preview", voiceB64, { playingAudioId = null; playingProgress = 0f }, { err -> mediaError = err })
                                            playingAudioId = if (started) "draft_preview" else null
                                        }
                                    }
                                ) {
                                    Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(LavenderAccent), contentAlignment = Alignment.Center) {
                                        Icon(if (isPreviewPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = "Preview voice message", tint = PureWhite)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Voice Note Ready (${pendingVoiceDurationSec.formatMmSs()})", style = MaterialTheme.typography.labelLarge)
                                    LinearProgressIndicator(progress = { if (isPreviewPlaying) playingProgress else 0f }, modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(4.dp)))
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        voicePlayer.stop()
                                        playingAudioId = null
                                        pendingVoiceBase64 = null
                                        val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                        if (hasMic) startRecordingAction() else audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    },
                                    modifier = Modifier.weight(1f).testTag("messenger_fix_voice_button")
                                ) {
                                    Icon(Icons.Default.Refresh, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Fix Voice")
                                }
                                TextButton(onClick = { voicePlayer.stop(); playingAudioId = null; pendingVoiceBase64 = null }) { Text("Discard") }
                                Button(
                                    onClick = {
                                        voicePlayer.stop()
                                        playingAudioId = null
                                        onSendMessage(
                                            liveConv, draft, null, "VOICE", null, voiceB64, pendingVoiceDurationSec,
                                            null, null, null, null, null, replyingTo, mentionedUsers.toList()
                                        )
                                        pendingVoiceBase64 = null
                                        draft = ""
                                        replyingTo = null
                                        mentionedUsers.clear()
                                    },
                                    modifier = Modifier.testTag("messenger_send_voice_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Send")
                                }
                            }
                        }
                    }
                }

                // Attachment & Group Tools Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { showSharePoemPicker = true }) {
                        Icon(Icons.Default.AutoStories, contentDescription = "Share poem", tint = LavenderAccent)
                    }
                    IconButton(
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.testTag("messenger_photo_button")
                    ) {
                        Icon(Icons.Default.Image, contentDescription = "Send picture", tint = LavenderAccent)
                    }
                    IconButton(
                        onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                        modifier = Modifier.testTag("messenger_video_button")
                    ) {
                        Icon(Icons.Default.Videocam, contentDescription = "Send video", tint = LavenderAccent)
                    }
                    IconButton(
                        onClick = { documentPicker.launch(arrayOf("*/*")) },
                        modifier = Modifier.testTag("messenger_document_button")
                    ) {
                        Icon(Icons.Default.AttachFile, contentDescription = "Send document", tint = LavenderAccent)
                    }
                    IconButton(
                        onClick = {
                            if (isRecordingVoice) {
                                isRecordingVoice = false
                                scope.launch {
                                    val encoded = voiceRecorder.stopAndEncodeAsync()
                                    if (encoded != null) {
                                        pendingVoiceBase64 = encoded.first
                                        pendingVoiceDurationSec = encoded.second
                                    }
                                }
                            } else {
                                val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                if (hasMic) startRecordingAction() else audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        modifier = Modifier.testTag("messenger_voice_button")
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = "Record voice", tint = if (isRecordingVoice) RosePoetry else LavenderAccent)
                    }
                    if (isGroup) {
                        IconButton(onClick = { showVoicePoetryRecorder = true }) {
                            Icon(Icons.Default.GraphicEq, contentDescription = "Record Voice Poetry", tint = LiteraryGold)
                        }
                        IconButton(onClick = { showCreatePoll = true }) {
                            Icon(Icons.Default.HowToVote, contentDescription = "Create group poll", tint = LavenderAccent)
                        }
                        IconButton(onClick = { showMentionPicker = true }) {
                            Icon(Icons.Default.AlternateEmail, contentDescription = "Mention member", tint = LavenderAccent)
                        }
                    }
                }

                // ANGEL AI typing status inside group chat when tagged with @Angel AI
                if (isGroup && angelAiGroupTypingConvId == liveConv.id) {
                    Surface(
                        color = LavenderAccent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            com.example.ui.components.AngelAiMascotAvatar(
                                sizeDp = 20,
                                showHaloRing = false,
                                contentDescription = ANGEL_AI_DISPLAY_NAME
                            )
                            Text(
                                text = "ANGEL AI is replying...",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = LavenderAccent
                            )
                        }
                    }
                }

                // Inline @ Mention Autocomplete Popup in Group Chats (@Angel AI + Friends)
                val activeMentionMatch = remember(draft, isGroup) {
                    if (!isGroup) null
                    else Regex("""(?:^|\s)@([A-Za-z0-9_ ]*)$""").find(draft)
                }
                if (isGroup && activeMentionMatch != null) {
                    val query = activeMentionMatch.groupValues[1].trim().lowercase()
                    val showAngelOption = query.isEmpty() ||
                        "angel ai".contains(query) ||
                        "angelai".contains(query) ||
                        query.startsWith("an") ||
                        query == "ai"
                    val matchingMembers = remember(liveConv.participantIds, writersById, currentUserId, query) {
                        liveConv.participantIds
                            .filter { it != currentUserId }
                            .distinct()
                            .map { uid ->
                                val w = writersById[uid] ?: UserProfile(
                                    userId = uid,
                                    displayName = liveConv.participantNames[uid] ?: "Writer",
                                    username = "writer"
                                )
                                val shortName = liveConv.memberDisplayName(uid, writersById, w.displayName)
                                w to shortName
                            }
                            .filter { (w, shortName) ->
                                query.isEmpty() ||
                                    shortName.lowercase().contains(query) ||
                                    w.displayName.lowercase().contains(query) ||
                                    w.username.lowercase().contains(query)
                            }
                            .take(5)
                    }
                    if (showAngelOption || matchingMembers.isNotEmpty()) {
                        val replaceTrailingMention: (String) -> Unit = { insertion ->
                            val startIdx = activeMentionMatch.value.indexOf('@')
                                .let { if (it >= 0) activeMentionMatch.range.first + it else draft.length }
                            draft = draft.substring(0, startIdx) + insertion
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            tonalElevation = 6.dp,
                            shadowElevation = 4.dp,
                            border = BorderStroke(1.dp, LavenderAccent.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                .testTag("group_mention_popup")
                        ) {
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                if (showAngelOption) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .clickable { replaceTrailingMention("@Angel AI ") }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                            .testTag("group_mention_angel_ai"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        com.example.ui.components.AngelAiMascotAvatar(
                                            sizeDp = 34,
                                            showHaloRing = false,
                                            contentDescription = ANGEL_AI_DISPLAY_NAME
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text("@Angel AI", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                Surface(shape = RoundedCornerShape(6.dp), color = LavenderAccent.copy(alpha = 0.22f)) {
                                                    Text(
                                                        "AI",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = LavenderAccent,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                "Tag for help inside this group chat",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                matchingMembers.forEach { (w, shortName) ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .clickable {
                                                replaceTrailingMention("@${w.username} ")
                                                if (mentionedUsers.none { it.userId == w.userId }) mentionedUsers.add(w)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        WriterAvatar(
                                            displayName = shortName,
                                            avatarKey = w.avatarKey,
                                            avatarData = w.avatarData,
                                            sizeDp = 32,
                                            isOnline = w.isCurrentlyOnline()
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(shortName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("@${w.username}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Compose Input Row
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = {
                            Text(
                                if (isGroup) "Message or type @Angel AI / @friend..."
                                else "Message $threadTitle..."
                            )
                        },
                        modifier = Modifier.weight(1f).testTag("messenger_draft_input"),
                        maxLines = 3
                    )
                    Spacer(Modifier.width(6.dp))
                    IconButton(
                        onClick = {
                            val hasPhoto = pendingImageBase64 != null
                            val hasVideo = pendingVideoUri != null
                            val hasDoc = pendingDocument != null
                            if (hasPhoto || hasVideo || hasDoc || draft.trim().isNotEmpty() || attachedPost != null) {
                                val mType = when {
                                    hasVideo -> "VIDEO"
                                    hasPhoto -> "IMAGE"
                                    hasDoc -> "DOCUMENT"
                                    else -> "TEXT"
                                }
                                onSendMessage(
                                    liveConv,
                                    draft,
                                    attachedPost,
                                    mType,
                                    pendingImageBase64 ?: pendingVideoThumbBase64,
                                    null,
                                    pendingVideoDurationSec,
                                    pendingVideoUri,
                                    pendingDocument?.name,
                                    pendingDocument?.mimeType,
                                    pendingDocument?.base64Data,
                                    null,
                                    replyingTo,
                                    mentionedUsers.toList()
                                )
                                draft = ""
                                attachedPost = null
                                pendingImageBase64 = null
                                pendingVideoThumbBase64 = null
                                pendingVideoUri = null
                                pendingVideoDurationSec = 0L
                                pendingDocument = null
                                replyingTo = null
                                mentionedUsers.clear()
                            }
                        },
                        modifier = Modifier.testTag("messenger_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                    }
                }
            }
        }

        // Message Actions Bottom Dialog (React, Reply, Pin, Message->Poem, Edit, Unsend)
        activeActionMessage?.let { target ->
            val isMine = target.senderId == currentUserId
            val isLatest = messages.lastOrNull()?.id == target.id
            AlertDialog(
                onDismissRequest = { activeActionMessage = null },
                title = { Text("Message Options") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(target.text, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MESSAGE_REACTION_EMOJIS.forEach { emoji ->
                                OutlinedButton(
                                    onClick = {
                                        onToggleReaction(liveConv.id, target, emoji)
                                        activeActionMessage = null
                                    }
                                ) { Text(emoji) }
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { replyingTo = target; activeActionMessage = null }) { Text("Reply") }
                            OutlinedButton(onClick = { onTogglePinMessage(liveConv, target); activeActionMessage = null }) {
                                Text(if (target.pinned) "Unpin" else "Pin")
                            }
                            if (target.messageType == "TEXT" || target.text.isNotBlank()) {
                                OutlinedButton(onClick = { onRequestMessageToPoem(liveConv, target); activeActionMessage = null }) {
                                    Text("Message → Poem")
                                }
                            }
                            if (isMine && target.messageType != "VOICE" && target.messageType != "VOICE_POETRY") {
                                OutlinedButton(onClick = { editingMessagePair = target to isLatest; activeActionMessage = null }) {
                                    Text("Edit")
                                }
                            }
                            if (isMine) {
                                OutlinedButton(onClick = { onDeleteMessage(liveConv.id, target.id, isLatest); activeActionMessage = null }) {
                                    Text("Unsend", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { activeActionMessage = null }) { Text("Close") } }
            )
        }

        if (showMentionPicker && isGroup) {
            AlertDialog(
                onDismissRequest = { showMentionPicker = false },
                title = { Text("Mention in Group Chat") },
                text = {
                    LazyColumn(modifier = Modifier.heightIn(max = 280.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        item(key = "m_angel_ai") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(LavenderAccent.copy(alpha = 0.12f))
                                    .clickable {
                                        draft = if (draft.isBlank()) "@Angel AI " else "$draft @Angel AI "
                                        showMentionPicker = false
                                    }
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                com.example.ui.components.AngelAiMascotAvatar(
                                    sizeDp = 32,
                                    showHaloRing = false,
                                    contentDescription = ANGEL_AI_DISPLAY_NAME
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("@Angel AI", fontWeight = FontWeight.Bold)
                                    Text("Ask for help in this group", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        items(liveConv.participantIds.filter { it != currentUserId }.distinct(), key = { "m_$it" }) { uid ->
                            val w = writersById[uid] ?: UserProfile(userId = uid, displayName = liveConv.participantNames[uid] ?: "Writer", username = "writer")
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    draft = if (draft.isBlank()) "@${w.username} " else "$draft @${w.username} "
                                    if (mentionedUsers.none { it.userId == w.userId }) mentionedUsers.add(w)
                                    showMentionPicker = false
                                }.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val shortName = liveConv.memberDisplayName(uid, writersById, w.displayName)
                                WriterAvatar(displayName = shortName, avatarKey = w.avatarKey, avatarData = w.avatarData, sizeDp = 32)
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(shortName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("@${w.username}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { showMentionPicker = false }) { Text("Close") } }
            )
        }

        if (showGroupInfo && isGroup) {
            GroupInfoDialog(
                conversation = liveConv,
                currentUserId = currentUserId,
                writers = writers,
                writersById = writersById,
                onDismiss = { showGroupInfo = false },
                onUpdateGroupDetails = { name, desc, ann, avatar -> onUpdateGroupDetails(liveConv, name, desc, ann, avatar) },
                onUpdateGroupAvatar = { avatar -> onUpdateGroupAvatar(liveConv, avatar) },
                onUpdateMemberNickname = { targetUid, nickname -> onUpdateMemberNickname(liveConv, targetUid, nickname) },
                onAddMember = { m -> onAddMemberToGroup(liveConv, m) },
                onRemoveMember = { uid -> onRemoveMemberFromGroup(liveConv, uid) },
                onSetMemberRole = { uid, role -> onSetGroupMemberRole(liveConv, uid, role) },
                onToggleMute = { onToggleMuteConversation(liveConv) },
                onReportGroup = { showGroupInfo = false; onReportGroup(liveConv) },
                onLeaveGroup = { showGroupInfo = false; onLeaveGroup(liveConv) },
                onCopyFeedback = onCopyFeedback
            )
        }

        if (showNicknamesDialog) {
            ChatNicknamesDialog(
                conversation = liveConv,
                currentUserId = currentUserId,
                writersById = writersById,
                onSaveNickname = { targetUid, nickname -> onUpdateMemberNickname(liveConv, targetUid, nickname) },
                onDismiss = { showNicknamesDialog = false }
            )
        }

        if (showMediaGallery) {
            GroupMediaGalleryDialog(
                messages = messages,
                onInspectImage = { fullscreenImageBase64 = it },
                onSaveDocument = { m ->
                    m.documentData?.let { b64 ->
                        scope.launch {
                            MediaUtils.saveDocumentToDownloads(context, m.documentName ?: "doc", m.documentMimeType ?: "*/*", b64)
                        }
                    }
                },
                onDismiss = { showMediaGallery = false }
            )
        }

        if (showCreatePoll && isGroup) {
            CreatePollDialog(
                onDismiss = { showCreatePoll = false },
                onCreatePoll = { q, opts, multi, anon, hours ->
                    onCreateGroupPoll(liveConv.id, q, opts, multi, anon, hours)
                    showCreatePoll = false
                }
            )
        }

        if (showCreativeHub && isGroup) {
            GroupCreativeHubDialog(
                conversation = liveConv,
                currentUserId = currentUserId,
                collabPoems = collabPoems,
                dailyQuestions = dailyQuestions,
                readingRoomItems = readingRoomItems,
                groupEvents = groupEvents,
                poemRequests = poemRequests,
                shareablePosts = shareablePosts,
                shareableBooks = shareableBooks,
                onStartCollabPoem = { t, th, st -> onStartCollabPoem(liveConv.id, t, th, st) },
                onAddStanza = onAddStanza,
                onPostDailyQuestion = { q -> onPostDailyQuestion(liveConv.id, q) },
                onAnswerDailyQuestion = onAnswerDailyQuestion,
                onShareToReadingRoom = { itemType, refId, title, authorName, excerpt ->
                    onShareToReadingRoom(liveConv.id, itemType, refId, title, authorName, excerpt)
                },
                onCreateGroupEvent = { t, d, et, w -> onCreateGroupEvent(liveConv, t, d, et, w) },
                onToggleEventRsvp = onToggleEventRsvp,
                onRespondPoemRequest = onRespondPoemRequest,
                onOpenPoemDraftFromMessage = onOpenPoemDraftFromMessage,
                onDismiss = { showCreativeHub = false }
            )
        }

        if (showVoicePoetryRecorder && isGroup) {
            VoicePoetryRecorderDialog(
                onDismiss = { showVoicePoetryRecorder = false },
                onSendVoicePoetry = { vTitle, audioB64, durSec ->
                    onSendMessage(
                        liveConv,
                        "🎙️ Voice Poetry: $vTitle",
                        null,
                        "VOICE_POETRY",
                        null,
                        audioB64,
                        durSec,
                        null, null, null, null, vTitle, replyingTo, mentionedUsers.toList()
                    )
                    showVoicePoetryRecorder = false
                    replyingTo = null
                }
            )
        }

        editingMessagePair?.let { (targetMsg, isLatest) ->
            var editedText by remember(targetMsg.id) { mutableStateOf(targetMsg.text) }
            AlertDialog(
                onDismissRequest = { editingMessagePair = null },
                title = { Text("Edit Message") },
                text = {
                    OutlinedTextField(
                        value = editedText,
                        onValueChange = { editedText = it },
                        label = { Text("Message text") },
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth().testTag("messenger_edit_input")
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { onEditMessage(liveConv.id, targetMsg.id, editedText.trim(), isLatest); editingMessagePair = null },
                        enabled = editedText.trim().isNotEmpty(),
                        modifier = Modifier.testTag("messenger_save_edit_button")
                    ) { Text("Save Change") }
                },
                dismissButton = { TextButton(onClick = { editingMessagePair = null }) { Text("Cancel") } }
            )
        }

        previewTextDoc?.let { (docTitle, docBody) ->
            AlertDialog(
                onDismissRequest = { previewTextDoc = null },
                title = { Text(docTitle) },
                text = { Text(docBody, style = MaterialTheme.typography.bodySmall) },
                confirmButton = { TextButton(onClick = { previewTextDoc = null }) { Text("Close") } }
            )
        }

        seenByDialogMsg?.let { targetMsg ->
            val seenMembers = remember(targetMsg.readBy, targetMsg.senderId, liveConv.participantIds) {
                if (isGroup) {
                    liveConv.participantIds.filter { it != targetMsg.senderId && it in targetMsg.readBy }.distinct()
                } else {
                    targetMsg.readBy.filter { it != targetMsg.senderId }.distinct()
                }
            }
            val unseenMembers = remember(seenMembers, targetMsg.senderId, liveConv.participantIds, isGroup) {
                if (isGroup) {
                    liveConv.participantIds.filter { it != targetMsg.senderId && it !in seenMembers }.distinct()
                } else {
                    emptyList()
                }
            }
            AlertDialog(
                onDismissRequest = { seenByDialogMsg = null },
                title = { Text(if (isGroup) "Seen by (${seenMembers.size}/${(liveConv.participantIds.size - 1).coerceAtLeast(seenMembers.size)})" else "Seen Status") },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Seen (${seenMembers.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldSuccess,
                            fontWeight = FontWeight.Bold
                        )
                        if (seenMembers.isEmpty()) {
                            Text("No one has seen this message yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            seenMembers.forEach { memberUid ->
                                val memberProfile = writersById[memberUid]
                                val memberName = liveConv.memberDisplayName(memberUid, writersById)
                                val memberOnline = memberUid in onlineWriterIds || (memberProfile?.isCurrentlyOnline() == true)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            seenByDialogMsg = null
                                            profilePreviewUser = memberProfile ?: UserProfile(
                                                userId = memberUid,
                                                displayName = memberName,
                                                username = "writer"
                                            )
                                        }
                                        .padding(vertical = 4.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    WriterAvatar(
                                        displayName = memberName,
                                        avatarKey = memberProfile?.avatarKey ?: "quill_navy",
                                        avatarData = memberProfile?.avatarData,
                                        sizeDp = 34,
                                        isOnline = memberOnline
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(memberName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(if (memberOnline) "Online now" else "Seen", style = MaterialTheme.typography.labelSmall, color = if (memberOnline) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Icon(Icons.Default.Check, contentDescription = "Seen", tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        if (isGroup && unseenMembers.isNotEmpty()) {
                            HorizontalDivider()
                            Text(
                                text = "Not seen yet (${unseenMembers.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                            unseenMembers.forEach { memberUid ->
                                val memberProfile = writersById[memberUid]
                                val memberName = liveConv.memberDisplayName(memberUid, writersById)
                                val memberOnline = memberUid in onlineWriterIds || (memberProfile?.isCurrentlyOnline() == true)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            seenByDialogMsg = null
                                            profilePreviewUser = memberProfile ?: UserProfile(
                                                userId = memberUid,
                                                displayName = memberName,
                                                username = "writer"
                                            )
                                        }
                                        .padding(vertical = 4.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    WriterAvatar(
                                        displayName = memberName,
                                        avatarKey = memberProfile?.avatarKey ?: "quill_navy",
                                        avatarData = memberProfile?.avatarData,
                                        sizeDp = 34,
                                        isOnline = memberOnline
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(memberName, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(if (memberOnline) "Online now" else "Offline", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { seenByDialogMsg = null }) { Text("Close") }
                }
            )
        }

        fullscreenImageBase64?.let { b64 ->
            val fullBmp = MediaUtils.rememberBase64Bitmap(b64)
            BackHandler { fullscreenImageBase64 = null }
            Surface(modifier = Modifier.fillMaxSize(), color = DeepNavy.copy(alpha = 0.96f)) {
                Box(modifier = Modifier.fillMaxSize().clickable { fullscreenImageBase64 = null }, contentAlignment = Alignment.Center) {
                    if (fullBmp != null) {
                        Image(bitmap = fullBmp.asImageBitmap(), contentDescription = "Full photo", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(16.dp))
                    }
                    IconButton(onClick = { fullscreenImageBase64 = null }, modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close photo", tint = PureWhite)
                    }
                }
            }
        }

        if (showSharePoemPicker) {
            AlertDialog(
                onDismissRequest = { showSharePoemPicker = false },
                title = { Text("Share a Literary Piece") },
                text = {
                    if (shareablePosts.isEmpty()) Text("No poems or posts available yet.")
                    else LazyColumn(modifier = Modifier.heightIn(max = 320.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(shareablePosts.take(15), key = { it.id }) { post ->
                            Card(modifier = Modifier.fillMaxWidth().clickable { attachedPost = post; showSharePoemPicker = false }, shape = RoundedCornerShape(12.dp)) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(post.title.ifBlank { post.postType }, style = MaterialTheme.typography.titleSmall)
                                    Text(post.body, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { showSharePoemPicker = false }) { Text("Close") } }
            )
        }

        previewSharedMsg?.let { shared ->
            val fullPost = shareablePosts.firstOrNull { it.id == shared.sharedPostId }
            AlertDialog(
                onDismissRequest = { previewSharedMsg = null },
                title = { Text(fullPost?.title?.ifBlank { fullPost.postType } ?: (shared.sharedPostTitle ?: "Shared Verse")) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        fullPost?.let { Text("By ${it.authorName} • ${it.category}", style = MaterialTheme.typography.labelSmall, color = LavenderAccent) }
                        Text(fullPost?.body ?: shared.sharedPostExcerpt.orEmpty(), style = MaterialTheme.typography.bodyMedium)
                    }
                },
                confirmButton = { TextButton(onClick = { previewSharedMsg = null }) { Text("Close") } }
            )
        }

        previewVideoMsg?.let { videoMsg ->
            val canPlayLocalVideo = remember(videoMsg.id, videoMsg.mediaUri) {
                MediaUtils.isVideoUriPlayable(context, videoMsg.mediaUri)
            }
            var videoPlaybackFailed by remember(videoMsg.id) { mutableStateOf(false) }
            val thumbBitmap = MediaUtils.rememberBase64Bitmap(videoMsg.mediaData)
            AlertDialog(
                onDismissRequest = { previewVideoMsg = null },
                title = { Text("Video Clip • ${videoMsg.audioDurationSec.formatMmSs()}") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(DeepNavy),
                            contentAlignment = Alignment.Center
                        ) {
                            if (thumbBitmap != null) {
                                Image(
                                    bitmap = thumbBitmap.asImageBitmap(),
                                    contentDescription = "Video thumbnail",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            if (canPlayLocalVideo && !videoPlaybackFailed && !videoMsg.mediaUri.isNullOrBlank()) {
                                var videoRef by remember(videoMsg.id) { mutableStateOf<VideoView?>(null) }
                                DisposableEffect(videoMsg.id) {
                                    onDispose {
                                        runCatching { videoRef?.stopPlayback() }
                                        com.example.util.AngelrynAudioCoordinator.releaseMediaFocus(context, "msg_video_${videoMsg.id}")
                                    }
                                }
                                AndroidView(
                                    factory = { ctx ->
                                        VideoView(ctx).apply {
                                            setVideoURI(Uri.parse(videoMsg.mediaUri))
                                            setOnErrorListener { _, _, _ ->
                                                videoPlaybackFailed = true
                                                true
                                            }
                                            setOnPreparedListener { mp ->
                                                mp.isLooping = true
                                                mp.setVolume(1.0f, 1.0f)
                                                com.example.util.AngelrynAudioCoordinator.requestMediaFocus(ctx, "msg_video_${videoMsg.id}") {
                                                    runCatching { mp.pause() }
                                                }
                                                start()
                                            }
                                            videoRef = this
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        if (!canPlayLocalVideo || videoPlaybackFailed) {
                            Text(
                                text = "Preview thumbnail shown — the original full-resolution clip is stored on the sender's device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { previewVideoMsg = null }) { Text("Close") } }
            )
        }

        profilePreviewUser?.let { preview ->
            val previewOnline = preview.userId in onlineWriterIds || preview.isCurrentlyOnline()
            val previewBadge = preview.badgeTier()
            AlertDialog(
                onDismissRequest = { profilePreviewUser = null },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        WriterAvatar(
                            displayName = preview.displayName,
                            avatarKey = preview.avatarKey,
                            avatarData = preview.avatarData,
                            sizeDp = 50,
                            isOnline = previewOnline
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = preview.displayName.ifBlank { "ANGELRYN Writer" },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (previewBadge != com.example.data.VerifiedBadgeTier.NONE) {
                                    VerifiedBadgeIcon(tier = previewBadge, sizeDp = 15)
                                }
                            }
                            if (preview.username.isNotBlank()) {
                                Text("@${preview.username}", style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
                            }
                            Text(
                                text = if (previewOnline) "Active now" else preview.lastSeenLabel(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (previewOnline) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (preview.nickname.isNotBlank()) {
                            Text("Nickname: ${preview.nickname}", style = MaterialTheme.typography.labelMedium, color = LiteraryGold)
                        }
                        Text(
                            text = preview.bio.ifBlank { "Poet and storyteller on ANGELRYN." },
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Favorite Genre: ${preview.favoriteCategory.ifBlank { "Filipino Poetry" }}", style = MaterialTheme.typography.labelMedium)
                                if (preview.location.isNotBlank()) {
                                    Text("Location: ${preview.location}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    text = "${preview.followersCount} Followers • ${preview.poemsCount} Poems • ${preview.booksCount} Books",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LavenderAccent
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val targetUid = preview.userId
                            profilePreviewUser = null
                            if (targetUid.isNotBlank()) onAuthorClick(targetUid)
                        },
                        modifier = Modifier.testTag("messenger_view_full_profile_button")
                    ) {
                        Text("VIEW FULL PROFILE")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { profilePreviewUser = null }) { Text("Close") }
                }
            )
        }
        return
    }

    // --- MESSENGER INBOX & GROUP HUB ---
    val activePeople = remember(onlineWriters, writers, friendIds, currentUserId) {
        val base = (onlineWriters + writers.filter { it.userId in friendIds })
            .distinctBy { it.userId }
            .filter { it.userId != currentUserId }
        base.sortedWith(
            compareByDescending<UserProfile> { it.userId in friendIds }
                .thenByDescending { it.isCurrentlyOnline() }
        )
    }

    val q = inboxSearch.trim().lowercase()
    val unreadConvCount = remember(conversationsList, currentUserId, angelAiMeta, isAngelAiHiddenFromInbox) {
        val convUnread = conversationsList.count { currentUserId in it.unreadBy && currentUserId !in it.archivedBy }
        val aiUnread = if (angelAiMeta?.hasUnread == true && !isAngelAiHiddenFromInbox) 1 else 0
        convUnread + aiUnread
    }
    val filteredConvs = remember(conversationsList, q, writersById, currentUserId, inboxFilter) {
        conversationsList.filter { conv ->
            val archived = currentUserId in conv.archivedBy
            val pinned = currentUserId in conv.pinnedBy
            val unread = currentUserId in conv.unreadBy
            val matchesFilter = when (inboxFilter) {
                "Unread" -> unread && !archived
                "Archived" -> archived
                "Pinned" -> pinned && !archived
                "Groups" -> conv.isGroup() && !archived
                else -> !archived
            }
            val title = conv.displayTitle(currentUserId, writersById).lowercase()
            val matchesQ = q.isEmpty() || title.contains(q) || conv.lastMessageText.lowercase().contains(q)
            matchesFilter && matchesQ
        }.sortedWith(
            compareByDescending<Conversation> { currentUserId in it.pinnedBy }
                .thenByDescending { currentUserId in it.unreadBy }
                .thenByDescending { it.updatedAt?.seconds ?: 0L }
        )
    }

    val showAngelAiInInbox = remember(inboxFilter, q, angelAiMeta, isAngelAiHiddenFromInbox) {
        val matchesTab = inboxFilter == "All" || inboxFilter == "Pinned" || (inboxFilter == "Unread" && angelAiMeta?.hasUnread == true)
        val explicitSearch = q.isNotEmpty() && (
            ANGEL_AI_DISPLAY_NAME.lowercase().contains(q) ||
                "angel".contains(q) ||
                q == "ai"
            )
        val matchesSearch = q.isEmpty() ||
            explicitSearch ||
            angelAiMeta?.lastMessagePreview?.lowercase()?.contains(q) == true
        matchesTab && matchesSearch && (!isAngelAiHiddenFromInbox || explicitSearch)
    }

    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Chat Sya Ohh", style = MaterialTheme.typography.headlineMedium)
                    if (unreadConvCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = LavenderAccent,
                            modifier = Modifier.testTag("messenger_total_unread_badge")
                        ) {
                            Text(
                                text = "$unreadConvCount unread",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { showNewChatPicker = true },
                        modifier = Modifier.testTag("messenger_new_chat_button")
                    ) {
                        Icon(Icons.Default.PersonAdd, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Chat")
                    }
                    Button(
                        onClick = { showCreateGroupDialog = true },
                        modifier = Modifier.testTag("messenger_new_group_button")
                    ) {
                        Icon(Icons.Default.GroupAdd, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Group")
                    }
                    OutlinedButton(
                        onClick = { showJoinGroupDialog = true },
                        modifier = Modifier.testTag("messenger_join_code_button")
                    ) {
                        Icon(Icons.Default.Link, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Join Code")
                    }
                    OutlinedButton(onClick = onOpenFriendsHub) {
                        Text("Friends")
                    }
                }
            }
        }

        if (activePeople.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Active Friends & Writers", style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(activePeople.take(14), key = { "msg_act_${it.userId}" }) { person ->
                            val isOnline = person.userId in onlineWriterIds || person.isCurrentlyOnline()
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.width(72.dp).clickable { onStartChatWith(person) }
                            ) {
                                Box(modifier = if (isOnline) Modifier.border(2.dp, EmeraldSuccess, CircleShape).padding(3.dp) else Modifier) {
                                    WriterAvatar(displayName = person.displayName, avatarKey = person.avatarKey, avatarData = person.avatarData, sizeDp = 48, isOnline = isOnline)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(person.displayName.substringBefore(" "), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        if (featuredGroups.isNotEmpty()) {
            item {
                Text("Featured Community Circles", style = MaterialTheme.typography.titleSmall, color = LiteraryGold, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(featuredGroups, key = { "fg_${it.id}" }) { fg ->
                        val isMember = currentUserId in fg.participantIds
                        Card(
                            modifier = Modifier.width(220.dp),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, LiteraryGold.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(fg.groupName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${fg.participantIds.size} members • Featured", style = MaterialTheme.typography.labelSmall, color = LiteraryGold)
                                if (fg.groupDescription.isNotBlank()) {
                                    Text(fg.groupDescription, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                Button(
                                    onClick = { if (isMember) onSelectConversation(fg) else onJoinFeaturedGroup(fg) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(if (isMember) "Open Circle" else "Join Group")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = inboxSearch,
                onValueChange = { inboxSearch = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search conversations") },
                placeholder = { Text("Search private chats, groups, or messages...") },
                singleLine = true,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("All", "Unread", "Groups", "Pinned", "Archived").forEach { f ->
                    val label = if (f == "Unread" && unreadConvCount > 0) "Unread ($unreadConvCount)" else f
                    FilterChip(
                        selected = inboxFilter == f,
                        onClick = { inboxFilter = f },
                        label = { Text(label) },
                        modifier = Modifier.testTag("messenger_filter_${f.lowercase()}")
                    )
                }
            }
        }

        when (conversationsState) {
            is UiState.Loading -> {
                if (showAngelAiInInbox) {
                    item(key = "builtin_angel_ai_contact_loading") {
                        AngelAiInboxCard(
                            meta = angelAiMeta,
                            config = angelAiConfig,
                            isTyping = isAngelAiGenerating,
                            onClick = onOpenAngelAi,
                            onRemoveFromInbox = onHideAngelAiFromInbox
                        )
                    }
                }
                item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                }
            }
            is UiState.Error -> {
                if (showAngelAiInInbox) {
                    item(key = "builtin_angel_ai_contact_error") {
                        AngelAiInboxCard(
                            meta = angelAiMeta,
                            config = angelAiConfig,
                            isTyping = isAngelAiGenerating,
                            onClick = onOpenAngelAi,
                            onRemoveFromInbox = onHideAngelAiFromInbox
                        )
                    }
                }
                item {
                    ErrorLiteraryCard(
                        message = conversationsState.message,
                        onRetry = onRetry
                    )
                }
            }
            is UiState.Success -> {
                if (showAngelAiInInbox) {
                    item(key = "builtin_angel_ai_contact") {
                        AngelAiInboxCard(
                            meta = angelAiMeta,
                            config = angelAiConfig,
                            isTyping = isAngelAiGenerating,
                            onClick = onOpenAngelAi,
                            onRemoveFromInbox = onHideAngelAiFromInbox
                        )
                    }
                }
                if (filteredConvs.isEmpty() && !showAngelAiInInbox) {
                    item {
                        EmptyLiteraryState(
                            title = if (inboxFilter == "All" && inboxSearch.isBlank()) "Chat Sya Ohh is Ready" else "No Matching Chats",
                            subtitle = "Start a private chat, create a writing group, or join a featured poetry circle.",
                            actionLabel = "Start Chat",
                            onAction = { showNewChatPicker = true }
                        )
                    }
                } else {
                    items(filteredConvs, key = { it.id }) { conv ->
                        val isGroup = conv.isGroup()
                        val otherUid = if (isGroup) "" else conv.participantIds.firstOrNull { it != currentUserId }.orEmpty()
                        val otherWriter = if (otherUid.isNotBlank()) writersById[otherUid] ?: writers.firstOrNull { it.userId == otherUid } else null
                        val title = conv.displayTitle(currentUserId, writersById)
                        val isOtherOnline = !isGroup && (otherUid in onlineWriterIds || (otherWriter?.isCurrentlyOnline() == true))
                        val isUnread = currentUserId in conv.unreadBy
                        val isPinned = currentUserId in conv.pinnedBy
                        val isMuted = currentUserId in conv.mutedBy
                        val isTyping = conv.typingBy.any { it != currentUserId }
                        val timeText = conv.updatedAt.relativeTimeLabel()

                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { onSelectConversation(conv) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isUnread) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(1.dp, if (isUnread) LavenderAccent.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                        ) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (isGroup) {
                                    val gBmp = MediaUtils.rememberBase64Bitmap(conv.groupAvatarData)
                                    Box(
                                        modifier = Modifier.size(46.dp).clip(CircleShape).background(LavenderAccent.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (gBmp != null) {
                                            Image(bitmap = gBmp.asImageBitmap(), contentDescription = title, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
                                        } else {
                                            Icon(Icons.Default.Group, contentDescription = title, tint = LavenderAccent)
                                        }
                                    }
                                } else {
                                    WriterAvatar(displayName = title, avatarKey = otherWriter?.avatarKey ?: "quill_navy", avatarData = otherWriter?.avatarData, sizeDp = 46, isOnline = isOtherOnline)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                            if (isPinned) {
                                                Icon(Icons.Default.PushPin, contentDescription = "Pinned", tint = LiteraryGold, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(4.dp))
                                            }
                                            if (isMuted) {
                                                Icon(Icons.Default.NotificationsOff, contentDescription = "Muted", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(4.dp))
                                            }
                                            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = if (isUnread) FontWeight.Bold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Text(
                                            text = if (isOtherOnline) "Active now" else timeText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isOtherOnline) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = when {
                                                isTyping -> "Typing..."
                                                conv.lastMessageText.isNotBlank() -> conv.lastMessageText
                                                isGroup -> "${conv.participantIds.size} members • Tap to open circle"
                                                else -> "Tap to start chatting..."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (isUnread) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (isTyping) LavenderAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (isUnread) {
                                            Spacer(Modifier.width(6.dp))
                                            Surface(
                                                shape = CircleShape,
                                                color = LavenderAccent,
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .testTag("messenger_unread_badge_${conv.id}")
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = "1",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = PureWhite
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
    }

    // Floating ANGEL AI shortcut inside Chat Sya Ohh inbox — always opens the same single ANGEL AI chat
    AngelAiFloatingShortcut(
        onClick = onOpenAngelAi,
        hasUnread = angelAiMeta?.hasUnread == true,
        enabled = angelAiConfig.enabled,
        availabilityStatus = angelAiConfig.availabilityStatus,
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(end = 18.dp, bottom = 18.dp)
    )
    }

    if (showNewChatPicker) {
        val candidates = remember(writers, friendIds, onlineWriterIds, currentUserId) {
            writers.filter { it.userId != currentUserId }
                .sortedWith(compareByDescending<UserProfile> { it.userId in friendIds }.thenByDescending { it.userId in onlineWriterIds || it.isCurrentlyOnline() }.thenByDescending { it.points })
        }
        AlertDialog(
            onDismissRequest = { showNewChatPicker = false },
            title = { Text("Start a Private Chat") },
            text = {
                if (candidates.isEmpty()) Text("No other public writers available yet.")
                else LazyColumn(modifier = Modifier.heightIn(max = 320.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(candidates, key = { it.userId }) { writer ->
                        val isWriterOnline = writer.userId in onlineWriterIds || writer.isCurrentlyOnline()
                        val isFriend = writer.userId in friendIds
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                                showNewChatPicker = false
                                onStartChatWith(writer)
                            }.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            WriterAvatar(displayName = writer.displayName, avatarKey = writer.avatarKey, avatarData = writer.avatarData, sizeDp = 38, isOnline = isWriterOnline)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                val shortName = writer.displayName.shortChatDisplayName()
                                Text(if (isFriend) "$shortName • Friend" else shortName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(writer.lastSeenLabel(), style = MaterialTheme.typography.bodySmall, color = if (isWriterOnline) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showNewChatPicker = false }) { Text("Close") } }
        )
    }

    if (showCreateGroupDialog) {
        CreateGroupDialog(
            currentUserId = currentUserId,
            writers = writers,
            friendIds = friendIds,
            onDismiss = { showCreateGroupDialog = false },
            onCreateGroup = { name, desc, avatarData, members ->
                showCreateGroupDialog = false
                onCreateGroupChat(name, desc, avatarData, members)
            }
        )
    }

    if (showJoinGroupDialog) {
        JoinGroupInviteDialog(
            onDismiss = { showJoinGroupDialog = false },
            onJoinByCode = { code ->
                showJoinGroupDialog = false
                onJoinGroupByCode(code)
            }
        )
    }
}
