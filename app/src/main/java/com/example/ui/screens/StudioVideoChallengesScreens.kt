package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.widget.VideoView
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.APP_SHARE_URL
import com.example.data.Bookmark
import com.example.data.Challenge
import com.example.data.Post
import com.example.data.PostType
import com.example.data.QUOTE_BACKGROUNDS
import com.example.data.QUOTE_FONT_STYLES
import com.example.data.ReactionType
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.PostCard
import com.example.ui.components.QuoteCardVisual
import com.example.ui.components.WriterAvatar
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.LoraSerifFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RosePoetry
import java.util.Locale

@Composable
fun QuoteStudioScreen(
    currentUser: UserProfile?,
    categories: List<String>,
    onDownloadQuoteImage: (quoteText: String, authorName: String, bgKey: String, fontKey: String) -> Unit,
    onPublishQuoteCard: (quoteText: String, category: String, bgKey: String, fontKey: String) -> Unit
) {
    var quoteText by remember {
        mutableStateOf("Even the quietest ink leaves a constellation on an aching heart.")
    }
    var authorName by remember(currentUser?.displayName) {
        mutableStateOf(currentUser?.displayName ?: "ANGELRYN Poet")
    }
    var selectedBg by remember { mutableStateOf(QUOTE_BACKGROUNDS.first().first) }
    var selectedFont by remember { mutableStateOf(QUOTE_FONT_STYLES.first().first) }
    var selectedCategory by remember { mutableStateOf(categories.firstOrNull() ?: "Motivation") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Quote Studio", style = MaterialTheme.typography.headlineMedium)
        Text(
            text = "Craft literary quote graphics, download to your gallery, or publish to the ANGELRYN feed.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        QuoteCardVisual(
            quoteText = quoteText.ifBlank { "Write your quote below..." },
            authorName = authorName,
            backgroundKey = selectedBg,
            fontStyleKey = selectedFont
        )

        OutlinedTextField(
            value = quoteText,
            onValueChange = { quoteText = it },
            label = { Text("Quote or Stanza") },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("quote_studio_input"),
            maxLines = 5
        )

        OutlinedTextField(
            value = authorName,
            onValueChange = { authorName = it },
            label = { Text("Author Attribution") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Text("Canvas Background", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QUOTE_BACKGROUNDS.forEach { (key, label) ->
                FilterChip(
                    selected = selectedBg == key,
                    onClick = { selectedBg = key },
                    label = { Text(label) }
                )
            }
        }

        Text("Typography Style", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QUOTE_FONT_STYLES.forEach { (key, label) ->
                FilterChip(
                    selected = selectedFont == key,
                    onClick = { selectedFont = key },
                    label = { Text(label) }
                )
            }
        }

        Text("Feed Category", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categories.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    if (quoteText.isNotBlank()) {
                        onDownloadQuoteImage(quoteText.trim(), authorName.trim(), selectedBg, selectedFont)
                    }
                },
                enabled = quoteText.isNotBlank(),
                modifier = Modifier
                    .weight(1f)
                    .testTag("download_quote_button")
            ) {
                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Download PNG")
            }

            Button(
                onClick = {
                    if (quoteText.isNotBlank()) {
                        onPublishQuoteCard(quoteText.trim(), selectedCategory, selectedBg, selectedFont)
                    }
                },
                enabled = quoteText.isNotBlank(),
                modifier = Modifier
                    .weight(1f)
                    .testTag("publish_quote_button")
            ) {
                Icon(Icons.Default.Publish, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Publish to Feed")
            }
        }
    }
}

@Composable
fun VideoHubScreen(
    currentUserId: String,
    categories: List<String>,
    postsState: UiState<List<Post>>,
    likedPosts: Map<String, String>,
    followingIds: Set<String>,
    blockedUserIds: List<String> = emptyList(),
    writersById: Map<String, UserProfile> = emptyMap(),
    onReact: (Post, ReactionType) -> Unit,
    onCommentClick: (Post) -> Unit,
    onShareClick: (Post) -> Unit = {},
    onAuthorClick: (String) -> Unit,
    onUploadVideo: (title: String, spokenText: String, category: String, videoUri: String?, durationSec: Long) -> Unit
) {
    val context = LocalContext.current
    var showUploadDialog by remember { mutableStateOf(false) }
    var speakingPostId by remember { mutableStateOf<String?>(null) }

    val tts = remember {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.language = Locale.US
            }
        }
        engine
    }
    DisposableEffect(Unit) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    val videoPosts = remember(postsState, blockedUserIds) {
        ((postsState as? UiState.Success)?.data ?: emptyList())
            .filter { it.postType == PostType.VIDEO.name && it.authorId !in blockedUserIds }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Poetry Video Hub", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "Vertical spoken-word & poetry readings",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = { showUploadDialog = true },
                modifier = Modifier.testTag("upload_video_button")
            ) {
                Icon(Icons.Default.VideoCall, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Upload")
            }
        }

        if (videoPosts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyLiteraryState(
                    title = "Spoken-Word Stage is Open",
                    subtitle = "Share a vertical poetry video clip or spoken-word performance with live audio reading.",
                    actionLabel = "Share Spoken Word",
                    onAction = { showUploadDialog = true }
                )
            }
        } else {
            val pagerState = rememberPagerState(pageCount = { videoPosts.size })
            LaunchedEffect(pagerState.currentPage) {
                tts.stop()
                speakingPostId = null
            }
            VerticalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val post = videoPosts[page]
                val isLiked = likedPosts.containsKey(post.id)
                val isSpeaking = speakingPostId == post.id

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(DeepNavy, Color(0xFF1E1947), Color(0xFF0A1124))
                            )
                        )
                ) {
                    if (!post.mediaUri.isNullOrBlank() && (post.mediaUri.startsWith("http") || post.mediaUri.startsWith("content://"))) {
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    setOnErrorListener { _, _, _ -> true }
                                    runCatching {
                                        setVideoURI(Uri.parse(post.mediaUri))
                                        setOnPreparedListener { mp ->
                                            mp.isLooping = true
                                            start()
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Kinetic Spoken-Word Overlay & Controls
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x660A1124))
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = LavenderAccent.copy(alpha = 0.25f)
                            ) {
                                Text(
                                    text = "${post.category} • Spoken Word",
                                    color = PureWhite,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            Text(
                                text = "${page + 1} / ${videoPosts.size}",
                                color = Color(0xFFD5C9FF),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.GraphicEq,
                                contentDescription = null,
                                tint = Color(0xFFD5C9FF),
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = post.title.ifBlank { "Spoken Word Performance" },
                                style = MaterialTheme.typography.headlineSmall,
                                color = PureWhite,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = post.body,
                                fontFamily = LoraSerifFamily,
                                fontSize = 17.sp,
                                lineHeight = 27.sp,
                                color = Color(0xFFF3F0FA),
                                textAlign = TextAlign.Center,
                                maxLines = 10
                            )
                            Spacer(Modifier.height(14.dp))
                            OutlinedButton(
                                onClick = {
                                    if (isSpeaking) {
                                        tts.stop()
                                        speakingPostId = null
                                    } else {
                                        speakingPostId = post.id
                                        tts.speak(post.body, TextToSpeech.QUEUE_FLUSH, null, post.id)
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (isSpeaking) Icons.Default.Stop else Icons.Default.RecordVoiceOver,
                                    contentDescription = "Listen to reading",
                                    tint = PureWhite
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (isSpeaking) "Stop Voice" else "Listen to Reading", color = PureWhite)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onAuthorClick(post.authorId) }
                            ) {
                                WriterAvatar(
                                    displayName = post.authorName,
                                    avatarKey = post.authorAvatarKey,
                                    avatarData = writersById[post.authorId]?.avatarData,
                                    sizeDp = 40
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(post.authorName, color = PureWhite, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = if (post.authorId in followingIds) "Following" else "@${post.authorUsername} • Tap profile",
                                        color = Color(0xFFD5C9FF),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    IconButton(
                                        onClick = { onReact(post, ReactionType.HEART) },
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color(0x55FFFFFF))
                                    ) {
                                        Icon(
                                            imageVector = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                            contentDescription = "Like video",
                                            tint = if (isLiked) RosePoetry else PureWhite
                                        )
                                    }
                                    Text("${post.likesCount}", color = PureWhite, style = MaterialTheme.typography.labelMedium)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    IconButton(
                                        onClick = { onCommentClick(post) },
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color(0x55FFFFFF))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ChatBubbleOutline,
                                            contentDescription = "Comments",
                                            tint = PureWhite
                                        )
                                    }
                                    Text("${post.commentsCount}", color = PureWhite, style = MaterialTheme.typography.labelMedium)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    IconButton(
                                        onClick = {
                                            onShareClick(post)
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(
                                                    Intent.EXTRA_TEXT,
                                                    "${post.title.ifBlank { "Spoken Word on ANGELRYN" }}\n\n${post.body}\n\n— ${post.authorName} on ANGELRYN ($APP_SHARE_URL)"
                                                )
                                            }
                                            context.startActivity(Intent.createChooser(shareIntent, "Share Spoken Word"))
                                        },
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color(0x55FFFFFF))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Share,
                                            contentDescription = "Share spoken word",
                                            tint = PureWhite
                                        )
                                    }
                                    Text("Share", color = PureWhite, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showUploadDialog) {
        UploadVideoDialog(
            categories = categories,
            onDismiss = { showUploadDialog = false },
            onUpload = { title, script, cat, uriStr ->
                onUploadVideo(title, script, cat, uriStr, 45L)
                showUploadDialog = false
            }
        )
    }
}

