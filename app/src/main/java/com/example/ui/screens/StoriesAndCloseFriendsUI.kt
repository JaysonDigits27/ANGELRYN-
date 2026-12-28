package com.example.ui.screens

import android.net.Uri
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.STORY_MAX_DURATION_SEC
import com.example.data.STORY_MAX_PHOTOS
import com.example.data.STORY_SLIDE_DEFAULT_SEC
import com.example.data.STORY_STICKER_PRESETS
import com.example.data.StoryGroup
import com.example.data.StoryItem
import com.example.data.StoryReply
import com.example.data.UserProfile
import com.example.data.allPhotoBase64
import com.example.data.canUserView
import com.example.data.clampStoryTrim
import com.example.data.effectiveDurationSec
import com.example.data.formatReactionSummaryReadable
import com.example.data.groupStoriesByAuthor
import com.example.data.isActiveNow
import com.example.data.parseReactionSummary
import com.example.ui.components.AnimatedMusicBars
import com.example.ui.components.WriterAvatar
import com.example.ui.components.YouTubeAudioWebView
import com.example.ui.components.YouTubeMusicPickerDialog
import com.example.ui.components.YouTubeMusicTrack
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.DeepNavyLighter
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LavenderSoft
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RosePoetry
import com.example.util.MediaUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private fun storyBgBrush(themeKey: String): Brush = when (themeKey) {
    "lavender_dusk" -> Brush.verticalGradient(listOf(Color(0xFF4F3E9E), Color(0xFF21174A)))
    "rose_ink" -> Brush.verticalGradient(listOf(Color(0xFF8E2B4D), Color(0xFF3E1023)))
    "gold_sunset" -> Brush.verticalGradient(listOf(Color(0xFF9E7022), Color(0xFF3A270B)))
    "emerald_verse" -> Brush.verticalGradient(listOf(Color(0xFF1F6E58), Color(0xFF0E2F26)))
    "sticky_YELLOW" -> Brush.verticalGradient(listOf(Color(0xFF8C7310), Color(0xFF4A3D08)))
    "sticky_PINK" -> Brush.verticalGradient(listOf(Color(0xFF9D2E5E), Color(0xFF4E162F)))
    "sticky_LAVENDER" -> Brush.verticalGradient(listOf(Color(0xFF5D46B8), Color(0xFF2B1F5A)))
    "sticky_SKY_BLUE" -> Brush.verticalGradient(listOf(Color(0xFF0A6699), Color(0xFF093450)))
    "sticky_MINT_GREEN" -> Brush.verticalGradient(listOf(Color(0xFF0B7A57), Color(0xFF083C2B)))
    "sticky_ORANGE" -> Brush.verticalGradient(listOf(Color(0xFFB45309), Color(0xFF572604)))
    "sticky_BLACK" -> Brush.verticalGradient(listOf(Color(0xFF1E2230), Color(0xFF0A0D16)))
    "sticky_WHITE" -> Brush.verticalGradient(listOf(Color(0xFF475569), Color(0xFF1E293B)))
    else -> Brush.verticalGradient(listOf(DeepNavy, DeepNavyLighter))
}

data class StoryDraftPayload(
    val mediaType: String,
    val text: String,
    val mediaData: String?,
    val mediaUri: String?,
    val extraMediaData: List<String>,
    val videoDurationSec: Long,
    val trimStartSec: Long,
    val trimEndSec: Long,
    val musicVideoId: String,
    val musicTitle: String,
    val musicArtist: String,
    val musicStartSec: Long,
    val stickers: List<String>,
    val subtitleText: String,
    val bgTheme: String,
    val visibility: String,
    val hiddenFromUserIds: List<String> = emptyList(),
    val isHighlight: Boolean,
    val highlightTitle: String
)

private data class FloatingEmojiBurst(
    val id: Long,
    val emoji: String,
    val offsetX: Int
)

/**
 * Facebook-style Stories Tray:
 * Groups ALL active stories from the same user into ONE single card!
 * E.g., if a user posts 5 stories, they all live inside that 1 card with a count badge & slide bars.
 */
