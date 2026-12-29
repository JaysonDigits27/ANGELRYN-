package com.example.ui.screens

import android.content.Intent
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.view.Surface
import android.view.TextureView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.data.VerifiedBadgeTier
import com.example.data.badgeTier
import com.example.data.clampVideoDurationSec
import com.example.data.formatMmSs
import com.example.data.resolvePostBodyWithMediaFallback
import com.example.ui.components.PostCard
import com.example.ui.components.QuoteCardVisual
import com.example.ui.components.WriterAvatar
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.LoraSerifFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RosePoetry
import com.example.util.MediaUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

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
    bookmarks: List<Bookmark> = emptyList(),
    followingIds: Set<String>,
    blockedUserIds: List<String> = emptyList(),
    writersById: Map<String, UserProfile> = emptyMap(),
    onReact: (Post, ReactionType) -> Unit,
    onBookmarkClick: (Post) -> Unit = {},
    onCommentClick: (Post) -> Unit,
    onShareClick: (Post) -> Unit = {},
    onAuthorClick: (String) -> Unit,
    onFollowAuthor: (UserProfile) -> Unit = {},
    onOpenLiveBattle: () -> Unit = {},
    onUploadReel: (
        title: String,
        spokenText: String,
        category: String,
        mediaType: String,
        mediaData: String?,
        mediaUri: String?,
        durationSec: Long
    ) -> Unit
) {
    val context = LocalContext.current
    var showUploadDialog by remember { mutableStateOf(false) }
    var speakingPostId by remember { mutableStateOf<String?>(null) }
    var reelFilter by remember { mutableStateOf("All Reels") }
    var reelDiscoveryTab by remember { mutableStateOf("For You") }
    var isMuted by remember { mutableStateOf(false) }

    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsInitialized by remember { mutableStateOf(false) }
    var pendingSpeakRequest by remember { mutableStateOf<Pair<String, String>?>(null) }
    val reelsTtsFocusToken = "reels_tts_player"

    fun configureReelsTts(engine: TextToSpeech) {
        val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
        engine.language = Locale.US
        engine.setAudioAttributes(
            android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
        engine.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) {
                mainHandler.post {
                    com.example.util.AngelrynAudioCoordinator.releaseMediaFocus(context, reelsTtsFocusToken)
                    speakingPostId = null
                }
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                mainHandler.post {
                    com.example.util.AngelrynAudioCoordinator.releaseMediaFocus(context, reelsTtsFocusToken)
                    speakingPostId = null
                }
            }
            override fun onError(utteranceId: String?, errorCode: Int) {
                mainHandler.post {
                    com.example.util.AngelrynAudioCoordinator.releaseMediaFocus(context, reelsTtsFocusToken)
                    speakingPostId = null
                }
            }
            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                mainHandler.post {
                    com.example.util.AngelrynAudioCoordinator.releaseMediaFocus(context, reelsTtsFocusToken)
                    if (!interrupted) speakingPostId = null
                }
            }
        })
    }

    LaunchedEffect(Unit) {
        delay(150L)
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.let { configureReelsTts(it) }
                ttsInitialized = true
                val pending = pendingSpeakRequest
                if (pending != null) {
                    pendingSpeakRequest = null
                    com.example.util.AngelrynAudioCoordinator.requestMediaFocus(context, reelsTtsFocusToken) {
                        engine?.stop()
                        speakingPostId = null
                    }
                    speakingPostId = pending.first
                    val res = engine?.speak(pending.second, TextToSpeech.QUEUE_FLUSH, null, pending.first)
                    if (res != TextToSpeech.SUCCESS) {
                        com.example.util.AngelrynAudioCoordinator.releaseMediaFocus(context, reelsTtsFocusToken)
                        speakingPostId = null
                    }
                }
            } else {
                pendingSpeakRequest = null
                com.example.util.AngelrynAudioCoordinator.releaseMediaFocus(context, reelsTtsFocusToken)
                speakingPostId = null
            }
        }
        tts = engine
    }
    DisposableEffect(Unit) {
        onDispose {
            pendingSpeakRequest = null
            ttsInitialized = false
            com.example.util.AngelrynAudioCoordinator.releaseMediaFocus(context, reelsTtsFocusToken)
            tts?.stop()
            tts?.shutdown()
            tts = null
        }
    }

    val allCandidateReels = remember(postsState, blockedUserIds) {
        ((postsState as? UiState.Success)?.data ?: emptyList())
            .filter {
                it.authorId !in blockedUserIds &&
                    (it.postType == PostType.VIDEO.name || it.mediaType == "VIDEO" || it.mediaType == "IMAGE")
            }
    }

    val videoPosts = remember(allCandidateReels, reelFilter, reelDiscoveryTab, followingIds, currentUserId) {
        val byType = when (reelFilter) {
            "Video Clips" -> allCandidateReels.filter { it.mediaType == "VIDEO" }
            "Photo Reels" -> allCandidateReels.filter { it.mediaType == "IMAGE" }
            "Spoken Word" -> allCandidateReels.filter { it.postType == PostType.VIDEO.name && it.mediaType == "NONE" }
            else -> allCandidateReels
        }.distinctBy { it.id }
        when (reelDiscoveryTab) {
            "Following" -> byType.filter { it.authorId in followingIds || it.authorId == currentUserId }
                .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
            "Trending" -> byType.sortedByDescending {
                (it.likesCount * 3L) + (it.commentsCount * 4L) + (it.sharesCount * 3L) + it.viewsCount
            }
            "Latest" -> byType.sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
            else -> byType.sortedByDescending {
                (if (it.authorId in followingIds) 20L else 0L) +
                    (if (it.featured) 15L else 0L) +
                    (it.likesCount * 2L) + (it.commentsCount * 3L) + it.viewsCount
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Poetry Reels", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "Swipe spoken-word videos, photo reels & live readings",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = onOpenLiveBattle,
                    modifier = Modifier.testTag("reels_open_live_button"),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.LiveTv, null, Modifier.size(16.dp), tint = RosePoetry)
                    Spacer(Modifier.width(4.dp))
                    Text("Live PK")
                }
                Button(
                    onClick = { showUploadDialog = true },
                    modifier = Modifier.testTag("upload_video_button"),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.VideoCall, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Post Reel")
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("For You", "Following", "Trending", "Latest").forEach { tab ->
                FilterChip(
                    selected = reelDiscoveryTab == tab,
                    onClick = { reelDiscoveryTab = tab },
                    label = { Text(tab) },
                    modifier = Modifier.testTag("reels_tab_${tab.lowercase().replace(" ", "_")}")
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("All Reels", "Video Clips", "Photo Reels", "Spoken Word").forEach { filter ->
                FilterChip(
                    selected = reelFilter == filter,
                    onClick = { reelFilter = filter },
                    label = { Text(filter) }
                )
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
                    title = "Poetry Reels Stage is Open",
                    subtitle = "Upload a short poetry video (seconds or minutes), a photo poem reel, or a spoken-word voice reading.",
                    actionLabel = "Create First Reel",
                    onAction = { showUploadDialog = true }
                )
            }
        } else {
            val pagerState = rememberPagerState(pageCount = { videoPosts.size })
            LaunchedEffect(pagerState.currentPage) {
                tts?.stop()
                speakingPostId = null
            }
            VerticalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val post = videoPosts[page]
                val isActivePage = pagerState.currentPage == page
                val isLiked = likedPosts.containsKey(post.id)
                val isBookmarked = bookmarks.any { it.postId == post.id }
                val isSpeaking = speakingPostId == post.id
                val authorProfile = writersById[post.authorId]
                val decodedBackdrop = MediaUtils.rememberBase64Bitmap(post.mediaData)

                var isPaused by remember(post.id) { mutableStateOf(false) }
                var videoLoadFailed by remember(post.id) { mutableStateOf(false) }
                var isMediaPrepared by remember(post.id) { mutableStateOf(false) }
                var currentPosSec by remember(post.id) { mutableLongStateOf(0L) }
                var totalDurationSec by remember(post.id) {
                    mutableLongStateOf(post.videoDurationSec.coerceAtLeast(15L))
                }
                var showDoubleTapHeart by remember(post.id) { mutableStateOf(false) }
                var mediaPlayerRef by remember(post.id) { mutableStateOf<MediaPlayer?>(null) }

                val playerReleased = remember(post.id, post.mediaUri) { AtomicBoolean(false) }

                val canPlayVideoFile = remember(post.mediaUri) {
                    MediaUtils.isVideoUriPlayable(context, post.mediaUri)
                }

                LaunchedEffect(showDoubleTapHeart) {
                    if (showDoubleTapHeart) {
                        delay(700L)
                        showDoubleTapHeart = false
                    }
                }

                LaunchedEffect(isActivePage, isPaused, isMuted, isMediaPrepared, mediaPlayerRef) {
                    val mp = mediaPlayerRef
                    if (mp != null && isMediaPrepared) {
                        val vol = if (isMuted) 0f else 1f
                        runCatching { mp.setVolume(vol, vol) }
                        runCatching {
                            if (isActivePage && !isPaused) {
                                if (!isMuted) {
                                    com.example.util.AngelrynAudioCoordinator.requestMediaFocus(context, "reel_${post.id}") {
                                        runCatching { if (mp.isPlaying) mp.pause() }
                                    }
                                }
                                if (!mp.isPlaying) mp.start()
                            } else {
                                if (mp.isPlaying) mp.pause()
                                com.example.util.AngelrynAudioCoordinator.releaseMediaFocus(context, "reel_${post.id}")
                            }
                        }
                    }
                }

                LaunchedEffect(isActivePage, isPaused, isSpeaking, canPlayVideoFile, videoLoadFailed, isMediaPrepared) {
                    while (isActivePage) {
                        val mp = mediaPlayerRef
                        val playing = mp != null && isMediaPrepared && runCatching { mp.isPlaying }.getOrDefault(false)
                        if (playing && canPlayVideoFile && !videoLoadFailed && mp != null) {
                            currentPosSec = (runCatching { mp.currentPosition }.getOrDefault(0) / 1000L).coerceAtLeast(0L)
                            val durMs = runCatching { mp.duration }.getOrDefault(0)
                            if (durMs > 0) {
                                totalDurationSec = (durMs / 1000L).coerceAtLeast(1L)
                            }
                        } else if (!isPaused && (isSpeaking || !canPlayVideoFile || videoLoadFailed)) {
                            currentPosSec = if (currentPosSec + 1L >= totalDurationSec) 0L else currentPosSec + 1L
                            delay(700L)
                        }
                        delay(300L)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(DeepNavy, Color(0xFF1E1947), Color(0xFF0A1124))
                            )
                        )
                        .pointerInput(post.id) {
                            detectTapGestures(
                                onTap = { isPaused = !isPaused },
                                onDoubleTap = {
                                    if (!isLiked) {
                                        onReact(post, ReactionType.HEART)
                                    }
                                    showDoubleTapHeart = true
                                }
                            )
                        }
                ) {
                    if (decodedBackdrop != null) {
                        Image(
                            bitmap = decodedBackdrop.asImageBitmap(),
                            contentDescription = "Reel visual backdrop",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    if (canPlayVideoFile && !videoLoadFailed && isActivePage) {
                        DisposableEffect(post.id, post.mediaUri) {
                            onDispose {
                                com.example.util.AngelrynAudioCoordinator.releaseMediaFocus(context, "reel_${post.id}")
                                if (playerReleased.compareAndSet(false, true)) {
                                    runCatching { mediaPlayerRef?.stop() }
                                    runCatching { mediaPlayerRef?.release() }
                                    mediaPlayerRef = null
                                    isMediaPrepared = false
                                }
                            }
                        }
                        AndroidView(
                            factory = { ctx ->
                                TextureView(ctx).apply {
                                    isOpaque = false
                                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                                        private var activeSurface: Surface? = null
                                        private var ownedPlayer: MediaPlayer? = null

                                        override fun onSurfaceTextureAvailable(
                                            surfaceTexture: SurfaceTexture,
                                            width: Int,
                                            height: Int
                                        ) {
                                            playerReleased.set(false)
                                            runCatching {
                                                val surface = Surface(surfaceTexture).also { activeSurface = it }
                                                val player = MediaPlayer().apply {
                                                    setAudioAttributes(
                                                        android.media.AudioAttributes.Builder()
                                                            .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                                                            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MOVIE)
                                                            .build()
                                                    )
                                                    setSurface(surface)
                                                    setDataSource(ctx, Uri.parse(post.mediaUri))
                                                    isLooping = true
                                                    setOnErrorListener { _, _, _ ->
                                                        videoLoadFailed = true
                                                        isMediaPrepared = false
                                                        true
                                                    }
                                                    setOnPreparedListener { mp ->
                                                        if (playerReleased.get()) {
                                                            runCatching { mp.release() }
                                                            return@setOnPreparedListener
                                                        }
                                                        mediaPlayerRef = mp
                                                        isMediaPrepared = true
                                                        val vol = if (isMuted) 0f else 1f
                                                        mp.setVolume(vol, vol)
                                                        if (mp.duration > 0) {
                                                            totalDurationSec = (mp.duration / 1000L).coerceAtLeast(1L)
                                                        }
                                                        if (isActivePage && !isPaused) {
                                                            if (!isMuted) {
                                                                com.example.util.AngelrynAudioCoordinator.requestMediaFocus(ctx, "reel_${post.id}") {
                                                                    runCatching { if (mp.isPlaying) mp.pause() }
                                                                }
                                                            }
                                                            mp.start()
                                                        }
                                                    }
                                                    prepareAsync()
                                                }
                                                ownedPlayer = player
                                                mediaPlayerRef = player
                                            }.onFailure {
                                                videoLoadFailed = true
                                            }
                                        }

                                        override fun onSurfaceTextureSizeChanged(
                                            surfaceTexture: SurfaceTexture,
                                            width: Int,
                                            height: Int
                                        ) = Unit

                                        override fun onSurfaceTextureDestroyed(surfaceTexture: SurfaceTexture): Boolean {
                                            if (playerReleased.compareAndSet(false, true)) {
                                                runCatching { ownedPlayer?.stop() }
                                                runCatching { ownedPlayer?.release() }
                                                ownedPlayer = null
                                                mediaPlayerRef = null
                                                isMediaPrepared = false
                                            }
                                            runCatching { activeSurface?.release() }
                                            activeSurface = null
                                            return true
                                        }

                                        override fun onSurfaceTextureUpdated(surfaceTexture: SurfaceTexture) = Unit
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Gradient readability overlay
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0x880A1124),
                                        Color(0x3D0A1124),
                                        Color(0xCC0A1124)
                                    )
                                )
                            )
                    )

                    if (isPaused) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0x880F1E3D),
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(68.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Paused, tap to play",
                                    tint = PureWhite,
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = showDoubleTapHeart,
                        enter = scaleIn() + fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = RosePoetry,
                            modifier = Modifier.size(92.dp)
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Top Meta Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = LavenderAccent.copy(alpha = 0.35f)
                                ) {
                                    val kindLabel = when (post.mediaType) {
                                        "VIDEO" -> "Video Reel"
                                        "IMAGE" -> "Photo Reel"
                                        else -> "Spoken Word"
                                    }
                                    Text(
                                        text = "${post.category} • $kindLabel",
                                        color = PureWhite,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0x800F1E3D)
                                ) {
                                    Text(
                                        text = "${currentPosSec.formatMmSs()} / ${totalDurationSec.formatMmSs()}",
                                        color = Color(0xFFE7DFFF),
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { isMuted = !isMuted },
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color(0x55000000))
                                ) {
                                    Icon(
                                        imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = if (isMuted) "Unmute" else "Mute",
                                        tint = PureWhite,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${page + 1}/${videoPosts.size}",
                                    color = Color(0xFFD5C9FF),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }

                        // Center Kinetic Verse + TTS Toggle
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 56.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (post.mediaType == "NONE" || videoLoadFailed) {
                                Icon(
                                    imageVector = Icons.Default.GraphicEq,
                                    contentDescription = null,
                                    tint = Color(0xFFD5C9FF),
                                    modifier = Modifier.size(34.dp)
                                )
                                Spacer(Modifier.height(6.dp))
                            }
                            Text(
                                text = post.title.ifBlank { "Spoken Word Reel" },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0x4D0B1426)
                            ) {
                                Text(
                                    text = post.body,
                                    fontFamily = LoraSerifFamily,
                                    fontSize = 15.5.sp,
                                    lineHeight = 24.sp,
                                    color = Color(0xFFF6F4FD),
                                    textAlign = TextAlign.Center,
                                    maxLines = 8,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = {
                                    if (isSpeaking) {
                                        pendingSpeakRequest = null
                                        tts?.stop()
                                        com.example.util.AngelrynAudioCoordinator.releaseMediaFocus(context, reelsTtsFocusToken)
                                        speakingPostId = null
                                    } else {
                                        val speakText = post.body.ifBlank {
                                            post.title.ifBlank { "Spoken poetry reel by ${post.authorName}" }
                                        }
                                        if (tts != null && ttsInitialized) {
                                            com.example.util.AngelrynAudioCoordinator.requestMediaFocus(context, reelsTtsFocusToken) {
                                                tts?.stop()
                                                speakingPostId = null
                                            }
                                            speakingPostId = post.id
                                            val res = tts?.speak(speakText, TextToSpeech.QUEUE_FLUSH, null, post.id)
                                            if (res != TextToSpeech.SUCCESS) {
                                                com.example.util.AngelrynAudioCoordinator.releaseMediaFocus(context, reelsTtsFocusToken)
                                                speakingPostId = null
                                            }
                                        } else {
                                            pendingSpeakRequest = post.id to speakText
                                            speakingPostId = post.id
                                            if (tts == null) {
                                                var engine: TextToSpeech? = null
                                                engine = TextToSpeech(context.applicationContext) { status ->
                                                    if (status == TextToSpeech.SUCCESS) {
                                                        engine?.let { configureReelsTts(it) }
                                                        ttsInitialized = true
                                                        val pending = pendingSpeakRequest
                                                        if (pending != null) {
                                                            pendingSpeakRequest = null
                                                            com.example.util.AngelrynAudioCoordinator.requestMediaFocus(context, reelsTtsFocusToken) {
                                                                engine?.stop()
                                                                speakingPostId = null
                                                            }
                                                            speakingPostId = pending.first
                                                            val res = engine?.speak(pending.second, TextToSpeech.QUEUE_FLUSH, null, pending.first)
                                                            if (res != TextToSpeech.SUCCESS) {
                                                                com.example.util.AngelrynAudioCoordinator.releaseMediaFocus(context, reelsTtsFocusToken)
                                                                speakingPostId = null
                                                            }
                                                        }
                                                    } else {
                                                        pendingSpeakRequest = null
                                                        com.example.util.AngelrynAudioCoordinator.releaseMediaFocus(context, reelsTtsFocusToken)
                                                        speakingPostId = null
                                                    }
                                                }
                                                tts = engine
                                            }
                                        }
                                    }
                                },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color(0x550F1E3D),
                                    contentColor = PureWhite
                                )
                            ) {
                                Icon(
                                    imageVector = if (isSpeaking) Icons.Default.Stop else Icons.Default.RecordVoiceOver,
                                    contentDescription = "Listen to reading",
                                    tint = PureWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (isSpeaking) "Stop Voice" else "Listen to Reading", color = PureWhite)
                            }
                        }

                        // Bottom Author + Action Rail + Playback Progress Bar
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                        avatarKey = com.example.data.resolveLiveAvatarKey(authorProfile?.avatarKey, post.authorAvatarKey),
                                        avatarData = authorProfile?.avatarData,
                                        sizeDp = 42
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = post.authorName,
                                                color = PureWhite,
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            if (post.authorId != currentUserId && post.authorId !in followingIds && authorProfile != null) {
                                                Spacer(Modifier.width(8.dp))
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = LavenderAccent,
                                                    modifier = Modifier.clickable { onFollowAuthor(authorProfile) }
                                                ) {
                                                    Text(
                                                        text = "+ Follow",
                                                        color = PureWhite,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = "@${post.authorUsername} • ${post.hashtags.joinToString(" ").ifBlank { "#ANGELRYN" }}",
                                            color = Color(0xFFD5C9FF),
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        IconButton(
                                            onClick = { onReact(post, ReactionType.HEART) },
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(Color(0x55FFFFFF))
                                        ) {
                                            Icon(
                                                imageVector = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                                contentDescription = "Like reel",
                                                tint = if (isLiked) RosePoetry else PureWhite
                                            )
                                        }
                                        Text("${post.likesCount}", color = PureWhite, style = MaterialTheme.typography.labelSmall)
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
                                        Text("${post.commentsCount}", color = PureWhite, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        IconButton(
                                            onClick = { onBookmarkClick(post) },
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(Color(0x55FFFFFF))
                                        ) {
                                            Icon(
                                                imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                                contentDescription = "Bookmark reel",
                                                tint = if (isBookmarked) LiteraryGold else PureWhite
                                            )
                                        }
                                        Text("Save", color = PureWhite, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        IconButton(
                                            onClick = {
                                                onShareClick(post)
                                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(
                                                        Intent.EXTRA_TEXT,
                                                        "${post.title.ifBlank { "Poetry Reel on ANGELRYN" }}\n\n${post.body}\n\n— ${post.authorName} on ANGELRYN ($APP_SHARE_URL)"
                                                    )
                                                }
                                                context.startActivity(Intent.createChooser(shareIntent, "Share Poetry Reel"))
                                            },
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(Color(0x55FFFFFF))
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Share,
                                                contentDescription = "Share reel",
                                                tint = PureWhite
                                            )
                                        }
                                        Text("${post.sharesCount}", color = PureWhite, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconButton(
                                    onClick = { isPaused = !isPaused },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                        contentDescription = "Toggle Play/Pause",
                                        tint = PureWhite,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                val progressFraction = (currentPosSec.toFloat() / totalDurationSec.coerceAtLeast(1L).toFloat())
                                    .coerceIn(0f, 1f)
                                LinearProgressIndicator(
                                    progress = { progressFraction },
                                    color = LavenderAccent,
                                    trackColor = Color(0x44FFFFFF),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                                Text(
                                    text = totalDurationSec.formatMmSs(),
                                    color = Color(0xFFD5C9FF),
                                    style = MaterialTheme.typography.labelSmall
                                )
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
            onUpload = { title, script, cat, mediaType, mediaData, mediaUri, durationSec ->
                onUploadReel(title, script, cat, mediaType, mediaData, mediaUri, durationSec)
                showUploadDialog = false
            }
        )
    }
}

@Composable
private fun UploadVideoDialog(
    categories: List<String>,
    onDismiss: () -> Unit,
    onUpload: (
        title: String,
        script: String,
        category: String,
        mediaType: String,
        mediaData: String?,
        mediaUri: String?,
        durationSec: Long
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf("") }
    var script by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(categories.firstOrNull() ?: "Filipino Poetry") }
    var pickedMediaType by remember { mutableStateOf("NONE") }
    var pickedMediaData by remember { mutableStateOf<String?>(null) }
    var pickedVideoUri by remember { mutableStateOf<String?>(null) }
    var durationSec by remember { mutableLongStateOf(45L) }
    var isProcessing by remember { mutableStateOf(false) }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isProcessing = true
                val meta = MediaUtils.processPickedVideo(context, uri)
                pickedMediaType = "VIDEO"
                pickedMediaData = meta.thumbnailBase64
                pickedVideoUri = meta.localUri
                durationSec = meta.durationSec
                isProcessing = false
            }
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isProcessing = true
                val imgBase64 = MediaUtils.uriToCompressedBase64(context, uri)
                if (imgBase64 != null) {
                    pickedMediaType = "IMAGE"
                    pickedMediaData = imgBase64
                    pickedVideoUri = null
                    durationSec = 30L
                }
                isProcessing = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Upload Video / Reel") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = script,
                    onValueChange = { script = it },
                    label = { Text("Description / Verse (optional)") },
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            videoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reel_pick_video_button")
                    ) {
                        Icon(Icons.Default.Videocam, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (pickedMediaType == "VIDEO") "Video ✓" else "Pick Video")
                    }
                    OutlinedButton(
                        onClick = {
                            imagePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reel_pick_photo_button")
                    ) {
                        Icon(Icons.Default.Image, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (pickedMediaType == "IMAGE") "Photo ✓" else "Pick Photo")
                    }
                }

                if (isProcessing) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Extracting video duration & thumbnail...", style = MaterialTheme.typography.bodySmall)
                    }
                }

                val previewBmp = MediaUtils.rememberBase64Bitmap(pickedMediaData)
                if (previewBmp != null) {
                    Image(
                        bitmap = previewBmp.asImageBitmap(),
                        contentDescription = "Reel preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No time limit — post short clips or long videos (even 3+ hours). Title & description are optional.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
            }
        },
        confirmButton = {
            val canPublish = !isProcessing && (
                script.isNotBlank() ||
                    title.isNotBlank() ||
                    !pickedMediaData.isNullOrBlank() ||
                    !pickedVideoUri.isNullOrBlank()
                )
            Button(
                onClick = {
                    val resolvedBody = resolvePostBodyWithMediaFallback(script, title, pickedMediaType)
                    val resolvedDuration = clampVideoDurationSec(
                        durationSec = durationSec,
                        mediaType = pickedMediaType,
                        postTypeName = PostType.VIDEO.name
                    )
                    onUpload(
                        title.trim(),
                        resolvedBody,
                        category,
                        pickedMediaType,
                        pickedMediaData,
                        pickedVideoUri,
                        resolvedDuration
                    )
                },
                enabled = canPublish,
                modifier = Modifier.testTag("confirm_publish_reel_button")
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
    onRepostClick: (Post) -> Unit = {},
    onReportClick: (Post) -> Unit,
    onChangeVisibility: ((Post, String) -> Unit)? = null,
    onDeletePost: ((Post) -> Unit)? = null,
    onOpenQuizGame: () -> Unit = {},
    onBadgeClick: (VerifiedBadgeTier, UserProfile?) -> Unit = { _, _ -> }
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
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = onOpenQuizGame) {
                        Icon(Icons.Default.Quiz, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("AI Quiz")
                    }
                    OutlinedButton(onClick = { showCreateDialog = true }) {
                        Icon(Icons.Default.Add, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New")
                    }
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
                val authorProfile = writersById[post.authorId]
                val authorBadge = authorProfile?.badgeTier() ?: VerifiedBadgeTier.NONE
                PostCard(
                    post = post,
                    currentUserId = currentUserId,
                    userReaction = likedPosts[post.id],
                    isBookmarked = bookmarks.any { it.postId == post.id },
                    isFollowingAuthor = post.authorId in followingIds,
                    isAuthorOnline = post.authorId in onlineWriterIds,
                    authorAvatarKey = authorProfile?.avatarKey,
                    authorAvatarData = authorProfile?.avatarData,
                    authorBadgeTier = authorBadge,
                    onBadgeClick = { tier -> onBadgeClick(tier, authorProfile) },
                    onAuthorClick = onAuthorClick,
                    onCopyText = onCopyFeedback,
                    onReact = { r -> onReact(post, r) },
                    onCommentClick = { onCommentClick(post) },
                    onBookmarkClick = { onBookmarkClick(post) },
                    onShareClick = { onShareClick(post) },
                    onRepostClick = { onRepostClick(post) },
                    onReportClick = { onReportClick(post) },
                    onChangeVisibility = if (post.authorId == currentUserId && onChangeVisibility != null) ({ vis -> onChangeVisibility(post, vis) }) else null,
                    onDeleteClick = if (post.authorId == currentUserId && onDeletePost != null) ({ onDeletePost(post) }) else null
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
