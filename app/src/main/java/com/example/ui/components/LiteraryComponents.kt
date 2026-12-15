package com.example.ui.components

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AiTaskKind
import com.example.data.Comment
import com.example.data.Post
import com.example.data.PostType
import com.example.data.ReactionType
import com.example.data.formatMmSs
import com.example.data.relativeTimeLabel
import com.example.ui.theme.DancingScriptFamily
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.DeepNavyLighter
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LavenderContainer
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.LoraSerifFamily
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RosePoetry
import com.example.util.MediaUtils
import com.example.viewmodel.AiUiState
import kotlinx.coroutines.launch

@Composable
fun WriterAvatar(
    displayName: String,
    avatarKey: String,
    avatarData: String? = null,
    sizeDp: Int = 42,
    isOnline: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val decoded = MediaUtils.rememberBase64Bitmap(avatarData)
    val bgBrush = when (avatarKey) {
        "crescent_lavender" -> Brush.linearGradient(listOf(LavenderAccent, Color(0xFF4D3B9E)))
        "sampaguita_gold" -> Brush.linearGradient(listOf(LiteraryGold, Color(0xFF8C641B)))
        "scroll_ivory" -> Brush.linearGradient(listOf(Color(0xFF3E4E78), DeepNavy))
        "starlight_ink" -> Brush.linearGradient(listOf(Color(0xFF282052), DeepNavy))
        else -> Brush.linearGradient(listOf(DeepNavy, DeepNavyLighter))
    }
    val initial = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "A"
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(CircleShape)
                .background(bgBrush),
            contentAlignment = Alignment.Center
        ) {
            if (decoded != null) {
                Image(
                    bitmap = decoded.asImageBitmap(),
                    contentDescription = "$displayName avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            } else {
                Text(
                    text = initial,
                    color = PureWhite,
                    fontFamily = PlayfairDisplayFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (sizeDp * 0.42f).sp
                )
            }
        }
        if (isOnline) {
            val dotSize = (sizeDp * 0.28f).coerceIn(10f, 16f).dp
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(EmeraldSuccess)
                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
            )
        }
    }
}