@Composable
fun StoriesTray(
    stories: List<StoryItem>,
    currentUser: UserProfile?,
    currentUserId: String,
    followingIds: Set<String>,
    onAddStoryClick: () -> Unit,
    onStoryClick: (StoryItem) -> Unit,
    onOpenCloseFriends: () -> Unit,
    modifier: Modifier = Modifier
) {
    val viewerHandle = currentUser?.username.orEmpty()
    val storyGroups = remember(stories, currentUserId, followingIds, viewerHandle) {
        val visible = stories.filter {
            it.isActiveNow() && it.canUserView(currentUserId, followingIds, viewerUsername = viewerHandle)
        }
        groupStoriesByAuthor(visible, currentUserId)
    }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = LavenderAccent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Stories",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                if (storyGroups.isNotEmpty()) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "(${storyGroups.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            TextButton(
                onClick = onOpenCloseFriends,
                modifier = Modifier.testTag("open_close_friends_chip")
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = EmeraldSuccess,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Close Friends", style = MaterialTheme.typography.labelMedium)
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Create Story Card
            item(key = "create_story_card") {
                val myAvatarBitmap = MediaUtils.rememberBase64Bitmap(currentUser?.avatarData)
                Surface(
                    onClick = onAddStoryClick,
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .width(108.dp)
                        .height(172.dp)
                        .testTag("add_story_button")
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .background(storyBgBrush("deep_navy")),
                                contentAlignment = Alignment.Center
                            ) {
                                if (myAvatarBitmap != null) {
                                    Image(
                                        bitmap = myAvatarBitmap.asImageBitmap(),
                                        contentDescription = "Your profile",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    WriterAvatar(
                                        displayName = currentUser?.displayName ?: "You",
                                        avatarKey = currentUser?.avatarKey ?: "quill_navy",
                                        avatarData = null,
                                        sizeDp = 52
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surface)
                                    .padding(top = 18.dp, bottom = 10.dp, start = 6.dp, end = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Create Story",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 26.dp)
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(LavenderAccent)
                                .border(3.dp, MaterialTheme.colorScheme.surface, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add story",
                                tint = PureWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // ONE grouped card per user!
            items(storyGroups, key = { "sg_${it.authorId}" }) { group ->
                val hasUnseen = group.hasUnseen(currentUserId)
                val firstUnseen = group.stories.firstOrNull { currentUserId !in it.viewerIds } ?: group.stories.first()
                StoryGroupPreviewCard(
                    group = group,
                    isMe = group.authorId == currentUserId,
                    hasUnseen = hasUnseen,
                    onClick = { onStoryClick(firstUnseen) }
                )
            }
        }
    }
}

@Composable
private fun StoryGroupPreviewCard(
    group: StoryGroup,
    isMe: Boolean,
    hasUnseen: Boolean,
    onClick: () -> Unit
) {
    val coverStory = group.latestStory
    val thumbBitmap = MediaUtils.rememberBase64Bitmap(coverStory.mediaData)
    val ringColor = when {
        group.hasCloseFriends -> EmeraldSuccess
        hasUnseen -> LavenderAccent
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val slideCount = group.stories.size

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(if (hasUnseen) 2.dp else 1.dp, ringColor),
        modifier = Modifier
            .width(108.dp)
            .height(172.dp)
            .testTag("story_group_${group.authorId}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(storyBgBrush(coverStory.bgTheme))
        ) {
            if (thumbBitmap != null) {
                Image(
                    bitmap = thumbBitmap.asImageBitmap(),
                    contentDescription = "${group.authorName}'s story",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.28f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.74f)
                                )
                            )
                        )
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 38.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = coverStory.text.ifBlank {
                            if (coverStory.musicTitle.isNotBlank()) "♪ ${coverStory.musicTitle}" else "Story"
                        },
                        color = PureWhite,
                        textAlign = TextAlign.Center,
                        fontFamily = if (coverStory.mediaType == "POEM" || coverStory.mediaType == "QUOTE") FontFamily.Serif else FontFamily.Default,
                        fontStyle = if (coverStory.mediaType == "QUOTE") FontStyle.Italic else FontStyle.Normal,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 14.sp
                    )
                }
            }

            // Segmented mini indicator at top when user has multiple stories in this single card
            if (slideCount > 1) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 7.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    repeat(minOf(slideCount, 8)) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(2.5.dp)
                                .clip(CircleShape)
                                .background(PureWhite.copy(alpha = 0.9f))
                        )
                    }
                }
            }

            // Author avatar ring top-left
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 7.dp, top = if (slideCount > 1) 12.dp else 7.dp)
                    .size(32.dp)
                    .clip(CircleShape)
                    .border(2.dp, ringColor, CircleShape)
                    .padding(1.dp)
            ) {
                WriterAvatar(
                    displayName = group.authorName,
                    avatarKey = group.authorAvatarKey,
                    avatarData = group.authorAvatarData,
                    sizeDp = 28
                )
            }

            // Count badge / Video / Music indicator top-right
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 6.dp, top = if (slideCount > 1) 12.dp else 6.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (slideCount > 1) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = LavenderAccent
                    ) {
                        Text(
                            text = "$slideCount",
                            color = PureWhite,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
                if (coverStory.mediaType == "VIDEO") {
                    Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.55f)) {
                        Icon(
                            Icons.Default.PlayArrow,
                            contentDescription = "Video story",
                            tint = PureWhite,
                            modifier = Modifier.padding(3.dp).size(11.dp)
                        )
                    }
                }
                if (coverStory.musicVideoId.isNotBlank()) {
                    Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.55f)) {
                        Icon(
                            Icons.Default.MusicNote,
                            contentDescription = "Has YouTube music",
                            tint = LavenderSoft,
                            modifier = Modifier.padding(3.dp).size(10.dp)
                        )
                    }
                }
            }

            coverStory.stickers.firstOrNull()?.let { st ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Black.copy(alpha = 0.45f),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 6.dp, top = 28.dp)
                ) {
                    Text(
                        text = st,
                        color = PureWhite,
                        fontSize = 9.sp,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 7.dp, vertical = 7.dp)
            ) {
                Text(
                    text = if (isMe) "Your Story" else group.authorName.substringBefore(" ").ifBlank { "Poet" },
                    color = PureWhite,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Contextual Story Editor:
 * - When a VIDEO is uploaded -> shows Cut/Trim (max 50s), Add Subtitles, and Add YouTube Music.
 * - When a PICTURE is uploaded -> shows + Add More Photo (up to 4), Crop, Add Stickers, and Add YouTube Music.
 * - When writing TEXT/POEM/QUOTE -> shows Theme swatches, Stickers, and YouTube Music.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateStoryDialog(
    closeFriendsCount: Int,
    onDismiss: () -> Unit,
    onShare: (StoryDraftPayload) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var mediaType by remember { mutableStateOf("POEM") }
    var text by remember { mutableStateOf("") }
    var bgTheme by remember { mutableStateOf("deep_navy") }
    var visibility by remember { mutableStateOf("PUBLIC") }
    var isHighlight by remember { mutableStateOf(false) }
    var highlightTitle by remember { mutableStateOf("") }

    // Picture mode state (raw originals + cropped display copies)
    val rawPhotos = remember { mutableStateListOf<String>() }
    val photos = remember { mutableStateListOf<String>() }
    var previewPhotoIndex by remember { mutableIntStateOf(0) }
    var cropRatio by remember { mutableStateOf("FULL") } // FULL, PORTRAIT, SQUARE, LANDSCAPE
    var cropFocus by remember { mutableStateOf("CENTER") } // TOP, CENTER, BOTTOM
    var showCropPanel by remember { mutableStateOf(false) }

    // Video mode state (50s max timer + cut + subtitles)
    var videoUri by remember { mutableStateOf<String?>(null) }
    var videoThumb by remember { mutableStateOf<String?>(null) }
    var videoDurationSec by remember { mutableLongStateOf(0L) }
    var trimRange by remember { mutableStateOf(0f..STORY_MAX_DURATION_SEC.toFloat()) }
    var subtitleText by remember { mutableStateOf("") }
    var showSubtitlePanel by remember { mutableStateOf(false) }
    var showTrimPanel by remember { mutableStateOf(false) }

    // YouTube Music (shared across Video, Picture, Text)
    var selectedMusic by remember { mutableStateOf<YouTubeMusicTrack?>(null) }
    var musicStartSec by remember { mutableLongStateOf(0L) }
    var showMusicPicker by remember { mutableStateOf(false) }
    var isPreviewingSelectedMusic by remember { mutableStateOf(false) }
    var selectedMusicStatus by remember { mutableStateOf<String?>(null) }

    // Stickers (available on Picture & Text modes)
    val selectedStickers = remember { mutableStateListOf<String>() }
    var showStickerPanel by remember { mutableStateOf(false) }

    // Hide Story From (optional privacy exclusion list)
    var hideFromInput by remember { mutableStateOf("") }
    val hiddenFromIds = remember { mutableStateListOf<String>() }

    // ANGEL AI Story Assistant (strictly opt-in on explicit user tap; never auto-publishes)
    val storyAiRepo = remember { com.example.data.StoryAiAssistantRepository() }
    var showAiAssistantPanel by remember { mutableStateOf(false) }
    var aiOccasionHint by remember { mutableStateOf("Everyday") }
    var isAiGenerating by remember { mutableStateOf(false) }
    var aiSuggestions by remember { mutableStateOf<com.example.data.StoryAiSuggestions?>(null) }
    var aiError by remember { mutableStateOf<String?>(null) }

    var isLoadingMedia by remember { mutableStateOf(false) }
    var isPublishing by remember { mutableStateOf(false) }
    var helperNotice by remember { mutableStateOf<String?>(null) }

    val isVideoMode = mediaType == "VIDEO" && !videoUri.isNullOrBlank()
    val isPhotoMode = !isVideoMode && photos.isNotEmpty()

    suspend fun applyCropToActivePhoto(ratio: String, focus: String) {
        val original = rawPhotos.getOrNull(previewPhotoIndex) ?: return
        isLoadingMedia = true
        val cropped = MediaUtils.cropBase64Image(original, ratio, focus)
        photos[previewPhotoIndex] = cropped
        isLoadingMedia = false
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                if (photos.size >= STORY_MAX_PHOTOS) {
                    helperNotice = "Maximum of $STORY_MAX_PHOTOS photos per story slide."
                    return@launch
                }
                isLoadingMedia = true
                // Switch cleanly to Picture mode (clear any video state)
                videoUri = null
                videoThumb = null
                videoDurationSec = 0L
                subtitleText = ""
                showTrimPanel = false
                showSubtitlePanel = false

                val quality = if (photos.isEmpty()) 68 else 56
                val b64 = MediaUtils.uriToCompressedBase64(context, uri, maxDim = 680, quality = quality)
                if (b64 != null) {
                    rawPhotos.add(b64)
                    photos.add(b64)
                    previewPhotoIndex = photos.lastIndex
                    cropRatio = "FULL"
                    cropFocus = "CENTER"
                    mediaType = if (photos.size > 1) "MULTI_IMAGE" else "IMAGE"
                    helperNotice = "Picture ready (${photos.size}/$STORY_MAX_PHOTOS). Crop, add stickers, or add YouTube music below."
                }
                isLoadingMedia = false
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                isLoadingMedia = true
                // Switch cleanly to Video mode (clear any picture state)
                rawPhotos.clear()
                photos.clear()
                previewPhotoIndex = 0
                showCropPanel = false
                showStickerPanel = false
                selectedStickers.clear()

                val meta = MediaUtils.processPickedVideo(context, uri)
                videoUri = meta.localUri
                videoThumb = meta.thumbnailBase64
                videoDurationSec = meta.durationSec.coerceAtLeast(1L)
                val endDefault = minOf(videoDurationSec, STORY_MAX_DURATION_SEC).toFloat()
                trimRange = 0f..endDefault.coerceAtLeast(1f)
                mediaType = "VIDEO"
                showTrimPanel = true
                showSubtitlePanel = true
                helperNotice = if (videoDurationSec > STORY_MAX_DURATION_SEC) {
                    "Video is ${videoDurationSec}s — use Cut/Trim below (max 50s clip)."
                } else {
                    "Video ready (${videoDurationSec}s). Cut, add subtitles, or add YouTube music below."
                }
                isLoadingMedia = false
            }
        }
    }

    val maxTrimCeiling = if (isVideoMode && videoDurationSec > 0L) {
        videoDurationSec.toFloat().coerceAtLeast(1f)
    } else {
        STORY_MAX_DURATION_SEC.toFloat()
    }
    val trimStart = trimRange.start.toLong().coerceIn(0L, maxTrimCeiling.toLong())
    val trimEnd = trimRange.endInclusive.toLong().coerceIn(trimStart + 1L, maxTrimCeiling.toLong())
    val clipLenSec = (trimEnd - trimStart).coerceIn(1L, STORY_MAX_DURATION_SEC)

    val canPublish = !isLoadingMedia && (
        text.isNotBlank() || photos.isNotEmpty() || !videoUri.isNullOrBlank() || selectedMusic != null
        )

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Create Story (24h)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = when {
                                isVideoMode -> "Video mode • Cut & Subtitles (max 50s)"
                                isPhotoMode -> "Picture mode • Crop, Add More, Stickers & Music"
                                else -> "Adds to your single Story card • ${STORY_SLIDE_DEFAULT_SEC}s timer"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                // Live Preview Card
                val activePreviewBase64 = if (isVideoMode) {
                    videoThumb
                } else {
                    photos.getOrNull(previewPhotoIndex) ?: photos.firstOrNull()
                }
                val previewBitmap = MediaUtils.rememberBase64Bitmap(activePreviewBase64)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(215.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(storyBgBrush(bgTheme))
                ) {
                    if (previewBitmap != null) {
                        Image(
                            bitmap = previewBitmap.asImageBitmap(),
                            contentDescription = "Story preview",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.22f))
                        )
                    }

                    // Top-left timer/mode badge
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Black.copy(alpha = 0.58f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = when {
                                isVideoMode -> "VIDEO • ${clipLenSec}s / 50s"
                                isPhotoMode && photos.size > 1 -> "PHOTO ${previewPhotoIndex + 1}/${photos.size} • ${(photos.size * 5L).coerceIn(STORY_SLIDE_DEFAULT_SEC, STORY_MAX_DURATION_SEC)}s"
                                isPhotoMode -> "PHOTO • $cropRatio • ${STORY_SLIDE_DEFAULT_SEC}s"
                                else -> "$mediaType • ${STORY_SLIDE_DEFAULT_SEC}s"
                            },
                            color = PureWhite,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    // YouTube Music badge inside preview
                    selectedMusic?.let { track ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = DeepNavy.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, LavenderAccent.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.MusicNote, null, tint = LavenderSoft, modifier = Modifier.size(13.dp))
                                Text(
                                    text = track.title.take(18),
                                    color = PureWhite,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (!isVideoMode || text.isNotBlank()) {
                        Text(
                            text = text.ifBlank {
                                if (isVideoMode) ""
                                else "Write a verse, quote, or upload a photo/video..."
                            },
                            color = PureWhite,
                            textAlign = TextAlign.Center,
                            fontFamily = if (mediaType == "POEM" || mediaType == "QUOTE") FontFamily.Serif else FontFamily.Default,
                            fontStyle = if (mediaType == "QUOTE") FontStyle.Italic else FontStyle.Normal,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 20.dp)
                        )
                    }

                    // Live Video Subtitle preview overlay
                    if (isVideoMode && subtitleText.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Black.copy(alpha = 0.75f),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Text(
                                text = subtitleText,
                                color = PureWhite,
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // Live Sticker overlay (Picture / Text mode)
                    if (!isVideoMode && selectedStickers.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .horizontalScroll(rememberScrollState())
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            selectedStickers.forEach { st ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.Black.copy(alpha = 0.6f),
                                    border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.35f))
                                ) {
                                    Text(
                                        text = st,
                                        color = PureWhite,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Upload Picker Row (Photo or Video)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("story_add_photo_btn")
                    ) {
                        Icon(Icons.Default.PhotoLibrary, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (photos.isEmpty()) "Add Picture" else "+ Photo (${photos.size}/$STORY_MAX_PHOTOS)", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("story_add_video_btn")
                    ) {
                        Icon(Icons.Default.Videocam, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isVideoMode) "Change Video" else "Add Video (50s)", maxLines = 1)
                    }
                }

                // =========================================================
                // CONTEXTUAL EDITOR #1: VIDEO ONLY (Cut, Subtitles, Music)
                // =========================================================
                if (isVideoMode) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = showTrimPanel,
                            onClick = { showTrimPanel = !showTrimPanel },
                            leadingIcon = { Icon(Icons.Default.ContentCut, null, Modifier.size(16.dp)) },
                            label = { Text("Cut (${clipLenSec}s)") },
                            modifier = Modifier.testTag("story_cut_timer_btn")
                        )
                        FilterChip(
                            selected = showSubtitlePanel || subtitleText.isNotBlank(),
                            onClick = { showSubtitlePanel = !showSubtitlePanel },
                            leadingIcon = { Icon(Icons.Default.Subtitles, null, Modifier.size(16.dp)) },
                            label = { Text("Subtitles") },
                            modifier = Modifier.testTag("story_subtitles_btn")
                        )
                        FilterChip(
                            selected = selectedMusic != null,
                            onClick = { showMusicPicker = true },
                            leadingIcon = { Icon(Icons.Default.MusicNote, null, Modifier.size(16.dp), tint = LavenderAccent) },
                            label = { Text(if (selectedMusic != null) "Music ✓" else "YouTube Music") },
                            modifier = Modifier.testTag("story_add_music_btn")
                        )
                    }

                    if (showTrimPanel) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Cut Video Clip", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${MediaUtils.formatDurationMmSs(trimStart)} – ${MediaUtils.formatDurationMmSs(trimEnd)} (${clipLenSec}s / 50s max)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LavenderAccent,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                RangeSlider(
                                    value = trimRange,
                                    onValueChange = { next ->
                                        val s = next.start.coerceIn(0f, (maxTrimCeiling - 1f).coerceAtLeast(0f))
                                        val eMax = minOf(maxTrimCeiling, s + STORY_MAX_DURATION_SEC.toFloat())
                                        val e = next.endInclusive.coerceIn((s + 1f).coerceAtMost(eMax), eMax.coerceAtLeast(1f))
                                        trimRange = s..e
                                    },
                                    valueRange = 0f..maxTrimCeiling
                                )
                            }
                        }
                    }

                    if (showSubtitlePanel) {
                        OutlinedTextField(
                            value = subtitleText,
                            onValueChange = { subtitleText = it.take(300) },
                            label = { Text("Video Subtitles") },
                            placeholder = { Text("Type lyrics, voice lines, or captions shown over video...") },
                            leadingIcon = { Icon(Icons.Default.Subtitles, null) },
                            minLines = 2,
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("story_subtitle_input")
                        )
                    }
                }

                // =========================================================
                // CONTEXTUAL EDITOR #2: PICTURE ONLY (Add More, Crop, Stickers, Music)
                // =========================================================
                if (isPhotoMode) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        photos.forEachIndexed { idx, b64 ->
                            val bmp = MediaUtils.rememberBase64Bitmap(b64)
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(
                                        width = if (idx == previewPhotoIndex) 2.dp else 1.dp,
                                        color = if (idx == previewPhotoIndex) LavenderAccent else Color.Gray.copy(alpha = 0.4f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { previewPhotoIndex = idx }
                            ) {
                                if (bmp != null) {
                                    Image(bmp.asImageBitmap(), "Photo ${idx + 1}", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.72f))
                                        .clickable {
                                            rawPhotos.removeAt(idx)
                                            photos.removeAt(idx)
                                            previewPhotoIndex = previewPhotoIndex.coerceAtMost((photos.size - 1).coerceAtLeast(0))
                                            if (photos.isEmpty()) mediaType = "POEM"
                                            else if (photos.size == 1) mediaType = "IMAGE"
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Close, "Remove photo", tint = PureWhite, modifier = Modifier.size(11.dp))
                                }
                            }
                        }
                        if (photos.size < STORY_MAX_PHOTOS) {
                            Surface(
                                onClick = {
                                    imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Add, contentDescription = "Add more photo", tint = LavenderAccent)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = showCropPanel || cropRatio != "FULL",
                            onClick = { showCropPanel = !showCropPanel },
                            leadingIcon = { Icon(Icons.Default.Crop, null, Modifier.size(16.dp)) },
                            label = { Text(if (cropRatio == "FULL") "Crop" else "Crop ($cropRatio)") },
                            modifier = Modifier.testTag("story_crop_btn")
                        )
                        FilterChip(
                            selected = showStickerPanel || selectedStickers.isNotEmpty(),
                            onClick = { showStickerPanel = !showStickerPanel },
                            leadingIcon = { Icon(Icons.Default.EmojiEmotions, null, Modifier.size(16.dp)) },
                            label = { Text(if (selectedStickers.isEmpty()) "Stickers" else "Stickers (${selectedStickers.size})") },
                            modifier = Modifier.testTag("story_stickers_btn")
                        )
                        FilterChip(
                            selected = selectedMusic != null,
                            onClick = { showMusicPicker = true },
                            leadingIcon = { Icon(Icons.Default.MusicNote, null, Modifier.size(16.dp), tint = LavenderAccent) },
                            label = { Text(if (selectedMusic != null) "Music ✓" else "YouTube Music") },
                            modifier = Modifier.testTag("story_add_music_btn")
                        )
                    }

                    if (showCropPanel) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Crop Picture", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        "FULL" to "Original",
                                        "PORTRAIT" to "4:5 Portrait",
                                        "SQUARE" to "1:1 Square",
                                        "LANDSCAPE" to "16:9 Wide"
                                    ).forEach { (key, label) ->
                                        FilterChip(
                                            selected = cropRatio == key,
                                            onClick = {
                                                cropRatio = key
                                                scope.launch { applyCropToActivePhoto(key, cropFocus) }
                                            },
                                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                                if (cropRatio != "FULL") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("TOP" to "Top", "CENTER" to "Center", "BOTTOM" to "Bottom").forEach { (fk, fl) ->
                                            FilterChip(
                                                selected = cropFocus == fk,
                                                onClick = {
                                                    cropFocus = fk
                                                    scope.launch { applyCropToActivePhoto(cropRatio, fk) }
                                                },
                                                label = { Text(fl, style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Text / Poem / Quote Mode tools (only when neither Video nor Photo uploaded)
                if (!isVideoMode && !isPhotoMode) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("POEM" to "Poem", "QUOTE" to "Quote", "TEXT" to "Note").forEach { (key, label) ->
                            FilterChip(
                                selected = mediaType == key,
                                onClick = { mediaType = key },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                        FilterChip(
                            selected = showStickerPanel || selectedStickers.isNotEmpty(),
                            onClick = { showStickerPanel = !showStickerPanel },
                            leadingIcon = { Icon(Icons.Default.EmojiEmotions, null, Modifier.size(16.dp)) },
                            label = { Text("Stickers") }
                        )
                        FilterChip(
                            selected = selectedMusic != null,
                            onClick = { showMusicPicker = true },
                            leadingIcon = { Icon(Icons.Default.MusicNote, null, Modifier.size(16.dp), tint = LavenderAccent) },
                            label = { Text(if (selectedMusic != null) "Music ✓" else "YouTube Music") }
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Theme:", style = MaterialTheme.typography.labelSmall)
                        listOf(
                            "deep_navy" to DeepNavy,
                            "lavender_dusk" to LavenderAccent,
                            "rose_ink" to RosePoetry,
                            "gold_sunset" to LiteraryGold,
                            "emerald_verse" to EmeraldSuccess
                        ).forEach { (key, color) ->
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (bgTheme == key) 3.dp else 1.dp,
                                        color = if (bgTheme == key) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.4f),
                                        shape = CircleShape
                                    )
                                    .clickable { bgTheme = key }
                            )
                        }
                    }
                }

                // Shared Sticker Picker (Picture & Text modes only)
                if (!isVideoMode && showStickerPanel) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        STORY_STICKER_PRESETS.forEach { st ->
                            val picked = st in selectedStickers
                            FilterChip(
                                selected = picked,
                                onClick = {
                                    if (picked) selectedStickers.remove(st)
                                    else if (selectedStickers.size < 6) selectedStickers.add(st)
                                },
                                label = { Text(st, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                // Selected YouTube Music banner with live play/pause preview
                selectedMusic?.let { track ->
                    if (isPreviewingSelectedMusic) {
                        key(track.videoId, musicStartSec) {
                            YouTubeAudioWebView(
                                videoId = track.videoId,
                                startSec = musicStartSec,
                                isPlaying = true,
                                maxDurationSec = 50L,
                                title = track.title,
                                artist = track.artist,
                                previewAudioUrl = track.previewAudioUrl,
                                onEnded = {
                                    isPreviewingSelectedMusic = false
                                    selectedMusicStatus = null
                                },
                                onStatusChanged = { selectedMusicStatus = it },
                                onError = { err ->
                                    if (err != null) {
                                        isPreviewingSelectedMusic = false
                                        selectedMusicStatus = err
                                    }
                                }
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = LavenderAccent.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isPreviewingSelectedMusic = !isPreviewingSelectedMusic }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(onClick = { isPreviewingSelectedMusic = !isPreviewingSelectedMusic }) {
                                Icon(
                                    imageVector = if (isPreviewingSelectedMusic) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isPreviewingSelectedMusic) "Pause added music" else "Play added music",
                                    tint = LavenderAccent
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(track.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = selectedMusicStatus?.takeIf { isPreviewingSelectedMusic }
                                        ?: "${track.artist} • Starts ${musicStartSec}s • ${if (isPreviewingSelectedMusic) "Playing" else "Tap to play"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = {
                                isPreviewingSelectedMusic = false
                                selectedMusicStatus = null
                                selectedMusic = null
                            }) {
                                Icon(Icons.Default.Close, contentDescription = "Remove music", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                if (helperNotice != null) {
                    Text(
                        text = helperNotice.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(1200) },
                    label = { Text(if (isVideoMode) "Caption (optional)" else "Caption, poem, or quote") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("story_text_input")
                )

                // ANGEL AI Story Assistant (Opt-in only, never auto-publishes)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showAiAssistantPanel = !showAiAssistantPanel }
                                .testTag("story_ai_assistant_toggle"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = "ANGEL AI Story Assistant",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = "ANGEL AI Story Assistant",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Optional caption, emoji & greeting ideas",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = if (showAiAssistantPanel) "Hide" else "Open",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        if (showAiAssistantPanel) {
                            val occasions = listOf("Everyday", "Birthday", "Christmas", "Poetry", "Celebration")
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                occasions.forEach { occ ->
                                    FilterChip(
                                        selected = aiOccasionHint == occ,
                                        onClick = { aiOccasionHint = occ },
                                        label = { Text(occ, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    isAiGenerating = true
                                    aiError = null
                                    scope.launch {
                                        val activeBase64 = if (isVideoMode) videoThumb else photos.getOrNull(previewPhotoIndex)
                                        val activeBitmap = activeBase64?.let { MediaUtils.decodeBase64BitmapAsync(it) }
                                        storyAiRepo.suggestStoryCaptions(
                                            photoBitmap = activeBitmap,
                                            occasionHint = aiOccasionHint,
                                            currentDraft = text
                                        ).onSuccess { res ->
                                            aiSuggestions = res
                                        }.onFailure { err ->
                                            aiError = err.localizedMessage ?: "ANGEL AI couldn't generate suggestions right now."
                                        }
                                        isAiGenerating = false
                                    }
                                },
                                enabled = !isAiGenerating,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("story_ai_generate_button")
                            ) {
                                if (isAiGenerating) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Creating ideas...")
                                } else {
                                    Icon(Icons.Default.AutoAwesome, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (!isVideoMode && photos.isNotEmpty()) "Analyze Photo & Suggest Captions" else "Suggest Story Captions")
                                }
                            }
                            Text(
                                text = "Privacy: ANGEL AI analyzes only general mood, objects, or lighting when you tap above — never identifies people or auto-posts.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            aiError?.let { err ->
                                Text(err, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                            }
                            aiSuggestions?.let { result ->
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    result.captions.forEach { idea ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { text = idea.take(1200) }
                                        ) {
                                            Text(
                                                text = "$idea  (Tap to use)",
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        AssistChip(
                                            onClick = { text = (text.trim() + " " + result.emojiRow).trim().take(1200) },
                                            label = { Text("Add ${result.emojiRow}") }
                                        )
                                        if (!isVideoMode && result.stickerIdea.isNotBlank()) {
                                            AssistChip(
                                                onClick = {
                                                    if (result.stickerIdea !in selectedStickers) {
                                                        selectedStickers.add(result.stickerIdea.take(30))
                                                    }
                                                },
                                                label = { Text("+ ${result.stickerIdea}") }
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Placement tip: ${result.styleTip}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }

                Text("Who can see this story?", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = visibility == "PUBLIC",
                        onClick = { visibility = "PUBLIC" },
                        leadingIcon = { Icon(Icons.Default.Public, null, Modifier.size(16.dp)) },
                        label = { Text("Everyone") }
                    )
                    FilterChip(
                        selected = visibility == "FOLLOWERS",
                        onClick = { visibility = "FOLLOWERS" },
                        leadingIcon = { Icon(Icons.Outlined.Groups, null, Modifier.size(16.dp)) },
                        label = { Text("Followers") }
                    )
                    FilterChip(
                        selected = visibility == "CLOSE_FRIENDS",
                        onClick = { visibility = "CLOSE_FRIENDS" },
                        leadingIcon = { Icon(Icons.Default.Star, null, Modifier.size(16.dp), tint = EmeraldSuccess) },
                        label = { Text("Close Friends ($closeFriendsCount)") }
                    )
                }

                if (visibility != "CLOSE_FRIENDS") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = hideFromInput,
                            onValueChange = { hideFromInput = it.take(40) },
                            label = { Text("Hide story from (@username or ID)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = {
                                val cleaned = hideFromInput.trim().removePrefix("@")
                                if (cleaned.isNotEmpty() && hiddenFromIds.none { it.equals(cleaned, ignoreCase = true) }) {
                                    hiddenFromIds.add(cleaned)
                                    hideFromInput = ""
                                }
                            }
                        ) { Text("Hide") }
                    }
                    if (hiddenFromIds.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            hiddenFromIds.toList().forEach { uid ->
                                AssistChip(
                                    onClick = { hiddenFromIds.remove(uid) },
                                    label = { Text("Hidden: $uid ✕", style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Save to Profile Highlights", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text("Keeps visible after 24 hours.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = isHighlight, onCheckedChange = { isHighlight = it })
                }
                if (isHighlight) {
                    OutlinedTextField(
                        value = highlightTitle,
                        onValueChange = { highlightTitle = it.take(40) },
                        label = { Text("Highlight label (e.g., OPM Nights)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Button(
                    onClick = {
                        if (isPublishing) return@Button
                        isPublishing = true
                        val (safeStart, safeEnd) = clampStoryTrim(trimStart, trimEnd, maxTrimCeiling.toLong())
                        val primaryData = if (isVideoMode) videoThumb else photos.firstOrNull()
                        val extras = if (isVideoMode) emptyList() else photos.drop(1)
                        val resolvedType = when {
                            isVideoMode -> "VIDEO"
                            extras.isNotEmpty() -> "MULTI_IMAGE"
                            photos.isNotEmpty() -> "IMAGE"
                            else -> mediaType
                        }
                        onShare(
                            StoryDraftPayload(
                                mediaType = resolvedType,
                                text = text,
                                mediaData = primaryData,
                                mediaUri = videoUri,
                                extraMediaData = extras,
                                videoDurationSec = videoDurationSec,
                                trimStartSec = safeStart,
                                trimEndSec = safeEnd,
                                musicVideoId = selectedMusic?.videoId.orEmpty(),
                                musicTitle = selectedMusic?.title.orEmpty(),
                                musicArtist = selectedMusic?.artist.orEmpty(),
                                musicStartSec = musicStartSec,
                                stickers = if (isVideoMode) emptyList() else selectedStickers.toList(),
                                subtitleText = if (isVideoMode) subtitleText.trim() else "",
                                bgTheme = bgTheme,
                                visibility = visibility,
                                hiddenFromUserIds = hiddenFromIds.toList(),
                                isHighlight = isHighlight,
                                highlightTitle = highlightTitle
                            )
                        )
                        onDismiss()
                    },
                    enabled = canPublish && !isPublishing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("publish_story_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepNavy, contentColor = PureWhite)
                ) {
                    Text(if (isLoadingMedia) "Processing media..." else "Share to Your Story")
                }
            }
        }
    }

    if (showMusicPicker) {
        YouTubeMusicPickerDialog(
            title = "YouTube Music",
            showStartTimeTrim = true,
            initialSelectedVideoId = selectedMusic?.videoId.orEmpty(),
            onDismiss = { showMusicPicker = false },
            onSelectTrack = { track, start ->
                selectedMusic = track
                musicStartSec = start
                isPreviewingSelectedMusic = true
                selectedMusicStatus = "Connecting audio..."
                showMusicPicker = false
            }
        )
    }
}

/**
 * Grouped Story Viewer:
 * - Plays all stories from the current user sequentially (segmented top progress bars, 12s timer default, max 50s video).
 * - Automatically advances to the NEXT user's story group once the current user's last slide completes!
 * - Supports left/right tap navigation across both slides and users.
 * - Shows video subtitles when present.
 * - Supports cumulative stacked emoji reactions (❤️×3 + 👏×1).
 */
@Composable
fun StoryViewerDialog(
    storyGroups: List<StoryGroup>,
    initialAuthorId: String,
    initialStoryId: String? = null,
    replies: List<StoryReply>,
    currentUserId: String,
    writersById: Map<String, UserProfile>,
    onActiveStoryChanged: (StoryItem) -> Unit = {},
    onDismiss: () -> Unit,
    onMarkViewed: (StoryItem) -> Unit,
    onReactBatch: (StoryItem, Map<String, Long>) -> Unit,
    onSendReply: (StoryItem, String) -> Unit,
    onToggleHighlight: (StoryItem, String) -> Unit,
    onDelete: (String) -> Unit
) {
    if (storyGroups.isEmpty()) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }

    val startGroupIdx = remember(storyGroups.size, initialAuthorId) {
        storyGroups.indexOfFirst { it.authorId == initialAuthorId }.coerceAtLeast(0)
    }
    var currentGroupIdx by remember(initialAuthorId) { mutableIntStateOf(startGroupIdx) }
    val safeGroupIdx = currentGroupIdx.coerceIn(0, storyGroups.lastIndex)
    val activeGroup = storyGroups[safeGroupIdx]

    val startSlideIdx = remember(activeGroup.authorId, initialStoryId) {
        if (initialStoryId != null && activeGroup.authorId == initialAuthorId) {
            activeGroup.stories.indexOfFirst { it.id == initialStoryId }.coerceAtLeast(0)
        } else 0
    }
    var currentSlideIdx by remember(activeGroup.authorId) { mutableIntStateOf(startSlideIdx) }
    val safeSlideIdx = currentSlideIdx.coerceIn(0, activeGroup.stories.lastIndex)
    val story = activeGroup.stories[safeSlideIdx]

    val scope = rememberCoroutineScope()
    var replyText by remember(story.id) { mutableStateOf("") }
    var showViewersSheet by remember { mutableStateOf(false) }
    var isMusicMuted by remember(story.id) { mutableStateOf(false) }
    val isMine = story.authorId == currentUserId

    // Multi-photo slideshow state inside the current slide
    val allPhotos = remember(story.id, story.mediaData, story.extraMediaData) { story.allPhotoBase64() }
    var currentPhotoIndex by remember(story.id) { mutableIntStateOf(0) }
    val durationSec = remember(story.id, story.trimStartSec, story.trimEndSec, story.videoDurationSec) {
        story.effectiveDurationSec()
    }
    var elapsedSec by remember(story.id) { mutableFloatStateOf(0f) }

    // Cumulative multi-reaction state per slide
    val pendingFlushCounts = remember(story.id) { mutableStateMapOf<String, Long>() }
    val floatingBursts = remember { mutableStateListOf<FloatingEmojiBurst>() }
    var nextBurstId by remember { mutableLongStateOf(1L) }
    var flushJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    val existingUserCounts = remember(story.id, story.reactionsByUser[currentUserId]) {
        parseReactionSummary(story.reactionsByUser[currentUserId])
    }

    fun goNextSlideOrUser() {
        if (safeSlideIdx < activeGroup.stories.lastIndex) {
            currentSlideIdx = safeSlideIdx + 1
        } else if (safeGroupIdx < storyGroups.lastIndex) {
            currentGroupIdx = safeGroupIdx + 1
            currentSlideIdx = 0
        } else {
            onDismiss()
        }
    }

    fun goPrevSlideOrUser() {
        if (safeSlideIdx > 0) {
            currentSlideIdx = safeSlideIdx - 1
        } else if (safeGroupIdx > 0) {
            val prevGroup = storyGroups[safeGroupIdx - 1]
            currentGroupIdx = safeGroupIdx - 1
            currentSlideIdx = prevGroup.stories.lastIndex.coerceAtLeast(0)
        }
    }

    LaunchedEffect(story.id) {
        onActiveStoryChanged(story)
        onMarkViewed(story)
    }

    // Auto-advance timer: plays 12s (or video clip duration up to 50s), then moves to next slide / next user!
    LaunchedEffect(story.id, durationSec) {
        elapsedSec = 0f
        currentPhotoIndex = 0
        while (elapsedSec < durationSec.toFloat()) {
            delay(150L)
            elapsedSec = (elapsedSec + 0.15f).coerceAtMost(durationSec.toFloat())
            if (allPhotos.size > 1) {
                val perPhoto = durationSec.toFloat() / allPhotos.size.toFloat()
                currentPhotoIndex = (elapsedSec / perPhoto).toInt().coerceIn(0, allPhotos.lastIndex)
            }
        }
        goNextSlideOrUser()
    }

    // Flush pending reaction batch strictly once when switching slide or closing viewer
    DisposableEffect(story.id) {
        onDispose {
            flushJob?.cancel()
            flushJob = null
            val snapshot = pendingFlushCounts.toMap()
            pendingFlushCounts.clear()
            if (snapshot.isNotEmpty()) {
                onReactBatch(story, snapshot)
            }
        }
    }

    fun triggerReactionTap(emoji: String) {
        pendingFlushCounts[emoji] = (pendingFlushCounts[emoji] ?: 0L) + 1L
        val burstId = nextBurstId++
        val xSpread = ((-60..60).random())
        floatingBursts.add(FloatingEmojiBurst(burstId, emoji, xSpread))
        scope.launch {
            delay(1100L)
            floatingBursts.removeAll { it.id == burstId }
        }
        flushJob?.cancel()
        flushJob = scope.launch {
            delay(650L)
            val batch = pendingFlushCounts.toMap()
            pendingFlushCounts.clear()
            if (batch.isNotEmpty()) {
                onReactBatch(story, batch)
            }
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val displayedPhoto = allPhotos.getOrNull(currentPhotoIndex)
        val storyBitmap = MediaUtils.rememberBase64Bitmap(displayedPhoto)
        val videoPlayUri = remember(story.id, story.mediaUri) {
            story.mediaUri?.takeIf { it.isNotBlank() }?.let { runCatching { Uri.parse(it) }.getOrNull() }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(storyBgBrush(story.bgTheme))
                .pointerInput(safeGroupIdx, safeSlideIdx, storyGroups.size) {
                    detectTapGestures { offset ->
                        if (offset.x < size.width * 0.30f) {
                            goPrevSlideOrUser()
                        } else if (offset.x > size.width * 0.70f) {
                            goNextSlideOrUser()
                        }
                    }
                }
        ) {
            // Multi-tier YouTube & Stream Music Player per slide
            var storyMusicStatus by remember(story.id) { mutableStateOf<String?>(null) }
            var storyMusicError by remember(story.id) { mutableStateOf<String?>(null) }
            if (story.musicVideoId.isNotBlank() && !isMusicMuted) {
                key(story.id, story.musicVideoId) {
                    YouTubeAudioWebView(
                        videoId = story.musicVideoId,
                        startSec = story.musicStartSec,
                        isPlaying = elapsedSec < durationSec.toFloat(),
                        maxDurationSec = durationSec.coerceAtMost(STORY_MAX_DURATION_SEC),
                        title = story.musicTitle,
                        artist = story.musicArtist,
                        onEnded = { isMusicMuted = true },
                        onStatusChanged = { storyMusicStatus = it },
                        onError = { err -> storyMusicError = err }
                    )
                }
            }

            // Render photo/thumbnail backdrop first so cross-device video stories always have a crisp visual fallback
            if (storyBitmap != null) {
                Image(
                    bitmap = storyBitmap.asImageBitmap(),
                    contentDescription = "Story image",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }

            // Video playback (trim-aware, capped at 50s) only when playable on this device
            val localContext = LocalContext.current
            val canPlayVideo = remember(story.id, story.mediaUri) {
                MediaUtils.isVideoUriPlayable(localContext, story.mediaUri)
            }
            var videoPlayFailed by remember(story.id) { mutableStateOf(false) }
            if (story.mediaType == "VIDEO" && videoPlayUri != null && canPlayVideo && !videoPlayFailed) {
                key(story.id) {
                    var videoRef by remember { mutableStateOf<VideoView?>(null) }
                    val startMs = (story.trimStartSec * 1000L).toInt().coerceAtLeast(0)
                    val endMs = (story.trimEndSec * 1000L).toInt().coerceAtLeast(startMs + 1000)
                    DisposableEffect(story.id) {
                        onDispose {
                            runCatching { videoRef?.stopPlayback() }
                            com.example.util.AngelrynAudioCoordinator.releaseMediaFocus(localContext, "story_video_${story.id}")
                        }
                    }
                    LaunchedEffect(story.id, startMs, endMs) {
                        while (true) {
                            delay(250L)
                            val vv = videoRef ?: continue
                            runCatching {
                                if (vv.isPlaying && vv.currentPosition >= endMs) {
                                    vv.seekTo(startMs)
                                }
                            }
                        }
                    }
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                setVideoURI(videoPlayUri)
                                setOnErrorListener { _, _, _ ->
                                    videoPlayFailed = true
                                    true
                                }
                                setOnPreparedListener { mp ->
                                    mp.isLooping = true
                                    if (story.musicVideoId.isNotBlank()) {
                                        mp.setVolume(0.25f, 0.25f)
                                    } else {
                                        com.example.util.AngelrynAudioCoordinator.requestMediaFocus(ctx, "story_video_${story.id}") {
                                            runCatching { mp.pause() }
                                        }
                                        mp.setVolume(1.0f, 1.0f)
                                    }
                                    seekTo(startMs)
                                    start()
                                }
                                videoRef = this
                            }
                        }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.55f), Color.Black.copy(alpha = 0.16f), Color.Black.copy(alpha = 0.8f))
                        )
                    )
            )

            // Floating emoji burst overlay
            floatingBursts.forEach { burst ->
                key(burst.id) {
                    val progress = remember { Animatable(0f) }
                    LaunchedEffect(burst.id) {
                        progress.animateTo(1f, tween(950))
                    }
                    Text(
                        text = burst.emoji,
                        fontSize = 34.sp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset {
                                IntOffset(
                                    x = burst.offsetX,
                                    y = (-120f - progress.value * 280f).roundToInt()
                                )
                            }
                            .scale(0.8f + progress.value * 0.5f)
                            .alpha(1f - progress.value)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header with ONE progress segment per story in this user's group
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        activeGroup.stories.forEachIndexed { idx, _ ->
                            val segProgress = when {
                                idx < safeSlideIdx -> 1f
                                idx == safeSlideIdx -> (elapsedSec / durationSec.toFloat()).coerceIn(0f, 1f)
                                else -> 0f
                            }
                            LinearProgressIndicator(
                                progress = { segProgress },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(3.dp)
                                    .clip(CircleShape),
                                color = PureWhite,
                                trackColor = PureWhite.copy(alpha = 0.32f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            WriterAvatar(
                                displayName = story.authorName,
                                avatarKey = story.authorAvatarKey,
                                avatarData = story.authorAvatarData,
                                sizeDp = 38
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "${story.authorName}${if (activeGroup.stories.size > 1) "  (${safeSlideIdx + 1}/${activeGroup.stories.size})" else ""}",
                                    color = PureWhite,
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val scopeLabel = when (story.visibility) {
                                    "CLOSE_FRIENDS" -> "Close Friends"
                                    "FOLLOWERS" -> "Followers"
                                    else -> "Public"
                                }
                                Text(
                                    text = "$scopeLabel • ${elapsedSec.toInt()}s/${durationSec}s${if (story.isHighlight) " • Highlight" else ""}",
                                    color = PureWhite.copy(alpha = 0.85f),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (story.musicVideoId.isNotBlank()) {
                                IconButton(onClick = { isMusicMuted = !isMusicMuted }) {
                                    Icon(
                                        imageVector = if (isMusicMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = if (isMusicMuted) "Play story music" else "Mute story music",
                                        tint = PureWhite
                                    )
                                }
                            }
                            if (isMine) {
                                IconButton(onClick = { onToggleHighlight(story, story.highlightTitle.ifBlank { "Memories" }) }) {
                                    Icon(
                                        imageVector = if (story.isHighlight) Icons.Default.Star else Icons.Outlined.StarOutline,
                                        contentDescription = "Toggle highlight",
                                        tint = if (story.isHighlight) LiteraryGold else PureWhite
                                    )
                                }
                                IconButton(onClick = {
                                    val deletingId = story.id
                                    onDelete(deletingId)
                                    if (activeGroup.stories.size <= 1) {
                                        goNextSlideOrUser()
                                    } else if (safeSlideIdx >= activeGroup.stories.lastIndex) {
                                        currentSlideIdx = (safeSlideIdx - 1).coerceAtLeast(0)
                                    }
                                }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete story", tint = PureWhite)
                                }
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Default.Close, contentDescription = "Close story", tint = PureWhite)
                            }
                        }
                    }

                    // Music pill inside viewer
                    if (story.musicVideoId.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.Black.copy(alpha = 0.55f),
                            border = BorderStroke(
                                1.dp,
                                if (storyMusicError != null) RosePoetry.copy(alpha = 0.8f) else LavenderAccent.copy(alpha = 0.65f)
                            ),
                            onClick = {
                                storyMusicError = null
                                isMusicMuted = !isMusicMuted
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AnimatedMusicBars(isPlaying = !isMusicMuted && storyMusicError == null, tint = LavenderSoft)
                                val musicLabel = when {
                                    isMusicMuted -> "Muted • Tap to play"
                                    storyMusicError != null -> storyMusicError ?: "Tap to retry audio"
                                    !storyMusicStatus.isNullOrBlank() &&
                                        (storyMusicStatus!!.contains("muted", ignoreCase = true) ||
                                            storyMusicStatus!!.contains("Loading", ignoreCase = true) ||
                                            storyMusicStatus!!.contains("Retrying", ignoreCase = true)) ->
                                        "${story.musicTitle.ifBlank { "YouTube Music" }} • ${storyMusicStatus}"
                                    else -> "${story.musicTitle.ifBlank { "YouTube Music" }} — ${story.musicArtist}"
                                }
                                Text(
                                    text = musicLabel,
                                    color = PureWhite,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Story Content + Stickers + Video Subtitles
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp)
                    ) {
                        if (story.text.isNotBlank()) {
                            Text(
                                text = story.text,
                                color = PureWhite,
                                textAlign = TextAlign.Center,
                                fontFamily = if (story.mediaType == "POEM" || story.mediaType == "QUOTE") FontFamily.Serif else FontFamily.Default,
                                fontStyle = if (story.mediaType == "QUOTE") FontStyle.Italic else FontStyle.Normal,
                                style = MaterialTheme.typography.headlineSmall
                            )
                        }
                        if (story.stickers.isNotEmpty()) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                story.stickers.forEach { st ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color.Black.copy(alpha = 0.55f),
                                        border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.4f))
                                    ) {
                                        Text(
                                            text = st,
                                            color = PureWhite,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                        if (story.mediaType == "VIDEO" && story.subtitleText.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.Black.copy(alpha = 0.78f),
                                modifier = Modifier.padding(top = 12.dp)
                            ) {
                                Text(
                                    text = story.subtitleText,
                                    color = PureWhite,
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                // Bottom Cumulative Reactions, Viewers Sheet & Reply Bar
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val myCombinedDisplay = buildMap<String, Long> {
                        existingUserCounts.forEach { (k, v) -> put(k, v) }
                        pendingFlushCounts.forEach { (k, v) -> put(k, (this[k] ?: 0L) + v) }
                    }
                    if (myCombinedDisplay.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = LavenderAccent.copy(alpha = 0.35f)
                        ) {
                            val summaryStr = myCombinedDisplay.entries.joinToString("  ") { (e, c) ->
                                if (c > 1L) "$e ×$c" else e
                            }
                            Text(
                                text = "Your reactions sent: $summaryStr",
                                color = PureWhite,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("❤️", "👏", "✨", "🥹", "🔥").forEach { emoji ->
                                val myCount = (existingUserCounts[emoji] ?: 0L) + (pendingFlushCounts[emoji] ?: 0L)
                                val totalCount = (story.reactionCounts[emoji] ?: 0L) + (pendingFlushCounts[emoji] ?: 0L)
                                Surface(
                                    onClick = { triggerReactionTap(emoji) },
                                    shape = CircleShape,
                                    color = if (myCount > 0L) LavenderAccent else Color.White.copy(alpha = 0.18f),
                                    modifier = Modifier.testTag("story_react_btn_$emoji")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(text = emoji, style = MaterialTheme.typography.bodyMedium)
                                        if (totalCount > 0L) {
                                            Text(
                                                text = "$totalCount",
                                                color = PureWhite,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (isMine) {
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                onClick = { showViewersSheet = !showViewersSheet },
                                shape = RoundedCornerShape(20.dp),
                                color = Color.White.copy(alpha = 0.22f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.Visibility, null, tint = PureWhite, modifier = Modifier.size(16.dp))
                                    Text("${story.viewerIds.size}", color = PureWhite, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }

                    if (showViewersSheet && isMine) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.Black.copy(alpha = 0.72f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 200.dp)
                        ) {
                            LazyColumn(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                item {
                                    Text("Viewers (${story.viewerIds.size})", color = LavenderSoft, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                                if (story.viewerIds.isEmpty()) {
                                    item { Text("No views yet.", color = PureWhite.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall) }
                                } else {
                                    items(story.viewerIds.distinct()) { vid ->
                                        val w = writersById[vid]
                                        val combined = formatReactionSummaryReadable(story.reactionsByUser[vid])
                                            .ifBlank { story.reactions[vid].orEmpty() }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                WriterAvatar(
                                                    displayName = w?.displayName ?: "Writer",
                                                    avatarKey = w?.avatarKey ?: "quill_navy",
                                                    avatarData = w?.avatarData,
                                                    sizeDp = 28
                                                )
                                                Column {
                                                    Text(
                                                        text = w?.displayName ?: "Writer",
                                                        color = PureWhite,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.Medium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (!w?.username.isNullOrBlank()) {
                                                        Text(
                                                            text = "@${w?.username}",
                                                            color = PureWhite.copy(alpha = 0.65f),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                            if (combined.isNotBlank()) {
                                                Text(combined, color = LavenderSoft, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                                if (replies.isNotEmpty()) {
                                    item {
                                        Spacer(Modifier.height(6.dp))
                                        Text("Replies (${replies.size})", color = LavenderSoft, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    }
                                    items(replies, key = { it.id }) { rep ->
                                        Text("${rep.senderName}: ${rep.text}", color = PureWhite, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }

                    if (!isMine) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = replyText,
                                onValueChange = { replyText = it.take(300) },
                                placeholder = { Text("Send a reply...", color = PureWhite.copy(alpha = 0.7f)) },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("story_reply_input"),
                                shape = RoundedCornerShape(24.dp)
                            )
                            IconButton(
                                onClick = {
                                    if (replyText.isNotBlank()) {
                                        onSendReply(story, replyText)
                                        replyText = ""
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(LavenderAccent)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send reply", tint = PureWhite)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CloseFriendsDialog(
    writers: List<UserProfile>,
    currentUserId: String,
    closeFriendIds: List<String>,
    onToggleCloseFriend: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    val filtered = remember(writers, search, currentUserId) {
        writers.filter {
            it.userId != currentUserId && (
                search.isBlank() ||
                    it.displayName.contains(search, ignoreCase = true) ||
                    it.username.contains(search, ignoreCase = true)
                )
        }
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Star, null, tint = EmeraldSuccess)
                        Text("Close Friends", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }
                Text(
                    text = "Only you can see this list. Share exclusive stories and moments with your trusted circle.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("Search writers") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.userId }) { w ->
                        val isMember = w.userId in closeFriendIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                WriterAvatar(w.displayName, w.avatarKey, w.avatarData, sizeDp = 40)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(w.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text("@${w.username}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (isMember) {
                                OutlinedButton(onClick = { onToggleCloseFriend(w.userId, w.displayName) }) {
                                    Text("Added", color = EmeraldSuccess)
                                }
                            } else {
                                Button(
                                    onClick = { onToggleCloseFriend(w.userId, w.displayName) },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = PureWhite)
                                ) {
                                    Text("Add")
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    }
                }
            }
        }
    }
}