@Composable
private fun UploadVideoDialog(
    categories: List<String>,
    onDismiss: () -> Unit,
    onUpload: (String, String, String, String?) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var script by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(categories.firstOrNull() ?: "Filipino Poetry") }
    var pickedVideoUri by remember { mutableStateOf<String?>(null) }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        pickedVideoUri = uri?.toString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Share Poetry Video / Spoken Word") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Performance Title") }, singleLine = true)
                OutlinedTextField(
                    value = script,
                    onValueChange = { script = it },
                    label = { Text("Spoken-Word Verse / Transcript") },
                    maxLines = 6
                )
                OutlinedButton(
                    onClick = {
                        videoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (pickedVideoUri != null) "Video Selected from Device" else "Pick Video Clip (Optional)")
                }
                Text(
                    text = "Tip: Every spoken-word piece includes voice narration & kinetic typography. Cloud video file hosting requires enabling Firebase Storage in Console.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onUpload(title, script, category, pickedVideoUri) },
                enabled = script.isNotBlank()
            ) { Text("Publish Video") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChallengesScreen(
    currentUserId: String,
    challengesState: UiState<List<Challenge>>,
    postsState: UiState<List<Post>>,
    likedPosts: Map<String, String>,
    bookmarks: List<Bookmark>,
    followingIds: Set<String>,
    blockedUserIds: List<String> = emptyList(),
    onlineWriterIds: Set<String> = emptySet(),
    writersById: Map<String, UserProfile> = emptyMap(),
    onCopyFeedback: () -> Unit = {},
    onSubmitEntry: (Challenge) -> Unit,
    onCreateChallenge: (title: String, prompt: String, type: String, wordsCsv: String) -> Unit,
    onAuthorClick: (String) -> Unit,
    onReact: (Post, ReactionType) -> Unit,
    onCommentClick: (Post) -> Unit,
    onBookmarkClick: (Post) -> Unit,
    onShareClick: (Post) -> Unit,
    onReportClick: (Post) -> Unit
) {
    var selectedChallenge by remember { mutableStateOf<Challenge?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val challenges = (challengesState as? UiState.Success)?.data ?: emptyList()
    val entries = remember(postsState, selectedChallenge, blockedUserIds) {
        ((postsState as? UiState.Success)?.data ?: emptyList())
            .filter { p ->
                p.authorId !in blockedUserIds &&
                    p.postType == PostType.CHALLENGE_ENTRY.name &&
                    (selectedChallenge == null || p.challengeId == selectedChallenge?.id)
            }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("ANGELRYN Challenges", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "Daily & weekly prompts to awaken your ink",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(onClick = { showCreateDialog = true }) {
                    Icon(Icons.Default.Add, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New")
                }
            }
        }

        items(challenges, key = { it.id }) { ch ->
            val isSelected = selectedChallenge?.id == ch.id
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedChallenge = if (isSelected) null else ch },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(1.dp, if (isSelected) LavenderAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = LiteraryGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("${ch.challengeType} • ${ch.status}", style = MaterialTheme.typography.labelMedium, color = LavenderAccent)
                        }
                        Text("${ch.entriesCount} entries", style = MaterialTheme.typography.labelMedium)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(ch.title, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(4.dp))
                    Text(ch.promptText, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic)
                    if (ch.requiredWords.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ch.requiredWords.forEach { w ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = w,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (ch.status == "ACTIVE") {
                        Spacer(Modifier.height(10.dp))
                        Button(onClick = { onSubmitEntry(ch) }) {
                            Text("Submit Challenge Entry")
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = if (selectedChallenge != null) "Entries for ${selectedChallenge!!.title}" else "Recent Community Entries",
                style = MaterialTheme.typography.titleLarge
            )
        }

        if (entries.isEmpty()) {
            item {
                EmptyLiteraryState(
                    title = "No entries submitted here yet",
                    subtitle = "Tap \"Submit Challenge Entry\" on any prompt above to enter."
                )
            }
        } else {
            items(entries, key = { "ch_ent_${it.id}" }) { post ->
                PostCard(
                    post = post,
                    currentUserId = currentUserId,
                    userReaction = likedPosts[post.id],
                    isBookmarked = bookmarks.any { it.postId == post.id },
                    isFollowingAuthor = post.authorId in followingIds,
                    isAuthorOnline = post.authorId in onlineWriterIds,
                    authorAvatarData = writersById[post.authorId]?.avatarData,
                    onAuthorClick = onAuthorClick,
                    onCopyText = onCopyFeedback,
                    onReact = { r -> onReact(post, r) },
                    onCommentClick = { onCommentClick(post) },
                    onBookmarkClick = { onBookmarkClick(post) },
                    onShareClick = { onShareClick(post) },
                    onReportClick = { onReportClick(post) }
                )
            }
        }
    }

    if (showCreateDialog) {
        var title by remember { mutableStateOf("") }
        var prompt by remember { mutableStateOf("") }
        var type by remember { mutableStateOf("DAILY") }
        var wordsCsv by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create Writing Challenge") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Challenge Title") }, singleLine = true)
                    OutlinedTextField(value = prompt, onValueChange = { prompt = it }, label = { Text("Creative Prompt") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("DAILY", "WEEKLY").forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) })
                        }
                    }
                    OutlinedTextField(
                        value = wordsCsv,
                        onValueChange = { wordsCsv = it },
                        label = { Text("Prompt Words (comma-separated, optional)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateChallenge(title, prompt, type, wordsCsv)
                        showCreateDialog = false
                    },
                    enabled = title.isNotBlank() && prompt.isNotBlank()
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") } }
        )
    }
}