@Composable
fun QuoteCardVisual(
    quoteText: String,
    authorName: String,
    backgroundKey: String,
    fontStyleKey: String,
    modifier: Modifier = Modifier
) {
    val fontFamily = when (fontStyleKey) {
        "CALLIGRAPHY" -> DancingScriptFamily
        "LITERARY" -> LoraSerifFamily
        "MODERN" -> PlusJakartaSansFamily
        else -> PlayfairDisplayFamily
    }
    val textSize = when {
        fontStyleKey == "CALLIGRAPHY" -> 24.sp
        quoteText.length > 160 -> 17.sp
        else -> 20.sp
    }
    val isLightBg = backgroundKey == "lavender_mist" || backgroundKey == "warm_parchment"
    val contentColor = if (isLightBg) DeepNavy else PureWhite
    val accentColor = if (isLightBg) LavenderAccent else Color(0xFFD5C9FF)

    val bgBrush = when (backgroundKey) {
        "lavender_mist" -> Brush.linearGradient(listOf(Color(0xFFEDE8FF), Color(0xFFD4C6FA)))
        "warm_parchment" -> Brush.linearGradient(listOf(Color(0xFFFAF5EA), Color(0xFFEDE3CE)))
        "twilight_plum" -> Brush.linearGradient(listOf(Color(0xFF1F163D), Color(0xFF422C73)))
        else -> Brush.linearGradient(listOf(Color(0xFF0A1630), Color(0xFF1C3566)))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(bgBrush)
    ) {
        if (backgroundKey == "botanical_watercolor") {
            AsyncImage(
                model = R.drawable.img_quote_canvas_botanical,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color(0x660F1E3D))
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "ANGELRYN • QUOTE STUDIO",
                style = MaterialTheme.typography.labelMedium,
                color = accentColor,
                letterSpacing = 1.6.sp
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "“$quoteText”",
                fontFamily = fontFamily,
                fontSize = textSize,
                lineHeight = (textSize.value * 1.38f).sp,
                color = contentColor,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "— ${authorName.ifBlank { "ANGELRYN Writer" }}",
                fontFamily = LoraSerifFamily,
                fontStyle = FontStyle.Italic,
                fontSize = 14.sp,
                color = accentColor
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostCard(
    post: Post,
    currentUserId: String,
    userReaction: String?,
    isBookmarked: Boolean,
    isFollowingAuthor: Boolean,
    isAuthorOnline: Boolean = false,
    authorAvatarData: String? = null,
    onAuthorClick: (String) -> Unit,
    onFollowAuthor: (() -> Unit)? = null,
    onCopyText: (() -> Unit)? = null,
    onReact: (ReactionType) -> Unit,
    onCommentClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    onShareClick: () -> Unit,
    onReportClick: () -> Unit,
    onEditClick: (() -> Unit)? = null,
    onDeleteClick: (() -> Unit)? = null,
    onReadFullClick: (() -> Unit)? = null,
    onWatchReelClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val postType = PostType.fromRaw(post.postType)
    val decodedImage = MediaUtils.rememberBase64Bitmap(post.mediaData)
    var showReactionBar by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("post_card_${post.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WriterAvatar(
                    displayName = post.authorName,
                    avatarKey = post.authorAvatarKey,
                    avatarData = authorAvatarData,
                    sizeDp = 42,
                    isOnline = isAuthorOnline,
                    onClick = { onAuthorClick(post.authorId) }
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onAuthorClick(post.authorId) }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = post.authorName,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (post.featured) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Featured",
                                tint = LiteraryGold,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    Text(
                        text = "@${post.authorUsername} • ${post.category} • ${post.createdAt.relativeTimeLabel()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (post.authorId != currentUserId && !isFollowingAuthor && onFollowAuthor != null) {
                    TextButton(
                        onClick = onFollowAuthor,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("+ Follow", style = MaterialTheme.typography.labelMedium)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = postType.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (post.aiAssisted) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "AI Assisted",
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "AI-Assisted Draft",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (postType == PostType.QUOTE_CARD) {
                QuoteCardVisual(
                    quoteText = post.body,
                    authorName = post.authorName,
                    backgroundKey = post.quoteBackground,
                    fontStyleKey = post.quoteFontStyle
                )
            } else {
                if (post.title.isNotBlank()) {
                    Text(
                        text = post.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
                val isLiterary = postType == PostType.POEM || postType == PostType.QUOTE || postType == PostType.CHALLENGE_ENTRY
                Text(
                    text = post.body,
                    fontFamily = if (isLiterary) LoraSerifFamily else PlusJakartaSansFamily,
                    fontSize = if (isLiterary) 15.5.sp else 14.5.sp,
                    lineHeight = 24.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = if (onReadFullClick != null) 8 else Int.MAX_VALUE,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.then(
                        if (onReadFullClick != null) Modifier.clickable { onReadFullClick() } else Modifier
                    )
                )
                if (post.body.length > 260 && onReadFullClick != null) {
                    TextButton(onClick = onReadFullClick) {
                        Text("Read full piece")
                    }
                }
            }

            if (decodedImage != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .then(
                            if (postType == PostType.VIDEO && onWatchReelClick != null) {
                                Modifier.clickable { onWatchReelClick() }
                            } else Modifier
                        )
                ) {
                    Image(
                        bitmap = decodedImage.asImageBitmap(),
                        contentDescription = if (postType == PostType.VIDEO) "Video Reel thumbnail" else "Post artwork",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                    )
                    if (postType == PostType.VIDEO || post.mediaType == "VIDEO") {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(Color(0x4D0A1124))
                        )
                        Surface(
                            shape = CircleShape,
                            color = DeepNavy.copy(alpha = 0.85f),
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(54.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Watch Poetry Reel",
                                    tint = PureWhite,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = DeepNavy.copy(alpha = 0.85f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "▶ REEL • ${post.videoDurationSec.formatMmSs()}",
                                color = PureWhite,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            } else if (postType == PostType.VIDEO || post.mediaType == "VIDEO") {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = DeepNavy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (onWatchReelClick != null) Modifier.clickable { onWatchReelClick() } else Modifier)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = LavenderAccent)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Spoken Poetry Reel",
                                    color = PureWhite,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Duration ${post.videoDurationSec.formatMmSs()} • Tap to watch in Reels",
                                    color = Color(0xFFD5C9FF),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        Icon(Icons.Default.PlayArrow, contentDescription = "Open Reel", tint = PureWhite)
                    }
                }
            }

            if (!post.bookTitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = "Book recommendation",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Recommended Book: ${post.bookTitle}",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            if (post.hashtags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    post.hashtags.forEach { tag ->
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            if (showReactionBar) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    tonalElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ReactionType.entries.forEach { r ->
                            TextButton(
                                onClick = {
                                    onReact(r)
                                    showReactionBar = false
                                }
                            ) {
                                Text("${r.emoji} ${r.label}", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val activeReaction = userReaction?.let { ReactionType.fromRaw(it) }
                TextButton(
                    onClick = { onReact(activeReaction ?: ReactionType.HEART) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = if (activeReaction != null) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "React to post",
                        tint = if (activeReaction != null) RosePoetry else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (activeReaction != null) "${activeReaction.emoji} ${post.likesCount}" else "${post.likesCount}",
                        color = if (activeReaction != null) RosePoetry else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                TextButton(
                    onClick = { showReactionBar = !showReactionBar },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("React", style = MaterialTheme.typography.labelMedium)
                }

                TextButton(
                    onClick = onCommentClick,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.ChatBubbleOutline,
                        contentDescription = "Comments",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("${post.commentsCount}")
                }

                IconButton(
                    onClick = onBookmarkClick,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = "Bookmark poem",
                        tint = if (isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = {
                        val copyBlock = buildString {
                            if (post.title.isNotBlank()) append("${post.title}\n\n")
                            append(post.body)
                            append("\n\n— ${post.authorName} on ANGELRYN")
                        }
                        clipboard.setText(AnnotatedString(copyBlock))
                        onCopyText?.invoke()
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy text"
                    )
                }

                IconButton(
                    onClick = {
                        onShareClick()
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "${post.title.ifBlank { "ANGELRYN Verse" }}\n\n${post.body}\n\n— ${post.authorName} on ANGELRYN"
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share via"))
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share post"
                    )
                }

                if (post.authorId == currentUserId && onEditClick != null) {
                    IconButton(
                        onClick = onEditClick,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit post",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (post.authorId == currentUserId && onDeleteClick != null) {
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete post",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                } else if (post.authorId != currentUserId) {
                    IconButton(
                        onClick = onReportClick,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Flag,
                            contentDescription = "Report post"
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsBottomSheet(
    post: Post,
    comments: List<Comment>,
    onDismiss: () -> Unit,
    onSendComment: (String, String?) -> Unit
) {
    var draft by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<Comment?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Reflections on ${post.title.ifBlank { "this piece" }}",
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (comments.isEmpty()) {
                Text(
                    text = "Be the first reader to leave a thoughtful reflection.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 20.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(comments, key = { it.id }) { comment ->
                        val isReply = !comment.parentCommentId.isNullOrBlank()
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = if (isReply) 24.dp else 0.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${comment.authorName} • ${comment.createdAt.relativeTimeLabel()}",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    TextButton(onClick = { replyingTo = comment }) {
                                        Text("Reply", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                Text(
                                    text = comment.body,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            replyingTo?.let { target ->
                AssistChip(
                    onClick = { replyingTo = null },
                    label = { Text("Replying to ${target.authorName} (tap to cancel)") }
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Write a kind reflection...") },
                    modifier = Modifier.weight(1f),
                    maxLines = 3
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (draft.trim().isNotEmpty()) {
                            onSendComment(draft, replyingTo?.id)
                            draft = ""
                            replyingTo = null
                        }
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Post comment")
                }
            }
        }
    }
}

@Composable
fun ReportDialog(
    targetLabel: String,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    val presetReasons = listOf(
        "Plagiarism or copyright violation",
        "Harassment or bullying",
        "Hate speech or inappropriate content",
        "Spam or misleading promotion"
    )
    var selectedReason by remember { mutableStateOf(presetReasons.first()) }
    var customDetails by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Report $targetLabel") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Help keep ANGELRYN safe and respectful of original authorship.",
                    style = MaterialTheme.typography.bodySmall
                )
                presetReasons.forEach { reason ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedReason = reason }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason },
                            label = { Text(reason) }
                        )
                    }
                }
                OutlinedTextField(
                    value = customDetails,
                    onValueChange = { customDetails = it },
                    label = { Text("Additional details (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val combined = if (customDetails.isNotBlank()) "$selectedReason: $customDetails" else selectedReason
                onSubmit(combined)
            }) {
                Text("Submit Report")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PostComposerSheet(
    categories: List<String>,
    aiState: AiUiState,
    initialPostType: PostType = PostType.POEM,
    initialChallengeId: String? = null,
    initialChallengeTitle: String? = null,
    onRunAi: (AiTaskKind, String, String) -> Unit,
    onResetAi: () -> Unit,
    onDismiss: () -> Unit,
    onPublish: (
        postType: PostType,
        category: String,
        title: String,
        body: String,
        hashtags: List<String>,
        mediaType: String,
        mediaData: String?,
        mediaUri: String?,
        videoDurationSec: Long,
        bookTitle: String?,
        aiAssisted: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var postType by remember { mutableStateOf(initialPostType) }
    var category by remember { mutableStateOf(categories.firstOrNull() ?: "Love Poems") }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var hashtagsInput by remember { mutableStateOf("#ANGELRYN #Poetry") }
    var bookTitle by remember { mutableStateOf("") }
    var aiAssisted by remember { mutableStateOf(false) }
    var pickedMediaType by remember { mutableStateOf("NONE") }
    var pickedMediaData by remember { mutableStateOf<String?>(null) }
    var pickedVideoUri by remember { mutableStateOf<String?>(null) }
    var pickedVideoDurationSec by remember { mutableStateOf(0L) }
    var isProcessingMedia by remember { mutableStateOf(false) }
    var showAiPanel by remember { mutableStateOf(false) }
    var selectedAiTask by remember { mutableStateOf(AiTaskKind.IMPROVE_GRAMMAR) }
    var translateLang by remember { mutableStateOf("Tagalog") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                isProcessingMedia = true
                val base64 = MediaUtils.uriToCompressedBase64(context, uri)
                if (base64 != null) {
                    pickedMediaType = "IMAGE"
                    pickedMediaData = base64
                    pickedVideoUri = null
                    pickedVideoDurationSec = 0L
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
                val meta = MediaUtils.processPickedVideo(context, uri)
                pickedMediaType = "VIDEO"
                pickedMediaData = meta.thumbnailBase64
                pickedVideoUri = meta.localUri
                pickedVideoDurationSec = meta.durationSec
                if (postType != PostType.VIDEO && initialChallengeId == null) {
                    postType = PostType.VIDEO
                }
                isProcessingMedia = false
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (initialChallengeTitle != null) "Challenge Entry" else "Compose on ANGELRYN",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    if (initialChallengeTitle != null) {
                        Text(
                            text = initialChallengeTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close composer")
                }
            }

            if (initialChallengeId == null) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        PostType.POEM,
                        PostType.VIDEO,
                        PostType.QUOTE,
                        PostType.SHORT_STORY,
                        PostType.BOOK_REC,
                        PostType.THOUGHT
                    ).forEach { type ->
                        FilterChip(
                            selected = postType == type,
                            onClick = { postType = type },
                            label = { Text(type.label) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat) }
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title (optional for quotes/thoughts)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            if (postType == PostType.BOOK_REC) {
                OutlinedTextField(
                    value = bookTitle,
                    onValueChange = { bookTitle = it },
                    label = { Text("Recommended Book Title") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }

            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                label = {
                    Text(
                        if (postType == PostType.VIDEO) "Spoken poetry verse / reel caption..."
                        else "Pour your words here..."
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 140.dp),
                maxLines = 12
            )

            OutlinedTextField(
                value = hashtagsInput,
                onValueChange = { hashtagsInput = it },
                label = { Text("Hashtags (space or comma separated)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("composer_add_photo_button")
                ) {
                    Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(if (pickedMediaType == "IMAGE") "Photo ✓" else "Photo")
                }
                OutlinedButton(
                    onClick = {
                        videoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("composer_add_video_button")
                ) {
                    Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(if (pickedMediaType == "VIDEO") "Video ✓" else "Video")
                }
                OutlinedButton(
                    onClick = { showAiPanel = !showAiPanel },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("AI Muse")
                }
            }

            if (isProcessingMedia) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Preparing photo/video preview...", style = MaterialTheme.typography.bodySmall)
                }
            }

            if (pickedMediaType != "NONE") {
                val previewBitmap = MediaUtils.rememberBase64Bitmap(pickedMediaData)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            if (previewBitmap != null) {
                                Image(
                                    bitmap = previewBitmap.asImageBitmap(),
                                    contentDescription = "Selected media preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Spacer(Modifier.width(10.dp))
                            }
                            Column {
                                Text(
                                    text = if (pickedMediaType == "VIDEO") "Video Reel Ready" else "Photo Ready",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = if (pickedMediaType == "VIDEO") {
                                        "Duration ${pickedVideoDurationSec.formatMmSs()} (min:sec)"
                                    } else {
                                        "Attached to your post"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        TextButton(onClick = {
                            pickedMediaType = "NONE"
                            pickedMediaData = null
                            pickedVideoUri = null
                            pickedVideoDurationSec = 0L
                        }) {
                            Text("Remove")
                        }
                    }
                }
            }

            if (showAiPanel) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = LavenderContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, LavenderAccent.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "ANGELRYN AI Writing Assistant",
                            style = MaterialTheme.typography.titleSmall,
                            color = DeepNavy
                        )
                        Text(
                            text = "Optional literary companion. AI suggestions are clearly labeled to distinguish from original human writing.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AiTaskKind.entries.forEach { task ->
                                FilterChip(
                                    selected = selectedAiTask == task,
                                    onClick = { selectedAiTask = task },
                                    label = { Text(task.label) }
                                )
                            }
                        }
                        if (selectedAiTask == AiTaskKind.TRANSLATE_POETRY) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("Tagalog", "Ilocano", "English", "Cebuano", "Spanish").forEach { lang ->
                                    FilterChip(
                                        selected = translateLang == lang,
                                        onClick = { translateLang = lang },
                                        label = { Text(lang) }
                                    )
                                }
                            }
                        }
                        Button(
                            onClick = {
                                val seed = body.ifBlank { title }
                                onRunAi(selectedAiTask, seed, translateLang)
                            },
                            enabled = aiState !is AiUiState.Loading
                        ) {
                            Text("Ask AI Muse (${selectedAiTask.label})")
                        }

                        when (aiState) {
                            is AiUiState.Loading -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Composing suggestion...", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            is AiUiState.Streaming -> {
                                Text(aiState.text, style = MaterialTheme.typography.bodySmall)
                            }
                            is AiUiState.Success -> {
                                Text(aiState.text, style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = {
                                        if (aiState.taskKind == AiTaskKind.SUGGEST_TITLES) {
                                            title = aiState.text.lines().firstOrNull()?.replace(Regex("^[0-9.\\s]+"), "") ?: title
                                        } else {
                                            body = if (body.isBlank()) aiState.text else "$body\n\n${aiState.text}"
                                        }
                                        aiAssisted = true
                                        onResetAi()
                                    }) {
                                        Text("Apply to Draft")
                                    }
                                    TextButton(onClick = onResetAi) {
                                        Text("Clear")
                                    }
                                }
                            }
                            is AiUiState.Error -> {
                                Text(
                                    text = aiState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            AiUiState.Idle -> Unit
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Mark as AI-Assisted",
                    style = MaterialTheme.typography.bodyMedium
                )
                Switch(checked = aiAssisted, onCheckedChange = { aiAssisted = it })
            }

            Button(
                onClick = {
                    val tags = hashtagsInput.split(Regex("[,\\s]+")).filter { it.isNotBlank() }
                    val finalDuration = if (pickedMediaType == "VIDEO") {
                        pickedVideoDurationSec.coerceIn(1L, 3600L)
                    } else if (postType == PostType.VIDEO) {
                        45L
                    } else {
                        0L
                    }
                    onPublish(
                        postType,
                        category,
                        title,
                        body,
                        tags,
                        pickedMediaType,
                        pickedMediaData,
                        pickedVideoUri,
                        finalDuration,
                        bookTitle.takeIf { it.isNotBlank() },
                        aiAssisted
                    )
                },
                enabled = body.trim().isNotEmpty() && !isProcessingMedia,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("publish_post_button"),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Publish ${postType.label}")
            }
        }
    }
}

@Composable
fun EditPostDialog(
    post: Post,
    categories: List<String>,
    onDismiss: () -> Unit,
    onSave: (title: String, body: String, category: String, hashtags: List<String>) -> Unit
) {
    var title by remember(post.id) { mutableStateOf(post.title) }
    var body by remember(post.id) { mutableStateOf(post.body) }
    var category by remember(post.id) { mutableStateOf(post.category) }
    var hashtagsInput by remember(post.id) { mutableStateOf(post.hashtags.joinToString(" ")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Literary Piece") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Content") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 130.dp),
                    maxLines = 10
                )
                OutlinedTextField(
                    value = hashtagsInput,
                    onValueChange = { hashtagsInput = it },
                    label = { Text("Hashtags") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val tags = hashtagsInput.split(Regex("[,\\s]+")).filter { it.isNotBlank() }
                    onSave(title, body, category, tags)
                },
                enabled = body.trim().isNotEmpty(),
                modifier = Modifier.testTag("save_edited_post_button")
            ) {
                Text("Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
